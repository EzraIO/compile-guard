package io.github.ezraio.compileguard.spi;

/** Receives buffered findings. Implementations must not retain round-scoped compiler objects. */
public interface FindingSink {
    void report(Finding finding);
}
