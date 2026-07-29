package io.github.ezraio.compileguard.spi;

/** Stable metadata used to identify one independently distributed rule pack. */
public final class RulePackDescriptor {
    private final String id;
    private final String displayName;

    public RulePackDescriptor(String id, String displayName) {
        this.id = RuleIdentifier.require(id, "id");
        this.displayName = requireText(displayName, "displayName");
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return value;
    }
}
