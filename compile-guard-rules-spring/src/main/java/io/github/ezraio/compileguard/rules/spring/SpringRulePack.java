package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RulePack;
import io.github.ezraio.compileguard.spi.RulePackDescriptor;
import java.util.Arrays;
import java.util.Collection;

/** The first production CompileGuard rule pack. */
public final class SpringRulePack implements RulePack {
    private static final RulePackDescriptor DESCRIPTOR =
            new RulePackDescriptor("spring", "Spring annotation contracts");

    @Override
    public RulePackDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Collection<? extends Rule> rules() {
        return Arrays.<Rule>asList(
                new TransactionalAttributeRule(),
                new AsyncReturnTypeRule(),
                new AsyncConfigurationRule());
    }
}
