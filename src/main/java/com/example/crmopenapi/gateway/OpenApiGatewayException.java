package com.example.crmopenapi.gateway;

import org.springframework.http.HttpStatus;

public abstract class OpenApiGatewayException extends RuntimeException {

    private final HttpStatus status;
    private final String publicMessage;

    protected OpenApiGatewayException(HttpStatus status, String publicMessage) {
        super(publicMessage);
        this.status = status;
        this.publicMessage = publicMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getPublicMessage() {
        return publicMessage;
    }
}
