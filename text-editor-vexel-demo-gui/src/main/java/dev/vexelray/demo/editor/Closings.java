package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Editor;
import dev.vexelray.demo.editor.core.Editor.Cancelled;
import dev.vexelray.demo.editor.core.Editor.Confirmed;
import dev.vexelray.demo.editor.core.Editor.Declined;
import dev.vexelray.demo.editor.core.Editor.Failed;
import dev.vexelray.demo.editor.core.Editor.Ready;
import dev.vexelray.demo.editor.core.Editor.State;
import dev.vexelray.demo.editor.core.Editor.Unsaved;
import dev.vexelray.demo.editor.core.Messages.Close;
import dev.vexelray.demo.editor.core.Messages.RunThis;
import dev.vexelray.framework.core.CloseRequested;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;
import sibarum.atchung.TimedOut;

/**
 * The editor's decisions that wait, each a flow on the editor's ledger (runtime flows plan F6): every step is one of
 * {@link Editor}'s, {@code (state, what came before, out) -> state}, run where the editor runs, one at a time with the
 * rest of what it does. The generated wiring declares them on the ledger's builder before it hands the builder to the
 * editor. What a step goes on with it says through its {@code out}, and the next link takes it by type.
 *
 * <p>A step that waits holds its run, and a step of the editor's own resumes it: the person's answer
 * ({@code Editor.answered}), a save landing or failing ({@code Editor.written}). Those stay the editor's, since what
 * they wait for is a question the run asked and saves it started, which a flow has no words for yet.
 *
 * <p>Each flow is {@code MANY}: two closes, or two runs, are two runs. Nothing about one cuts another, and each keeps
 * what it waits on under its own run's id.
 */
@Flows
public final class Closings {

    /** What the framework asks {@link #quitting} by before a window closes, as it asks a part by its name. */
    static final String QUIT = "editor.quit";

    private Closings() {
    }

    /**
     * Close these tabs: at once if nothing is unsaved; else ask, then save, discard or stop on the answer, then close,
     * or stop if a save did not land in time.
     */
    static Flow closeTabs() {
        return Flow.on(Close.class)
                .then(Close.class, Flow.step(State.class, Editor::closeAsked))
                .then(Unsaved.class, Flow.step(State.class, Editor::ask))
                .then(Confirmed.class, Flow.step(State.class, Editor::saveThem))
                .or(Declined.class, Flow.step(State.class, Editor::discard))
                .or(Cancelled.class, Flow.step(State.class, Editor::stop))
                .then(Ready.class, Flow.step(State.class, Editor::finish))
                .or(Failed.class, Flow.step(State.class, Editor::stop))
                .or(TimedOut.class, Flow.step(State.class, Editor::late))
                .retrigger(Retrigger.MANY);
    }

    /**
     * Quit: the framework's question before a window closes, asked of this flow by {@link #QUIT}. It is the same run as
     * {@link #closeTabs} with another way in: the first step lets any window but the main one close at once, and the
     * last answers the framework where a close of tabs closes them; every way through answers exactly once. The gate
     * asks one window's close at a time, so {@code MANY}.
     */
    static Flow quitting() {
        return Flow.on(CloseRequested.class, QUIT)
                .then(CloseRequested.class, Flow.step(State.class, Editor::quitAsked))
                .then(Unsaved.class, Flow.step(State.class, Editor::ask))
                .then(Confirmed.class, Flow.step(State.class, Editor::saveThem))
                .or(Declined.class, Flow.step(State.class, Editor::discard))
                .or(Cancelled.class, Flow.step(State.class, Editor::stop))
                .then(Ready.class, Flow.step(State.class, Editor::finish))
                .or(Failed.class, Flow.step(State.class, Editor::stop))
                .or(TimedOut.class, Flow.step(State.class, Editor::late))
                .retrigger(Retrigger.MANY);
    }

    /** Run what was chosen: save every unsaved tab first, then launch; nothing runs if a save did not land in time. */
    static Flow run() {
        return Flow.on(RunThis.class)
                .then(RunThis.class, Flow.step(State.class, Editor::runAsked))
                .then(Ready.class, Flow.step(State.class, Editor::launch))
                .or(Failed.class, Flow.step(State.class, Editor::notRun))
                .or(TimedOut.class, Flow.step(State.class, Editor::runLate))
                .retrigger(Retrigger.MANY);
    }
}
