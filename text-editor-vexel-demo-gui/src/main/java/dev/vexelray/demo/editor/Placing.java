package dev.vexelray.demo.editor;

import dev.vexelray.gui.core.edit.Change;
import sibarum.atchung.Sender;

import java.nio.file.Path;

/**
 * A swap of the folder shown, or Open put up or taken away, in the window's history: applied, it asks the {@link View}
 * to put back the folder and the place it records ({@link Placed}), and returns the change that goes forward again. The
 * history's ruled pattern, as {@link Moving}'s: a change sends a message, and the view, hearing it, does what a person
 * would, without recording it again. Without it, a swap would leave every entry before it undoing in a project no
 * longer in view, with no way back to the one it was made in.
 *
 * @param root where applying this goes back to
 * @param open whether Open is up there
 * @param from where the window is when this is applied: what the change it returns goes back to
 * @param wasOpen whether Open is up there
 */
record Placing(Path root, boolean open, Path from, boolean wasOpen, Sender<Placed> placed) implements Change {

    @Override
    public Change apply() {
        placed.send(new Placed(root, open));
        return new Placing(from, wasOpen, root, open, placed);
    }
}
