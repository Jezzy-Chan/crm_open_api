package com.example.crmopenapi.fxiaoke.model;

import com.example.crmopenapi.fxiaoke.common.Texts;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(name = "fxiaoke_product_obj")
public class ProductObj {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fxiaoke_object_id", length = 64, unique = true)
    private String fxiaokeObjectId;

    @NotBlank
    @Column(name = "name", nullable = false, length = 256)
    private String name;

    @NotBlank
    @Column(name = "code", nullable = false, length = 128)
    private String code;

    /**
     * Fxiaoke custom fields usually look like Field_xxx. Keep them in JSONB so tenant-specific
     * schema differences do not force frequent DDL. PostgreSQL deployments can add a GIN index
     * later when querying dynamic fields becomes a hot path.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dynamic_fields", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> dynamicFields = new LinkedHashMap<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @JsonAnySetter
    public void putDynamicField(String fieldName, Object value) {
        fieldName = Texts.trimToNull(fieldName);
        if (fieldName == null) {
            return;
        }
        if (fieldName.startsWith("Field_")) {
            ensureDynamicFields();
            dynamicFields.put(fieldName, value);
        }
    }

    @JsonAnyGetter
    public Map<String, Object> anyDynamicFields() {
        return Collections.unmodifiableMap(dynamicFields);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFxiaokeObjectId() {
        return fxiaokeObjectId;
    }

    public void setFxiaokeObjectId(String fxiaokeObjectId) {
        this.fxiaokeObjectId = Texts.trimToNull(fxiaokeObjectId);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Texts.trimToDefault(name, name);
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = Texts.trimToDefault(code, code);
    }

    public Map<String, Object> getDynamicFields() {
        return Collections.unmodifiableMap(dynamicFields);
    }

    public void setDynamicFields(Map<String, Object> dynamicFields) {
        this.dynamicFields = dynamicFields == null ? new LinkedHashMap<>() : new LinkedHashMap<>(dynamicFields);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @PrePersist
    void beforeInsert() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        ensureDynamicFields();
    }

    @PreUpdate
    void beforeUpdate() {
        updatedAt = Instant.now();
        ensureDynamicFields();
    }

    private void ensureDynamicFields() {
        if (dynamicFields == null) {
            dynamicFields = new LinkedHashMap<>();
        }
    }
}
