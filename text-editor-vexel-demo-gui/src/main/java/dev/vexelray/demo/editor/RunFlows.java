package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Messages.RunChecked;
import dev.vexelray.demo.editor.core.Messages.RunTyped;
import dev.vexelray.demo.editor.core.TypeRun;
import dev.vexelray.gui.widget.Button;
import dev.vexelray.gui.widget.TextField;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

/** What is done in Run…, a flow told to the {@link RunView}, as {@link DocumentFlows}' are. */
@Flows
final class RunFlows {

    static final String GO = "run.go";
    static final String COMMAND = "run.command";
    static final String DIR = "run.dir";

    private RunFlows() {
    }

    /**
     * <b>Run</b>, by the button or by Enter in the command or the folder: what the fields say is read,
     * {@link TypeRun} checks it, and it is run or its problem shown.
     */
    static Flow running() {
        return Flow.on(Button.Pressed.class, GO)
                .orOn(TextField.Submitted.class, COMMAND)
                .orOn(TextField.Submitted.class, DIR)
                .then(Button.Pressed.class, Flow.read(RunView.class, RunFlows::pressed))
                .or(TextField.Submitted.class, Flow.read(RunView.class, RunFlows::entered))
                .then(RunTyped.class, Flow.work(TypeRun.class)).forever()
                .then(RunChecked.class, Flow.tell(RunView.class, RunFlows::checked))
                .retrigger(Retrigger.MANY);
    }

    static RunTyped pressed(RunView view, Button.Pressed m) {
        return view.typed();
    }

    static RunTyped entered(RunView view, TextField.Submitted m) {
        return view.typed();
    }

    static void checked(RunView view, RunChecked m) {
        view.checked(m);
    }
}
