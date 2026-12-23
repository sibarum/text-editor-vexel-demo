package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Messages;
import dev.vexelray.demo.editor.core.Messages.NewFileAsked;
import dev.vexelray.demo.editor.core.Messages.OpenProject;
import dev.vexelray.demo.editor.core.Messages.ToolsChosen;
import dev.vexelray.demo.editor.core.Messages.ToolsFound;
import dev.vexelray.demo.editor.core.Messages.ToolsKept;
import dev.vexelray.runtime.api.Subscribe;
import dev.vexelray.framework.core.PickFile;
import dev.vexelray.framework.core.Picked;
import dev.vexelray.framework.core.WindowCommand;
import sibarum.atchung.Sender;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/**
 * Welcome's view: the editor's {@link Messages.Welcome} shown, and the folder the person opens told back as
 * {@link OpenProject}. It decides nothing: which of the session comes back, and what closing Welcome means, are the
 * editor's.
 *
 * <p>Run with is the view's and its jobs', as the navigator's tree is with {@code ListFolder}: {@code FindTools}
 * says what there is when Welcome comes up and when Look again is pressed, and {@code KeepTools} keeps a choice as it is
 * made ({@link WelcomeFlows}).
 */
@dev.vexelray.runtime.api.View
public final class WelcomeView {

    /** The folder picker's question for Open folder…: the framework answers with the same id. */
    static final long PICK = 0x3e1c_f01dL;

    private final Welcome welcome;
    private final Sender<OpenProject> open;
    private final Sender<WindowCommand> windows;
    private final Sender<NewFileAsked> newFile;
    private final Sender<PickFile> pick;
    /** Whether the picker is up. Welcome still takes presses behind it, and a second would queue a second picker. */
    private boolean picking;

    public WelcomeView(Welcome welcome, Sender<OpenProject> open, Sender<WindowCommand> windows,
                       Sender<NewFileAsked> newFile, Sender<PickFile> pick) {
        this.pick = pick;
        this.newFile = newFile;
        this.welcome = welcome;
        this.open = open;
        this.windows = windows;
    }

    /** The folders to offer: the window comes up with them. */
    void welcome(Messages.Welcome m) {
        welcome.show(m.recent());
        windows.send(WindowCommand.show(Welcome.KEY));
    }

    /** The repositories found so far, as the editor lists them, and how the looking goes. */
    @Subscribe
    public void repos(Messages.Repos m) {
        welcome.repos(m.repositories(), m.note());
    }

    /** The Java runtimes and Mavens on this machine, and the ones chosen. */
    void tools(ToolsFound m) {
        welcome.tools(m);
    }

    /** The Java runtime and the Maven chosen now, to be kept. */
    ToolsChosen chosen() {
        return welcome.chosen();
    }

    /** The choice kept, or why not. */
    void kept(ToolsKept m) {
        welcome.kept(m.problem());
    }

    /** A new, empty file in the main window, and Welcome hidden, as when a folder is opened. */
    void newFile() {
        newFile.send(new NewFileAsked());
        windows.send(WindowCommand.hide(Welcome.KEY));
    }

    /** Open folder…: the system's folder picker, wherever it likes to start, unless it is up already. */
    void browse() {
        if (!picking) {
            picking = true;
            pick.send(PickFile.folder(PICK, ""));
        }
    }

    /** The folder picked, opened as one of the lists' is; cancelled, Welcome stays as it was. */
    @Subscribe
    public void picked(Picked m) {
        if (m.id() != PICK) {
            return;   // an untitled file's Save dialog: the editor's
        }
        picking = false;
        if (m.isCancelled()) {
            return;
        }
        try {
            open(Path.of(m.path()).toAbsolutePath());
        } catch (InvalidPathException e) {
            // Not a path this platform can hold: nothing to open.
        }
    }

    /**
     * Enter or a double-click: that folder, in the main window. Welcome is hidden rather than closed, since a closed
     * Welcome is a quit while nothing is chosen.
     */
    void open(Path folder) {
        open.send(new OpenProject(folder));
        windows.send(WindowCommand.hide(Welcome.KEY));
    }
}
