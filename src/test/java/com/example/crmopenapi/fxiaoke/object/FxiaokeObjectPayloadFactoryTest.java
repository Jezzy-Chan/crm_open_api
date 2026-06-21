package com.example.crmopenapi.fxiaoke.object;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeObjectPayloadFactoryTest {

    @Test
    void updateAllowsNullMutationWithoutNullPointerException() {
        Map<String, Object> request = FxiaokeObjectPayloadFactory.update(
                " AccountObj ",
                " data-1 ",
                (FxiaokeObjectMutation) null,
                null);

        Map<String, Object> data = asMap(request.get("data"));
        Map<String, Object> objectData = asMap(data.get("object_data"));

        assertThat(objectData)
                .containsEntry("dataObjectApiName", "AccountObj")
                .containsEntry("_id", "data-1");
        assertThat(data)
                .containsKey("optionInfo")
                .doesNotContainKey("details")
                .doesNotContainKey("skipDataStatusValidate");
    }

    @Test
    void productCommandDoesNotLetDynamicFieldsOverrideRequiredIdentityFields() {
        FxiaokeProductCreateCommand command = new FxiaokeProductCreateCommand(
                " Product A ",
                " SKU-1 ",
                Map.of("name", "bad", "code", "bad", "Field_color", "red"),
                null,
                null);

        assertThat(command.toFields())
                .containsEntry("name", "Product A")
                .containsEntry("code", "SKU-1")
                .containsEntry("Field_color", "red");
        assertThat(command.options()).isNotNull();
    }

    @Test
    void queryPayloadUsesOfficialReturnTotalNumAtRoot() {
        Map<String, Object> request = FxiaokeObjectPayloadFactory.query(
                "ProductObj",
                FxiaokeSearchQueryInfo.firstPage(20),
                true,
                true);
        Map<String, Object> data = asMap(request.get("data"));

        assertThat(request)
                .containsEntry("includeNull", true)
                .containsEntry("returnTotalNum", true);
        assertThat(data)
                .containsEntry("dataObjectApiName", "ProductObj")
                .doesNotContainKey("find_explicit_total_num");
    }

    @Test
    void lifecyclePayloadsUseOfficialFieldNames() {
        Map<String, Object> invalid = FxiaokeObjectPayloadFactory.invalid("ProductObj", "id-1");
        Map<String, Object> delete = FxiaokeObjectPayloadFactory.delete("ProductObj", List.of("id-1", "id-2"));
        Map<String, Object> recover = FxiaokeObjectPayloadFactory.recover("ProductObj", List.of("id-3"));

        assertThat(asMap(invalid.get("data")))
                .containsEntry("dataObjectApiName", "ProductObj")
                .containsEntry("object_data_id", "id-1")
                .doesNotContainKey("objectDataId");
        assertThat(asMap(delete.get("data")))
                .containsEntry("idList", List.of("id-1", "id-2"));
        assertThat(asMap(recover.get("data")))
                .containsEntry("idList", List.of("id-3"));
        assertThatThrownBy(() -> FxiaokeObjectPayloadFactory.delete("ProductObj", List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void changeOwnerPayloadUsesOfficialDataArray() {
        Map<String, Object> request = FxiaokeObjectPayloadFactory.changeOwner(
                "ProductObj",
                List.of(new FxiaokeOwnerChange("id-1", "[1000]")));
        Map<String, Object> data = asMap(request.get("data"));

        assertThat(data)
                .containsEntry("dataObjectApiName", "ProductObj")
                .containsKey("Data");
        assertThat((List<Object>) data.get("Data"))
                .containsExactly(Map.of("objectDataId", "id-1", "ownerId", "[1000]"));
    }

    @Test
    void describePayloadUsesOfficialShapeAndSupportsFsuidConversion() {
        Map<String, Object> request = FxiaokeObjectDescribePayloadFactory.describe(
                " ProductObj ",
                FxiaokeObjectDescribeOptions.withConvertUserId());
        Map<String, Object> data = asMap(request.get("data"));

        assertThat(request)
                .containsEntry("includeNull", true)
                .containsEntry("includeDetail", true)
                .containsEntry("convertUserId", true);
        assertThat(data).containsEntry("apiName", "ProductObj");
        assertThat(FxiaokeObjectDescribePayloadFactory.list(false))
                .containsEntry("includeNull", false);
    }

    @Test
    void legacyDescribePayloadUsesBodyAuthShape() {
        FxiaokeObjectDescribeCredential credential =
                new FxiaokeObjectDescribeCredential("token", "corp", "user");
        Map<String, Object> request = FxiaokeObjectDescribePayloadFactory.legacyDescribe(
                credential,
                " SalesOrderProductObj ",
                FxiaokeObjectDescribeOptions.defaults());

        assertThat(request)
                .containsEntry("corpAccessToken", "token")
                .containsEntry("corpId", "corp")
                .containsEntry("currentOpenUserId", "user")
                .containsEntry("includeDetail", true)
                .containsEntry("apiName", "SalesOrderProductObj");
        assertThat(FxiaokeObjectDescribePayloadFactory.legacyList(credential, true))
                .containsEntry("includeNull", true);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }
}
