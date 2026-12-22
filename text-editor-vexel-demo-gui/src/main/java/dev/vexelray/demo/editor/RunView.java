package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Messages.RunChecked;
import dev.vexelray.demo.editor.core.Messages.RunThis;
import dev.vexelray.demo.editor.core.Messages.RunTyped;
import dev.vexelray.demo.editor.core.Messages.ShowFolder;
import dev.vexelray.runtime.api.Subscribe;
import dev.vexelray.framework.core.WindowCommand;
import dev.vexelray.framework.core.WindowOpened;
import dev.vexelray.gui.core.input.ClaimScope;
import dev.vexelray.gui.core.input.Shortcut;
import sibarum.atchung.Sender;
import sibarum.tactroller.api.Key;

/**
 * Run…'s view: Run (the button, or Enter in the command or the folder) has what was typed checked ({@link RunFlows}); a good
 * answer is run, as a line of the Run menu is, and the window goes; a problem stays in the window. Escape closes it.
 */
@dev.vexelray.runtime.api.View
public final class RunView {

    private final RunDialog dialog;
    private final Sender<RunThis> run;
    private final Sender<WindowCommand> windows;

    public RunView(RunDialog dialog, Sender<RunThis> run, Sender<WindowCommand> windows) {
        this.dialog = dialog;
        this.run = run;
        this.windows = windows;
        // Escape closes it while it is up: a claim of the dialog's own, not a command the person rebinds.
        dialog.gui().claim(dialog.gui().root(), Shortcut.of(Key.ESCAPE), ClaimScope.VISIBLE, windows,
                WindowCommand.close(RunDialog.KEY));
    }

    /** The window came up: the keyboard to the command. */
    @Subscribe
    public void opened(WindowOpened m) {
        if (m.window().equals(RunDialog.KEY)) {
            dialog.focus();
        }
    }

    /** Run was asked for: the last problem goes, and what the fields say is what is checked. */
    RunTyped typed() {
        dialog.problem("");
        return dialog.typed();
    }

    /** What was typed, checked: run it and put the window away, or say why not. */
    void checked(RunChecked m) {
        if (m.offer().isEmpty()) {
            dialog.problem(m.problem());
            return;
        }
        run.send(new RunThis(m.offer().get()));
        windows.send(WindowCommand.close(RunDialog.KEY));
    }

    /** A folder shown in the main window: where Run… starts from while it has no folder of its own. */
    @Subscribe
    public void folder(ShowFolder m) {
        dialog.folderShown(m.path());
    }
}
