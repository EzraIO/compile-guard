package io.github.ezraio.compileguard.spi;

/** Stable, user-visible metadata for one rule. */
public final class RuleDescriptor {
    private final String code;
    private final String title;
    private final DiagnosticSeverity defaultSeverity;

    public RuleDescriptor(String code, String title, DiagnosticSeverity defaultSeverity) {
        this.code = RuleIdentifier.require(code, "code");
        this.title = requireText(title, "title");
        if (defaultSeverity == null) {
            throw new IllegalArgumentException("defaultSeverity must not be null.");
        }
        this.defaultSeverity = defaultSeverity;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public DiagnosticSeverity getDefaultSeverity() {
        return defaultSeverity;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return value;
    }
}
