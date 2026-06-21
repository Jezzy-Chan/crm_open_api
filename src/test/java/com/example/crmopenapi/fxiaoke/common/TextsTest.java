package com.example.crmopenapi.fxiaoke.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextsTest {

    @Test
    void normalizesAndValidatesText() {
        assertThat(Texts.hasText(" x ")).isTrue();
        assertThat(Texts.hasText("   ")).isFalse();
        assertThat(Texts.trimToNull(" value ")).isEqualTo("value");
        assertThat(Texts.trimToNull(" ")).isNull();
        assertThat(Texts.trimToEmpty(" ")).isEmpty();
        assertThat(Texts.trimToDefault(" ", "default")).isEqualTo("default");
        assertThat(Texts.requireText(" id-1 ", "id")).isEqualTo("id-1");
        assertThatThrownBy(() -> Texts.requireText(" ", "id"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("id must not be blank");
    }
}
