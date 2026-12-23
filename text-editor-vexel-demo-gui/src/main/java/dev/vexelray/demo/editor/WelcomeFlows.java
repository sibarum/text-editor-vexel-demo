package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.FindTools;
import dev.vexelray.demo.editor.core.KeepTools;
import dev.vexelray.demo.editor.core.Messages;
import dev.vexelray.demo.editor.core.Messages.ToolsChosen;
import dev.vexelray.demo.editor.core.Messages.ToolsFound;
import dev.vexelray.demo.editor.core.Messages.ToolsKept;
import dev.vexelray.demo.editor.core.Messages.ToolsWanted;
import dev.vexelray.gui.widget.Button;
import dev.vexelray.gui.widget.ListView;
import dev.vexelray.gui.widget.Select;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

import java.nio.file.Path;

/** What is done in Welcome, each a flow told to the {@link WelcomeView}, as {@link DocumentFlows}' are. */
@Flows
final class WelcomeFlows {

    static final String RECENT = "welcome.welcome.recent";
    static final String REPOS = "welcome.welcome.repos";
    static final String JAVA = "welcome.welcome.java";
    static final String MAVEN = "welcome.welcome.maven";
    static final String LOOK_AGAIN = "welcome.look-again";
    static final String NEW_FILE = "welcome.new-file";
    static final String OPEN_FOLDER = "welcome.open-folder";

    private WelcomeFlows() {
    }

    /**
     * <b>Welcome comes up, or Look again is pressed</b>: the Java runtimes and Mavens installed are looked for by
     * {@link FindTools}, and offered.
     */
    static Flow findingTools() {
        return Flow.on(Messages.Welcome.class).orOn(Button.Pressed.class, LOOK_AGAIN)
                .then(Messages.Welcome.class, Flow.read(WelcomeView.class, WelcomeFlows::up))
                .or(Button.Pressed.class, Flow.decide(WelcomeFlows::again))
                .then(ToolsWanted.class, Flow.work(FindTools.class)).forever()
                .then(ToolsFound.class, Flow.tell(WelcomeView.class, WelcomeFlows::tools))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A Java runtime or a Maven chosen</b> is kept by {@link KeepTools}, with whichever the other is. */
    static Flow keepingTools() {
        return Flow.on(Select.Committed.class, JAVA).orOn(Select.Committed.class, MAVEN)
                .then(Select.Committed.class, Flow.read(WelcomeView.class, WelcomeFlows::chosen))
                .then(ToolsChosen.class, Flow.work(KeepTools.class)).forever()
                .then(ToolsKept.class, Flow.tell(WelcomeView.class, WelcomeFlows::kept))
                .retrigger(Retrigger.MANY);
    }

    /** <b>New file</b>: an empty one in the main window. */
    static Flow makingAFile() {
        return Flow.on(Button.Pressed.class, NEW_FILE)
                .then(Button.Pressed.class, Flow.tell(WelcomeView.class, WelcomeFlows::newFile))
                .retrigger(Retrigger.MANY);
    }

    /** <b>Open folder…</b>: the system's folder picker, whose answer the view hears ({@link WelcomeView#picked}). */
    static Flow browsing() {
        return Flow.on(Button.Pressed.class, OPEN_FOLDER)
                .then(Button.Pressed.class, Flow.tell(WelcomeView.class, WelcomeFlows::browse))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A folder picked</b>, recent or a repository found, by Enter or a double-click: opened. */
    static Flow opening() {
        return Flow.on(ListView.Activated.class, RECENT).orOn(ListView.Activated.class, REPOS)
                .then(ListView.Activated.class, Flow.tell(WelcomeView.class, WelcomeFlows::open))
                .retrigger(Retrigger.MANY);
    }

    static ToolsWanted up(WelcomeView view, Messages.Welcome m) {
        view.welcome(m);
        return new ToolsWanted();
    }

    static ToolsWanted again(Button.Pressed m) {
        return new ToolsWanted();
    }

    static void tools(WelcomeView view, ToolsFound m) {
        view.tools(m);
    }

    static ToolsChosen chosen(WelcomeView view, Select.Committed m) {
        return view.chosen();
    }

    static void kept(WelcomeView view, ToolsKept m) {
        view.kept(m);
    }

    static void newFile(WelcomeView view, Button.Pressed m) {
        view.newFile();
    }

    static void browse(WelcomeView view, Button.Pressed m) {
        view.browse();
    }

    static void open(WelcomeView view, ListView.Activated m) {
        if (m.item() instanceof Path folder) {
            view.open(folder);
        }
    }
}
