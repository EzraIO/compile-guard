package io.github.ezraio.compileguard.spi;

import java.util.Collection;

/** Service-loaded collection of related CompileGuard rules. */
public interface RulePack {
    RulePackDescriptor descriptor();

    Collection<? extends Rule> rules();
}
