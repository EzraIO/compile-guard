package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleDescriptor;

final class RegisteredRule {
    final String packId;
    final Rule rule;
    final RuleDescriptor descriptor;
    final String code;

    RegisteredRule(String packId, Rule rule, RuleDescriptor descriptor) {
        this.packId = packId;
        this.rule = rule;
        this.descriptor = descriptor;
        this.code = descriptor.getCode();
    }
}
