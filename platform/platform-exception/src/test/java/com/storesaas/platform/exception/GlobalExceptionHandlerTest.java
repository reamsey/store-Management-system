package com.storesaas.platform.exception;

import com.storesaas.platform.common.context.CorrelationIdContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @AfterEach
    void tearDown() {
        CorrelationIdContext.clear();
    }

    @Test
    void rendersBusinessExceptionAsProblemDetail() throws Exception {
        CorrelationIdContext.setCorrelationId("corr-123");

        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorCode").value("COMMON_RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Store not found"))
                .andExpect(jsonPath("$.correlationId").value("corr-123"))
                .andExpect(jsonPath("$.details.id").value("store-1"));
    }

    @Test
    void rendersValidationErrorsAsProblemDetail() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("COMMON_VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void masksUnexpectedExceptions() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.errorCode").value("COMMON_INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value(CommonErrorCode.INTERNAL_ERROR.defaultMessage()));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/not-found")
        void notFound() {
            throw new BusinessException(
                    CommonErrorCode.RESOURCE_NOT_FOUND,
                    "Store not found",
                    Map.of("id", "store-1"));
        }

        @PostMapping("/test/validate")
        void validate(@Valid @RequestBody CreateStoreRequest request) {
        }

        @GetMapping("/test/boom")
        void boom() {
            throw new IllegalStateException("internal sensitive detail");
        }
    }

    record CreateStoreRequest(@NotBlank String name) {
    }
}
