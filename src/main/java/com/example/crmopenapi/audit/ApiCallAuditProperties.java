package com.example.crmopenapi.audit;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "api.audit")
public class ApiCallAuditProperties {

    private boolean enabled;
    private String applicationName = "crm_open_api";
    private boolean storePayload = true;
    private int maxPreviewChars = 4_000;
    private Duration retention = Duration.ofDays(180);
    private List<String> excludedPaths = new ArrayList<>(List.of("/actuator/**"));

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public void setApplicationName(String applicationName) {
        this.applicationName = applicationName;
    }

    public boolean isStorePayload() {
        return storePayload;
    }

    public void setStorePayload(boolean storePayload) {
        this.storePayload = storePayload;
    }

    public int getMaxPreviewChars() {
        return maxPreviewChars;
    }

    public void setMaxPreviewChars(int maxPreviewChars) {
        this.maxPreviewChars = maxPreviewChars;
    }

    public Duration getRetention() {
        return retention;
    }

    public void setRetention(Duration retention) {
        this.retention = retention;
    }

    public List<String> getExcludedPaths() {
        return excludedPaths;
    }

    public void setExcludedPaths(List<String> excludedPaths) {
        this.excludedPaths = excludedPaths == null ? new ArrayList<>() : new ArrayList<>(excludedPaths);
    }
}
