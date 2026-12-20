package com.yatraflow.admin.hotel.services.impl;

import com.yatraflow.admin.hotel.dto.request.*;
import com.yatraflow.admin.hotel.dto.response.*;
import com.yatraflow.admin.hotel.entity.*;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.mapper.*;
import com.yatraflow.admin.hotel.repository.*;
import com.yatraflow.admin.hotel.repository.specification.HotelSpecification;
import com.yatraflow.admin.hotel.services.HotelService;
import com.yatraflow.admin.location.entity.Location;
import com.yatraflow.admin.location.repository.LocationRepository;
import com.yatraflow.common.storage.ImageStorageService;
import com.yatraflow.common.storage.StoredImage;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.search.hotel.event.HotelIndexEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // Safe default for class: read-only DB connections
public class HotelServiceImpl implements HotelService {

    private static final int MAX_BULK_SIZE = 100;
    private static final int MAX_CODE_GEN_RETRIES = 5;

    private final HotelRepository hotelRepository;
    private final HotelImageRepository hotelImageRepository;
    private final HotelRoomTypeRepository hotelRoomTypeRepository;
    private final HotelRoomInventoryRepository hotelRoomInventoryRepository;
    private final LocationRepository locationRepository;

    private final HotelMapper hotelMapper;
    private final HotelImageMapper hotelImageMapper;
    private final HotelRoomTypeMapper hotelRoomTypeMapper;
    private final HotelRoomTypeInventoryMapper inventoryMapper;
    private final ApplicationEventPublisher eventPublisher;

    private final ImageStorageService imageStorageService;
    // =========================================================
    // HOTEL CRUD
    // =========================================================

    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public HotelResponse createHotel(HotelRequest request) {
        log.info("Creating hotel: name={}, locationId={}", request.getName(), request.getLocationId());

        Location location = findActiveLocation(request.getLocationId());
        validateHotelName(request.getName(), location.getId(), null);

        Hotel hotel = hotelMapper.toEntity(request, location);
        hotel.setHotelCode(generateHotelCode());
        hotel.setSlug(generateUniqueSlug(request.getName()));

        try {
            Hotel savedHotel = hotelRepository.save(hotel);
            publishHotelIndexEvent(savedHotel.getId());
            log.info("Hotel created successfully with id={}, code={}", savedHotel.getId(), savedHotel.getHotelCode());
            return hotelMapper.toResponse(savedHotel);
        } catch (DataIntegrityViolationException e) {
            log.error("Race condition encountered while saving hotel with name={}", request.getName(), e);
            throw new ResourceAlreadyExistsException("Hotel with duplicate parameters (name, code, or slug) already exists.");
        }
    }

    @Override
    @Transactional
    public HotelResponse updateHotel(Long hotelId, HotelRequest request) {
        log.info("Updating hotel id={}", hotelId);

        Hotel hotel = findHotel(hotelId);
        Location location = findActiveLocation(request.getLocationId());

        validateHotelName(request.getName(), location.getId(), hotelId);

        boolean nameChanged = !hotel.getName().equalsIgnoreCase(request.getName().trim());

        hotelMapper.updateEntityFromRequest(request, hotel);
        hotel.setLocation(location);

        if (nameChanged) {
            hotel.setSlug(generateUniqueSlug(request.getName()));
        }


        try {

            Hotel updatedHotel = hotelRepository.save(hotel);
            publishHotelIndexEvent(updatedHotel.getId());
            return hotelMapper.toResponse(updatedHotel);

        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity failure updating hotel id={}", hotelId, e);
            throw new ResourceAlreadyExistsException("Hotel update violates uniqueness constraints.");
        }
    }

    @Override
    public HotelResponse getHotelById(Long hotelId) {
        log.debug("Fetching hotel id={}", hotelId);
        return hotelMapper.toResponse(findHotel(hotelId));
    }

    @Override
    public HotelResponse getHotelBySlug(String slug) {
        log.debug("Fetching hotel slug={}", slug);
        Hotel hotel = hotelRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with slug: " + slug));

        return hotelMapper.toResponse(hotel);
    }

    @Override
    public Page<HotelResponse> searchHotels(HotelSearchRequest request, Pageable pageable) {
        validateStarRatingRange(request);
        return hotelRepository.findAll(HotelSpecification.filterHotels(request), pageable)
                .map(hotelMapper::toResponse);
    }

