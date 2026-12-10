package com.storesaas.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cloud.config.server.native.search-locations=file:./config-repo"
})
@AutoConfigureMockMvc
class ConfigServerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void exposesActuatorHealth() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void servesServiceConfigForDevAndDockerProfiles() throws Exception {
        mockMvc.perform(get("/product-service/dev"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("product-service"))
                .andExpect(jsonPath("$.propertySources[0].source['spring.datasource.url']")
                        .value("jdbc:postgresql://localhost:5432/product_db"));

        mockMvc.perform(get("/api-gateway/docker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("api-gateway"))
                .andExpect(jsonPath("$.propertySources[0].source['spring.data.redis.host']")
                        .value("redis"));
    }
}
