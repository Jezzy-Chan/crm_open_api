package com.example.crmopenapi.fxiaoke.async;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeAsyncPayloadTest {

    @Test
    void extractsBusinessFieldsAndDetailsFromTransportPayload() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("dataId", "payload-id");
        values.put("objectApiName", "ignored");
        values.put("objectFamily", "ignored");
        values.put("name", "Alice");
        values.put("details", Map.of("Contact__c", Map.of("name", "Bob")));
        FxiaokeAsyncPayload payload = FxiaokeAsyncPayload.from(values);
        values.put("name", "changed");

        assertThat(payload.objectFields())
                .containsEntry("name", "Alice")
                .doesNotContainKeys("dataId", "objectApiName", "objectFamily", "details");
        assertThat(payload.details()).containsKey("Contact__c");
        assertThat(payload.requiredDataId(" event-id ")).isEqualTo("event-id");
        assertThat(payload.requiredDataId(null)).isEqualTo("payload-id");
    }

    @Test
    void normalizesStringFieldsAndRejectsMissingRequiredValues() {
        FxiaokeAsyncPayload payload = FxiaokeAsyncPayload.from(
                Map.of("taskId", " task-1 ", "comment", " ok "));

        assertThat(payload.requiredString("taskId")).isEqualTo("task-1");
        assertThat(payload.optionalString("opinion", "comment")).isEqualTo("ok");
        assertThat(payload.optionalString("opinion", "missing")).isEmpty();
        assertThatThrownBy(() -> payload.requiredString("nodeId"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Missing required payload field: nodeId");
    }
}
