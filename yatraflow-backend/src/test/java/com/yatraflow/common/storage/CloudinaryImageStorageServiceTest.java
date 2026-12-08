
package com.yatraflow.common.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Assumptions;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cloudinary Image Storage Service Tests")
class CloudinaryImageStorageServiceTest {

    private static final String TEST_FOLDER = "yatraflow/hotels";

    private static final String TEST_PUBLIC_ID =
            "yatraflow/hotels/test-image";

    private static final String TEST_IMAGE_URL =
            "https://res.cloudinary.com/demo/image/upload/test-image.jpg";

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private ImageStorageProperties properties;

    private CloudinaryImageStorageService storageService;

    @BeforeEach
    void setUp() {
        properties = new ImageStorageProperties();
        properties.setMaxSizeBytes(MAX_FILE_SIZE);

        storageService = new CloudinaryImageStorageService(
                cloudinary,
                properties
        );
    }

    // =========================================================
    // UPLOAD TESTS
    // =========================================================

    @Nested
    @DisplayName("Image Upload Tests")
    class ImageUploadTests {

        @Test
        @DisplayName("Should upload valid JPEG image successfully")
        void shouldUploadValidJpegImage() throws IOException {

            mockSuccessfulUpload();

            StoredImage result = storageService.upload(
                    createJpegFile(),
                    TEST_FOLDER
            );

            assertThat(result).isNotNull();
            assertThat(result.imageUrl()).isEqualTo(TEST_IMAGE_URL);
            assertThat(result.publicId()).isEqualTo(TEST_PUBLIC_ID);

            verify(uploader).upload(any(byte[].class), anyMap());
        }

        @Test
        @DisplayName("Should upload valid PNG image successfully")
        void shouldUploadValidPngImage() throws IOException {

            mockSuccessfulUpload();

            StoredImage result = storageService.upload(
                    createPngFile(),
                    TEST_FOLDER
            );

            assertThat(result.imageUrl()).isEqualTo(TEST_IMAGE_URL);
            assertThat(result.publicId()).isEqualTo(TEST_PUBLIC_ID);

            verify(uploader).upload(any(byte[].class), anyMap());
        }

        @Test
        @DisplayName("Should upload valid WEBP image successfully when WEBP writer is available")
        void shouldUploadValidWebpImage() throws IOException {

            Assumptions.assumeTrue(
                    ImageIO.getImageWritersByFormatName("webp").hasNext(),
                    "WEBP ImageIO writer is not available"
            );

            mockSuccessfulUpload();

            StoredImage result = storageService.upload(
                    createWebpFile(),
                    TEST_FOLDER
            );

            assertThat(result.imageUrl()).isEqualTo(TEST_IMAGE_URL);
            assertThat(result.publicId()).isEqualTo(TEST_PUBLIC_ID);

            verify(uploader).upload(any(byte[].class), anyMap());
        }

