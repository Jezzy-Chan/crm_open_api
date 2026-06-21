package com.example.crmopenapi.fxiaoke.perf;

import com.example.crmopenapi.fxiaoke.async.FxiaokeAsyncEvent;
import com.example.crmopenapi.fxiaoke.async.FxiaokeEventType;
import com.example.crmopenapi.fxiaoke.object.FxiaokeCreateOptions;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectMutation;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectPayloadFactory;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class FxiaokeLocalPressureTest {

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void payloadFactoryHandlesHighFrequencyLocalConstruction() {
        int iterations = 20_000;

        for (int i = 0; i < iterations; i++) {
            Map<String, Object> request = FxiaokeObjectPayloadFactory.create(
                    "Customer__c",
                    FxiaokeObjectMutation.of(Map.of("name", "customer-" + i, "Field_score", i)),
                    FxiaokeCreateOptions.defaults());
            assertThat(request).containsKey("data");
        }
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void asyncEventCreationIsSafeUnderConcurrentLoad() throws Exception {
        int workers = 8;
        int perWorker = 2_000;
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int worker = 0; worker < workers; worker++) {
            int workerId = worker;
            tasks.add(() -> {
                FxiaokeTenantContext.setTenantKey("tenant-" + workerId);
                try {
                    int count = 0;
                    for (int i = 0; i < perWorker; i++) {
                        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.of(
                                "trace-" + workerId + "-" + i,
                                FxiaokeEventType.CREATE_PRODUCT,
                                Map.of("name", "p-" + i, "code", "c-" + i));
                        if (event.eventId() != null && event.tenantKey().equals("tenant-" + workerId)) {
                            count++;
                        }
                    }
                    return count;
                } finally {
                    FxiaokeTenantContext.clear();
                }
            });
        }

        int total = 0;
        for (var future : executor.invokeAll(tasks)) {
            total += future.get();
        }
        executor.shutdown();

        assertThat(total).isEqualTo(workers * perWorker);
    }
}
