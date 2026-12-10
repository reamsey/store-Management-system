package com.storesaas.media;

import com.storesaas.media.asset.api.MediaDtos.MediaAssetDto;
import com.storesaas.media.asset.application.ImageThumbnailService;
import com.storesaas.media.asset.application.MediaMapper;
import com.storesaas.media.asset.application.MediaService;
import com.storesaas.media.asset.domain.MediaAsset;
import com.storesaas.media.asset.domain.MediaAssetRepository;
import com.storesaas.media.asset.infrastructure.MediaEventPublisher;
import com.storesaas.media.asset.infrastructure.MinioS3StorageClient;
import com.storesaas.media.asset.infrastructure.S3Properties;
import com.storesaas.media.common.domain.MediaErrorCode;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.event.KafkaEventPublisher;
import com.storesaas.platform.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MediaServiceUnitTest {

    private final MediaMapper mapper = Mappers.getMapper(MediaMapper.class);

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void uploadsImageWithTenantPrefixedKeyGeneratesThumbnailAndSignsDownloadUrl() throws Exception {
        MediaAssetRepository repository = mock(MediaAssetRepository.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<KafkaEventPublisher> publisherProvider = mock(ObjectProvider.class);
        KafkaEventPublisher kafkaPublisher = mock(KafkaEventPublisher.class);
        when(publisherProvider.getIfAvailable()).thenReturn(kafkaPublisher);
        when(repository.save(any(MediaAsset.class))).thenAnswer(inv -> {
            MediaAsset asset = inv.getArgument(0);
            if (asset.getId() == null) {
                asset.setId(UUID.randomUUID());
            }
            return asset;
        });

        S3Properties s3Props = new S3Properties();
        s3Props.setEnabled(false);
        MinioS3StorageClient storageClient = new MinioS3StorageClient(s3Props);
        ImageThumbnailService thumbnailService = new ImageThumbnailService(256);
        MediaEventPublisher eventPublisher = new MediaEventPublisher(publisherProvider, "media.events");
        MediaService mediaService = new MediaService(
                repository, mapper, storageClient, thumbnailService, s3Props, eventPublisher, 1024 * 1024, 900);

        byte[] pngBytes = createTestPng(400, 200);
        var thumbBytes = thumbnailService.createPngThumbnail(pngBytes, "image/png");
        assertThat(thumbBytes).isPresent();
        BufferedImage thumbImage = ImageIO.read(new ByteArrayInputStream(thumbBytes.get()));
        assertThat(thumbImage.getWidth()).isEqualTo(256);
        assertThat(thumbImage.getHeight()).isEqualTo(128);

        MockMultipartFile file = new MockMultipartFile("file", "coffee bag.png", "image/png", pngBytes);

        try (var _ = TenantContext.openScope("biz-media-u1")) {
            UUID productId = UUID.randomUUID();
            MediaAssetDto uploaded = mediaService.upload(file, "PRODUCT", productId, null);

            assertThat(uploaded.bucket()).isEqualTo("product-images");
            assertThat(uploaded.objectKey()).startsWith("biz-media-u1/product/");
            assertThat(uploaded.thumbnailObjectKey()).startsWith("biz-media-u1/product/thumb-");
            assertThat(uploaded.downloadUrl()).contains("X-Amz-Algorithm=AWS4-HMAC-SHA256");
            assertThat(uploaded.downloadUrl()).contains("X-Amz-Signature=");
            assertThat(uploaded.thumbnailDownloadUrl()).contains("X-Amz-Signature=");
            verify(kafkaPublisher).publish(eq("media.events"), any());

            MockMultipartFile exeFile = new MockMultipartFile(
                    "file", "bad.exe", "application/x-msdownload", "bad".getBytes());
            assertThatThrownBy(() -> mediaService.upload(exeFile, "PRODUCT", productId, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getErrorCode())
                    .isEqualTo(MediaErrorCode.INVALID_FILE_TYPE);
        }
    }

    private byte[] createTestPng(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
