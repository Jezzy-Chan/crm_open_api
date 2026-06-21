package com.example.crmopenapi.fxiaoke.object;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;

public class FxiaokeObjectTemplate<T> implements FxiaokeObjectClient<T> {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeObjectTemplate.class);

    private final FxiaokeObjectRef objectRef;
    private final FxiaokeObjectGateway objectGateway;
    private final FxiaokeObjectCodec<T> codec;

    public FxiaokeObjectTemplate(FxiaokeObjectRef objectRef,
                                 FxiaokeObjectGateway objectGateway,
                                 FxiaokeObjectCodec<T> codec) {
        this.objectRef = objectRef;
        this.objectGateway = objectGateway;
        this.codec = codec;
    }

    @Override
    public FxiaokeObjectRef objectRef() {
        return objectRef;
    }

    @Override
    public FxiaokeObjectWriteResult add(FxiaokeObjectAddRequest<T> request) {
        log.debug("fxiaoke typed object add objectFamily={} objectApiName={}",
                objectRef.family(), objectRef.apiName());
        return objectGateway.create(objectRef, codec.toMutation(request.body()), request.options());
    }

    @Override
    public FxiaokeObjectWriteResult update(FxiaokeObjectUpdateRequest<T> request) {
        log.debug("fxiaoke typed object update objectFamily={} objectApiName={} dataId={}",
                objectRef.family(), objectRef.apiName(), request.dataId());
        return objectGateway.update(objectRef, request.dataId(), codec.toMutation(request.body()), request.options());
    }

    @Override
    public T get(String dataId, boolean includeNull) {
        return codec.fromDetail(objectGateway.getDetail(objectRef, dataId, includeNull));
    }

    @Override
    public FxiaokeQueryResult query(FxiaokeObjectQueryRequest request) {
        FxiaokeObjectQueryRequest safeRequest = request == null ? FxiaokeObjectQueryRequest.firstPage(100) : request;
        return objectGateway.queryList(
                objectRef,
                safeRequest.queryInfo(),
                safeRequest.includeNull(),
                safeRequest.findExplicitTotalNum(),
                safeRequest.includeDetails());
    }

    @Override
    public void invalid(String dataId) {
        objectGateway.invalidate(objectRef, dataId);
    }

    @Override
    public void recover(String dataId) {
        objectGateway.recover(objectRef, dataId);
    }

    @Override
    public void delete(String dataId) {
        objectGateway.delete(objectRef, dataId);
    }

    @Override
    public void changeOwner(Collection<FxiaokeOwnerChange> changes) {
        objectGateway.changeOwner(objectRef, changes);
    }
}
