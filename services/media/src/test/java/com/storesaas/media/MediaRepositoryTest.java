package com.storesaas.media;

import com.storesaas.media.asset.domain.MediaAsset;
import com.storesaas.media.asset.domain.MediaAssetRepository;
import com.storesaas.media.asset.domain.MediaStatus;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.database.PlatformDatabaseAutoConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(PlatformDatabaseAutoConfiguration.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:media_repo_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false"
})
class MediaRepositoryTest {

    @Autowired
    private MediaAssetRepository assetRepository;

    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void isolatesMediaAssetsByBusinessIdIncludingFindById() {
        UUID biz1AssetId;
        try (var _ = TenantContext.openScope("biz-media-1")) {
            MediaAsset asset = new MediaAsset();
            asset.setOwnerType("PRODUCT");
            asset.setBucket("product-images");
            asset.setObjectKey("biz-media-1/product/item-1.png");
            asset.setOriginalFilename("item-1.png");
            asset.setContentType("image/png");
            asset.setSizeBytes(1024);
            asset.setStatus(MediaStatus.ACTIVE);
            biz1AssetId = assetRepository.saveAndFlush(asset).getId();
        }

        try (var _ = TenantContext.openScope("biz-media-2")) {
            MediaAsset asset2 = new MediaAsset();
            asset2.setOwnerType("PRODUCT");
            asset2.setBucket("product-images");
            asset2.setObjectKey("biz-media-2/product/item-2.png");
            asset2.setOriginalFilename("item-2.png");
            asset2.setContentType("image/png");
            asset2.setSizeBytes(2048);
            asset2.setStatus(MediaStatus.ACTIVE);
            assetRepository.saveAndFlush(asset2);

            entityManager.clear();

            assertThat(assetRepository.findById(biz1AssetId)).isEmpty();
            assertThat(assetRepository.existsById(biz1AssetId)).isFalse();
            assertThat(assetRepository.findAll())
                    .extracting(MediaAsset::getObjectKey)
                    .containsExactly("biz-media-2/product/item-2.png");
        }
    }
}
