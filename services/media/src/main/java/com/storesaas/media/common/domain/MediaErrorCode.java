package com.storesaas.media.common.domain;

import com.storesaas.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum MediaErrorCode implements ErrorCode {

    MEDIA_NOT_FOUND("MEDIA_NOT_FOUND", HttpStatus.NOT_FOUND, "Media asset not found"),
    EMPTY_FILE("MEDIA_EMPTY_FILE", HttpStatus.BAD_REQUEST, "Uploaded file must not be empty"),
    INVALID_FILE_TYPE("MEDIA_INVALID_FILE_TYPE", HttpStatus.BAD_REQUEST, "Unsupported media content type"),
    FILE_TOO_LARGE("MEDIA_FILE_TOO_LARGE", HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds maximum allowed size"),
    STORAGE_ERROR("MEDIA_STORAGE_ERROR", HttpStatus.BAD_GATEWAY, "Failed to communicate with object storage");

    private final String code;
    private final HttpStatus status;
    private final String defaultMessage;

    MediaErrorCode(String code, HttpStatus status, String defaultMessage) {
        this.code = code;
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}
