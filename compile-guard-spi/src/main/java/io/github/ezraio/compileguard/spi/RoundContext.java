package io.github.ezraio.compileguard.spi;

import java.util.List;
import javax.lang.model.element.Element;

/** Immutable snapshot of one annotation-processing round. */
public interface RoundContext {
    int getRoundNumber();

    boolean isProcessingOver();

    boolean isErrorRaised();

    /** Source roots sorted by a stable compiler-element key. */
    List<? extends Element> getRootElements();
}
