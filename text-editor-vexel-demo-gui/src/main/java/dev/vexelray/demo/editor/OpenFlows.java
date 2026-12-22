package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.ListFolder;
import dev.vexelray.demo.editor.core.Messages.Listed;
import dev.vexelray.demo.editor.core.Messages.Listing;
import dev.vexelray.gui.widget.Select;
import dev.vexelray.gui.widget.TreeView;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

import java.nio.file.Path;

/**
 * What the person does in Open, each a flow, as {@link DocumentFlows}' are: its tree of folders and its recent ones.
 * A folder reached is pictured, and one picked is shown.
 */
@Flows
final class OpenFlows {

    static final String TREE = "main.picker";
    static final String RECENT = "main.recent";

    private OpenFlows() {
    }

    /** <b>Open's tree wants a level</b>. Its top is the one folder it starts at, known already; the rest is listed. */
    static Flow listing() {
        return Flow.on(TreeView.ChildrenWanted.class, TREE)
                .then(TreeView.ChildrenWanted.class, Flow.read(View.class, OpenFlows::wanted))
                .then(TreeView.Children.class, Flow.tell(View.class, OpenFlows::given))
                .or(Listing.class, Flow.work(ListFolder.class)).forever()
                .then(Listed.class, Flow.tell(View.class, OpenFlows::listed))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A folder selected</b> is pictured. */
    static Flow selecting() {
        return Flow.on(TreeView.Selected.class, TREE)
                .then(TreeView.Selected.class, Flow.tell(View.class, OpenFlows::selected))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>The folder under the pointer</b>, or none, is pictured. */
    static Flow hovering() {
        return Flow.on(TreeView.Hovered.class, TREE)
                .then(TreeView.Hovered.class, Flow.tell(View.class, OpenFlows::hovered))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>A folder picked</b>, by a click or Enter. */
    static Flow picking() {
        return Flow.on(TreeView.Clicked.class, TREE)
                .orOn(TreeView.Activated.class, TREE)
                .then(TreeView.Clicked.class, Flow.tell(View.class, OpenFlows::clicked))
                .or(TreeView.Activated.class, Flow.tell(View.class, OpenFlows::activated))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A row's menu</b>: a folder's. */
    static Flow menu() {
        return Flow.on(TreeView.Chosen.class, TREE)
                .then(TreeView.Chosen.class, Flow.tell(View.class, OpenFlows::chosen))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A recent folder reached</b> in the drop-down, or none, is pictured before it is picked. */
    static Flow reachingARecent() {
        return Flow.on(Select.Changed.class, RECENT)
                .then(Select.Changed.class, Flow.tell(View.class, OpenFlows::recentReached))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>A recent folder picked</b>; the drop-down shut on nothing picks nothing. */
    static Flow pickingARecent() {
        return Flow.on(Select.Committed.class, RECENT)
                .then(Select.Committed.class, Flow.tell(View.class, OpenFlows::recentPicked))
                .retrigger(Retrigger.MANY);
    }

    // ------------------------------------------------------------------ the steps, on the view

    static Object wanted(View view, TreeView.ChildrenWanted m) {
        return view.foldersWanted(m.parent());
    }

    static void given(View view, TreeView.Children level) {
        view.given(level);
    }

    static void listed(View view, Listed m) {
        view.foldersListed(m);
    }

    static void selected(View view, TreeView.Selected m) {
        view.picture();
    }

    static void hovered(View view, TreeView.Hovered m) {
        view.folderHovered(m.item() instanceof Path p ? p : null);
    }

    static void clicked(View view, TreeView.Clicked m) {
        if (m.item() instanceof Path p) {
            view.pick(p);
        }
    }

    static void activated(View view, TreeView.Activated m) {
        if (m.item() instanceof Path p) {
            view.pick(p);
        }
    }

    static void chosen(View view, TreeView.Chosen m) {
        if (m.item() instanceof Path p) {
            view.folderChosen(m.action(), p);
        }
    }

    static void recentReached(View view, Select.Changed m) {
        view.recentReached(m);
    }

    static void recentPicked(View view, Select.Committed m) {
        view.recentPicked(m);
    }
}
