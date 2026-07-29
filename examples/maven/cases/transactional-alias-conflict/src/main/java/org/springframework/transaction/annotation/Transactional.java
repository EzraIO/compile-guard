package org.springframework.transaction.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Transactional {
    String value() default "";
    String transactionManager() default "";
    int timeout() default -1;
    String timeoutString() default "";
}
