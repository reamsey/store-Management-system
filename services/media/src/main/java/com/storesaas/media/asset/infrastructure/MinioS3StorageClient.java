package com.storesaas.media.asset.infrastructure;

import com.storesaas.media.common.domain.MediaErrorCode;
import com.storesaas.platform.exception.BusinessException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;

/**
 * MinIO / S3 path-style client using AWS Signature V4 pre-signed URLs and JDK {@link HttpClient}.
 */
@Component
@EnableConfigurationProperties(S3Properties.class)
public class MinioS3StorageClient implements MediaStorageClient {

    private static final DateTimeFormatter AMZ_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter DATE_STAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final S3Properties properties;
    private final HttpClient httpClient;

    public MinioS3StorageClient(S3Properties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public void putObject(String bucket, String objectKey, byte[] content, String contentType) {
        if (!properties.isEnabled()) {
            writeLocalObject(bucket, objectKey, content);
            return;
        }
        ensureBucketExists(bucket);
        String signedUrl = createPresignedUrl("PUT", bucket, objectKey, Duration.ofMinutes(5));
        HttpRequest request = HttpRequest.newBuilder(URI.create(signedUrl))
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(content))
                .build();
        executeAndCheck(request, "PUT", bucket, objectKey);
    }

    @Override
    public byte[] getObject(String bucket, String objectKey) {
        if (!properties.isEnabled()) {
            return readLocalObject(bucket, objectKey);
        }
        String signedUrl = createPresignedUrl("GET", bucket, objectKey, Duration.ofMinutes(5));
        HttpRequest request = HttpRequest.newBuilder(URI.create(signedUrl)).GET().build();
        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND,
                        "S3 GET failed for " + bucket + "/" + objectKey + " status=" + response.statusCode());
            }
            return response.body();
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "S3 I/O error: " + ex.getMessage());
        }
    }

    @Override
    public void deleteObject(String bucket, String objectKey) {
        if (!properties.isEnabled()) {
            deleteLocalObject(bucket, objectKey);
            return;
        }
        String signedUrl = createPresignedUrl("DELETE", bucket, objectKey, Duration.ofMinutes(5));
        HttpRequest request = HttpRequest.newBuilder(URI.create(signedUrl))
                .DELETE()
                .build();
        executeAndCheck(request, "DELETE", bucket, objectKey);
    }

    private Path resolveLocalPath(String bucket, String objectKey) {
        Path root = Paths.get(properties.getLocalDir()).toAbsolutePath().normalize();
        String safeBucket = bucket.replaceAll("[^A-Za-z0-9._-]", "_");
        Path resolved = root.resolve(safeBucket).resolve(objectKey).normalize();
        if (!resolved.startsWith(root)) {
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Invalid object path");
        }
        return resolved;
    }

    private void writeLocalObject(String bucket, String objectKey, byte[] content) {
        try {
            Path target = resolveLocalPath(bucket, objectKey);
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException ex) {
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Failed writing local media file: " + ex.getMessage());
        }
    }

    private byte[] readLocalObject(String bucket, String objectKey) {
        try {
            Path target = resolveLocalPath(bucket, objectKey);
            if (!Files.exists(target)) {
                throw new BusinessException(MediaErrorCode.MEDIA_NOT_FOUND);
            }
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Failed reading local media file: " + ex.getMessage());
        }
    }

    private void deleteLocalObject(String bucket, String objectKey) {
        try {
            Files.deleteIfExists(resolveLocalPath(bucket, objectKey));
        } catch (IOException ex) {
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Failed deleting local media file: " + ex.getMessage());
        }
    }

    @Override
    public String createPresignedUrl(String method, String bucket, String objectKey, Duration ttl) {
        Instant now = Instant.now();
        String amzDate = AMZ_DATE_FORMAT.format(now);
        String dateStamp = DATE_STAMP_FORMAT.format(now);
        String endpoint = trimTrailingSlash(properties.getEndpoint());
        URI baseUri = URI.create(endpoint);
        String hostHeader = baseUri.getPort() > 0
                ? baseUri.getHost() + ":" + baseUri.getPort()
                : baseUri.getHost();

        String normalizedKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        String canonicalUri = encodePath("/" + bucket + "/" + normalizedKey);
        String credentialScope = dateStamp + "/" + properties.getRegion() + "/s3/aws4_request";
        String credential = properties.getAccessKey() + "/" + credentialScope;
        long expiresSeconds = Math.max(60, ttl.toSeconds());

        String canonicalQuery = "X-Amz-Algorithm=AWS4-HMAC-SHA256"
                + "&X-Amz-Credential=" + urlEncode(credential)
                + "&X-Amz-Date=" + amzDate
                + "&X-Amz-Expires=" + expiresSeconds
                + "&X-Amz-SignedHeaders=host";

        String canonicalRequest = method.toUpperCase(Locale.ROOT) + "\n"
                + canonicalUri + "\n"
                + canonicalQuery + "\n"
                + "host:" + hostHeader + "\n\n"
                + "host\n"
                + "UNSIGNED-PAYLOAD";

        String stringToSign = "AWS4-HMAC-SHA256\n"
                + amzDate + "\n"
                + credentialScope + "\n"
                + sha256Hex(canonicalRequest);

        byte[] signingKey = getSignatureKey(properties.getSecretKey(), dateStamp, properties.getRegion(), "s3");
        String signature = HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign));

        return endpoint + canonicalUri + "?" + canonicalQuery + "&X-Amz-Signature=" + signature;
    }

    private void ensureBucketExists(String bucket) {
        String signedBucketUrl = createPresignedUrl("PUT", bucket, "", Duration.ofMinutes(2));
        HttpRequest createBucket = HttpRequest.newBuilder(URI.create(signedBucketUrl))
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            HttpResponse<Void> resp = httpClient.send(createBucket, HttpResponse.BodyHandlers.discarding());
            if (resp.statusCode() >= 400 && resp.statusCode() != 409) {
                throw new BusinessException(MediaErrorCode.STORAGE_ERROR,
                        "Failed ensuring S3 bucket " + bucket + " status=" + resp.statusCode());
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "Unable to reach MinIO/S3: " + ex.getMessage());
        }
    }

    private void executeAndCheck(HttpRequest request, String method, String bucket, String key) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400 && !("DELETE".equals(method) && response.statusCode() == 404)) {
                throw new BusinessException(MediaErrorCode.STORAGE_ERROR,
                        "S3 " + method + " failed for " + bucket + "/" + key + " status=" + response.statusCode());
            }
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(MediaErrorCode.STORAGE_ERROR, "S3 I/O error: " + ex.getMessage());
        }
    }

    private String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private String encodePath(String path) {
        String[] segments = path.split("/", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                sb.append('/');
            }
            sb.append(urlEncode(segments[i]));
        }
        return sb.toString();
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private byte[] getSignatureKey(String key, String dateStamp, String regionName, String serviceName) {
        byte[] kSecret = ("AWS4" + key).getBytes(StandardCharsets.UTF_8);
        byte[] kDate = hmacSha256(kSecret, dateStamp);
        byte[] kRegion = hmacSha256(kDate, regionName);
        byte[] kService = hmacSha256(kRegion, serviceName);
        return hmacSha256(kService, "aws4_request");
    }

    private byte[] hmacSha256(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("HmacSHA256 unavailable", ex);
        }
    }
}
