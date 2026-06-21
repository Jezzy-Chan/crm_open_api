package com.example.crmopenapi.gateway;

public class InvalidSignatureException extends OpenApiAuthenticationException {

    public InvalidSignatureException() {
        super("Invalid Signature");
    }
}
