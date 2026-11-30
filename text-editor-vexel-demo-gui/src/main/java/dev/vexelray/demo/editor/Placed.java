package dev.vexelray.demo.editor;

import sibarum.atchung.Topic;

import java.nio.file.Path;

/**
 * What an undo or redo of a {@link Placing} asks of the {@link View}: {@code root} shown, and Open up or not, as the
 * person left them, without the history taking it in again.
 */
record Placed(Path root, boolean open) {

    static final Topic<Placed> PLACED = Topic.edge(Placed.class);
}
