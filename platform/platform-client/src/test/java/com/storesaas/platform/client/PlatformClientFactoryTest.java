package com.storesaas.platform.client;

import com.storesaas.platform.common.constant.PlatformConstants;
import com.storesaas.platform.common.context.CorrelationIdContext;
import com.storesaas.platform.exception.BusinessException;
import com.storesaas.platform.exception.CommonErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.client.RestClient;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PlatformClientFactoryTest {

    @AfterEach
    void tearDown() {
        CorrelationIdContext.clear();
    }

    @Test
    void propagatesBearerTokenAndCorrelationIdOnDeclarativeCalls() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        CorrelationIdContext.setCorrelationId("corr-client-1");
        PlatformClientFactory factory = new PlatformClientFactory(
                builder,
                new AuthAndCorrelationInterceptor(() -> Optional.of("jwt-token-abc")),
                new PlatformClientErrorHandler(JsonMapper.builder().build()));

        ProductClient client = factory.createClient("product-service", ProductClient.class);

        server.expect(requestTo("http://product-service/api/v1/products/p-1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(PlatformConstants.AUTHORIZATION_HEADER, "Bearer jwt-token-abc"))
                .andExpect(header(PlatformConstants.CORRELATION_ID_HEADER, "corr-client-1"))
                .andRespond(withSuccess("{\"id\":\"p-1\",\"name\":\"Iced Latte\"}", MediaType.APPLICATION_JSON));

        ProductDto product = client.getProduct("p-1");
        assertThat(product.id()).isEqualTo("p-1");
        assertThat(product.name()).isEqualTo("Iced Latte");
        server.verify();
    }

    @Test
    void translatesDownstreamProblemDetailIntoBusinessException() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        PlatformClientFactory factory = new PlatformClientFactory(
                builder,
                new AuthAndCorrelationInterceptor(Optional::empty),
                new PlatformClientErrorHandler(JsonMapper.builder().build()));

        ProductClient client = factory.createClient("product-service", ProductClient.class);

        server.expect(requestTo("http://product-service/api/v1/products/missing"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"status\":404,\"detail\":\"Product missing\",\"errorCode\":\"PRODUCT_NOT_FOUND\"}"));

        assertThatThrownBy(() -> client.getProduct("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException bizEx = (BusinessException) ex;
                    assertThat(bizEx.getErrorCode()).isEqualTo(CommonErrorCode.DOWNSTREAM_SERVICE_ERROR);
                    assertThat(bizEx.getMessage()).isEqualTo("Product missing");
                    assertThat(bizEx.getDetails()).containsEntry("downstreamStatus", 404);
                });
        server.verify();
    }

    @HttpExchange("/api/v1/products")
    interface ProductClient {
        @GetExchange("/{id}")
        ProductDto getProduct(@PathVariable String id);
    }

    record ProductDto(String id, String name) {
    }
}
