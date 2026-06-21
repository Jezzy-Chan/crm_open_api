package com.example.crmopenapi.fxiaoke.logging;

import com.example.crmopenapi.logging.OperationLoggingAspect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.stereotype.Service;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class OperationLoggingAspectTest {

    @Test
    void operationAspectLogsBeginAndEndWithoutArguments(CapturedOutput output) {
        SampleService proxy = proxy(new SampleService());

        List<String> result = proxy.find("apiKey=very-secret-value");

        assertThat(result).containsExactly("ok");
        assertThat(output)
                .contains("event=operation.begin")
                .contains("event=operation.end")
                .contains("category=service")
                .contains("component=SampleService")
                .contains("method=find")
                .contains("result=List")
                .doesNotContain("very-secret-value");
    }

    @Test
    void operationAspectLogsSanitizedErrors(CapturedOutput output) {
        SampleService proxy = proxy(new SampleService());

        assertThatThrownBy(proxy::fail)
                .isInstanceOf(IllegalStateException.class);

        assertThat(output)
                .contains("event=operation.error")
                .contains("errorType=IllegalStateException")
                .contains("token=<redacted>")
                .doesNotContain("1234567890abcdef1234567890abcdef");
    }

    private SampleService proxy(SampleService target) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new OperationLoggingAspect());
        return factory.getProxy();
    }

    @Service
    public static class SampleService {

        public List<String> find(String ignoredSecret) {
            return List.of("ok");
        }

        public void fail() {
            throw new IllegalStateException("token=1234567890abcdef1234567890abcdef");
        }
    }
}
