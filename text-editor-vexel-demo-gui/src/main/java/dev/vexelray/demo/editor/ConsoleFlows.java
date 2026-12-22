package dev.vexelray.demo.editor;

import dev.sibarum.suite.tty.TerminalScreen;
import dev.vexelray.gui.widget.Tabs;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

/** What is done in the console, each a flow told to the {@link ConsoleView}, as {@link DocumentFlows}' are. */
@Flows
final class ConsoleFlows {

    /** The bar of runs. */
    static final String TABS = "console.runs";
    /** Every run's terminal, the run's id after. */
    static final String TERMINALS = "console.run.*";

    private ConsoleFlows() {
    }

    /** <b>A key typed into a run</b>, or the terminal's own answer. Each is sent, in order. */
    static Flow typing() {
        return Flow.on(TerminalScreen.Sent.class, TERMINALS)
                .then(TerminalScreen.Sent.class, Flow.tell(ConsoleView.class, ConsoleFlows::sent))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A run's terminal laid out at a new size</b>: only the newest matters, for each terminal apart. */
    static Flow fitting() {
        return Flow.on(TerminalScreen.Fitted.class, TERMINALS).keyedByAddress()
                .then(TerminalScreen.Fitted.class, Flow.tell(ConsoleView.class, ConsoleFlows::fitted))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>A run's menu</b>: Stop, Run again, Copy output, Close. */
    static Flow menu() {
        return Flow.on(Tabs.Chosen.class, TABS)
                .then(Tabs.Chosen.class, Flow.tell(ConsoleView.class, ConsoleFlows::chosen))
                .retrigger(Retrigger.MANY);
    }

    static void sent(ConsoleView view, TerminalScreen.Sent m) {
        view.sent(m);
    }

    static void fitted(ConsoleView view, TerminalScreen.Fitted m) {
        view.fitted(m);
    }

    static void chosen(ConsoleView view, Tabs.Chosen m) {
        if (m.item() instanceof Integer tab) {
            view.chosen(m.action(), tab);
        }
    }
}
