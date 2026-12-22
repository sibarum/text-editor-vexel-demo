package dev.vexelray.demo.editor;

import dev.vexelray.gui.widget.Tabs;
import dev.vexelray.gui.widget.TextField;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

/**
 * What the person does in the documents and by command, each a flow told to the {@link View} in the frame it happened:
 * each starts on its widget by its address, so the view never asks which widget a message is about. What the view then
 * asks of a job is {@link Requests}', and what it asks of the editor is the editor's.
 *
 * <p>What a widget says it <i>is</i> (a tab in front, a document's text, its caret) is a state, so only the latest
 * matters and a newer one cuts the run of the one before ({@link Retrigger#RESTART}), for each document apart. What the
 * person asked for (a menu's line, a chord) is each its own run ({@link Retrigger#MANY}).
 */
@Flows
final class DocumentFlows {

    /** The bar of tabs. */
    static final String TABS = "main.documents";
    /** Every document's field, its tab's id after. */
    static final String BUFFERS = "main.buffer.*";

    private DocumentFlows() {
    }

    /** <b>A chord, or a menu's line</b> that names a command. */
    static Flow commanding() {
        return Flow.on(Intent.class)
                .then(Intent.class, Flow.tell(View.class, DocumentFlows::command))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A tab comes to the front</b>. */
    static Flow fronting() {
        return Flow.on(Tabs.Selected.class, TABS)
                .then(Tabs.Selected.class, Flow.tell(View.class, DocumentFlows::front))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>A tab's menu</b>. */
    static Flow tabMenu() {
        return Flow.on(Tabs.Chosen.class, TABS)
                .then(Tabs.Chosen.class, Flow.tell(View.class, DocumentFlows::chosen))
                .retrigger(Retrigger.MANY);
    }

    /** <b>Typing in a document</b>. */
    static Flow typing() {
        return Flow.on(TextField.Changed.class, BUFFERS).keyedByAddress()
                .then(TextField.Changed.class, Flow.tell(View.class, DocumentFlows::typed))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>The caret moves in a document</b>. */
    static Flow moving() {
        return Flow.on(TextField.Caret.class, BUFFERS).keyedByAddress()
                .then(TextField.Caret.class, Flow.tell(View.class, DocumentFlows::moved))
                .retrigger(Retrigger.RESTART);
    }

    // ------------------------------------------------------------------ the steps, on the view

    static void command(View view, Intent m) {
        m.command().on(view);
    }

    static void front(View view, Tabs.Selected m) {
        view.tabFronted(m.index());
    }

    static void chosen(View view, Tabs.Chosen m) {
        if (m.item() instanceof Integer tab) {
            view.tabChosen(m.action(), tab);
        }
    }

    static void typed(View view, TextField.Changed m) {
        view.typed(m);
    }

    static void moved(View view, TextField.Caret m) {
        view.caretMoved(m);
    }
}
