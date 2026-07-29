package demo;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;

final class ValidContracts {
    @Async
    void fireAndForget() {
    }

    @Async
    Future<String> future() {
        return null;
    }

    @Async
    CompletableFuture<String> completable() {
        return null;
    }

    @Transactional(value = "ordersTx", transactionManager = "ordersTx")
    void aliasesAgree() {
    }

    @Transactional(timeoutString = "${tx.timeout}")
    void timeoutStringOnly() {
    }
}
