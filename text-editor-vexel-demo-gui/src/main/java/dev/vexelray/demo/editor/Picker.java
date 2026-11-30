package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.ListFolder;
import dev.vexelray.demo.editor.core.Messages.Item;
import dev.vexelray.demo.editor.core.Messages.Listed;
import dev.vexelray.demo.editor.core.Messages.Listing;
import dev.vexelray.demo.editor.core.Scratches;
import dev.vexelray.gui.core.Gui;
import dev.vexelray.gui.core.Node;
import dev.vexelray.gui.core.input.CursorShape;
import dev.vexelray.gui.core.layout.LayoutEnums.AlignItems;
import dev.vexelray.gui.core.layout.Length;
import dev.vexelray.gui.core.style.Role;
import dev.vexelray.gui.widget.MenuAction;
import dev.vexelray.gui.widget.Select;
import dev.vexelray.gui.widget.TreeView;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The navigator's Open: the folders another one can be picked from, in place of the files. The {@link View}'s, on the
 * GUI thread, through the {@link Navigator}.
 *
 * <h2>Recent first, then the folder above</h2>
 *
 * <p>The folders shown before, newest first, are the shortest way back, so they come first, in a drop-down that is one
 * line high however many there are, and last in it, once there is a scratch, the scratches as a folder of their own
 * ({@link Scratches}). Under it is a tree of folders only, starting at the folder above the one shown, which is
 * unfolded and selected among its siblings. The way up is the navigator's path, above all of this: in Open it shows
 * where the tree starts, and each of its folders starts the tree there instead. Going up does not change the folder
 * shown; it only widens what can be picked.
 *
 * <p>A click on a folder, or Enter, picks it: the view sends it to the editor as the path bar would, and showing it
 * ends Open. The arrow keys only move, so walking the folders does not change the folder shown at every step. Esc, in
 * the tree, goes back to the files: the view claims it on each tree ({@link #treeNode}), since a claim sends an
 * intent, and the intents are the view's. A row's menu is any folder's in the navigator ({@link Navigator#folderMenu}).
 *
 * <p>What a click would pick is in view before the click: the row of the tree under the pointer, or the recent folder
 * the drop-down's arrow keys have reached, is pictured where the editor stood ({@link Preview}), and off them, the
 * selected row, wherever the arrow keys have walked to.
 *
 * <h2>A tree for each start</h2>
 *
 * <p>Each time Open starts somewhere it builds its tree afresh. A tree's first listing is the one a walk down it waits
 * for, so the reveal of the folder shown lands however long the listing takes; a refreshed tree would be walked before
 * its new top was there. The old tree is closed, and its address with it, so a late answer for it finds nobody.
 */
final class Picker {

    /** How many recent folders are offered: as many as the editor keeps. */
    static final int RECENT = 8;

    private final Gui gui;
    private final Node root;
    /** The line between Recent and the tree: there only when Recent is. */
    private final Node rule;
    /** The recent folders, one line high however many there are: a click shows them all. */
    private final Select<Path> recent;
    private final Scratches scratches;
    /** The recent folders as the editor last said them, but the scratches. */
    private List<Path> recentFolders = List.of();
    /** Whether there is a scratch, so the scratches are offered last in Recent. */
    private boolean scratchesShown;
    /** What a row's menu leaves off for a folder: whether a project is around it decides Project… or Module…. */
    private final java.util.function.BiFunction<Path, Boolean, java.util.Set<String>> folderHides;
    /** Where the tree goes: replaced, tree and all, each time Open starts somewhere. */
    private final Node treeSlot;
    private TreeView<Path> tree;
    /** Where the tree starts: its one top row. */
    private Path top;

    Picker(Gui gui, Scratches scratches, java.util.function.BiFunction<Path, Boolean, java.util.Set<String>> folderHides) {
        this.gui = gui;
        this.scratches = scratches;
        this.folderHides = folderHides;

        // A way to go, not a setting: it always reads Recent folders, and picking one is not an edit to undo. The
        // scratches read as Scratches, not as the folder the editor keeps them in.
        recent = new Select<Path>(gui, this::recentLabel).name("recent")
                .placeholder("Recent folders").undoable(false);
        recent.node().width(Length.FILL).visible(false);
        gui.landmark(Landmarks.RECENT, recent.node());

        rule = gui.box().height(Type.RULE).background(Look.PICKING_RIM).visible(false);
        treeSlot = gui.column().width(Length.FILL).height(Length.grow(1f)).alignItems(AlignItems.STRETCH);

        root = gui.column()
                .width(Length.FILL).height(Length.grow(1f))
                .gap(Type.TIGHT)
                .alignItems(AlignItems.STRETCH)
                .children(recent.node(), rule, treeSlot);
    }

    Node node() {
        return root;
    }

    /** The tree's address, which its messages carry; empty before Open has been shown. */
    String treeAddress() {
        return tree == null ? "" : tree.address();
    }

    /** The recent folders' address, which its {@code Changed} and {@code Committed} carry. */
    String recentAddress() {
        return recent.address();
    }

    /**
     * The recent folders, as the editor last said them, but the scratches, which have a button of their own and are
     * not one of the folders a person was working in.
     */
    void recent(List<Path> folders) {
        recentFolders = folders.stream().filter(p -> !scratches.is(p)).limit(RECENT).toList();
        offer();
    }

    /** The drop-down back to saying Recent folders, once one of them has been picked. */
    void recentPicked() {
        recent.show(null);
    }

    /** Whether there is a scratch to offer, as {@code FindScratches} last said. */
    void scratchesThere(boolean any) {
        scratchesShown = any;
        offer();
    }

    /** The recent folders, then the scratches if there is one; the drop-down and the line under it there if any is. */
    private void offer() {
        List<Path> options = new ArrayList<>(recentFolders);
        if (scratchesShown) {
            options.add(scratches.dir());
        }
        recent.options(options);
        recent.node().visible(!options.isEmpty());
        rule.visible(!options.isEmpty());
    }

    /** Whether the scratches are offered in Recent: for a test. */
    boolean scratchesOffered() {
        return scratchesShown;
    }

    /** The scratches' folder, offered last in Recent. */
    Path scratchesFolder() {
        return scratches.dir();
    }

    /** What a folder in Recent reads as: the scratches as Scratches. */
    private String recentLabel(Path p) {
        return scratches.is(p) ? Scratches.NAME : label(p);
    }

    /** What the recent folders offer, top to bottom: for a test. */
    List<String> recentLabels() {
        List<String> out = new ArrayList<>();
        var order = recent.list().order();
        for (int i = 0; i < order.size(); i++) {
            out.add(recentLabel(order.at(i)));
        }
        return out;
    }

    /** The recent folders' drop-down: for a test. */
    Select<Path> recentSelect() {
        return recent;
    }

    /** Start from the folder above {@code shown}, with {@code shown} unfolded and selected among its siblings. */
    void start(Path shown) {
        startAt(above(shown), shown);
    }

    /** Start the tree at {@code from}, one of the way up's ancestors; {@code shown} is selected if it is under it. */
    void startAt(Path from, Path shown) {
        top = from.toAbsolutePath().normalize();

        if (tree != null) {
            tree.close();
        }
        tree = new TreeView<Path>(gui, "picker")
                .hoverStyle(Look.PICK_HOVER, Role.ACCENT)
                .rowCursor(CursorShape.POINTER);
        for (MenuAction a : Navigator.folderMenu()) {
            tree.action(a);
        }
        tree.node().width(Length.FILL).height(Length.grow(1f));
        gui.landmark(Landmarks.PICKER, tree.node());
        treeSlot.arrange(tree.node());

        List<Path> chain = new ArrayList<>();
        chain.add(top);
        if (shown != null) {
            chain.addAll(ListFolder.chain(top, shown));
        }
        tree.revealPath(chain);
    }

    /** What to ask {@code ListFolder} for a level the tree wants; null for its top, which is {@link #top()}. */
    Listing wanted(Object parent) {
        return parent instanceof Path dir ? new Listing(treeAddress(), dir, false, true) : null;
    }

    /** The tree's top level: the one folder it starts at. */
    TreeView.Children top() {
        // Whether a project is around the top is not known before its listing; its menu offers neither until then.
        List<TreeView.Entry> entries = top == null ? List.of() : List.of(TreeView.Entry.branch(top, label(top))
                .hides(folderHides.apply(top, null).toArray(String[]::new)));
        return new TreeView.Children(treeAddress(), null, entries);
    }

    /** {@code ListFolder}'s answer, as the tree's entries: folders only, every one of which opens. */
    TreeView.Children children(Listed listed) {
        List<TreeView.Entry> entries = new ArrayList<>(listed.items().size());
        for (Item item : listed.items()) {
            entries.add(TreeView.Entry.branch(item.path(), item.name())
                    .hides(folderHides.apply(item.path(), item.inProject()).toArray(String[]::new)));
        }
        return new TreeView.Children(treeAddress(), listed.dir(), entries);
    }

    /** Where the tree starts, or null before Open has been shown. */
    Path topFolder() {
        return top;
    }

    /** The tree's node, which is new each time Open starts somewhere. */
    Node treeNode() {
        return tree == null ? null : tree.node();
    }

    /** The row selected in the tree, or null. */
    Path selected() {
        return tree == null ? null : tree.selected();
    }

    /** Whether the tree has a row for {@code folder}. */
    boolean hasRow(Path folder) {
        return tree != null && tree.rowNode(folder) != null;
    }

    void focus() {
        if (tree != null) {
            tree.focus();
        }
    }

    /**
     * Where Open starts for {@code shown}: the folder above it, so its siblings are on show beside it, or the folder
     * itself at the top of a drive. With nothing shown, the home folder.
     */
    static Path above(Path shown) {
        if (shown == null) {
            return Path.of(System.getProperty("user.home")).toAbsolutePath().normalize();
        }
        Path p = shown.toAbsolutePath().normalize();
        return p.getParent() != null ? p.getParent() : p;
    }

    /** A folder's name, or the whole of it for the top of a drive, which has none. */
    static String label(Path p) {
        Path name = p.getFileName();
        return name != null ? name.toString() : p.toString();
    }
}
