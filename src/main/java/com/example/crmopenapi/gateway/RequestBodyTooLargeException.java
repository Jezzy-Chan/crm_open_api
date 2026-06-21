package com.example.crmopenapi.gateway;

import org.springframework.http.HttpStatus;

public class RequestBodyTooLargeException extends OpenApiGatewayException {

    public RequestBodyTooLargeException() {
        super(HttpStatus.PAYLOAD_TOO_LARGE, "Request Body Too Large");
    }
}
