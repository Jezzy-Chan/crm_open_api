package com.example.fxiaoke.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ProductCreateRequest(
        @JsonProperty("data") ProductData data
) {

    public static ProductCreateRequest of(String name, String productCode) {
        return new ProductCreateRequest(new ProductData(new ProductObjectData(name, productCode)));
    }

    public record ProductData(
            @JsonProperty("object_data") ProductObjectData objectData
    ) {
    }

    public record ProductObjectData(
            @JsonProperty("name") String name,
            @JsonProperty("product_code") String productCode
    ) {
    }
}
