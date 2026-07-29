package io.github.ezraio.compileguard.spi;

/** Validation shared by stable rule-pack IDs and diagnostic codes. */
final class RuleIdentifier {
    private RuleIdentifier() {
    }

    static String require(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        if ("all".equals(value)) {
            throw new IllegalArgumentException(name + " must not be 'all'; that selector is reserved.");
        }
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == ',' || Character.isWhitespace(character)) {
                throw new IllegalArgumentException(
                        name + " must not contain commas or whitespace.");
            }
        }
        return value;
    }
}
