package com.storesaas.platform.exception;

import org.springframework.http.HttpStatus;

/**
 * Contract for stable, machine-readable application error codes mapped to HTTP statuses.
 */
public interface ErrorCode {

    String code();

    HttpStatus status();

    String defaultMessage();
}
