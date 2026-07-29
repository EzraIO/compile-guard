package demo;

import org.springframework.scheduling.annotation.Async;

final class InvalidAsyncReturnType {
    @Async
    String unsupported() {
        return "not-a-future";
    }
}
