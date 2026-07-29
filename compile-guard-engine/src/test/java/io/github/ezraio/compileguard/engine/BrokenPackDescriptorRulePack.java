package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.RulePack;
import io.github.ezraio.compileguard.spi.RulePackDescriptor;
import java.util.Collection;

/** Test-only provider that verifies a pack descriptor linkage failure is contained. */
public final class BrokenPackDescriptorRulePack implements RulePack {
    @Override
    public RulePackDescriptor descriptor() {
        throw new NoClassDefFoundError("missing optional pack dependency");
    }

    @Override
    public Collection<? extends io.github.ezraio.compileguard.spi.Rule> rules() {
        throw new AssertionError("rules() must not be called after descriptor failure.");
    }
}
