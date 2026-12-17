package com.storesaas.media.asset.api;

import com.storesaas.media.asset.api.MediaDtos.DownloadUrlsDto;
import com.storesaas.media.asset.api.MediaDtos.MediaAssetDto;
import com.storesaas.media.asset.api.MediaDtos.PresignUploadRequest;
import com.storesaas.media.asset.api.MediaDtos.PresignUploadResponse;
import com.storesaas.media.asset.application.MediaService;
import com.storesaas.platform.web.ApiResponse;
import com.storesaas.platform.web.PageRequestParams;
import com.storesaas.platform.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Validated
@RestController
@RequestMapping("/v1/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<MediaAssetDto> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam("ownerType") @NotBlank String ownerType,
            @RequestParam(value = "ownerId", required = false) UUID ownerId,
            @RequestParam(value = "bucketAlias", required = false) String bucketAlias) {
        return ApiResponse.ok(mediaService.upload(file, ownerType, ownerId, bucketAlias));
    }

    @PostMapping("/presign-upload")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'STOCK_KEEPER', 'PLATFORM_ADMIN')")
    public ApiResponse<PresignUploadResponse> presignUpload(@Valid @RequestBody PresignUploadRequest request) {
        return ApiResponse.ok(mediaService.presignUpload(request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<MediaAssetDto>> list(
            @RequestParam(required = false) String ownerType,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") PageRequestParams.SortDirection direction) {
        return ApiResponse.ok(mediaService.list(ownerType, ownerId, new PageRequestParams(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<MediaAssetDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(mediaService.get(id));
    }

    @GetMapping("/{id}/download-url")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<DownloadUrlsDto> downloadUrl(@PathVariable UUID id) {
        return ApiResponse.ok(mediaService.getDownloadUrls(id));
    }

    @GetMapping("/{id}/content")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> content(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean thumbnail) {
        MediaService.MediaContent content = mediaService.getContent(id, thumbnail);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + content.filename() + "\"")
                .body(content.content());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'PLATFORM_ADMIN')")
    public void delete(@PathVariable UUID id) {
        mediaService.delete(id);
    }
}
