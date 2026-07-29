package io.github.ezraio.compileguard.engine;

import javax.lang.model.element.Element;

final class CoreDiagnostic {
    final String code;
    final String message;
    final Element element;

    CoreDiagnostic(String code, String message, Element element) {
        this.code = code;
        this.message = message;
        this.element = element;
    }

    String formattedMessage() {
        return "[" + code + "] " + message;
    }
}
