package com.example.crmopenapi.fxiaoke.model;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductObjTest {

    @Test
    void lifecycleInitializesTimestampsAndDynamicFieldMap() {
        ProductObj product = new ProductObj();
        product.setName(" Product A ");
        product.setCode(" SKU-1 ");
        product.setCreatedAt(null);
        product.setUpdatedAt(null);
        product.setDynamicFields(null);

        product.beforeInsert();

        assertThat(product.getName()).isEqualTo("Product A");
        assertThat(product.getCode()).isEqualTo("SKU-1");
        assertThat(product.getCreatedAt()).isNotNull();
        assertThat(product.getUpdatedAt()).isNotNull();
        assertThat(product.getDynamicFields()).isEmpty();
        assertThatThrownBy(() -> product.getDynamicFields().put("Field_x", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void dynamicFieldSetterOnlyAcceptsFieldPrefixAndTrimsName() {
        ProductObj product = new ProductObj();

        product.putDynamicField(" Field_color ", "red");
        product.putDynamicField("name", "ignored");

        assertThat(product.anyDynamicFields()).containsExactlyEntriesOf(Map.of("Field_color", "red"));
    }
}
