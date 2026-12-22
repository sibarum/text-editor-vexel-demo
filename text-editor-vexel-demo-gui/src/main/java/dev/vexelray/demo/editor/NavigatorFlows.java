package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Messages.Declaration;
import dev.vexelray.demo.editor.core.ListFolder;
import dev.vexelray.demo.editor.core.Messages.Listed;
import dev.vexelray.demo.editor.core.Messages.Listing;
import dev.vexelray.gui.widget.Breadcrumb;
import dev.vexelray.gui.widget.Button;
import dev.vexelray.gui.widget.ListView;
import dev.vexelray.gui.widget.TextField;
import dev.vexelray.gui.widget.TreeView;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

import java.nio.file.Path;

/**
 * What the person does in the navigator, each a flow, as {@link DocumentFlows}' are: the path and its bar, the files,
 * the scratches, and Symbols. Open's tree and its recent folders are {@link OpenFlows}'.
 */
@Flows
final class NavigatorFlows {

    static final String PATH = "main.path";
    static final String CRUMBS = "main.crumbs";
    static final String EDIT_PATH = "main.edit-path";
    static final String FILES = "main.files";
    static final String SCRATCHES = "main.scratches";
    static final String NEW_SCRATCH = "main.new-scratch";
    static final String RENAME = "main.rename";
    static final String SYMBOLS = "main.symbols";
    static final String SYMBOL_LIST = "main.symbol-list";
    static final String INDEX = "main.index-project";

    private NavigatorFlows() {
    }

    // ------------------------------------------------------------------ the path

    /** <b>The path's pencil</b> puts the path bar up. */
    static Flow editingThePath() {
        return Flow.on(Button.Pressed.class, EDIT_PATH)
                .then(Button.Pressed.class, Flow.tell(View.class, NavigatorFlows::editPath))
                .retrigger(Retrigger.MANY);
    }

