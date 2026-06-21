package com.example.crmopenapi.gateway;

public class ReplayAttackException extends OpenApiAuthenticationException {

    public ReplayAttackException() {
        super("Replay Attack Detected");
    }
}
