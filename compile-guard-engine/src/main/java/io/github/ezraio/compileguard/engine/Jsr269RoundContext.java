package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.RoundContext;
import java.util.Collections;
import java.util.List;
import javax.lang.model.element.Element;

final class Jsr269RoundContext implements RoundContext {
    private final int roundNumber;
    private final boolean processingOver;
    private final boolean errorRaised;
    private final List<? extends Element> rootElements;

    Jsr269RoundContext(
            int roundNumber,
            boolean processingOver,
            boolean errorRaised,
            List<? extends Element> rootElements) {
        this.roundNumber = roundNumber;
        this.processingOver = processingOver;
        this.errorRaised = errorRaised;
        this.rootElements = Collections.unmodifiableList(rootElements);
    }

    @Override
    public int getRoundNumber() {
        return roundNumber;
    }

    @Override
    public boolean isProcessingOver() {
        return processingOver;
    }

    @Override
    public boolean isErrorRaised() {
        return errorRaised;
    }

    @Override
    public List<? extends Element> getRootElements() {
        return rootElements;
    }
}