        @Test
        @DisplayName("Should reject null image file")
        void shouldRejectNullFile() {

            assertThatThrownBy(
                    () -> storageService.upload(null, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject empty image file")
        void shouldRejectEmptyFile() {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "empty.png",
                    "image/png",
                    new byte[0]
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject image exceeding configured size limit")
        void shouldRejectOversizedFile() {

            byte[] oversizedContent = new byte[
                    (int) MAX_FILE_SIZE + 1
                    ];

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "large-image.png",
                    "image/png",
                    oversizedContent
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("maximum");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        void shouldRejectUnsupportedMimeType() throws IOException {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "document.pdf",
                    "application/pdf",
                    createPngBytes(100, 100)
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Should reject fake image with invalid signature")
        void shouldRejectFakeImageFile() {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "fake.png",
                    "image/png",
                    "This is not a real image".getBytes()
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject corrupted image with valid PNG signature")
        void shouldRejectCorruptedPngFile() {

            byte[] corruptedImage = new byte[]{
                    (byte) 0x89,
                    0x50,
                    0x4E,
                    0x47,
                    0x0D,
                    0x0A,
                    0x1A,
                    0x0A,
                    0x00,
                    0x00,
                    0x00,
                    0x00,
                    0x01,
                    0x02,
                    0x03
            };

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "corrupted.png",
                    "image/png",
                    corruptedImage
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject MIME type and signature mismatch")
        void shouldRejectMimeSignatureMismatch() throws IOException {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "image.jpg",
                    "image/jpeg",
                    createPngBytes(100, 100)
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should accept valid image when declared MIME type is missing")
        void shouldAcceptImageWithMissingMimeType() throws IOException {

            mockSuccessfulUpload();

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "image.png",
                    null,
                    createPngBytes(100, 100)
            );

            StoredImage result = storageService.upload(
                    file,
                    TEST_FOLDER
            );

            assertThat(result.imageUrl()).isEqualTo(TEST_IMAGE_URL);
            assertThat(result.publicId()).isEqualTo(TEST_PUBLIC_ID);
        }

        @Test
        @DisplayName("Should reject blank target folder")
        void shouldRejectBlankFolder() throws IOException {

            MultipartFile file = createPngFile();

            assertThatThrownBy(
                    () -> storageService.upload(file, " ")
            )
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("folder");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject invalid image size configuration")
        void shouldRejectInvalidSizeConfiguration() throws IOException {

            properties.setMaxSizeBytes(0);

            assertThatThrownBy(
                    () -> storageService.upload(
                            createPngFile(),
                            TEST_FOLDER
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("configuration");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject image smaller than minimum dimensions")
        void shouldRejectImageBelowMinimumDimensions() throws IOException {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "small.png",
                    "image/png",
                    createPngBytes(99, 100)
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject image exceeding maximum dimensions")
        void shouldRejectImageAboveMaximumDimensions() throws IOException {

            MultipartFile file = new MockMultipartFile(
                    "file",
                    "large-dimensions.png",
                    "image/png",
                    createPngBytes(6001, 100)
            );

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject image exceeding maximum pixel count")
        void shouldRejectImageAboveMaximumPixelCount() throws IOException {

            properties.setMaxPixels(9_999L);

            MultipartFile file = createPngFile();

            assertThatThrownBy(
                    () -> storageService.upload(file, TEST_FOLDER)
            )
                    .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject incomplete Cloudinary upload response")
        void shouldRejectIncompleteCloudinaryResponse() throws IOException {

            mockUploader();

            when(uploader.upload(any(byte[].class), anyMap()))
                    .thenReturn(Map.of(
                            "secure_url", TEST_IMAGE_URL
                    ));

            assertThatThrownBy(
                    () -> storageService.upload(
                            createPngFile(),
                            TEST_FOLDER
                    )
            )
                    .isInstanceOf(ImageStorageException.class)
                    .hasMessageContaining("incomplete");
        }

        @Test
        @DisplayName("Should wrap Cloudinary upload failure")
        void shouldHandleCloudinaryUploadFailure() throws IOException {

            mockUploader();

            when(uploader.upload(any(byte[].class), anyMap()))
                    .thenThrow(
                            new RuntimeException("Cloudinary unavailable")
                    );

            assertThatThrownBy(
                    () -> storageService.upload(
                            createPngFile(),
                            TEST_FOLDER
                    )
            )
                    .isInstanceOf(ImageStorageException.class)
                    .hasMessageContaining("upload failed");
        }
    }

    // =========================================================
    // DELETE TESTS
    // =========================================================

    @Nested
    @DisplayName("Image Deletion Tests")
    class ImageDeletionTests {

        @Test
        @DisplayName("Should delete image successfully")
        void shouldDeleteImageSuccessfully() throws IOException {

            mockUploader();

            when(uploader.destroy(eq(TEST_PUBLIC_ID), anyMap()))
                    .thenReturn(Map.of("result", "ok"));

            storageService.delete(TEST_PUBLIC_ID);

            verify(uploader).destroy(
                    eq(TEST_PUBLIC_ID),
                    anyMap()
            );
        }

        @Test
        @DisplayName("Should handle already missing image gracefully")
        void shouldHandleMissingImage() throws IOException {

            mockUploader();

            when(uploader.destroy(eq(TEST_PUBLIC_ID), anyMap()))
                    .thenReturn(Map.of("result", "not found"));

            storageService.delete(TEST_PUBLIC_ID);

            verify(uploader).destroy(
                    eq(TEST_PUBLIC_ID),
                    anyMap()
            );
        }

        @Test
        @DisplayName("Should reject null public ID")
        void shouldRejectNullPublicId() {

            assertThatThrownBy(
                    () -> storageService.delete(null)
            )
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject blank public ID")
        void shouldRejectBlankPublicId() {

            assertThatThrownBy(
                    () -> storageService.delete(" ")
            )
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");

            verifyNoInteractions(cloudinary, uploader);
        }

        @Test
        @DisplayName("Should reject unexpected deletion response")
        void shouldRejectUnexpectedDeletionResponse() throws IOException {

            mockUploader();

            when(uploader.destroy(eq(TEST_PUBLIC_ID), anyMap()))
                    .thenReturn(Map.of("result", "error"));

            assertThatThrownBy(
                    () -> storageService.delete(TEST_PUBLIC_ID)
            )
                    .isInstanceOf(ImageStorageException.class)
                    .hasMessageContaining("unsuccessful");
        }

        @Test
        @DisplayName("Should wrap Cloudinary deletion failure")
        void shouldHandleCloudinaryDeletionFailure() throws IOException {

            mockUploader();

            when(uploader.destroy(eq(TEST_PUBLIC_ID), anyMap()))
                    .thenThrow(
                            new IOException("Connection timeout")
                    );

            assertThatThrownBy(
                    () -> storageService.delete(TEST_PUBLIC_ID)
            )
                    .isInstanceOf(ImageStorageException.class)
                    .hasMessageContaining("Unable to delete");
        }
    }

    // =========================================================
    // MOCK HELPERS
    // =========================================================

    private void mockUploader() {
        when(cloudinary.uploader()).thenReturn(uploader);
    }

    private void mockSuccessfulUpload() throws IOException {

        mockUploader();

        when(uploader.upload(any(byte[].class), anyMap()))
                .thenReturn(Map.of(
                        "secure_url", TEST_IMAGE_URL,
                        "public_id", TEST_PUBLIC_ID
                ));
    }

    // =========================================================
    // IMAGE FIXTURES
    // =========================================================

    private MultipartFile createJpegFile() throws IOException {

        return new MockMultipartFile(
                "file",
                "hotel.jpg",
                "image/jpeg",
                createImageBytes("jpeg", 100, 100)
        );
    }

    private MultipartFile createPngFile() throws IOException {

        return new MockMultipartFile(
                "file",
                "hotel.png",
                "image/png",
                createPngBytes(100, 100)
        );
    }

    private MultipartFile createWebpFile() throws IOException {

        return new MockMultipartFile(
                "file",
                "hotel.webp",
                "image/webp",
                createImageBytes("webp", 100, 100)
        );
    }

    private byte[] createPngBytes(int width, int height)
            throws IOException {

        return createImageBytes("png", width, height);
    }

    private byte[] createImageBytes(
            String format,
            int width,
            int height
    ) throws IOException {

        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_RGB
        );

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        boolean written = ImageIO.write(
                image,
                format,
                outputStream
        );

        if (!written) {
            throw new IllegalStateException(
                    "No ImageIO writer available for format: " + format
            );
        }

        return outputStream.toByteArray();
    }
}
