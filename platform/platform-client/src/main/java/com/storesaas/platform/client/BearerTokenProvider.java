package com.storesaas.platform.client;

import java.util.Optional;

/**
 * Supplies the current raw JWT bearer token to propagate on outbound microservice HTTP requests.
 */
@FunctionalInterface
public interface BearerTokenProvider {

    Optional<String> getBearerToken();
}
