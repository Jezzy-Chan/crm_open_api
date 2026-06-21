package com.example.crmopenapi.gateway;

import java.util.Optional;

public interface OpenApiPartnerSecretResolver {

    Optional<OpenApiPartnerCredential> resolve(String appKey);
}
