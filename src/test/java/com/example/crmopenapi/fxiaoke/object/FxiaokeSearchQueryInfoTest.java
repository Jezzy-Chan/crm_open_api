package com.example.crmopenapi.fxiaoke.object;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeSearchQueryInfoTest {

    @Test
    void trimsProjectionFieldNames() {
        FxiaokeSearchQueryInfo queryInfo = new FxiaokeSearchQueryInfo(
                0,
                10,
                List.of(" name ", "Field_score"),
                null,
                null);

        assertThat(queryInfo.fieldProjection()).containsExactly("name", "Field_score");
    }

    @Test
    void rejectsBlankProjectionFieldNames() {
        assertThatThrownBy(() -> new FxiaokeSearchQueryInfo(
                0,
                10,
                List.of("name", " "),
                null,
                null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("fieldProjection");
    }
}
