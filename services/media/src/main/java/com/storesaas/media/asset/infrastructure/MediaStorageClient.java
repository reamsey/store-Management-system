package com.storesaas.media.asset.infrastructure;

import java.time.Duration;

/**
 * Abstraction over MinIO/S3 object storage operations and pre-signed URLs.
 */
public interface MediaStorageClient {

    void putObject(String bucket, String objectKey, byte[] content, String contentType);

    byte[] getObject(String bucket, String objectKey);

    void deleteObject(String bucket, String objectKey);

    String createPresignedUrl(String method, String bucket, String objectKey, Duration ttl);
}
