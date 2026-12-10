package com.storesaas.platform.openapi;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for shared OpenAPI documentation metadata.
 */
@ConfigurationProperties(prefix = "platform.openapi")
public class PlatformOpenApiProperties {

    private String title = "Store Management SaaS API";
    private String description = "Store Management SaaS Microservice API";
    private String version = "v1";
    private String contactName = "Store SaaS Platform Team";
    private String contactEmail = "platform@storesaas.local";

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }
}
