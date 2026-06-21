package com.example.crmopenapi.gateway;

import org.springframework.http.HttpStatus;

public class GatewayUnavailableException extends OpenApiGatewayException {

    public GatewayUnavailableException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
