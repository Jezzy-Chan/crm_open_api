package com.example.crmopenapi.fxiaoke.object;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Component
public class FxiaokePresetObjectClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokePresetObjectClient.class);

    private final FxiaokeObjectGateway objectGateway;
    private final FxiaokeCreateFieldValidator createFieldValidator;
    private final FxiaokeMutationFieldValidator mutationFieldValidator;

    public FxiaokePresetObjectClient(FxiaokeObjectGateway objectGateway) {
        this(objectGateway, (FxiaokeCreateFieldValidator) null, (FxiaokeMutationFieldValidator) null);
    }

    @Autowired
    public FxiaokePresetObjectClient(FxiaokeObjectGateway objectGateway,
                                     ObjectProvider<FxiaokeCreateFieldValidator> createFieldValidator,
                                     ObjectProvider<FxiaokeMutationFieldValidator> mutationFieldValidator) {
        this(objectGateway, createFieldValidator.getIfAvailable(), mutationFieldValidator.getIfAvailable());
    }

    private FxiaokePresetObjectClient(FxiaokeObjectGateway objectGateway,
                                      FxiaokeCreateFieldValidator createFieldValidator,
                                      FxiaokeMutationFieldValidator mutationFieldValidator) {
        this.objectGateway = objectGateway;
        this.createFieldValidator = createFieldValidator;
        this.mutationFieldValidator = mutationFieldValidator;
    }

    public String createProduct(FxiaokeProductCreateCommand command) {
        return create(FxiaokePresetObjectApiName.PRODUCT, command.toMutation(), command.options()).dataId();
    }

    public void updateProduct(String dataId, Map<String, Object> fields, FxiaokeUpdateOptions options) {
        update(FxiaokePresetObjectApiName.PRODUCT, dataId, FxiaokeObjectMutation.of(fields), options);
    }

    public FxiaokeObjectWriteResult create(FxiaokePresetObjectApiName objectApiName,
                                           Map<String, Object> fields,
                                           FxiaokeCreateOptions options) {
        return create(objectApiName, FxiaokeObjectMutation.of(fields), options);
    }

    public FxiaokeObjectWriteResult create(FxiaokePresetObjectApiName objectApiName,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeCreateOptions options) {
        return objectGateway.create(FxiaokeObjectRef.preset(objectApiName), mutation, options);
    }

    public FxiaokeCreateFieldValidationResult validateCreate(FxiaokePresetObjectApiName objectApiName,
                                                             FxiaokeObjectMutation mutation) {
        return requireCreateFieldValidator()
                .validate(FxiaokeObjectRef.preset(objectApiName), mutation);
    }

    public FxiaokeObjectWriteResult createValidated(FxiaokePresetObjectApiName objectApiName,
                                                    FxiaokeObjectMutation mutation,
                                                    FxiaokeCreateOptions options) {
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(objectApiName);
        requireMutationFieldValidator().validateCreateOrThrow(objectRef, mutation);
        return objectGateway.create(objectRef, mutation, options);
    }

    public FxiaokeMutationFieldValidationResult validateCreateFields(FxiaokePresetObjectApiName objectApiName,
                                                                     FxiaokeObjectMutation mutation) {
        return requireMutationFieldValidator()
                .validateCreate(FxiaokeObjectRef.preset(objectApiName), mutation);
    }

    public void update(FxiaokePresetObjectApiName objectApiName,
                       String dataId,
                       Map<String, Object> fields,
                       FxiaokeUpdateOptions options) {
        update(objectApiName, dataId, FxiaokeObjectMutation.of(fields), options);
    }

    public FxiaokeObjectWriteResult update(FxiaokePresetObjectApiName objectApiName,
                                           String dataId,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeUpdateOptions options) {
        return objectGateway.update(FxiaokeObjectRef.preset(objectApiName), dataId, mutation, options);
    }

    public FxiaokeMutationFieldValidationResult validateUpdateFields(FxiaokePresetObjectApiName objectApiName,
                                                                     FxiaokeObjectMutation mutation) {
        return requireMutationFieldValidator()
                .validateUpdate(FxiaokeObjectRef.preset(objectApiName), mutation);
    }

    public FxiaokeObjectWriteResult updateValidated(FxiaokePresetObjectApiName objectApiName,
                                                    String dataId,
                                                    FxiaokeObjectMutation mutation,
                                                    FxiaokeUpdateOptions options) {
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(objectApiName);
        requireMutationFieldValidator().validateUpdateOrThrow(objectRef, mutation);
        return objectGateway.update(objectRef, dataId, mutation, options);
    }

    public Map<String, Object> get(FxiaokePresetObjectApiName objectApiName,
                                   String dataId,
                                   boolean includeNull) {
        return objectGateway.getDetail(FxiaokeObjectRef.preset(objectApiName), dataId, includeNull);
    }

    public FxiaokeQueryResult query(FxiaokePresetObjectApiName objectApiName,
                                    FxiaokeSearchQueryInfo queryInfo,
                                    boolean includeNull,
                                    boolean findExplicitTotalNum) {
        return objectGateway.queryList(
                FxiaokeObjectRef.preset(objectApiName),
                queryInfo,
                includeNull,
                findExplicitTotalNum,
                true);
    }

    public FxiaokeQueryResult queryWithoutDetails(FxiaokePresetObjectApiName objectApiName,
                                                  FxiaokeSearchQueryInfo queryInfo,
                                                  boolean includeNull,
                                                  boolean findExplicitTotalNum) {
        return objectGateway.queryList(
                FxiaokeObjectRef.preset(objectApiName),
                queryInfo,
                includeNull,
                findExplicitTotalNum,
                false);
    }

    public void invalidate(FxiaokePresetObjectApiName objectApiName, String dataId) {
        objectGateway.invalidate(FxiaokeObjectRef.preset(objectApiName), dataId);
    }

    public void delete(FxiaokePresetObjectApiName objectApiName, String dataId) {
        objectGateway.delete(FxiaokeObjectRef.preset(objectApiName), dataId);
    }

    public void delete(FxiaokePresetObjectApiName objectApiName, Collection<String> dataIds) {
        objectGateway.delete(FxiaokeObjectRef.preset(objectApiName), dataIds);
    }

    public void recover(FxiaokePresetObjectApiName objectApiName, String dataId) {
        objectGateway.recover(FxiaokeObjectRef.preset(objectApiName), dataId);
    }

    public void recover(FxiaokePresetObjectApiName objectApiName, Collection<String> dataIds) {
        objectGateway.recover(FxiaokeObjectRef.preset(objectApiName), dataIds);
    }

    public void restore(FxiaokePresetObjectApiName objectApiName, String dataId) {
        recover(objectApiName, dataId);
    }

    public void changeOwner(FxiaokePresetObjectApiName objectApiName, Collection<FxiaokeOwnerChange> changes) {
        objectGateway.changeOwner(FxiaokeObjectRef.preset(objectApiName), changes);
    }

    public void changeOwner(FxiaokePresetObjectApiName objectApiName, String dataId, String ownerId) {
        changeOwner(objectApiName, List.of(new FxiaokeOwnerChange(dataId, ownerId)));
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
