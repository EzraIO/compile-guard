package demo;

import org.springframework.scheduling.annotation.Async;

final class WarningMode {
    @Async
    String invalidDuringRollout() {
        return "warning";
    }
}
