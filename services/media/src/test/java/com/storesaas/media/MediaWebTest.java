package com.storesaas.media;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:media_web_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "media.s3.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration"
})
@AutoConfigureMockMvc
class MediaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void exposesHealthAndOpenApiDocsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Media Service API"))
                .andExpect(jsonPath("$.paths['/v1/media/upload']").exists())
                .andExpect(jsonPath("$.paths['/v1/media/presign-upload']").exists())
                .andExpect(jsonPath("$.paths['/v1/media/{id}']").exists());
    }

    @Test
    void uploadsListsDownloadsAndIsolatesMediaAssetsByTenant() throws Exception {
        mockMvc.perform(get("/v1/media"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_UNAUTHORIZED"));

        var ownerBiz1 = jwt()
                .jwt(j -> j.subject("owner-m-1").claim("business_id", "biz-media-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
        var cashierBiz1 = jwt()
                .jwt(j -> j.subject("cashier-m-1").claim("business_id", "biz-media-web-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_CASHIER"));
        var ownerBiz2 = jwt()
                .jwt(j -> j.subject("owner-m-2").claim("business_id", "biz-media-web-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_OWNER"));

        BufferedImage img = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        MockMultipartFile file = new MockMultipartFile("file", "logo.png", "image/png", out.toByteArray());

        // Cashier cannot upload media
        mockMvc.perform(multipart("/v1/media/upload")
                        .file(file)
                        .param("ownerType", "BUSINESS_LOGO")
                        .with(cashierBiz1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMMON_FORBIDDEN"));

        // Owner uploads logo
        MvcResult uploadRes = mockMvc.perform(multipart("/v1/media/upload")
                        .file(file)
                        .param("ownerType", "BUSINESS_LOGO")
                        .param("ownerId", UUID.randomUUID().toString())
                        .with(ownerBiz1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.bucket").value("business-logos"))
                .andExpect(jsonPath("$.data.objectKey").value(org.hamcrest.Matchers.startsWith("biz-media-web-1/")))
                .andReturn();

        UUID assetId = UUID.fromString(
                objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                        .get("data").get("id").asString());

        // Cashier can read download URL and image content in same tenant
        mockMvc.perform(get("/v1/media/{id}/download-url", assetId).with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.downloadUrl").isNotEmpty());

        mockMvc.perform(get("/v1/media/{id}/content", assetId).with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(out.toByteArray()));

        mockMvc.perform(get("/v1/media/{id}/content?thumbnail=true", assetId).with(cashierBiz1))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));

        // Pre-signed upload URL endpoint works
        mockMvc.perform(post("/v1/media/presign-upload")
                        .with(ownerBiz1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerType":"DOCUMENT",
                                  "filename":"invoice.pdf",
                                  "contentType":"application/pdf",
                                  "sizeBytes":4096
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.bucket").value("documents"))
                .andExpect(jsonPath("$.data.uploadUrl").isNotEmpty());

        // Other tenant cannot access asset
        mockMvc.perform(get("/v1/media/{id}", assetId).with(ownerBiz2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("MEDIA_NOT_FOUND"));

        // Owner deletes asset
        mockMvc.perform(delete("/v1/media/{id}", assetId).with(ownerBiz1))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/v1/media/{id}", assetId).with(ownerBiz1))
                .andExpect(status().isNotFound());
    }
}
