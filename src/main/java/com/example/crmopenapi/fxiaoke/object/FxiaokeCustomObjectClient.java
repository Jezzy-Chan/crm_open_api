package com.example.crmopenapi.fxiaoke.object;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FxiaokeCustomObjectClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeCustomObjectClient.class);

    private final FxiaokeObjectGateway objectGateway;
    private final FxiaokeCreateFieldValidator createFieldValidator;
    private final FxiaokeMutationFieldValidator mutationFieldValidator;

    public FxiaokeCustomObjectClient(FxiaokeObjectGateway objectGateway) {
        this(objectGateway, (FxiaokeCreateFieldValidator) null, (FxiaokeMutationFieldValidator) null);
    }

    @Autowired
    public FxiaokeCustomObjectClient(FxiaokeObjectGateway objectGateway,
                                     ObjectProvider<FxiaokeCreateFieldValidator> createFieldValidator,
                                     ObjectProvider<FxiaokeMutationFieldValidator> mutationFieldValidator) {
        this(objectGateway, createFieldValidator.getIfAvailable(), mutationFieldValidator.getIfAvailable());
    }

    private FxiaokeCustomObjectClient(FxiaokeObjectGateway objectGateway,
                                      FxiaokeCreateFieldValidator createFieldValidator,
                                      FxiaokeMutationFieldValidator mutationFieldValidator) {
        this.objectGateway = objectGateway;
        this.createFieldValidator = createFieldValidator;
        this.mutationFieldValidator = mutationFieldValidator;
    }

    public FxiaokeObjectWriteResult create(String customObjectApiName,
                                           Map<String, Object> fields,
                                           FxiaokeCreateOptions options) {
        return create(customObjectApiName, FxiaokeObjectMutation.of(fields), options);
    }

    public FxiaokeObjectWriteResult create(String customObjectApiName,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeCreateOptions options) {
        return objectGateway.create(FxiaokeObjectRef.custom(customObjectApiName), mutation, options);
    }

    public FxiaokeCreateFieldValidationResult validateCreate(String customObjectApiName,
                                                             FxiaokeObjectMutation mutation) {
        return requireCreateFieldValidator()
                .validate(FxiaokeObjectRef.custom(customObjectApiName), mutation);
    }

    public FxiaokeObjectWriteResult createValidated(String customObjectApiName,
                                                    FxiaokeObjectMutation mutation,
                                                    FxiaokeCreateOptions options) {
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.custom(customObjectApiName);
        requireMutationFieldValidator().validateCreateOrThrow(objectRef, mutation);
        return objectGateway.create(objectRef, mutation, options);
    }

    public FxiaokeMutationFieldValidationResult validateCreateFields(String customObjectApiName,
                                                                     FxiaokeObjectMutation mutation) {
        return requireMutationFieldValidator()
                .validateCreate(FxiaokeObjectRef.custom(customObjectApiName), mutation);
    }

    public void update(String customObjectApiName,
                       String dataId,
                       Map<String, Object> fields,
                       FxiaokeUpdateOptions options) {
        update(customObjectApiName, dataId, FxiaokeObjectMutation.of(fields), options);
    }

    public FxiaokeObjectWriteResult update(String customObjectApiName,
                                           String dataId,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeUpdateOptions options) {
        return objectGateway.update(FxiaokeObjectRef.custom(customObjectApiName), dataId, mutation, options);
    }

    public FxiaokeMutationFieldValidationResult validateUpdateFields(String customObjectApiName,
                                                                     FxiaokeObjectMutation mutation) {
        return requireMutationFieldValidator()
                .validateUpdate(FxiaokeObjectRef.custom(customObjectApiName), mutation);
    }

    public FxiaokeObjectWriteResult updateValidated(String customObjectApiName,
                                                    String dataId,
                                                    FxiaokeObjectMutation mutation,
                                                    FxiaokeUpdateOptions options) {
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.custom(customObjectApiName);
        requireMutationFieldValidator().validateUpdateOrThrow(objectRef, mutation);
        return objectGateway.update(objectRef, dataId, mutation, options);
    }

    public Map<String, Object> get(String customObjectApiName, String dataId, boolean includeNull) {
        return objectGateway.getDetail(FxiaokeObjectRef.custom(customObjectApiName), dataId, includeNull);
    }

    public FxiaokeQueryResult query(String customObjectApiName,
                                    FxiaokeSearchQueryInfo queryInfo,
                                    boolean includeNull,
                                    boolean findExplicitTotalNum) {
        return query(customObjectApiName, queryInfo, includeNull, findExplicitTotalNum, false);
    }

    public FxiaokeQueryResult query(String customObjectApiName,
                                    FxiaokeSearchQueryInfo queryInfo,
                                    boolean includeNull,
                                    boolean findExplicitTotalNum,
                                    boolean includeDetails) {
        return objectGateway.queryList(
                FxiaokeObjectRef.custom(customObjectApiName),
                queryInfo,
                includeNull,
                findExplicitTotalNum,
                includeDetails);
    }

    public void invalidate(String customObjectApiName, String dataId) {
        objectGateway.invalidate(FxiaokeObjectRef.custom(customObjectApiName), dataId);
    }

    public void delete(String customObjectApiName, String dataId) {
        objectGateway.delete(FxiaokeObjectRef.custom(customObjectApiName), dataId);
    }

    public void recover(String customObjectApiName, String dataId) {
        objectGateway.recover(FxiaokeObjectRef.custom(customObjectApiName), dataId);
    }

    public void restore(String customObjectApiName, String dataId) {
        recover(customObjectApiName, dataId);
    }

    private FxiaokeCreateFieldValidator requireCreateFieldValidator() {
        if (createFieldValidator == null) {
            throw new IllegalStateException("FxiaokeCreateFieldValidator is not available");
        }
        return createFieldValidator;
    }

    private FxiaokeMutationFieldValidator requireMutationFieldValidator() {
        if (mutationFieldValidator == null) {
            throw new IllegalStateException("FxiaokeMutationFieldValidator is not available");
        }
        return mutationFieldValidator;
    }
}
