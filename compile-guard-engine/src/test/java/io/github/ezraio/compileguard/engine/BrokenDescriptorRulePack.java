package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import io.github.ezraio.compileguard.spi.RulePack;
import io.github.ezraio.compileguard.spi.RulePackDescriptor;
import java.util.Collection;
import java.util.Collections;

/** Test-only ServiceLoader provider that verifies broken pack metadata fails closed. */
public final class BrokenDescriptorRulePack implements RulePack {
    @Override
    public RulePackDescriptor descriptor() {
        return new RulePackDescriptor("broken", "Broken test pack");
    }

    @Override
    public Collection<? extends Rule> rules() {
        return Collections.<Rule>singletonList(new BrokenRule());
    }

    private static final class BrokenRule implements Rule {
        @Override
        public RuleDescriptor descriptor() {
            throw new NoClassDefFoundError("missing optional type");
        }

        @Override
        public void analyze(RoundContext round, RuleContext context, FindingSink findings) {
        }
    }
}
