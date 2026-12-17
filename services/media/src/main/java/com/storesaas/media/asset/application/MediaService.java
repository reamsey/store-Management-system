package com.storesaas.media.asset.application;

import com.storesaas.media.asset.api.MediaDtos.DownloadUrlsDto;
import com.storesaas.media.asset.api.MediaDtos.MediaAssetDto;
import com.storesaas.media.asset.api.MediaDtos.PresignUploadRequest;
import com.storesaas.media.asset.api.MediaDtos.PresignUploadResponse;
import com.storesaas.media.asset.domain.MediaAsset;
import com.storesaas.media.asset.domain.MediaAssetRepository;
import com.storesaas.media.asset.domain.MediaStatus;
import com.storesaas.media.asset.infrastructure.MediaEventPublisher;
import com.storesaas.media.asset.infrastructure.MediaStorageClient;
import com.storesaas.media.asset.infrastructure.S3Properties;
import com.storesaas.media.common.application.PaginationSupport;
import com.storesaas.media.common.domain.MediaErrorCode;
import com.storesaas.platform.common.context.TenantContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/webp",
            "application/pdf"
    );

    private final MediaAssetRepository assetRepository;
    private final MediaMapper mapper;
    private final MediaStorageClient storageClient;
    private final ImageThumbnailService thumbnailService;
    private final S3Properties s3Properties;
    private final MediaEventPublisher eventPublisher;
    private final long maxSizeBytes;
    private final Duration presignTtl;

    public MediaService(
            MediaAssetRepository assetRepository,
            MediaMapper mapper,
            MediaStorageClient storageClient,
            ImageThumbnailService thumbnailService,
            S3Properties s3Properties,
            MediaEventPublisher eventPublisher,
            @Value("${media.max-size-bytes:10485760}") long maxSizeBytes,
            @Value("${media.presign-expiry-seconds:900}") long presignExpirySeconds) {
        this.assetRepository = assetRepository;
        this.mapper = mapper;
        this.storageClient = storageClient;
        this.thumbnailService = thumbnailService;
        this.s3Properties = s3Properties;
        this.eventPublisher = eventPublisher;
        this.maxSizeBytes = maxSizeBytes;
        this.presignTtl = Duration.ofSeconds(Math.max(60, presignExpirySeconds));
    }

    @Transactional
    public MediaAssetDto upload(MultipartFile file, String ownerType, UUID ownerId, String bucketAlias) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(MediaErrorCode.EMPTY_FILE);
        }
        String contentType = normalizeContentType(file.getContentType());
        validateFile(contentType, file.getSize());

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Failed reading uploaded file: " + ex.getMessage());
        }

        String businessId = TenantContext.requireBusinessId();
        String bucket = resolveBucket(bucketAlias, ownerType);
        String safeFilename = sanitizeFilename(file.getOriginalFilename());
        UUID assetToken = UUID.randomUUID();
        String objectKey = buildTenantKey(businessId, ownerType, assetToken + "-" + safeFilename);

        storageClient.putObject(bucket, objectKey, content, contentType);

        String thumbnailKey = null;
        var thumbnail = thumbnailService.createPngThumbnail(content, contentType);
        if (thumbnail.isPresent()) {
            thumbnailKey = buildTenantKey(businessId, ownerType, "thumb-" + assetToken + ".png");
            storageClient.putObject(bucket, thumbnailKey, thumbnail.get(), "image/png");
        }

        MediaAsset asset = new MediaAsset();
        asset.setBusinessId(businessId);
        asset.setOwnerType(ownerType.trim().toUpperCase(Locale.ROOT));
        asset.setOwnerId(ownerId);
        asset.setBucket(bucket);
        asset.setObjectKey(objectKey);
        asset.setThumbnailObjectKey(thumbnailKey);
        asset.setOriginalFilename(safeFilename);
        asset.setContentType(contentType);
        asset.setSizeBytes(content.length);
        asset.setStatus(MediaStatus.ACTIVE);

        MediaAsset saved = assetRepository.save(asset);
        eventPublisher.publishUploaded(saved);
        return toDtoWithUrls(saved);
    }

    @Transactional
    public PresignUploadResponse presignUpload(PresignUploadRequest request) {
        String contentType = normalizeContentType(request.contentType());
        validateFile(contentType, request.sizeBytes());

        String businessId = TenantContext.requireBusinessId();
        String bucket = resolveBucket(request.bucketAlias(), request.ownerType());
        String safeFilename = sanitizeFilename(request.filename());
        String objectKey = buildTenantKey(businessId, request.ownerType(), UUID.randomUUID() + "-" + safeFilename);

        MediaAsset asset = new MediaAsset();
        asset.setBusinessId(businessId);
        asset.setOwnerType(request.ownerType().trim().toUpperCase(Locale.ROOT));
        asset.setOwnerId(request.ownerId());
        asset.setBucket(bucket);
        asset.setObjectKey(objectKey);
        asset.setOriginalFilename(safeFilename);
        asset.setContentType(contentType);
        asset.setSizeBytes(request.sizeBytes());
        asset.setStatus(MediaStatus.PENDING);

        MediaAsset saved = assetRepository.save(asset);
        String uploadUrl = storageClient.createPresignedUrl("PUT", bucket, objectKey, presignTtl);
        return new PresignUploadResponse(saved.getId(), bucket, objectKey, uploadUrl, Instant.now().plus(presignTtl));
    }

    @Transactional(readOnly = true)
    public PageResponse<MediaAssetDto> list(String ownerType, UUID ownerId, PageRequestParams params) {
        String normalizedOwnerType = (ownerType == null || ownerType.isBlank()) ? null : ownerType.trim();
        Page<MediaAsset> page = assetRepository.search(normalizedOwnerType, ownerId, PaginationSupport.toPageable(params));
        return PaginationSupport.toPageResponse(page, this::toDtoWithUrls);
    }

    @Transactional(readOnly = true)
    public MediaAssetDto get(UUID id) {
        MediaAsset asset = requireActiveAsset(id);
        return toDtoWithUrls(asset);
    }

    public record MediaContent(byte[] content, String contentType, String filename) {
    }

    @Transactional(readOnly = true)
    public MediaContent getContent(UUID id, boolean thumbnail) {
        MediaAsset asset = requireActiveAsset(id);
        boolean useThumb = thumbnail && asset.getThumbnailObjectKey() != null;
        String key = useThumb ? asset.getThumbnailObjectKey() : asset.getObjectKey();
        String contentType = useThumb ? "image/png" : asset.getContentType();
        byte[] bytes = storageClient.getObject(asset.getBucket(), key);
        return new MediaContent(bytes, contentType, asset.getOriginalFilename());
    }

    @Transactional(readOnly = true)
    public DownloadUrlsDto getDownloadUrls(UUID id) {
        MediaAsset asset = requireActiveAsset(id);
        return new DownloadUrlsDto(
                asset.getId(),
                storageClient.createPresignedUrl("GET", asset.getBucket(), asset.getObjectKey(), presignTtl),
                asset.getThumbnailObjectKey() == null ? null : storageClient.createPresignedUrl(
                        "GET", asset.getBucket(), asset.getThumbnailObjectKey(), presignTtl),
                Instant.now().plus(presignTtl));
    }

    @Transactional
    public void delete(UUID id) {
        MediaAsset asset = requireActiveAsset(id);
        storageClient.deleteObject(asset.getBucket(), asset.getObjectKey());
        if (asset.getThumbnailObjectKey() != null) {
            storageClient.deleteObject(asset.getBucket(), asset.getThumbnailObjectKey());
        }
        asset.setStatus(MediaStatus.DELETED);
        MediaAsset saved = assetRepository.save(asset);
        eventPublisher.publishDeleted(saved);
    }

    private MediaAsset requireActiveAsset(UUID id) {
        MediaAsset asset = assetRepository.findById(id)
                .orElseThrow(() -> new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND));
        if (asset.getStatus() == MediaStatus.DELETED) {
            throw new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND);
        }
        return asset;
    }

    private MediaAssetDto toDtoWithUrls(MediaAsset asset) {
        String downloadUrl = storageClient.createPresignedUrl("GET", asset.getBucket(), asset.getObjectKey(), presignTtl);
        String thumbUrl = asset.getThumbnailObjectKey() == null ? null : storageClient.createPresignedUrl(
                "GET", asset.getBucket(), asset.getThumbnailObjectKey(), presignTtl);
        return mapper.toDto(asset, downloadUrl, thumbUrl);
    }

    private void validateFile(String contentType, long sizeBytes) {
        if (sizeBytes <= 0) {
            throw new BusinessException(MediaErrorCode.EMPTY_FILE);
        }
        if (sizeBytes > maxSizeBytes) {
            throw new BusinessException(MediaErrorCode.FILE_TOO_LARGE, "Max allowed bytes: " + maxSizeBytes);
        }
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BusinessException(MediaErrorCode.INVALID_FILE_TYPE, "Unsupported content type: " + contentType);
        }
    }

    private String normalizeContentType(String contentType) {
        return contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);
    }

    private String resolveBucket(String bucketAlias, String ownerType) {
        if (bucketAlias != null && !bucketAlias.isBlank()) {
            return s3Properties.getBuckets().getOrDefault(bucketAlias.trim(), bucketAlias.trim());
        }
        String upper = ownerType == null ? "" : ownerType.trim().toUpperCase(Locale.ROOT);
        if (upper.contains("LOGO")) {
            return s3Properties.getBuckets().getOrDefault("business-logos", "business-logos");
        }
        if (upper.contains("DOCUMENT") || upper.contains("INVOICE")) {
            return s3Properties.getBuckets().getOrDefault("documents", "documents");
        }
        return s3Properties.getBuckets().getOrDefault("product-images", "product-images");
    }

    private String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "asset.bin";
        }
        String base = originalFilename.replace('\\', '/');
        int idx = base.lastIndexOf('/');
        String leaf = idx >= 0 ? base.substring(idx + 1) : base;
        String cleaned = leaf.replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.isBlank() ? "asset.bin" : cleaned;
    }

    private String buildTenantKey(String businessId, String ownerType, String leaf) {
        String folder = ownerType.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "-");
        return businessId + "/" + folder + "/" + leaf;
    }
}
