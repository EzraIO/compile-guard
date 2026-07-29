package io.github.ezraio.compileguard.spi;

/** A deterministic JSR 269 rule executed once for every non-terminal round. */
public interface Rule {
    RuleDescriptor descriptor();

    void analyze(RoundContext round, RuleContext context, FindingSink findings);
}
