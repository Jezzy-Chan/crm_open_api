package com.example.crmopenapi.gateway;

import org.springframework.http.HttpStatus;

public class OpenApiAuthenticationException extends OpenApiGatewayException {

    public OpenApiAuthenticationException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
