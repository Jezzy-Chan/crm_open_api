package com.example.crmopenapi.fxiaoke.common;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImmutableCopiesTest {

    @Test
    void stringObjectMapCreatesIndependentDeepImmutableCopy() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("before", "value");
        List<Object> list = new ArrayList<>();
        list.add(nested);

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("nested", nested);
        source.put("list", list);

        Map<String, Object> copy = ImmutableCopies.stringObjectMap(source);
        nested.put("after", "changed");

        assertThat(copy).containsKeys("nested", "list");
        assertThat(asMap(copy.get("nested"))).containsEntry("before", "value");
        assertThat(asMap(copy.get("nested"))).doesNotContainKey("after");
        assertThatThrownBy(() -> copy.put("another", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> asMap(copy.get("nested")).put("another", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> asList(copy.get("list")).add("another"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Object> asList(Object value) {
        return (List<Object>) value;
    }
}
