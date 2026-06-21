package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record FxiaokeObjectFieldDescribe(
        String apiName,
        String label,
        String type,
        boolean required,
        boolean active,
        String defineType,
        Object defaultValue,
        String optionType,
        String optionApiName,
        List<FxiaokeFieldOption> options,
        Map<String, Object> raw
) {

    private static final Set<String> MULTI_SELECT_TYPES = Set.of(
            "select_many",
            "multi_select",
            "select_multi",
            "multiple_select");

    private static final Set<String> SYSTEM_CREATE_FIELDS = Set.of(
            "_id",
            "dataObjectApiName",
            "objectDataId",
            "create_time",
            "created_by",
            "last_modified_time",
            "last_modified_by",
            "owner",
            "lock_status",
            "is_deleted");

    public FxiaokeObjectFieldDescribe {
        apiName = Texts.requireText(apiName, "field apiName");
        label = Texts.trimToDefault(label, apiName);
        type = Texts.trimToNull(type);
        defineType = Texts.trimToNull(defineType);
        optionType = Texts.trimToNull(optionType);
        optionApiName = Texts.trimToNull(optionApiName);
        options = options == null ? List.of() : List.copyOf(options);
        raw = ImmutableCopies.stringObjectMap(raw);
    }

    public FxiaokeObjectFieldDescribe(String apiName,
                                      String label,
                                      String type,
                                      boolean required,
                                      boolean active,
                                      String defineType,
                                      Object defaultValue,
                                      Map<String, Object> raw) {
        this(apiName,
                label,
                type,
                required,
                active,
                defineType,
                defaultValue,
                firstText(raw, "option_type", "optionType"),
                firstText(raw, "option_api_name", "optionApiName"),
                parseOptions(raw),
                raw);
    }

    public static FxiaokeObjectFieldDescribe from(String fallbackApiName, Map<?, ?> source) {
        Map<String, Object> raw = ImmutableCopies.stringObjectMap(source);
        String apiName = firstText(raw, "api_name", "apiName", "fieldApiName");
        if (apiName == null) {
            apiName = fallbackApiName;
        }
        return new FxiaokeObjectFieldDescribe(
                apiName,
                firstText(raw, "label", "displayName", "name"),
                firstText(raw, "type", "fieldType"),
                bool(raw, "is_required", "isRequired", "required"),
                boolDefault(raw, true, "is_active", "isActive", "active"),
                firstText(raw, "define_type", "defineType"),
                firstPresent(raw, "default_value", "defaultValue"),
                raw);
    }

    public boolean requiredForCreate() {
        return active
                && required
                && !systemManagedForCreate()
                && !"system".equalsIgnoreCase(defineType);
    }

    public boolean hasDefaultValue() {
        if (defaultValue == null) {
            return false;
        }
        if (defaultValue instanceof String text) {
            return Texts.hasText(text);
        }
        return true;
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }

    public boolean multiSelectField() {
        return type != null && MULTI_SELECT_TYPES.contains(type.toLowerCase(Locale.ROOT));
    }

    public List<FxiaokeFieldOption> writableOptions() {
        return options.stream()
                .filter(FxiaokeFieldOption::usable)
                .toList();
    }

    public List<Object> writableOptionValues() {
        return writableOptions().stream()
                .map(FxiaokeFieldOption::value)
                .toList();
    }

    private boolean systemManagedForCreate() {
        return SYSTEM_CREATE_FIELDS.contains(apiName)
                || apiName.toLowerCase(Locale.ROOT).endsWith("__r");
    }

    private static List<FxiaokeFieldOption> parseOptions(Map<String, Object> raw) {
        Object candidate = firstPresent(raw, "options", "optionList", "option_list", "optionItems");
        if (!(candidate instanceof List<?> list) || list.isEmpty()) {
            return List.of();
        }
        return list.stream()
                .filter(Map.class::isInstance)
                .map(item -> FxiaokeFieldOption.from((Map<?, ?>) item))
                .toList();
    }

    private static boolean bool(Map<String, Object> data, String... keys) {
        return boolDefault(data, false, keys);
    }

    private static boolean boolDefault(Map<String, Object> data, boolean defaultValue, String... keys) {
        Object value = firstPresent(data, keys);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private static String firstText(Map<String, Object> data, String... keys) {
        Object value = firstPresent(data, keys);
        return value == null ? null : Texts.trimToNull(String.valueOf(value));
    }

    private static Object firstPresent(Map<String, Object> data, String... keys) {
        if (data == null) {
            return null;
        }
        for (String key : keys) {
            if (data.containsKey(key)) {
                return data.get(key);
            }
        }
        return null;
    }
}
