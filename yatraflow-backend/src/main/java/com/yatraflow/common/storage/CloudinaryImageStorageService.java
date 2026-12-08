
package com.yatraflow.common.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryImageStorageService implements ImageStorageService {

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );

    private final Cloudinary cloudinary;
    private final ImageStorageProperties properties;

    // ---------------------------------------------------------
    // UPLOAD IMAGE
    // ---------------------------------------------------------

    @Override
    public StoredImage upload(MultipartFile file, String folder) {

        log.info("Starting image upload. Target folder: {}", folder);

        // Step 1: Basic file and folder validation
        validateFile(file);
        validateFolder(folder);

        // Step 2: Read uploaded file
        final byte[] fileBytes;

        try {
            fileBytes = file.getBytes();

        } catch (IOException exception) {

            log.error(
                    "Unable to read uploaded image. Folder: {}",
                    folder,
                    exception
            );

            throw new ImageStorageException(
                    "Unable to read image file",
                    exception
            );
        }

        // Step 3: Validate actual image content before Cloudinary upload
        validateImage(fileBytes, file.getContentType());

        // Step 4: Upload validated image to Cloudinary
        try {

            Map<?, ?> result = cloudinary.uploader().upload(
                    fileBytes,
                    ObjectUtils.asMap(
                            "folder", folder,
                            "resource_type", "image"
                    )
            );

            if (result == null) {
                throw new ImageStorageException(
                        "Cloudinary returned an empty upload response"
                );
            }

            String imageUrl = (String) result.get("secure_url");
            String publicId = (String) result.get("public_id");

            // Step 5: Validate Cloudinary response
            if (imageUrl == null || imageUrl.isBlank()
                    || publicId == null || publicId.isBlank()) {

                log.error(
                        "Cloudinary returned incomplete upload metadata. Folder: {}",
                        folder
                );

                throw new ImageStorageException(
                        "Cloudinary returned incomplete image details"
                );
            }

            log.info(
                    "Image uploaded successfully. Public ID: {}, Folder: {}",
                    publicId,
                    folder
            );

            return new StoredImage(imageUrl, publicId);

        } catch (IOException exception) {

            log.error(
                    "Cloudinary upload request failed. Folder: {}",
                    folder,
                    exception
            );

            throw new ImageStorageException(
                    "Unable to upload image to Cloudinary",
                    exception
            );

        } catch (ImageStorageException exception) {

            throw exception;

        } catch (RuntimeException exception) {

            log.error(
                    "Cloudinary upload failed. Folder: {}",
                    folder,
                    exception
            );

            throw new ImageStorageException(
                    "Image upload failed",
                    exception
            );
        }
    }

    // ---------------------------------------------------------
    // DELETE IMAGE
    // ---------------------------------------------------------

    @Override
    public void delete(String publicId) {

        log.info(
                "Starting image deletion. Public ID: {}",
                publicId
        );

        if (publicId == null || publicId.isBlank()) {

            log.warn(
                    "Image deletion rejected because public ID is empty"
            );

            throw new IllegalArgumentException(
                    "Image public ID cannot be empty"
            );
        }

        try {

            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap("invalidate", true)
            );

            String status = result == null
                    ? null
                    : (String) result.get("result");

            if ("ok".equalsIgnoreCase(status)) {

                log.info(
                        "Image deleted successfully. Public ID: {}",
                        publicId
                );

                return;
            }

            if ("not found".equalsIgnoreCase(status)) {

                log.warn(
                        "Image was already absent from Cloudinary. Public ID: {}",
                        publicId
                );

                return;
            }

            log.error(
                    "Cloudinary returned unexpected deletion status. Public ID: {}, Status: {}",
                    publicId,
                    status
            );

            throw new ImageStorageException(
                    "Cloudinary image deletion was unsuccessful"
            );

        } catch (IOException exception) {

            log.error(
                    "Cloudinary deletion request failed. Public ID: {}",
                    publicId,
                    exception
            );

            throw new ImageStorageException(
                    "Unable to delete image from Cloudinary",
                    exception
            );

        } catch (ImageStorageException exception) {

            throw exception;

        } catch (RuntimeException exception) {

            log.error(
                    "Unexpected error during Cloudinary deletion. Public ID: {}",
                    publicId,
                    exception
            );

            throw new ImageStorageException(
                    "Image deletion failed",
                    exception
            );
        }
    }

    // ---------------------------------------------------------
    // BASIC FILE VALIDATION
    // ---------------------------------------------------------

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            log.warn("Image upload rejected: file is null or empty");

            throw new IllegalArgumentException(
                    "Image file cannot be empty"
            );
        }

        long maxSize = properties.getMaxSizeBytes();

        if (maxSize <= 0) {

            log.error(
                    "Invalid image upload size configuration: {}",
                    maxSize
            );

            throw new IllegalStateException(
                    "Image storage size configuration is invalid"
            );
        }

        if (file.getSize() > maxSize) {

            log.warn(
                    "Image upload rejected: file size {} exceeds configured limit {}",
                    file.getSize(),
                    maxSize
            );

            throw new IllegalArgumentException(
                    "Image file exceeds the maximum allowed size"
            );
        }

        String contentType = normalizeMimeType(
                file.getContentType()
        );

        if (contentType != null
                && !ALLOWED_MIME_TYPES.contains(contentType)) {

            log.warn(
                    "Image upload rejected: unsupported declared MIME type: {}",
                    contentType
            );

            throw new IllegalArgumentException(
                    "Only JPEG, PNG and WEBP images are allowed"
            );
        }
    }

    // ---------------------------------------------------------
    // FOLDER VALIDATION
    // ---------------------------------------------------------

    private void validateFolder(String folder) {

        if (folder == null || folder.isBlank()) {

            log.warn(
                    "Image upload rejected: target folder is empty"
            );

            throw new IllegalArgumentException(
                    "Image storage folder cannot be empty"
            );
        }
    }

    // ---------------------------------------------------------
    // IMAGE CONTENT VALIDATION
    // ---------------------------------------------------------

    private void validateImage(
            byte[] bytes,
            String declaredContentType
    ) {

        // Check file signature
        String signatureMimeType = detectMimeType(bytes);

        if (signatureMimeType == null) {

            log.warn(
                    "Image upload rejected: unsupported file signature"
            );

            throw new IllegalArgumentException(
                    "Invalid image file. Only JPEG, PNG and WEBP are supported"
            );
        }

        // Check declared MIME against actual signature
        String declaredMimeType = normalizeMimeType(
                declaredContentType
        );

        if (declaredMimeType != null
                && !declaredMimeType.equals(signatureMimeType)) {

            log.warn(
                    "Image MIME/signature mismatch. Declared: {}, Detected: {}",
                    declaredMimeType,
                    signatureMimeType
            );

            throw new IllegalArgumentException(
                    "File content does not match the declared image type"
            );
        }

        // Decode actual image and validate dimensions
        try (
                ImageInputStream input = ImageIO.createImageInputStream(
                        new ByteArrayInputStream(bytes)
                )
        ) {

            if (input == null) {
                throw new IllegalArgumentException(
                        "Unable to read image content"
                );
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {

                throw new IllegalArgumentException(
                        "Corrupted or unsupported image file"
                );
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(input, true, true);

                String actualFormat = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                if (!isMatchingFormat(
                        signatureMimeType,
                        actualFormat
                )) {

                    throw new IllegalArgumentException(
                            "Image content does not match its file signature"
                    );
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                // Validate image dimensions and pixel count
                validateDimensions(width, height);

                // Decode image to detect corrupted image data
                if (reader.read(0) == null) {

                    throw new IllegalArgumentException(
                            "Unable to decode image content"
                    );
                }

                log.debug(
                        "Image validation successful. Format: {}, Width: {}, Height: {}",
                        signatureMimeType,
                        width,
                        height
                );

            } finally {

                reader.dispose();
            }

        } catch (IllegalArgumentException exception) {

            throw exception;

        } catch (IOException exception) {

            log.warn(
                    "Image decoding failed. Rejecting uploaded image.",
                    exception
            );

            throw new IllegalArgumentException(
                    "Invalid or corrupted image file",
                    exception
            );
        }
    }

    // ---------------------------------------------------------
    // DIMENSION AND PIXEL VALIDATION
    // ---------------------------------------------------------

    private void validateDimensions(int width, int height) {

        if (width <= 0 || height <= 0) {

            throw new IllegalArgumentException(
                    "Image dimensions must be greater than zero"
            );
        }

        int minWidth = properties.getMinWidth();
        int minHeight = properties.getMinHeight();

        int maxWidth = properties.getMaxWidth();
        int maxHeight = properties.getMaxHeight();

        if (minWidth <= 0 || minHeight <= 0
                || maxWidth < minWidth
                || maxHeight < minHeight) {

            throw new IllegalStateException(
                    "Image dimension configuration is invalid"
            );
        }

        if (width < minWidth || height < minHeight) {

            log.warn(
                    "Image rejected: dimensions {}x{} are below minimum {}x{}",
                    width,
                    height,
                    minWidth,
                    minHeight
            );

            throw new IllegalArgumentException(
                    "Image dimensions are below the minimum allowed size"
            );
        }

        if (width > maxWidth || height > maxHeight) {

            log.warn(
                    "Image rejected: dimensions {}x{} exceed maximum {}x{}",
                    width,
                    height,
                    maxWidth,
                    maxHeight
            );

            throw new IllegalArgumentException(
                    "Image dimensions exceed the maximum allowed size"
            );
        }

        long maxPixels = properties.getMaxPixels();

        if (maxPixels <= 0) {

            throw new IllegalStateException(
                    "Image pixel limit configuration is invalid"
            );
        }

        long totalPixels = (long) width * height;

        if (totalPixels > maxPixels) {

            log.warn(
                    "Image rejected: pixel count {} exceeds configured maximum {}",
                    totalPixels,
                    maxPixels
            );

            throw new IllegalArgumentException(
                    "Image pixel count exceeds the maximum allowed limit"
            );
        }
    }

    // ---------------------------------------------------------
    // FORMAT VALIDATION
    // ---------------------------------------------------------

    private boolean isMatchingFormat(
            String mimeType,
            String actualFormat
    ) {

        return switch (mimeType) {

            case "image/jpeg" ->
                    actualFormat.equals("jpeg")
                            || actualFormat.equals("jpg");

            case "image/png" ->
                    actualFormat.equals("png");

            case "image/webp" ->
                    actualFormat.equals("webp");

            default -> false;
        };
    }

    // ---------------------------------------------------------
    // IMAGE SIGNATURE DETECTION
    // ---------------------------------------------------------

    private String detectMimeType(byte[] bytes) {

        if (bytes == null || bytes.length < 12) {
            return null;
        }

        // JPEG signature: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {

            return "image/jpeg";
        }

        // PNG signature
        if ((bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {

            return "image/png";
        }

        // WEBP signature: RIFF....WEBP
        if (bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P') {

            return "image/webp";
        }

        return null;
    }

    // ---------------------------------------------------------
    // MIME TYPE NORMALIZATION
    // ---------------------------------------------------------

    private String normalizeMimeType(String contentType) {

        if (contentType == null || contentType.isBlank()) {
            return null;
        }

        String normalized = contentType
                .split(";")[0]
                .trim()
                .toLowerCase(Locale.ROOT);

        // Normalize JPG alias
        if ("image/jpg".equals(normalized)) {
            return "image/jpeg";
        }

        return normalized;
    }
}
