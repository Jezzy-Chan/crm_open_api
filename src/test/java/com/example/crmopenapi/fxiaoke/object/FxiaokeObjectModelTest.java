package com.example.crmopenapi.fxiaoke.object;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeObjectModelTest {

    @Test
    void optionsAndRequestRecordsApplyDefaultsAndValidation() {
        assertThat(FxiaokeCreateOptions.defaults().optionInfo()).isNotNull();
        assertThat(FxiaokeUpdateOptions.defaults().triggerWorkFlow()).isTrue();
        assertThat(new FxiaokeObjectAddRequest<>("body", null).options()).isNotNull();
        assertThat(new FxiaokeObjectUpdateRequest<>(" id ", "body", null).dataId()).isEqualTo("id");
        assertThat(FxiaokeObjectQueryRequest.firstPage(20).queryInfo().limit()).isEqualTo(20);
        assertThatThrownBy(() -> new FxiaokeObjectUpdateRequest<>(" ", "body", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void queryFilterOrderAndResultDefensivelyCopyInputs() {
        FxiaokeQueryFilter filter = FxiaokeQueryFilter.eq(" name ", "a");
        FxiaokeQueryOrder order = new FxiaokeQueryOrder(" createdAt ", false);
        FxiaokeQueryResult result = FxiaokeQueryResult.from(
                Map.of("records", List.of(Map.of("nested", Map.of("a", "b"))), "totalNum", 1));

        assertThat(filter.fieldName()).isEqualTo("name");
        assertThat(filter.toMap()).containsEntry("operator", "EQ");
        assertThat(order.fieldName()).isEqualTo("createdAt");
        assertThat(result.total()).isEqualTo(1);
        assertThatThrownBy(() -> result.records().get(0).put("x", "y"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void objectFamilyAndEnumsExposeApiValues() {
        assertThat(FxiaokeObjectFamily.PRESET.createPath()).isEqualTo(FxiaokeObjectApiPaths.PRESET_CREATE);
        assertThat(FxiaokeObjectFamily.CUSTOM.deletePath()).isEqualTo(FxiaokeObjectApiPaths.CUSTOM_DELETE);
        assertThat(FxiaokePresetObjectApiName.PRODUCT.apiName()).isEqualTo("ProductObj");
        assertThat(FxiaokeProcessObjectApiName.APPROVAL_TASK.apiName()).isNotBlank();
        assertThat(FxiaokeOptionInfo.defaults().toMap()).containsEntry("isDuplicateSearch", true);
    }

    @Test
    void objectDescribeParsesRequiredCreateFieldsFromOfficialShape() {
        FxiaokeObjectDescribe describe = FxiaokeObjectDescribe.from(Map.of(
                "describe", Map.of(
                        "api_name", "ProductObj",
                        "display_name", "Product",
                        "fields", Map.of(
                                "name", Map.of(
                                        "api_name", "name",
                                        "label", "Product name",
                                        "type", "text",
                                        "is_required", true,
                                        "is_active", true,
                                        "define_type", "package"),
                                "created_by", Map.of(
                                        "api_name", "created_by",
                                        "label", "Created by",
                                        "is_required", true,
                                        "is_active", true,
                                        "define_type", "system"),
                                "code", Map.of(
                                        "api_name", "code",
                                        "label", "Code",
                                        "is_required", false,
                                        "is_active", true,
                                        "define_type", "package")))));

        assertThat(describe.apiName()).isEqualTo("ProductObj");
        assertThat(describe.fields()).containsKeys("name", "code");
        assertThat(describe.requiredCreateFields())
                .extracting(FxiaokeObjectFieldDescribe::apiName)
                .containsExactly("name");
    }

    @Test
    void objectDescribeParsesOfficialOptionFields() {
        FxiaokeObjectDescribe describe = FxiaokeObjectDescribe.from(Map.of(
                "describe", Map.of(
                        "api_name", "SalesOrderObj",
                        "fields", Map.of(
                                "SalesMmethod__c", Map.of(
                                        "api_name", "SalesMmethod__c",
                                        "label", "Sale mode",
                                        "type", "select_many",
                                        "is_required", false,
                                        "is_active", true,
                                        "option_type", "general",
                                        "option_api_name", "SaleMode__c",
                                        "options", List.of(
                                                Map.of("label", "New", "value", "new", "not_usable", false),
                                                Map.of("label", "Old", "value", "old", "not_usable", true)))))));

        FxiaokeObjectFieldDescribe field = describe.fields().get("SalesMmethod__c");

        assertThat(field.hasOptions()).isTrue();
        assertThat(field.multiSelectField()).isTrue();
        assertThat(field.optionType()).isEqualTo("general");
        assertThat(field.optionApiName()).isEqualTo("SaleMode__c");
        assertThat(field.options()).hasSize(2);
        assertThat(field.writableOptions()).hasSize(1);
        assertThat(field.writableOptionValues()).containsExactly("new");
        assertThat(field.options().get(1).usable()).isFalse();
    }

    @Test
    void objectDescribeAlsoParsesFieldListShape() {
        FxiaokeObjectDescribe describe = FxiaokeObjectDescribe.from(Map.of(
                "api_name", "ProductObj",
                "fields", List.of(
                        Map.of(
                                "api_name", "name",
                                "label", "Name",
                                "type", "text",
                                "is_required", true,
                                "is_active", true),
                        Map.of(
                                "api_name", "status",
                                "label", "Status",
                                "type", "select_one",
                                "options", List.of(Map.of("label", "Active", "value", "active"))))));

        assertThat(describe.fields()).containsKeys("name", "status");
        assertThat(describe.fields().get("status").writableOptionValues()).containsExactly("active");
    }
}
