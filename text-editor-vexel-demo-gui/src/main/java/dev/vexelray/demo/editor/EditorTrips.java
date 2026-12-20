package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.CreateFile;
import dev.vexelray.demo.editor.core.Editor;
import dev.vexelray.demo.editor.core.Editor.State;
import dev.vexelray.demo.editor.core.Messages.Create;
import dev.vexelray.demo.editor.core.Messages.Created;
import dev.vexelray.demo.editor.core.Messages.FileRead;
import dev.vexelray.demo.editor.core.Messages.Find;
import dev.vexelray.demo.editor.core.Messages.Found;
import dev.vexelray.demo.editor.core.FindPath;
import dev.vexelray.demo.editor.core.FindProject;
import dev.vexelray.demo.editor.core.Messages.ProjectFound;
import dev.vexelray.demo.editor.core.Messages.ProjectWanted;
import dev.vexelray.demo.editor.core.Messages.Read;
import dev.vexelray.demo.editor.core.Messages.Recall;
import dev.vexelray.demo.editor.core.Messages.Recalled;
import dev.vexelray.demo.editor.core.Messages.RevealAsked;
import dev.vexelray.demo.editor.core.ReadFile;
import dev.vexelray.demo.editor.core.ReadSession;
import dev.vexelray.framework.core.WindowOpened;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

/**
 * The editor's own round trips to its jobs, each a flow (runtime flows plan F6): something asks, a job answers on the
 * offload lane, and the editor acts on the answer on its ledger, with the rest of what it does. Nothing else hears the
 * answer, and the editor has no handler for it of its own: the flow hands it on.
 *
 * <p>A trip asked for by one thing starts on that (the view's reveal, the main window opening). One whose request
 * several of the editor's steps send (a click, a found path, the restored session asking one file at a time) starts
 * on the request itself, so whichever step sent it, the answer comes back to the editor's step for it.
 */
@Flows
public final class EditorTrips {

    private EditorTrips() {
    }

    /**
     * A file read: each {@link Read} the editor sends, for a file opened, named on the command line or brought back with
     * the session, is ReadFile's to work, and what it made of the file is the editor's. Each read is its own run.
     */
    static Flow open() {
        return Flow.on(Read.class)
                .then(Read.class, Flow.work(ReadFile.class)).forever()
                .then(FileRead.class, Flow.step(State.class, Editor::fileRead))
                .retrigger(Retrigger.MANY);
    }

    /**
     * A path looked at: each {@link Find} the editor sends, for the path bar, the folder chosen in Welcome or the one the
     * session brings back, is FindPath's to work, and what is there is the editor's to act on for whoever asked. Each
     * is its own run.
     */
    static Flow find() {
        return Flow.on(Find.class)
                .then(Find.class, Flow.work(FindPath.class)).forever()
                .then(Found.class, Flow.step(State.class, Editor::found))
                .retrigger(Retrigger.MANY);
    }

    /**
     * A path named into being: each {@link Create} the editor sends, for a path the path bar names or one found new, is
     * CreateFile's to work, and the editor lists the folder again and opens a file made. Each is its own run.
     */
    static Flow create() {
        return Flow.on(Create.class)
                .then(Create.class, Flow.work(CreateFile.class)).forever()
                .then(Created.class, Flow.step(State.class, Editor::created))
                .retrigger(Retrigger.MANY);
    }

    /**
     * The session brought back: once the main window exists, ReadSession says what the last one left and what the
     * command line named, and the editor brings it back. Another window opening (the framework's About) is its own
     * run, which ends with nothing asked and leaves the main window's alone. Heard from the framework, so a test that builds the tree headless, which never opens a
     * window, restores nothing.
     */
    static Flow recall() {
        return Flow.on(WindowOpened.class)
                .then(WindowOpened.class, Flow.decide(EditorTrips::recalling))
                .then(Recall.class, Flow.work(ReadSession.class)).forever()
                .then(Recalled.class, Flow.step(State.class, Editor::recalled))
                .retrigger(Retrigger.MANY);
    }

    /** The main window asks for the session; any other is told back, which no link takes. */
    static Object recalling(WindowOpened opened) {
        return opened.main() ? new Recall() : opened;
    }

    /**
     * Reveal a file in the navigator: which project it is in is the disk's to say, and the editor shows that project
     * and the file's row in it. A second reveal while the first is looking is the one the person wants now.
     */
    static Flow reveal() {
        return Flow.on(RevealAsked.class)
                .then(RevealAsked.class, Flow.decide(EditorTrips::wanted))
                .then(ProjectWanted.class, Flow.work(FindProject.class)).forever()
                .then(ProjectFound.class, Flow.step(State.class, Editor::projectFound))
                .retrigger(Retrigger.RESTART);
    }

    static ProjectWanted wanted(RevealAsked r) {
        return new ProjectWanted(r.file());
    }
}
