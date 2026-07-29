package io.github.ezraio.compileguard.rules.spring;

final class SpringAnnotationNames {
    static final String TRANSACTIONAL =
            "org.springframework.transaction.annotation.Transactional";
    static final String ASYNC = "org.springframework.scheduling.annotation.Async";
    static final String CONFIGURATION =
            "org.springframework.context.annotation.Configuration";

    private SpringAnnotationNames() {
    }
}