    @Override
    @Transactional
    public void deleteHotel(Long hotelId) {
        log.warn("Deleting hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);

        // PRODUCTION CHECK: Safety check to prevent cascade deletion of active room types / inventories
        boolean hasRoomTypes = hotelRoomTypeRepository.existsByHotelId(hotelId);
        if (hasRoomTypes) {
            throw new BusinessException("Cannot delete hotel with existing room types. Deactivate or clean them up first.");
        }

        hotelRepository.delete(hotel);
        publishHotelDeleteEvent(hotelId);
        log.info("Hotel id={} deleted successfully", hotelId);
    }

    // =========================================================
    // HOTEL STATUS / ACTIVATION / FEATURED
    // =========================================================

    @Override
    @Transactional
    public HotelResponse activateHotel(Long hotelId) {
        log.info("Activating hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);
        hotel.setActive(true);
        publishHotelIndexEvent(hotelId);
        return hotelMapper.toResponse(hotel);
    }

    @Override
    @Transactional
    public HotelResponse deactivateHotel(Long hotelId) {
        log.info("Deactivating hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);
        hotel.setActive(false);
        publishHotelIndexEvent(hotelId);
        return hotelMapper.toResponse(hotel);
    }

    @Override
    @Transactional
    public HotelResponse featureHotel(Long hotelId) {
        log.info("Featuring hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);
        hotel.setFeatured(true);
        publishHotelIndexEvent(hotelId);
        return hotelMapper.toResponse(hotel);
    }

    @Override
    @Transactional
    public HotelResponse unfeatureHotel(Long hotelId) {
        log.info("Unfeaturing hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);
        hotel.setFeatured(false);
        publishHotelIndexEvent(hotelId);
        return hotelMapper.toResponse(hotel);
    }

    @Override
    @Transactional
    public HotelResponse updateHotelStatus(Long hotelId, HotelStatusUpdateRequest request) {
        if (request == null || request.getStatus() == null) {
            log.warn("Hotel status update rejected: status was null for hotel id={}", hotelId);
            throw new BusinessException("Hotel status is required.");
        }

        Hotel hotel = findHotel(hotelId);
        hotel.setStatus(request.getStatus());
        publishHotelIndexEvent(hotelId);
        return hotelMapper.toResponse(hotel);
    }

    // =========================================================
    // HOTEL IMAGE MANAGEMENT
    // =========================================================

    @Override
    @Transactional
    public List<HotelImageResponse> addHotelImages(Long hotelId, List<HotelImageRequest> requests) {
        log.info("Adding images to hotel id={}", hotelId);
        validateBulkSize(requests);

        Hotel hotel = findHotel(hotelId);

        boolean featuredAlreadyExists = hotelImageRepository.existsByHotelIdAndFeaturedTrue(hotelId);
        int currentCount = Math.toIntExact(hotelImageRepository.countByHotelId(hotelId));

        List<HotelImage> imagesToSave = new ArrayList<>();
        boolean requestedNewFeatured = false;

        for (int i = 0; i < requests.size(); i++) {
            HotelImageRequest request = requests.get(i);
            HotelImage image = hotelImageMapper.toEntity(request, hotel);

            image.setDisplayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : currentCount + i);
            boolean makeFeatured = Boolean.TRUE.equals(request.getFeatured());

            if (makeFeatured) {
                if (featuredAlreadyExists || requestedNewFeatured) {
                    throw new BusinessException("Only one image can be set as featured for a hotel.");
                }
                requestedNewFeatured = true;
            }

            image.setFeatured(makeFeatured);
            imagesToSave.add(image);
        }



        List<HotelImage> savedImages = hotelImageRepository.saveAll(imagesToSave);
        publishHotelIndexEvent(hotelId);
        return hotelImageRepository.saveAll(imagesToSave).stream()
                .map(hotelImageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public HotelImageResponse updateHotelImage(Long hotelId, Long imageId, HotelImageRequest request) {
        log.info("Updating hotel image id={} for hotel id={}", imageId, hotelId);
        findHotel(hotelId);
        HotelImage image = findHotelImage(hotelId, imageId);

        hotelImageMapper.updateEntity(request, image);

        if (Boolean.TRUE.equals(request.getFeatured())) {
            setFeaturedImageInternal(hotelId, imageId);
            image.setFeatured(true); // Sync local reference state
        } else if (Boolean.FALSE.equals(request.getFeatured())) {
            image.setFeatured(false);
        }

        if (request.getDisplayOrder() != null) {
            image.setDisplayOrder(request.getDisplayOrder());
        }

        publishHotelIndexEvent(hotelId);
        return hotelImageMapper.toResponse(image);
    }

    @Override
    public HotelImageResponse getHotelImageById(Long hotelId, Long imageId) {
        findHotel(hotelId);
        return hotelImageMapper.toResponse(findHotelImage(hotelId, imageId));
    }

    @Override
    public List<HotelImageResponse> getHotelImages(Long hotelId) {
        findHotel(hotelId);
        return hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId).stream()
                .map(hotelImageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public HotelImageResponse setFeaturedHotelImage(Long hotelId, Long imageId) {
        log.info("Setting featured image id={} for hotel id={}", imageId, hotelId);
        findHotel(hotelId);
        HotelImage image = findHotelImage(hotelId, imageId);

        setFeaturedImageInternal(hotelId, imageId);
        image.setFeatured(true);

        publishHotelIndexEvent(hotelId);
        return hotelImageMapper.toResponse(image);
    }

    @Override
    @Transactional
    public List<HotelImageResponse> reorderHotelImages(Long hotelId, HotelImageReorderRequest request) {
        log.info("Reordering images for hotel id={}", hotelId);
        findHotel(hotelId);

        if (request == null || request.getImageIds() == null) {
            throw new BusinessException("Reorder request images list cannot be null.");
        }

        List<Long> imageIds = request.getImageIds();
        List<HotelImage> existingImages = hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId);

        if (imageIds.size() != existingImages.size()) {
            throw new BusinessException("Reorder request must include all existing hotel images.");
        }

        Map<Long, HotelImage> imageMap = new HashMap<>();
        for (HotelImage image : existingImages) {
            imageMap.put(image.getId(), image);
        }

        for (int i = 0; i < imageIds.size(); i++) {
            Long currentId = imageIds.get(i);
            HotelImage image = imageMap.get(currentId);
            if (image == null) {
                throw new BusinessException("Invalid image ID: " + currentId + " supplied for reordering.");
            }
            image.setDisplayOrder(i);
        }

        List<HotelImage> savedImages =
                hotelImageRepository.saveAll(existingImages);

        publishHotelIndexEvent(hotelId);

        return savedImages.stream()
                .sorted(Comparator.comparing(HotelImage::getDisplayOrder))
                .map(hotelImageMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void removeHotelImage(Long hotelId, Long imageId) {
        log.warn("Removing hotel image id={} from hotel id={}", imageId, hotelId);
        findHotel(hotelId);
        HotelImage image = findHotelImage(hotelId, imageId);
        hotelImageRepository.delete(image);
        publishHotelIndexEvent(hotelId);
    }

    // =========================================================
    // ROOM TYPE MANAGEMENT
    // =========================================================

    @Override
    @Transactional
    public HotelRoomTypeResponse addRoomType(Long hotelId, HotelRoomTypeRequest request) {
        log.info("Adding room type to hotel id={}", hotelId);
        Hotel hotel = findHotel(hotelId);

        validateRoomType(request);
        validateRoomTypeName(hotelId, request.getName(), null);

        HotelRoomType roomType = hotelRoomTypeMapper.toEntity(request, hotel);
        roomType.setRoomTypeCode(generateRoomTypeCode());

        return hotelRoomTypeMapper.toResponse(hotelRoomTypeRepository.save(roomType));
    }

    @Override
    @Transactional
    public HotelRoomTypeResponse updateRoomType(Long hotelId, Long roomTypeId, HotelRoomTypeRequest request) {
        log.info("Updating room type id={} for hotel id={}", roomTypeId, hotelId);
        findHotel(hotelId);

        HotelRoomType roomType = findRoomType(hotelId, roomTypeId);
        validateRoomType(request);
        validateRoomTypeName(hotelId, request.getName(), roomTypeId);

        hotelRoomTypeMapper.updateEntity(request, roomType);
        return hotelRoomTypeMapper.toResponse(roomType);
    }

    @Override
    public HotelRoomTypeResponse getRoomTypeById(Long hotelId, Long roomTypeId) {
        findHotel(hotelId);
        return hotelRoomTypeMapper.toResponse(findRoomType(hotelId, roomTypeId));
    }

    @Override
    public List<HotelRoomTypeResponse> getRoomTypesByHotel(Long hotelId) {
        findHotel(hotelId);
        return hotelRoomTypeRepository.findByHotelId(hotelId).stream()
                .map(hotelRoomTypeMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteRoomType(Long hotelId, Long roomTypeId) {
        log.warn("Deleting room type id={} from hotel id={}", roomTypeId, hotelId);
        findHotel(hotelId);
        HotelRoomType roomType = findRoomType(hotelId, roomTypeId);

        boolean hasInventory = hotelRoomInventoryRepository.existsByRoomTypeId(roomTypeId);
        if (hasInventory) {
            throw new BusinessException("Cannot delete room type associated with existing inventory.");
        }

        hotelRoomTypeRepository.delete(roomType);
    }

    @Override
    @Transactional
    public HotelRoomTypeResponse activateRoomType(Long hotelId, Long roomTypeId) {
        findHotel(hotelId);
        HotelRoomType roomType = findRoomType(hotelId, roomTypeId);
        roomType.setActive(true);
        return hotelRoomTypeMapper.toResponse(roomType);
    }

    @Override
    @Transactional
    public HotelRoomTypeResponse deactivateRoomType(Long hotelId, Long roomTypeId) {
        findHotel(hotelId);
        HotelRoomType roomType = findRoomType(hotelId, roomTypeId);
        roomType.setActive(false);
        return hotelRoomTypeMapper.toResponse(roomType);
    }

    // =========================================================
    // INVENTORY MANAGEMENT (CONCURRENCY SECURED)
    // =========================================================

    @Override
    @Transactional
    @Retryable(
            retryFor = { ObjectOptimisticLockingFailureException.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public HotelRoomInventoryResponse createRoomInventory(Long hotelId, Long roomTypeId, HotelRoomInventoryRequest request) {
        log.info("Creating inventory for hotel id={}, roomTypeId={}, date={}", hotelId, roomTypeId, request.getInventoryDate());

        findHotel(hotelId);
        HotelRoomType roomType = findRoomType(hotelId, roomTypeId);

        validateInventoryRequest(request);

        if (hotelRoomInventoryRepository.existsByRoomTypeIdAndInventoryDate(roomTypeId, request.getInventoryDate())) {
            throw new ResourceAlreadyExistsException("Inventory already exists for this room type and date.");
        }

        HotelRoomInventory inventory = inventoryMapper.toEntity(request);
        inventory.setRoomType(roomType);
        inventory.setBookedRooms(0);
        inventory.setReservedRooms(0);
        inventory.setBlockedRooms(0);

        try {
            return inventoryMapper.toResponse(hotelRoomInventoryRepository.save(inventory));
        } catch (DataIntegrityViolationException e) {
            throw new ResourceAlreadyExistsException("Concurrent creation conflict: Inventory already exists for this date.");
        }
    }

    @Override
    @Transactional
    @Retryable(
            retryFor = { ObjectOptimisticLockingFailureException.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public HotelRoomInventoryResponse updateRoomInventory(Long hotelId, Long roomTypeId, Long inventoryId, HotelRoomInventoryRequest request) {
        log.info("Updating inventory id={} for roomTypeId={}", inventoryId, roomTypeId);

        findHotel(hotelId);
        findRoomType(hotelId, roomTypeId);

        HotelRoomInventory inventory = findInventory(roomTypeId, inventoryId);
        validateInventoryRequest(request);

        validateInventoryCapacity(
                request.getTotalRooms(),
                inventory.getBookedRooms(),
                inventory.getReservedRooms(),
                inventory.getBlockedRooms()
        );

        inventoryMapper.updateEntity(request, inventory);
        return inventoryMapper.toResponse(hotelRoomInventoryRepository.save(inventory));
    }

    @Override
    public HotelRoomInventoryResponse getRoomInventoryById(Long hotelId, Long roomTypeId, Long inventoryId) {
        findHotel(hotelId);
        findRoomType(hotelId, roomTypeId);
        return inventoryMapper.toResponse(findInventory(roomTypeId, inventoryId));
    }

    @Override
    public List<HotelRoomInventoryResponse> getRoomInventory(Long hotelId, Long roomTypeId) {
        findHotel(hotelId);
        findRoomType(hotelId, roomTypeId);

        return hotelRoomInventoryRepository.findByRoomTypeIdOrderByInventoryDateAsc(roomTypeId).stream()
                .map(inventoryMapper::toResponse)
                .toList();
    }

    @Override
    public List<HotelRoomInventoryResponse> getRoomInventoryByDateRange(
            Long hotelId, Long roomTypeId, LocalDate startDate, LocalDate endDate
    ) {
        findHotel(hotelId);
        findRoomType(hotelId, roomTypeId);
        validateDateRange(startDate, endDate);

        return hotelRoomInventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(roomTypeId, startDate, endDate)
                .stream()
                .map(inventoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    @Retryable(
            retryFor = { ObjectOptimisticLockingFailureException.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 150)
    )
    public List<HotelRoomInventoryResponse> bulkUpdateInventory(Long hotelId, Long roomTypeId, HotelBulkInventoryRequest request) {
        log.info("Bulk updating inventory for hotel id={}, roomTypeId={}", hotelId, roomTypeId);

        findHotel(hotelId);
        HotelRoomType roomType = findRoomType(hotelId, roomTypeId); // REUSED: Prevents repeated DB query inside loop

        if (request == null || request.getInventories() == null) {
            throw new BusinessException("Inventory requests payload cannot be empty.");
        }

        validateBulkSize(request.getInventories());

        Set<LocalDate> requestDates = new HashSet<>();
        List<HotelRoomInventory> entitiesToSave = new ArrayList<>();

        for (HotelRoomInventoryRequest item : request.getInventories()) {
            validateInventoryRequest(item);

            if (!requestDates.add(item.getInventoryDate())) {
                throw new BusinessException("Duplicate inventory date found in bulk request: " + item.getInventoryDate());
            }

            HotelRoomInventory inventory = hotelRoomInventoryRepository
                    .findByRoomTypeIdAndInventoryDate(roomTypeId, item.getInventoryDate())
                    .orElse(null);

            if (inventory == null) {
                inventory = inventoryMapper.toEntity(item);
                inventory.setRoomType(roomType);
                inventory.setBookedRooms(0);
                inventory.setReservedRooms(0);
                inventory.setBlockedRooms(0);
            } else {
                validateInventoryCapacity(
                        item.getTotalRooms(),
                        inventory.getBookedRooms(),
                        inventory.getReservedRooms(),
                        inventory.getBlockedRooms()
                );
                inventoryMapper.updateEntity(item, inventory);
            }

            entitiesToSave.add(inventory);
        }

        return hotelRoomInventoryRepository.saveAll(entitiesToSave).stream()
                .sorted(Comparator.comparing(HotelRoomInventory::getInventoryDate))
                .map(inventoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteRoomInventory(Long hotelId, Long roomTypeId, Long inventoryId) {
        log.warn("Deleting inventory id={} for roomTypeId={}", inventoryId, roomTypeId);

        findHotel(hotelId);
        findRoomType(hotelId, roomTypeId);

        HotelRoomInventory inventory = findInventory(roomTypeId, inventoryId);

        if (inventory.getBookedRooms() > 0 || inventory.getReservedRooms() > 0) {
            throw new BusinessException("Inventory cannot be deleted when active bookings or reservations exist.");
        }

        hotelRoomInventoryRepository.delete(inventory);
    }

    @Override
    @Transactional
    public HotelImageResponse uploadHotelImage(
            Long hotelId,
            HotelImageUploadRequest request
    ) {

        log.info("Uploading image for hotel id={}", hotelId);

        // Step 1: Verify hotel exists
        Hotel hotel = findHotel(hotelId);

        // Step 2: Determine image metadata
        int currentCount = Math.toIntExact(
                hotelImageRepository.countByHotelId(hotelId)
        );

        boolean makeFeatured = Boolean.TRUE.equals(request.getFeatured());

        if (makeFeatured
                && hotelImageRepository.existsByHotelIdAndFeaturedTrue(hotelId)) {

            throw new BusinessException(
                    "Hotel already has a featured image. Unfeature the existing image first."
            );
        }

        int displayOrder = request.getDisplayOrder() != null
                ? request.getDisplayOrder()
                : currentCount;

        // Step 3: Upload image to Cloudinary
        StoredImage storedImage = imageStorageService.upload(
                request.getFile(),
                "yatraflow/hotels"
        );

        try {

            // Step 4: Create database entity
            HotelImage hotelImage = HotelImage.builder()
                    .hotel(hotel)
                    .imageUrl(storedImage.imageUrl())
                    .publicId(storedImage.publicId())
                    .altText(request.getAltText())
                    .displayOrder(displayOrder)
                    .featured(makeFeatured)
                    .build();

            // Step 5: Persist and flush to detect database errors here
            HotelImage savedImage = hotelImageRepository.saveAndFlush(hotelImage);

            publishHotelIndexEvent(hotelId);

            log.info(
                    "Hotel image saved successfully. Hotel id={}, Image id={}, Public ID={}",
                    hotelId,
                    savedImage.getId(),
                    storedImage.publicId()
            );

            return hotelImageMapper.toResponse(savedImage);

        } catch (RuntimeException exception) {

            // Step 6: Compensating action if database persistence fails
            log.error(
                    "Database persistence failed after Cloudinary upload. Hotel id={}, Public ID={}",
                    hotelId,
                    storedImage.publicId(),
                    exception
            );

            try {

                imageStorageService.delete(storedImage.publicId());

                log.info(
                        "Uploaded Cloudinary image cleaned up successfully. Public ID={}",
                        storedImage.publicId()
                );

            } catch (RuntimeException cleanupException) {

                log.error(
                        "CRITICAL: Cloudinary cleanup failed. Manual cleanup or retry required. Public ID={}",
                        storedImage.publicId(),
                        cleanupException
                );

                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    // =========================================================
    // SECURED HELPER METHODS & VALIDATIONS
    // =========================================================

    private Hotel findHotel(Long hotelId) {
        return hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with ID: " + hotelId));
    }

    private Location findActiveLocation(Long locationId) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Location not found with ID: " + locationId));

        if (!location.isActive()) {
            throw new BusinessException("Inactive location cannot be assigned to a hotel.");
        }
        return location;
    }

    private HotelImage findHotelImage(Long hotelId, Long imageId) {
        return hotelImageRepository.findByIdAndHotelId(imageId, hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel image not found with ID: " + imageId));
    }

    private HotelRoomType findRoomType(Long hotelId, Long roomTypeId) {
        return hotelRoomTypeRepository.findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found for this hotel."));
    }

    private HotelRoomInventory findInventory(Long roomTypeId, Long inventoryId) {
        return hotelRoomInventoryRepository.findByIdAndRoomTypeId(inventoryId, roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for this room type."));
    }

    private void validateHotelName(String name, Long locationId, Long currentHotelId) {
        String trimmedName = name.trim();
        boolean exists = (currentHotelId == null)
                ? hotelRepository.existsByNameIgnoreCaseAndLocationId(trimmedName, locationId)
                : hotelRepository.existsByNameIgnoreCaseAndLocationIdAndIdNot(trimmedName, locationId, currentHotelId);

        if (exists) {
            throw new ResourceAlreadyExistsException("Hotel with name '" + trimmedName + "' already exists in this location.");
        }
    }

    private void validateStarRatingRange(HotelSearchRequest request) {
        if (request.getMinStarRating() != null && request.getMaxStarRating() != null
                && request.getMinStarRating() > request.getMaxStarRating()) {
            throw new BusinessException("Minimum star rating cannot exceed maximum star rating.");
        }
    }

    private void validateBulkSize(List<?> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("Bulk payload cannot be null or empty.");
        }
        if (items.size() > MAX_BULK_SIZE) {
            throw new BusinessException("Bulk operation exceeds the limit of " + MAX_BULK_SIZE + " items per request.");
        }
    }

    // Thread-safe code generation with finite loop safeguard
    private String generateHotelCode() {
        for (int attempt = 0; attempt < MAX_CODE_GEN_RETRIES; attempt++) {
            String code = "HTL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            if (!hotelRepository.existsByHotelCode(code)) {
                return code;
            }
        }
        throw new BusinessException("System busy: Failed to generate a unique Hotel Code. Please retry.");
    }

    private String generateRoomTypeCode() {
        for (int attempt = 0; attempt < MAX_CODE_GEN_RETRIES; attempt++) {
            String code = "RT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            if (!hotelRoomTypeRepository.existsByRoomTypeCode(code)) {
                return code;
            }
        }
        throw new BusinessException("System busy: Failed to generate a unique Room Type Code. Please retry.");
    }

    private String generateUniqueSlug(String name) {
        String baseSlug = name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");

        for (int attempt = 0; attempt < MAX_CODE_GEN_RETRIES; attempt++) {
            String slug = baseSlug + "-" + UUID.randomUUID().toString().substring(0, 8);
            if (!hotelRepository.existsBySlug(slug)) {
                return slug;
            }
        }
        throw new BusinessException("System busy: Failed to generate a unique Hotel Slug. Please retry.");
    }

    private void validateRoomTypeName(Long hotelId, String name, Long currentRoomTypeId) {
        String trimmedName = name.trim();
        Optional<HotelRoomType> existing = hotelRoomTypeRepository.findByHotelIdAndNameIgnoreCase(hotelId, trimmedName);

        if (existing.isPresent()) {
            if (currentRoomTypeId == null || !existing.get().getId().equals(currentRoomTypeId)) {
                throw new ResourceAlreadyExistsException("Room type with name '" + trimmedName + "' already exists for this hotel.");
            }
        }
    }


    private void validateRoomType(HotelRoomTypeRequest request) {

        // Maximum adult capacity cannot exceed total room occupancy.
        if (request.getMaxAdults() > request.getMaxOccupancy()) {
            throw new BusinessException(
                    "Maximum adults cannot exceed total room occupancy."
            );
        }

        // Maximum child capacity cannot exceed total room occupancy.
        if (request.getMaxChildren() > request.getMaxOccupancy()) {
            throw new BusinessException(
                    "Maximum children cannot exceed total room occupancy."
            );
        }

        if (request.getIncludedAdults() > request.getMaxAdults()) {
            throw new BusinessException(
                    "Included adults cannot exceed maximum allowed adults."
            );
        }

        if (request.getIncludedChildren() > request.getMaxChildren()) {
            throw new BusinessException(
                    "Included children cannot exceed maximum allowed children."
            );
        }

        if ((long) request.getIncludedAdults() + request.getIncludedChildren()
                > request.getMaxOccupancy()) {
            throw new BusinessException(
                    "Included guest count cannot exceed total maximum occupancy."
            );
        }
    }


    private void validateInventoryRequest(HotelRoomInventoryRequest request) {
        if (request.getInventoryDate() == null) {
            throw new BusinessException("Inventory date is required.");
        }
        if (request.getTotalRooms() == null || request.getTotalRooms() < 0) {
            throw new BusinessException("Total rooms count must be 0 or greater.");
        }
        if (request.getPricePerNight() == null || request.getPricePerNight().signum() < 0) {
            throw new BusinessException("Price per night must be non-negative.");
        }
    }

    private void validateInventoryCapacity(Integer totalRooms, Integer booked, Integer reserved, Integer blocked) {
        int occupiedSum = (booked != null ? booked : 0)
                + (reserved != null ? reserved : 0)
                + (blocked != null ? blocked : 0);

        if (totalRooms < occupiedSum) {
            throw new BusinessException("Total room limit (" + totalRooms
                    + ") cannot be less than currently occupied/reserved/blocked rooms (" + occupiedSum + ").");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BusinessException("Start date and end date are required.");
        }
        if (startDate.isAfter(endDate)) {
            throw new BusinessException("Start date cannot be after end date.");
        }
    }

    // Atomic execution via repository update query
    private void setFeaturedImageInternal(Long hotelId, Long imageId) {
        hotelImageRepository.updateFeaturedImage(hotelId, imageId);
    }


    private void publishHotelIndexEvent(Long hotelId) {
        eventPublisher.publishEvent(
                new HotelIndexEvent(
                        hotelId,
                        HotelIndexEvent.Operation.INDEX
                )
        );
    }

    private void publishHotelDeleteEvent(Long hotelId) {
        eventPublisher.publishEvent(
                new HotelIndexEvent(
                        hotelId,
                        HotelIndexEvent.Operation.DELETE
                )
        );
    }
}