package com.storesaas.platform.openapi;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformOpenApiAutoConfigurationTest {

    @Test
    void buildsOpenApiWithJwtBearerSecurityScheme() {
        PlatformOpenApiProperties properties = new PlatformOpenApiProperties();
        properties.setTitle("Product Service API");
        properties.setVersion("v1");

        PlatformOpenApiAutoConfiguration config = new PlatformOpenApiAutoConfiguration();
        OpenAPI openApi = config.platformOpenApi(properties);

        assertThat(openApi.getInfo().getTitle()).isEqualTo("Product Service API");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("v1");
        SecurityScheme scheme = openApi.getComponents().getSecuritySchemes()
                .get(PlatformOpenApiAutoConfiguration.BEARER_AUTH_SCHEME);
        assertThat(scheme).isNotNull();
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
        assertThat(openApi.getSecurity()).hasSize(1);
    }
}