    /** <b>Typing in the path bar</b> takes a refusal's ring off it. */
    static Flow typingAPath() {
        return Flow.on(TextField.Changed.class, PATH)
                .then(TextField.Changed.class, Flow.tell(View.class, NavigatorFlows::pathTyped))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>Enter in the path bar</b>: what the text names is the editor's call. */
    static Flow goingToAPath() {
        return Flow.on(TextField.Submitted.class, PATH)
                .then(TextField.Submitted.class, Flow.tell(View.class, NavigatorFlows::pathEntered))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A folder above, on the path</b>, starts Open there. */
    static Flow goingUp() {
        return Flow.on(Breadcrumb.Navigated.class, CRUMBS)
                .then(Breadcrumb.Navigated.class, Flow.tell(View.class, NavigatorFlows::crumb))
                .retrigger(Retrigger.MANY);
    }

    /** <b>The menu of a folder on the path</b>: as its row's. */
    static Flow pathMenu() {
        return Flow.on(Breadcrumb.Chosen.class, CRUMBS)
                .then(Breadcrumb.Chosen.class, Flow.tell(View.class, NavigatorFlows::crumbChosen))
                .retrigger(Retrigger.MANY);
    }

    // ------------------------------------------------------------------ the files

    /**
     * <b>The files want a level</b>: the view says what to list, {@link ListFolder} lists it, and the view shows it.
     * With no folder shown there is nothing to list, and the tree is given an empty top. Every level is listed.
     */
    static Flow listingFiles() {
        return Flow.on(TreeView.ChildrenWanted.class, FILES)
                .then(TreeView.ChildrenWanted.class, Flow.read(View.class, NavigatorFlows::filesWanted))
                .then(TreeView.Children.class, Flow.tell(View.class, NavigatorFlows::given))
                .or(Listing.class, Flow.work(ListFolder.class)).forever()
                .then(Listed.class, Flow.tell(View.class, NavigatorFlows::filesListed))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A file selected</b> opens, and the keyboard stays in the tree, so walking it keeps walking. */
    static Flow selectingAFile() {
        return Flow.on(TreeView.Selected.class, FILES)
                .then(TreeView.Selected.class, Flow.tell(View.class, NavigatorFlows::fileSelected))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>Enter on a folder</b> opens it in place. */
    static Flow unfolding() {
        return Flow.on(TreeView.Activated.class, FILES)
                .then(TreeView.Activated.class, Flow.tell(View.class, NavigatorFlows::fileActivated))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A row's menu</b>. */
    static Flow fileMenu() {
        return Flow.on(TreeView.Chosen.class, FILES)
                .then(TreeView.Chosen.class, Flow.tell(View.class, NavigatorFlows::fileChosen))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A reveal's walk ended</b>: the row it reached is rung. */
    static Flow revealingAFile() {
        return Flow.on(TreeView.Revealed.class, FILES)
                .then(TreeView.Revealed.class, Flow.tell(View.class, NavigatorFlows::fileRevealed))
                .retrigger(Retrigger.MANY);
    }

    // ------------------------------------------------------------------ the scratches

    /** <b>The scratches want a level</b>: as {@link #listingFiles}, and always something to list. */
    static Flow listingScratches() {
        return Flow.on(TreeView.ChildrenWanted.class, SCRATCHES)
                .then(TreeView.ChildrenWanted.class, Flow.read(View.class, NavigatorFlows::scratchesWanted))
                .then(Listing.class, Flow.work(ListFolder.class)).forever()
                .then(Listed.class, Flow.tell(View.class, NavigatorFlows::scratchesListed))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A scratch selected</b> opens, as a file does. */
    static Flow selectingAScratch() {
        return Flow.on(TreeView.Selected.class, SCRATCHES)
                .then(TreeView.Selected.class, Flow.tell(View.class, NavigatorFlows::fileSelected))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>Enter on a folder of scratches</b> opens it in place. */
    static Flow unfoldingScratches() {
        return Flow.on(TreeView.Activated.class, SCRATCHES)
                .then(TreeView.Activated.class, Flow.tell(View.class, NavigatorFlows::scratchActivated))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A scratch's menu</b>. */
    static Flow scratchMenu() {
        return Flow.on(TreeView.Chosen.class, SCRATCHES)
                .then(TreeView.Chosen.class, Flow.tell(View.class, NavigatorFlows::scratchChosen))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A scratch dropped or pasted</b> somewhere else in the tree is moved there. */
    static Flow placingAScratch() {
        return Flow.on(TreeView.Placed.class, SCRATCHES)
                .then(TreeView.Placed.class, Flow.tell(View.class, NavigatorFlows::scratchPlaced))
                .retrigger(Retrigger.MANY);
    }

    /** <b>A reveal's walk ended</b>, among the scratches. */
    static Flow revealingAScratch() {
        return Flow.on(TreeView.Revealed.class, SCRATCHES)
                .then(TreeView.Revealed.class, Flow.tell(View.class, NavigatorFlows::scratchRevealed))
                .retrigger(Retrigger.MANY);
    }

    /** <b>New scratch</b>, over the scratches. */
    static Flow makingAScratch() {
        return Flow.on(Button.Pressed.class, NEW_SCRATCH)
                .then(Button.Pressed.class, Flow.tell(View.class, NavigatorFlows::newScratch))
                .retrigger(Retrigger.MANY);
    }

    /** <b>Enter in a scratch's name</b> renames it. */
    static Flow renaming() {
        return Flow.on(TextField.Submitted.class, RENAME)
                .then(TextField.Submitted.class, Flow.tell(View.class, NavigatorFlows::renamed))
                .retrigger(Retrigger.MANY);
    }

    // ------------------------------------------------------------------ Symbols

    /** <b>Typing in Symbols</b> asks for what the text names. */
    static Flow searching() {
        return Flow.on(TextField.Changed.class, SYMBOLS)
                .then(TextField.Changed.class, Flow.tell(View.class, NavigatorFlows::symbolTyped))
                .retrigger(Retrigger.RESTART);
    }

    /** <b>A symbol picked</b>, by Enter in the field, or by a click or Enter on its row: gone to. */
    static Flow goingToASymbol() {
        return Flow.on(TextField.Submitted.class, SYMBOLS)
                .orOn(ListView.Activated.class, SYMBOL_LIST)
                .orOn(ListView.Clicked.class, SYMBOL_LIST)
                .then(TextField.Submitted.class, Flow.tell(View.class, NavigatorFlows::symbolEntered))
                .or(ListView.Activated.class, Flow.tell(View.class, NavigatorFlows::symbolActivated))
                .or(ListView.Clicked.class, Flow.tell(View.class, NavigatorFlows::symbolClicked))
                .retrigger(Retrigger.MANY);
    }

    /** <b>Index this project</b>, offered where Symbols finds no index. */
    static Flow indexing() {
        return Flow.on(Button.Pressed.class, INDEX)
                .then(Button.Pressed.class, Flow.tell(View.class, NavigatorFlows::index))
                .retrigger(Retrigger.MANY);
    }

    // ------------------------------------------------------------------ the steps, on the view

    static void editPath(View view, Button.Pressed m) {
        view.editPath();
    }

    static void pathTyped(View view, TextField.Changed m) {
        view.pathTyped(m.text());
    }

    static void pathEntered(View view, TextField.Submitted m) {
        view.pathEntered(m.text());
    }

    static void crumb(View view, Breadcrumb.Navigated m) {
        if (m.item() instanceof Path p) {
            view.crumbPressed(p);
        }
    }

    static void crumbChosen(View view, Breadcrumb.Chosen m) {
        if (m.item() instanceof Path p) {
            view.folderChosen(m.action(), p);
        }
    }

    static Object filesWanted(View view, TreeView.ChildrenWanted m) {
        return view.filesWanted(m.parent());
    }

    static Listing scratchesWanted(View view, TreeView.ChildrenWanted m) {
        return view.scratchesWanted(m.parent());
    }

    static void given(View view, TreeView.Children level) {
        view.given(level);
    }

    static void filesListed(View view, Listed m) {
        view.filesListed(m);
    }

    static void scratchesListed(View view, Listed m) {
        view.scratchesListed(m);
    }

    static void fileSelected(View view, TreeView.Selected m) {
        if (m.item() instanceof Path p) {
            view.fileSelected(p);
        }
    }

    static void fileActivated(View view, TreeView.Activated m) {
        if (m.item() instanceof Path p) {
            view.fileActivated(p);
        }
    }

    static void scratchActivated(View view, TreeView.Activated m) {
        if (m.item() instanceof Path p) {
            view.scratchActivated(p);
        }
    }

    static void fileChosen(View view, TreeView.Chosen m) {
        if (m.item() instanceof Path p) {
            view.fileChosen(m.action(), p);
        }
    }

    static void scratchChosen(View view, TreeView.Chosen m) {
        if (m.item() instanceof Path p) {
            view.scratchChosen(m.action(), p);
        }
    }

    static void scratchPlaced(View view, TreeView.Placed m) {
        if (m.item() instanceof Path p) {
            view.scratchPlaced(p, m);
        }
    }

    static void fileRevealed(View view, TreeView.Revealed m) {
        view.fileRevealed(m);
    }

    static void scratchRevealed(View view, TreeView.Revealed m) {
        view.scratchRevealed(m);
    }

    static void newScratch(View view, Button.Pressed m) {
        view.newScratch();
    }

    static void renamed(View view, TextField.Submitted m) {
        view.renamed(m.text());
    }

    static void symbolTyped(View view, TextField.Changed m) {
        view.askSymbols(m.text());
    }

    static void symbolEntered(View view, TextField.Submitted m) {
        view.goToChosenSymbol();
    }

    static void symbolActivated(View view, ListView.Activated m) {
        if (m.item() instanceof Declaration d) {
            view.goToSymbol(d);
        }
    }

    static void symbolClicked(View view, ListView.Clicked m) {
        if (m.item() instanceof Declaration d) {
            view.goToSymbol(d);
        }
    }

    static void index(View view, Button.Pressed m) {
        view.indexHere();
    }
}
