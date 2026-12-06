
package com.yatraflow.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {

    StoredImage upload(
            MultipartFile file,
            String folder
    );

    void delete(String publicId);
}
