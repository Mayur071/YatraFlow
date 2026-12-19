package com.yatraflow.offer.promotion.service;

import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleRequest;
import com.yatraflow.offer.promotion.dto.AutomaticPromotionRuleResponse;
import com.yatraflow.offer.promotion.entity.AutomaticPromotionRule;
import com.yatraflow.offer.promotion.enums.PromotionDiscountType;
import com.yatraflow.offer.promotion.mapper.AutomaticPromotionRuleMapper;
import com.yatraflow.offer.promotion.repository.AutomaticPromotionRuleRepository;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.pricing.enums.PricingScope;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class AutomaticPromotionRuleServiceImpl implements AutomaticPromotionRuleService{

    private static final int PROMOTION_LOCK_NAMESPACE = 731205;

    private static final BigDecimal MAX_PERCENTAGE = new BigDecimal("100");

    private final AutomaticPromotionRuleRepository promotionRepository;

    private final HotelRepository hotelRepository;

    private final HotelRoomTypeRepository roomTypeRepository;

    private final AutomaticPromotionRuleMapper promotionMapper;

    private final JdbcTemplate jdbcTemplate;

    // CREATE PROMOTION
    @Override
    @Transactional
    public AutomaticPromotionRuleResponse createPromotion(AutomaticPromotionRuleRequest request) {

        validateRequest(request);
        validateScopeConfiguration(request);

        String promotionCode = normalizePromotionCode(request.getPromotionCode());

        acquireConfigurationLock(promotionCode);

        validateUniquePromotionCode(promotionCode, null);

        AutomaticPromotionRule promotion = promotionMapper.toEntity(request);

        promotion.setName(request.getName().trim());
        promotion.setPromotionCode(promotionCode);

        try{

            AutomaticPromotionRule savedPromotion = promotionRepository.saveAndFlush(promotion);

            log.info(
                    "Automatic promotion created. id={}, code={}, scope={}",
                    savedPromotion.getId(),
                    savedPromotion.getPromotionCode(),
                    savedPromotion.getScope()
            );

            return promotionMapper.toResponse(savedPromotion);

        } catch (OptimisticLockingFailureException exception) {

            log.warn(
                    "Concurrent promotion creation detected. code={}",
                    promotionCode
            );

            throw new BusinessException("Promotion could not be created due to concurrent modification.please retry.",
                    exception);
        }

    }



    // UPDATE PROMOTION
    @Override
    public AutomaticPromotionRuleResponse updatePromotion(Long promotionId, AutomaticPromotionRuleRequest request) {
        validateId(promotionId);

        AutomaticPromotionRule existingPromotion =
                promotionRepository.findById(promotionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Promotion not found with ID: " + promotionId
                        ));

        validateRequest(request);
        validateScopeConfiguration(request);

        String promotionCode =
                normalizePromotionCode(request.getPromotionCode());

        acquireConfigurationLock(promotionCode);

        validateUniquePromotionCode(promotionCode, promotionId);

        try {

            existingPromotion.setName(request.getName().trim());
            existingPromotion.setPromotionCode(promotionCode);
            existingPromotion.setDiscountType(request.getDiscountType());
            existingPromotion.setDiscountValue(request.getDiscountValue());
            existingPromotion.setMaximumDiscountAmount(
                    request.getMaximumDiscountAmount()
            );
            existingPromotion.setMinimumBookingAmount(
                    request.getMinimumBookingAmount()
            );
            existingPromotion.setScope(request.getScope());
            existingPromotion.setModule(request.getModule());
            existingPromotion.setParentReferenceId(
                    request.getParentReferenceId()
            );
            existingPromotion.setScopeReferenceId(
                    request.getScopeReferenceId()
            );
            existingPromotion.setStackingPolicy(request.getStackingPolicy());
            existingPromotion.setEffectiveFrom(request.getEffectiveFrom());
            existingPromotion.setEffectiveTo(request.getEffectiveTo());
            existingPromotion.setActive(request.getActive());
            existingPromotion.setPriority(request.getPriority());

            AutomaticPromotionRule updatedPromotion =
                    promotionRepository.saveAndFlush(existingPromotion);

            log.info(
                    "Automatic promotion updated. id={}, code={}, version={}",
                    updatedPromotion.getId(),
                    updatedPromotion.getPromotionCode(),
                    updatedPromotion.getVersion()
            );

            return promotionMapper.toResponse(updatedPromotion);

        } catch (OptimisticLockingFailureException exception) {

            log.warn(
                    "Concurrent promotion update detected. id={}",
                    promotionId
            );

            throw new BusinessException(
                    "This promotion was modified by another administrator. Please refresh and try again.",
                    exception
            );
        }


    }


    // GET PROMOTION BY ID


    @Override
    public AutomaticPromotionRuleResponse getPromotionById(Long promotionId) {

        validateId(promotionId);

        AutomaticPromotionRule promotion =promotionRepository.findById(promotionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Promotion not found  with ID: " + promotionId));

        return promotionMapper.toResponse(promotion);
    }


    // GET ALL PROMOTIONS WITH PAGINATION
    @Override
    public Page<AutomaticPromotionRuleResponse> getAllPromotions(Pageable pageable) {

        if(pageable == null){
            throw new BusinessException("Pagination is required");
        }

        return promotionRepository.findAll(pageable).map(promotionMapper::toResponse);
    }


    // GET ACTIVE PROMOTIONS
    @Override
    public List<AutomaticPromotionRuleResponse> getActivePromotions(LocalDate date) {


        if (date == null) {
            throw new BusinessException(
                    "Date is required to fetch active promotions."
            );
        }

        log.debug("Fetching active promotions. date={}", date);

        List<AutomaticPromotionRuleResponse> promotions =
                promotionRepository.findActivePromotions(date)
                        .stream()
                        .map(promotionMapper::toResponse)
                        .toList();

        log.debug(
                "Active promotions fetched. date={}, count={}",
                date,
                promotions.size()
        );

        return promotions;
    }

    // DEACTIVATE PROMOTION
    @Override
    @Transactional
    public void deactivatePromotion(Long promotionId) {

        validateId(promotionId);

        AutomaticPromotionRule promotion =
                promotionRepository.findById(promotionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Promotion not found with ID: " + promotionId
                        ));

        if (Boolean.FALSE.equals(promotion.getActive())) {
            throw new BusinessException(
                    "Promotion is already inactive."
            );
        }

        try {

            promotion.setActive(false);

            promotionRepository.saveAndFlush(promotion);

            log.info(
                    "Promotion deactivated. id={}, code={}",
                    promotion.getId(),
                    promotion.getPromotionCode()
            );

        } catch (OptimisticLockingFailureException exception) {

            throw new BusinessException(
                    "This promotion was modified by another administrator. Please refresh and try again.",
                    exception
            );
        }

    }

    @Override
    @Transactional
    public void activatePromotion(Long promotionId) {

        validateId(promotionId);

        AutomaticPromotionRule promotion =
                promotionRepository.findById(promotionId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Promotion not found with ID: " + promotionId
                        ));

        if (Boolean.TRUE.equals(promotion.getActive())) {
            throw new BusinessException(
                    "Promotion is already active."
            );
        }

        if (promotion.getEffectiveTo() != null
                && promotion.getEffectiveTo().isBefore(LocalDate.now())) {

            throw new BusinessException(
                    "Expired promotion cannot be activated."
            );
        }

        acquireConfigurationLock(promotion.getPromotionCode());

        try {

            promotion.setActive(true);

            promotionRepository.saveAndFlush(promotion);

            log.info(
                    "Promotion activated. id={}, code={}",
                    promotion.getId(),
                    promotion.getPromotionCode()
            );

        } catch (OptimisticLockingFailureException exception) {

            throw new BusinessException(
                    "This promotion was modified by another administrator. Please refresh and try again.",
                    exception
            );
        }
    }




    // REQUEST VALIDATION

    private void validateRequest(AutomaticPromotionRuleRequest request){

        if(request == null){
            throw new BusinessException("Promotion cannot be null. ");
        }

        if(request.getName() == null || request.getName().isBlank()){
            throw new BusinessException("Promotion name is required. ");
        }

        if(request.getPromotionCode() == null || request.getPromotionCode().isBlank()){
            throw new BusinessException("Promotion code is required. ");
        }

        if(request.getDiscountType() == null) {
            throw new BusinessException("Discount type is required");
        }

        if(request.getDiscountValue() == null || request.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0){
            throw new BusinessException("Discount value must be greater than zero. ");
        }

        if (request.getDiscountType() == PromotionDiscountType.PERCENTAGE
                && request.getDiscountValue().compareTo(MAX_PERCENTAGE) > 0) {

            throw new BusinessException(
                    "Percentage discount cannot exceed 100%."
            );
        }

        if (request.getMaximumDiscountAmount() != null) {

            if (request.getDiscountType() != PromotionDiscountType.PERCENTAGE) {
                throw new BusinessException(
                        "Maximum discount cap is only applicable to percentage promotions."
                );
            }

            if (request.getMaximumDiscountAmount()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new BusinessException(
                        "Maximum discount amount must be greater than zero."
                );
            }
        }

        if (request.getMinimumBookingAmount() == null
                || request.getMinimumBookingAmount()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new BusinessException(
                    "Minimum booking amount cannot be negative."
            );
        }

        if (request.getScope() == null) {
            throw new BusinessException("Pricing scope is required.");
        }

        if (request.getStackingPolicy() == null) {
            throw new BusinessException(
                    "Promotion stacking policy is required."
            );
        }

        if (request.getEffectiveFrom() == null) {
            throw new BusinessException(
                    "Effective start date is required."
            );
        }

        if (request.getEffectiveFrom().isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Effective start date cannot be in the past."
            );
        }

        if (request.getEffectiveTo() != null
                && request.getEffectiveTo()
                .isBefore(request.getEffectiveFrom())) {

            throw new BusinessException(
                    "Effective end date cannot be before start date."
            );
        }

        if (request.getActive() == null) {
            throw new BusinessException(
                    "Active status is required."
            );
        }

        if (request.getPriority() == null || request.getPriority() < 0) {
            throw new BusinessException(
                    "Priority cannot be negative."
            );
        }

        if (request.getParentReferenceId() != null
                && request.getParentReferenceId() <= 0) {

            throw new BusinessException(
                    "Parent reference ID must be positive."
            );
        }

        if (request.getScopeReferenceId() != null
                && request.getScopeReferenceId() <= 0) {

            throw new BusinessException(
                    "Scope reference ID must be positive."
            );
        }
    }


    // SCOPE CONFIGURATION VALIDATION

    private void validateScopeConfiguration(
            AutomaticPromotionRuleRequest request
    ) {

        PricingScope scope = request.getScope();
        PricingModule module = request.getModule();

        Long parentReferenceId = request.getParentReferenceId();
        Long scopeReferenceId = request.getScopeReferenceId();

        switch (scope) {

            case GLOBAL -> {

                if (module != null
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "GLOBAL scope cannot contain module or reference IDs."
                    );
                }
            }

            case MODULE -> {

                if (module == null
                        || parentReferenceId != null
                        || scopeReferenceId != null) {

                    throw new BusinessException(
                            "MODULE scope requires a module and no reference IDs."
                    );
                }
            }

            case HOTEL -> {

                if (module != PricingModule.HOTEL
                        || parentReferenceId != null
                        || scopeReferenceId == null) {

                    throw new BusinessException(
                            "HOTEL scope requires HOTEL module and a valid hotel ID."
                    );
                }

                if (!hotelRepository.existsById(scopeReferenceId)) {
                    throw new ResourceNotFoundException(
                            "Hotel not found with ID: " + scopeReferenceId
                    );
                }
            }

            case ROOM_TYPE -> {

                if (module != PricingModule.HOTEL
                        || parentReferenceId == null
                        || scopeReferenceId == null) {

                    throw new BusinessException(
                            "ROOM_TYPE scope requires HOTEL module, hotel ID and room type ID."
                    );
                }

                if (!hotelRepository.existsById(parentReferenceId)) {
                    throw new ResourceNotFoundException(
                            "Hotel not found with ID: " + parentReferenceId
                    );
                }

                if (roomTypeRepository.findByIdAndHotelId(
                        scopeReferenceId,
                        parentReferenceId
                ).isEmpty()) {

                    throw new ResourceNotFoundException(
                            "Room type does not belong to the specified hotel."
                    );
                }
            }

            case FLIGHT_ROUTE, FLIGHT_CLASS -> {

                validateModuleReferenceScope(
                        module,
                        PricingModule.FLIGHT,
                        parentReferenceId,
                        scopeReferenceId,
                        scope
                );
            }

            case TRAIN_ROUTE, TRAIN_CLASS, TRAIN_QUOTA -> {

                validateModuleReferenceScope(
                        module,
                        PricingModule.TRAIN,
                        parentReferenceId,
                        scopeReferenceId,
                        scope
                );
            }

            case BUS_ROUTE, BUS_OPERATOR, BUS_SEAT_TYPE,
                 CAB_CATEGORY, CAB_VEHICLE_TYPE -> {

                throw new BusinessException(
                        "This pricing scope is outside the current YatraFlow scope: "
                                + scope
                );
            }
        }
    }


    private void validateModuleReferenceScope(
            PricingModule actualModule,
            PricingModule expectedModule,
            Long parentReferenceId,
            Long scopeReferenceId,
            PricingScope scope
    ) {

        if (actualModule != expectedModule
                || scopeReferenceId == null) {

            throw new BusinessException(
                    "Invalid module or reference configuration for scope: " + scope
            );
        }

        if (scopeReferenceId <= 0
                || (parentReferenceId != null && parentReferenceId <= 0)) {

            throw new BusinessException(
                    "Reference IDs must be positive for scope: " + scope
            );
        }
    }


    // PROMOTION CODE VALIDATION

    private void validateUniquePromotionCode(
            String promotionCode,
            Long excludeId
    ) {

        promotionRepository.findByPromotionCodeIgnoreCase(promotionCode)
                .ifPresent(existing -> {

                    if (!existing.getId().equals(excludeId)) {
                        throw new ResourceAlreadyExistsException(
                                "Promotion code already exists: " + promotionCode
                        );
                    }
                });
    }


    private String normalizePromotionCode(String promotionCode) {

        if (promotionCode == null || promotionCode.isBlank()) {
            throw new BusinessException("Promotion code is required.");
        }

        return promotionCode.trim().toUpperCase(Locale.ROOT);
    }


    // POSTGRESQL ADVISORY LOCK

    private void acquireConfigurationLock(String promotionCode) {

        int lockKey = promotionCode.hashCode();

        try {

            jdbcTemplate.execute(
                    (ConnectionCallback<Void>) connection -> {

                        try (PreparedStatement statement =
                                     connection.prepareStatement(
                                             "SELECT pg_advisory_xact_lock(?, ?)"
                                     )) {

                            statement.setInt(1, PROMOTION_LOCK_NAMESPACE);
                            statement.setInt(2, lockKey);
                            statement.execute();
                        }

                        return null;
                    }
            );

        } catch (DataAccessException exception) {

            log.error(
                    "Unable to acquire promotion configuration lock. code={}",
                    promotionCode,
                    exception
            );

            throw new BusinessException(
                    "Unable to process this promotion right now. Please retry.",
                    exception
            );
        }
    }


    // ID VALIDATION

    private void validateId(Long promotionId) {

        if (promotionId == null || promotionId <= 0) {
            throw new BusinessException(
                    "Invalid promotion ID."
            );
        }
    }
}
