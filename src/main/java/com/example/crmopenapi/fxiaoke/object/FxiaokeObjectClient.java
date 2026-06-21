package com.example.crmopenapi.fxiaoke.object;

import java.util.Collection;

public interface FxiaokeObjectClient<T> {

    FxiaokeObjectRef objectRef();

    FxiaokeObjectWriteResult add(FxiaokeObjectAddRequest<T> request);

    FxiaokeObjectWriteResult update(FxiaokeObjectUpdateRequest<T> request);

    T get(String dataId, boolean includeNull);

    FxiaokeQueryResult query(FxiaokeObjectQueryRequest request);

    void invalid(String dataId);

    void recover(String dataId);

    void delete(String dataId);

    void changeOwner(Collection<FxiaokeOwnerChange> changes);
}
