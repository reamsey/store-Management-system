package com.storesaas.media;

import com.storesaas.media.asset.api.MediaDtos.PresignUploadRequest;
import com.storesaas.media.asset.application.MediaService;
import com.storesaas.platform.common.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MediaIntegrationIT extends AbstractIntegrationTest {

    @Autowired
    private MediaService mediaService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void runsFlywayMigrationsAndPersistsTenantPrefixedMediaKeys() {
        assertThat(postgres.isRunning()).isTrue();
        assertThat(kafka.isRunning()).isTrue();

        try (var _ = TenantContext.openScope("biz-media-pg-1")) {
            var res = mediaService.presignUpload(new PresignUploadRequest(
                    "PRODUCT",
                    UUID.randomUUID(),
                    "product-photo.jpg",
                    "image/jpeg",
                    2048,
                    null));
            assertThat(res.objectKey()).startsWith("biz-media-pg-1/product/");
            assertThat(mediaService.get(res.id()).originalFilename()).isEqualTo("product-photo.jpg");
        }
    }
}
