package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PropertiesOpenApiPartnerSecretResolver implements OpenApiPartnerSecretResolver {

    private final GatewaySecurityProperties properties;

    public PropertiesOpenApiPartnerSecretResolver(GatewaySecurityProperties properties) {
        this.properties = properties;
    }

    @Override
    public Optional<OpenApiPartnerCredential> resolve(String appKey) {
        String normalizedAppKey = Texts.trimToNull(appKey);
        if (normalizedAppKey == null) {
            return Optional.empty();
        }
        GatewaySecurityProperties.Partner partner = properties.getPartners().get(normalizedAppKey);
        if (partner == null || !partner.isEnabled()) {
            return Optional.empty();
        }
        return Optional.of(new OpenApiPartnerCredential(
                normalizedAppKey,
                partner.getAppSecret(),
                partner.getTenantId()));
    }
}
