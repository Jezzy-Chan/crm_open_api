package com.example.fxiaoke.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ProductCreateResult(
        @JsonProperty("dataId") String dataId,
        @JsonProperty("objectDataId") String objectDataId
) {
}
