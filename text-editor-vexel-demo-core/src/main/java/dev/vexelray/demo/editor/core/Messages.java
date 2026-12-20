package dev.vexelray.demo.editor.core;

import dev.vexelray.gui.core.Addressed;
import sibarum.atchung.Topic;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Every message the application's parts send each other: what each one says, and the topic it travels on.
 *
 * <h2>Message passing is how the parts talk</h2>
 *
 * <p>The application is three kinds of part, and none of them holds another. The {@link Editor} decides; it owns the
 * session, and changes it only by running its own declared steps. The view, in the {@code -gui} module, shows; it
 * owns the widgets. The jobs ({@link ReadFile}, {@link WriteFile}, {@link FindPath}, {@link CreateFile},
 * {@link ReadSession}, {@link WriteSession}, {@link ListFolder}, {@link MarkText}, {@link SurveyFolder},
 * {@link MakeScratch}, {@link DropScratch}, {@link FindScratches}, {@link MoveScratch}, {@link MakeScratchFolder},
 * {@link FindRuns}) touch the
 * disk or do slow work, on the job lane; the {@link Runner} keeps a program running on a pseudo-terminal for each run.
 * Each sends a record on a topic and the others hear it on their own lane, so no state is shared
 * and nothing needs a lock.
 *
 * <p>A record here is what crossed, and it crosses as itself: the processor refuses a payload that is not deeply
 * immutable (T2.4). A list may cross when what it holds may, and the list itself must not change after it is sent,
 * which no type can show: so each record that holds one copies it in its constructor, and no sender can get that
 * wrong.
 *
 * <h2>Reading this file</h2>
 *
 * <p>Grouped by direction, each record beside its topic. A channel is its record's type: each topic is named by its
 * payload ({@code Topic.edge(Open.class)}), and every part refers to it by the type, a {@code @Subscribe} method's
 * parameter, a {@code Sender<Open>}, a job's {@code run}, a class literal in {@code @Hears}. There is no topic name
 * anywhere to misspell, and a record with no topic here is a compile error wherever it is heard or sent (T4.1).
 */
public final class Messages {

    private Messages() {
    }

    /** The id of no tab: nothing is in front. */
    public static final long NO_TAB = -1;

    // ------------------------------------------------------------------ the view asks the editor

    /**
     * The path bar was submitted, or the navigator asked to show a folder: what the text names is the editor's call.
     * {@code undoable}: the person asked, so a folder this shows is a swap the window's history takes in
     * ({@link ShowFolder#undoable}); false for an undo or redo of one, which only shows the folder again.
     */
    public static final Topic<Go> GO_TOPIC = Topic.edge(Go.class);

    public record Go(String text, boolean undoable) {
        /** The person's own: what it shows can be undone. */
        public Go(String text) {
            this(text, true);
        }
    }

    /**
     * The path bar was submitted to make something its extension does not say: a project, a module, an archive or a
     * link, which a row's menu put the bar in mind of. {@code from} is the folder an archive holds or what a link
     * points at.
     */
    public static final Topic<Add> ADD_TOPIC = Topic.edge(Add.class);

    public record Add(String text, Made what, Optional<Path> from) {
    }

    /** A file was chosen in the navigator. {@code focus}: whether its tab takes the keyboard. */
    public static final Topic<Open> OPEN_TOPIC = Topic.edge(Open.class);

    public record Open(Path path, boolean focus) {
    }

    /** A different tab is in front. */
    public static final Topic<Fronted> FRONTED_TOPIC = Topic.edge(Fronted.class);

    public record Fronted(long id) {
    }

    /** A tab's text went unsaved, or came back to what is on disk. */
    public static final Topic<Edited> EDITED_TOPIC = Topic.edge(Edited.class);

    public record Edited(long id, boolean dirty) {
    }

    /**
     * Close these tabs: one, the others, or all of them. The editor asks first if any is unsaved. Whether one is
     * unsaved is the editor's to know, from the {@link Edited}s the view sent before this, which arrive first because
     * one sender's messages to one receiver keep their order.
     */
    public static final Topic<Close> CLOSE_TOPIC = Topic.edge(Close.class);

    public record Close(List<Long> tabs) {
        public Close {
            tabs = List.copyOf(tabs);
        }
    }

    /**
     * A tab's text, to be written: after Ctrl+S, or because the editor asked with {@link Flush}. The view has already
     * marked the text saved at this point, so typing that lands while it is written stays unsaved. {@code open} is
     * false when the tab had gone by the time it was asked for.
     */
    public static final Topic<Save> SAVE_TOPIC = Topic.edge(Save.class);

    public record Save(long id, String text, boolean open) {
    }

    /**
     * Ctrl+Shift+N: a new, empty scratch ({@link MakeScratch}), in {@code in} if that is among the scratches, else in
     * the scratches' own folder. The job answers the editor, which opens it. {@code untitled}: Welcome's New file, an
     * {@code Untitled.txt} kept out of sight, whose first save asks where it goes ({@code Scratches#untitled}); the
     * editor sends that one, and the job says it back.
     */
    public static final Topic<NewScratch> NEW_SCRATCH_TOPIC = Topic.edge(NewScratch.class);

    public record NewScratch(Optional<Path> in, boolean untitled) {

        /** A scratch, as Ctrl+Shift+N makes one. */
        public NewScratch(Optional<Path> in) {
            this(in, false);
        }
    }

    /**
     * Welcome's New file: a new, empty file in the main window, untitled until its first save asks where it goes. At
     * start the window is about that file alone, as when the command line names one; from Welcome… it is one more tab.
     */
    public static final Topic<NewFileAsked> NEW_FILE_ASKED_TOPIC = Topic.edge(NewFileAsked.class);

    public record NewFileAsked() {
    }

    /**
     * Move a scratch, or a folder of them, from {@code from} to {@code to} ({@link MoveScratch}): dragged, cut and
     * pasted, or renamed in the scratches' tree, or an undo or redo of one of those. {@code undoable}: a move the person
     * made, which the window's history takes in once it has landed; an undo or redo is already there.
     */
    public static final Topic<Relocate> RELOCATE_TOPIC = Topic.edge(Relocate.class);

    public record Relocate(Path from, Path to, boolean undoable) {
    }

    /** A new folder among the scratches ({@link MakeScratchFolder}): in {@code in}, or in their own folder. */
    public static final Topic<ScratchFolderWanted> SCRATCH_FOLDER_WANTED_TOPIC = Topic.edge(ScratchFolderWanted.class);

    public record ScratchFolderWanted(Optional<Path> in) {
    }

    /**
     * Reveal in navigator, from a tab's menu: show the Maven project {@code file} is in and select its row there. The
     * editor asks {@link FindProject} which project that is.
     */
    public static final Topic<RevealAsked> REVEAL_ASKED_TOPIC = Topic.edge(RevealAsked.class);

    public record RevealAsked(Path file) {
    }

    /** A folder chosen in the Welcome window: the main window opens on it. */
    public static final Topic<OpenProject> OPEN_PROJECT_TOPIC = Topic.edge(OpenProject.class);

    public record OpenProject(Path folder) {
    }

    /**
     * Welcome…, from the View menu: Welcome comes up again over the main window, for another folder or to change Run
     * with. Choosing a folder there shows it, as the path bar would; closing it changes nothing.
     */
    public static final Topic<WelcomeAsked> WELCOME_ASKED_TOPIC = Topic.edge(WelcomeAsked.class);

    public record WelcomeAsked() {
    }

    // ------------------------------------------------------------------ the editor tells the view

    /**
     * The Welcome window's key: {@code WindowCommand.show(WELCOME)}, a {@code WindowClosed} naming it, and a script's
     * {@code window welcome}. Here rather than in {@code -gui} because the editor decides what its closing means.
     */
    public static final String WELCOME = "welcome";

    /**
     * Put the Welcome window up, listing {@code recent}: the folders worked in lately, newest first, the last session's
     * first. The main window stays hidden until one is chosen ({@link OpenProject}); closing Welcome first quits.
     */
    public static final Topic<Welcome> WELCOME_TOPIC = Topic.edge(Welcome.class);

    public record Welcome(List<Path> recent) {
        public Welcome {
            recent = List.copyOf(recent);
        }
    }

    /**
     * A window on files alone ({@code vex notes.md}): the navigator out of the layout, so the editor has the whole
     * window, until a folder is shown.
     */
    public static final Topic<Plain> PLAIN_TOPIC = Topic.edge(Plain.class);

    public record Plain() {
    }

    /** The folders shown before the one shown now, newest first: what the navigator's Open offers as Recent. */
    public static final Topic<Recent> RECENT_TOPIC = Topic.edge(Recent.class);

    public record Recent(List<Path> folders) {
        public Recent {
            folders = List.copyOf(folders);
        }
    }

    /**
     * Point the navigator at a folder, or list it again. {@code undoable}: the person swapped the folder shown, by the
     * path bar, Open or Reveal in navigator, so the view puts the swap in the window's history; false for a session
     * restored, a listing again, and an undo or redo.
     */
    public static final Topic<ShowFolder> SHOW_FOLDER_TOPIC = Topic.edge(ShowFolder.class);

    public record ShowFolder(Path path, boolean undoable) {
        /** Not the person's swap: nothing for the history. */
        public ShowFolder(Path path) {
            this(path, false);
        }
    }

    /**
     * What the path bar asked for could not be had, and {@code why} not: said on the status line besides, and the bar
     * opens again on what was typed, ringed, to be put right.
     */
    public static final Topic<PathRefused> PATH_REFUSED_TOPIC = Topic.edge(PathRefused.class);

    public record PathRefused(String why) {
    }

    /**
     * Unfold the navigator down to {@code file}, select its row and ring it. Sent after the {@link ShowFolder} that
     * puts the file in the tree, if one was needed, so the view hears them in that order.
     */
    public static final Topic<RevealRow> REVEAL_ROW_TOPIC = Topic.edge(RevealRow.class);

    public record RevealRow(Path file) {
    }

    /** Open a tab for a file the editor has read, in front. */
    public static final Topic<AddTab> ADD_TAB_TOPIC = Topic.edge(AddTab.class);

    public record AddTab(long id, Path path, String text, boolean focus) {
    }

    /** Bring a tab that is already open to the front, and ring it so the eye finds it. */
    public static final Topic<FrontTab> FRONT_TAB_TOPIC = Topic.edge(FrontTab.class);

    public record FrontTab(long id, boolean focus) {
    }

    /**
     * Close these tabs; the editor has asked whatever had to be asked. One message for a whole closing, so closing a
     * hundred tabs is one delivery, not a hundred waiting in the view's mailbox.
     */
    public static final Topic<CloseTabs> CLOSE_TABS_TOPIC = Topic.edge(CloseTabs.class);

    public record CloseTabs(List<Long> tabs) {
        public CloseTabs {
            tabs = List.copyOf(tabs);
        }
    }

    /**
     * What a tab's header says: its file's name, with a bullet while it is unsaved. State, one per tab: only what a
     * tab says now matters, so the view is handed the last title per tab in a tick and never a backlog of them.
     */
    public static final Topic<Retitle> RETITLE_TOPIC = Topic.state(Retitle.class, Retitle::id);

    public record Retitle(long id, String title) {
    }

    /**
     * Tab {@code id}'s file is at {@code path} now, moved or renamed among the scratches: the document follows it,
     * unsaved work and all, and takes the language its new name says.
     */
    public static final Topic<Moved> MOVED_TOPIC = Topic.edge(Moved.class);

    public record Moved(long id, Path path) {
    }

    /** The front tab's title, for the title bar and the status line; empty when nothing is open. */
    public static final Topic<Caption> CAPTION_TOPIC = Topic.edge(Caption.class);

    public record Caption(String file) {
    }

    /** Say something on the status line. {@code alert}: something was refused or failed, so draw the eye to it. */
    public static final Topic<Status> STATUS_TOPIC = Topic.edge(Status.class);

    public record Status(String message, boolean alert) {
    }

    /**
     * Send the text of each of these tabs back as a {@link Save}: the editor is saving them before closing or
     * quitting. One message however many are unsaved.
     */
    public static final Topic<Flush> FLUSH_TOPIC = Topic.edge(Flush.class);

    public record Flush(List<Long> tabs) {
        public Flush {
            tabs = List.copyOf(tabs);
        }
    }

    /** The write a {@link Save} asked for did not land, so the tab is unsaved whatever its history says. */
    public static final Topic<SaveFailed> SAVE_FAILED_TOPIC = Topic.edge(SaveFailed.class);

    public record SaveFailed(long id) {
    }

    // ------------------------------------------------------------------ the editor and the jobs

    /** Why a file is being read or a path looked at, carried through the job so its answer can be acted on. */
    public enum Why {
        /** Chosen in the navigator, or found already open. */
        OPEN,
        /** Typed into the path bar. */
        GO,
        /** Typed into the path bar ending in a separator: a folder, made if it is not there. */
        GO_FOLDER,
        /** A folder shown before, shown again by an undo or redo: never made, and not a swap to record again. */
        GO_BACK,
        /** The folder the last session showed. */
        RESTORE_FOLDER,
        /** A file the last session had open, or one the command line named: one at a time, in order. */
        RESTORE_FILE,
        /** A path on the command line, which may be a folder or a file. */
        ARGUMENT
    }

    /** Read a file and decide whether it can be opened ({@link ReadFile}). */
    public static final Topic<Read> READ_TOPIC = Topic.edge(Read.class);

    public record Read(Path path, Why why, boolean focus) {
    }

    /** What {@link Read} found: the text, or why not ({@code problem}, empty when there is none). */
    public static final Topic<FileRead> FILE_READ_TOPIC = Topic.edge(FileRead.class);

    public record FileRead(Path path, Why why, boolean focus, String text, boolean crlf, String notes, String problem) {
    }

    /** Write a file, with its own line endings ({@link WriteFile}). */
    public static final Topic<Write> WRITE_TOPIC = Topic.edge(Write.class);

    public record Write(long id, Path path, String text, boolean crlf) {
    }

    /** What {@link Write} did: {@code problem} is empty when it landed. */
    public static final Topic<Written> WRITTEN_TOPIC = Topic.edge(Written.class);

    public record Written(long id, Path path, String problem) {
    }

    /** What is at a path, as far as opening it goes ({@link FindPath}). */
    public enum Kind {
        FOLDER, FILE,
        /** Nothing, in a folder that is there: a name a file can be created under. */
        NEW,
        /** Nothing, and no folder to make it in. */
        NOWHERE
    }

    /** Look at what is at a path. */
    public static final Topic<Find> FIND_TOPIC = Topic.edge(Find.class);

    public record Find(Path path, Why why) {
    }

    public static final Topic<Found> FOUND_TOPIC = Topic.edge(Found.class);

    public record Found(Path path, Why why, Kind kind) {
    }

    /** Which Maven project a file is in, the whole of it ({@link FindProject}): for Reveal in navigator. */
    public static final Topic<ProjectWanted> PROJECT_WANTED_TOPIC = Topic.edge(ProjectWanted.class);

    public record ProjectWanted(Path file) {
    }

    /** What {@link FindProject} found: the project's folder, or empty when no {@code pom.xml} is at or above the file. */
    public static final Topic<ProjectFound> PROJECT_FOUND_TOPIC = Topic.edge(ProjectFound.class);

    public record ProjectFound(Path file, Optional<Path> project) {
    }

    /** What a new thing on the disk is. */
    public enum Made {
        FILE, FOLDER,
        /** A Maven project with nothing in it yet. */
        PROJECT,
        /** A Maven module of the project around it. */
        MODULE,
        /** A zip of a folder. */
        ARCHIVE,
        /** A symbolic link. */
        LINK
    }

    /**
     * Make {@code what} at {@code path} ({@link CreateFile}): a file from the template its name asks for, or one of the
     * others. {@code from} is the folder an archive holds or what a link points at, and empty for the rest.
     */
    public static final Topic<Create> CREATE_TOPIC = Topic.edge(Create.class);

    public record Create(Path path, Made what, Optional<Path> from) {
        public Create(Path path, Made what) {
            this(path, what, Optional.empty());
        }
    }

    /**
     * What {@link Create} did: for a file, the text it was made with and its line endings, which are the platform's
     * unless the template wants its own. {@code note}: anything worth saying about what was made, as "214 files".
     */
    public static final Topic<Created> CREATED_TOPIC = Topic.edge(Created.class);

    public record Created(Path path, Made what, String text, boolean crlf, String note, String problem) {
    }

    /**
     * Index the Maven project {@code folder} is in ({@link BuildIndex}): its sources and its libraries, with
     * Concordance, kept between runs so the next one rereads only what changed.
     */
    public static final Topic<IndexWanted> INDEX_WANTED_TOPIC = Topic.edge(IndexWanted.class);

    public record IndexWanted(Path folder) {
    }

    /**
     * What {@link IndexWanted} did: the project indexed (or the folder asked about, when there was none), what the
     * index holds ({@code summary}, as "12 types, 80 methods, ..."), how many sources could not be read, and why
     * nothing was indexed ({@code problem}, empty when it was).
     */
    public static final Topic<Indexed> INDEXED_TOPIC = Topic.edge(Indexed.class);

    public record Indexed(Path project, String summary, int unreadable, String problem) {
    }

    /**
     * The declarations whose names answer {@code typed}, in the index of the project {@code folder} is in
     * ({@link FindSymbols}). {@code asked} counts the questions, so an answer to any but the last is left.
     */
    public static final Topic<SymbolsWanted> SYMBOLS_WANTED_TOPIC = Topic.edge(SymbolsWanted.class);

    public record SymbolsWanted(Path folder, String typed, long asked) {
    }

    /**
     * What {@link SymbolsWanted} found: the best of them, best first, and how many more there were. {@code indexed}
     * is false when the project has no index yet, which is not the same as one that holds nothing of that name.
     * {@code problem}: why nothing could be asked, empty when it could.
     */
    public static final Topic<SymbolsFound> SYMBOLS_FOUND_TOPIC = Topic.edge(SymbolsFound.class);

    public record SymbolsFound(Path project, String typed, long asked, boolean indexed, List<Declaration> rows,
                               int more, String problem) {
    }

    /**
     * A declaration in a file on disk: its simple name, what it is ("class", "method"), what it is in (the type for a
     * member, the package for a type, empty for none), and where the declaration begins, by line and column, both
     * from 1. Its name is the first word {@code name} at or after that place: annotations and modifiers come first.
     */
    public record Declaration(String name, String kind, String owner, Path file, int line, int column) {
    }

    /**
     * What {@link NewScratch} made: the new, empty scratch, with the line endings a save gives it, or why not
     * ({@code problem}, and {@code path} the scratches' folder). {@code untitled} as the request said.
     */
    public static final Topic<ScratchMade> SCRATCH_MADE_TOPIC = Topic.edge(ScratchMade.class);

    public record ScratchMade(Path path, boolean crlf, String problem, boolean untitled) {

        /** A scratch, as Ctrl+Shift+N makes one. */
        public ScratchMade(Path path, boolean crlf, String problem) {
            this(path, crlf, problem, false);
        }
    }

    /**
     * What a {@link Relocate} did: {@code from} is {@code to} now, or why not ({@code problem}). The editor moves the
     * tabs that were on it; the view lists the scratches again and puts a move the person made in the history.
     */
    public static final Topic<Relocated> RELOCATED_TOPIC = Topic.edge(Relocated.class);

    public record Relocated(Path from, Path to, boolean undoable, String problem) {
    }

    /** What {@link ScratchFolderWanted} made, or why not ({@code problem}). */
    public static final Topic<ScratchFolderMade> SCRATCH_FOLDER_MADE_TOPIC = Topic.edge(ScratchFolderMade.class);

    public record ScratchFolderMade(Path path, String problem) {
    }

    /** A scratch this run made, closed with nothing ever written to it: it goes again ({@link DropScratch}). */
    public static final Topic<Dropping> DROPPING_TOPIC = Topic.edge(Dropping.class);

    public record Dropping(Path path) {
    }

    /** Read back what the last session remembered, and what the command line named ({@link ReadSession}). */
    public static final Topic<Recall> RECALL_TOPIC = Topic.edge(Recall.class);

    public record Recall() {
    }

    /**
     * What there is to bring back, every path absolute and normalised: the folder shown, the files open in tab order,
     * the one in front, the recent folders that are still there, the command line's paths, the folder the
     * application started in, for when there is none, and the person's home folder, which Welcome looks in for
     * repositories.
     */
    public static final Topic<Recalled> RECALLED_TOPIC = Topic.edge(Recalled.class);

    public record Recalled(Optional<Path> folder, List<Path> files, Optional<Path> front, List<Path> recent,
                           List<Path> arguments, Path started, Path home) {
        public Recalled {
            files = List.copyOf(files);
            recent = List.copyOf(recent);
            arguments = List.copyOf(arguments);
        }
    }

    /**
     * Keep the session for next time ({@link WriteSession}): the folder shown, the files open, the one in front, the
     * folders shown before. A value, so the editor tells whether it changed with {@code equals}.
     */
    public static final Topic<Remember> REMEMBER_TOPIC = Topic.edge(Remember.class);

    public record Remember(Optional<Path> folder, List<Path> files, Optional<Path> front, List<Path> recent) {
        public Remember {
            files = List.copyOf(files);
            recent = List.copyOf(recent);
        }
    }

    // ------------------------------------------------------------------ the view and its jobs

    /** List one level of the navigator's tree ({@link ListFolder}): the folder shown's, or a folder in it. */
    public static final Topic<Listing> LISTING_TOPIC = Topic.edge(Listing.class);

    /**
     * {@code roots}: the level is the tree's top, the folder shown, rather than a folder opened in it.
     * {@code foldersOnly}: Open's tree, which lists the folders a folder can be picked from and no files.
     * {@code compact}: the files tree, where a folder holding one folder and nothing else is one row with it, down to
     * the first that holds more ({@link ListFolder}): so a package's folders are one row, and deep files have room
     * for their names.
     */
    public record Listing(String tree, Path dir, boolean roots, boolean foldersOnly, boolean compact) {
        public Listing(String tree, Path dir, boolean roots, boolean foldersOnly) {
            this(tree, dir, roots, foldersOnly, false);
        }
    }

    /**
     * One entry of a level: where it is, what its row says, and whether it opens. A compacted folder's path is the
     * deepest of the folders its row stands for, and its name is theirs, joined. {@code inProject}: a Maven project is
     * at or above it, so what is added in it is a module of that project rather than a project of its own.
     */
    public record Item(Path path, String name, boolean folder, boolean inProject) {
    }

    /**
     * {@code inProject}: a Maven project is at or above {@code dir} itself, so what is added in it is a module of that
     * project. For the folder shown, it is what the title bar's New menu offers. {@code outermost}: the highest folder
     * at or above {@code dir} that holds a Maven project, so whether one is at or above any of {@code dir}'s
     * ancestors is known too ({@link #inProject(Path)}), which the navigator's path asks of its folders.
     */
    public static final Topic<Listed> LISTED_TOPIC = Topic.edge(Listed.class);

    public record Listed(String tree, Path dir, boolean roots, boolean inProject, List<Item> items,
                         Optional<Path> outermost) {
        public Listed {
            items = List.copyOf(items);
        }

        public Listed(String tree, Path dir, boolean roots, boolean inProject, List<Item> items) {
            this(tree, dir, roots, inProject, items, Optional.empty());
        }

        /**
         * Whether a Maven project is at or above {@code ancestor}, one of {@code dir}'s ancestors or {@code dir}: when
         * it is at or under the outermost project, since one above it would be above {@code dir} too, and higher.
         */
        public boolean inProject(Path ancestor) {
            return outermost.isPresent() && ancestor.startsWith(outermost.get());
        }
    }

    /** Whether there is a scratch, for Open's Scratches button ({@link FindScratches}): asked each time Open comes up. */
    public static final Topic<ScratchesWanted> SCRATCHES_WANTED_TOPIC = Topic.edge(ScratchesWanted.class);

    public record ScratchesWanted() {
    }

    public static final Topic<ScratchesFound> SCRATCHES_FOUND_TOPIC = Topic.edge(ScratchesFound.class);

    public record ScratchesFound(boolean any) {
    }

    /** Picture a folder for Open ({@link SurveyFolder}): the one under the pointer, or selected. */
    public static final Topic<Picture> PICTURE_TOPIC = Topic.edge(Picture.class);

    public record Picture(Path folder) {
    }

    /** What {@link Picture} found: the survey, and the folder's files when it has no build to describe. */
    public static final Topic<Pictured> PICTURED_TOPIC = Topic.edge(Pictured.class);

    public record Pictured(Path folder, Survey survey, Optional<Contents> contents) {
    }

    /**
     * Colour a document ({@link MarkText}): its text as of {@code version}, in the grammar for {@code scope}
     * ({@code Highlighting.scopeFor}). The colours are the highlighting's own, so the request is only what changes.
     */
    public static final Topic<Mark> MARK_TOPIC = Topic.edge(Mark.class);

    public record Mark(String field, String text, long version, String scope) implements Addressed {
        /** The field's address, {@code "main.buffer.<n>"}: what the marking flow keys its runs by. */
        @Override
        public String address() {
            return field;
        }
    }

    public static final Topic<Marked> MARKED_TOPIC = Topic.edge(Marked.class);

    public record Marked(String field, long version, List<dev.vexelray.gui.core.text.Span> spans) {
        public Marked {
            spans = List.copyOf(spans);
        }
    }

    /**
     * Check a document for problems ({@link CheckText}): its text as of {@code version}, as the file at {@code path}
     * would be compiled, so that what it requires is found beside it. Sent for a language that can be checked
     * ({@link CheckText#checks}), one at a time per document: the next goes when this one's answer is back.
     */
    public static final Topic<Check> CHECK_TOPIC = Topic.edge(Check.class);

    public record Check(String field, String text, long version, Path path) {
    }

    /** What {@link Check} found in the text as of {@code version}: no problems when it compiles. */
    public static final Topic<Checked> CHECKED_TOPIC = Topic.edge(Checked.class);

    public record Checked(String field, long version, List<Problem> problems) {
        public Checked {
            problems = List.copyOf(problems);
        }
    }

    /**
     * One problem: {@code [start, end)} in the text that was checked, empty when there is nothing to point at, and
     * what is wrong.
     */
    public record Problem(int start, int end, String message) {
    }

    /**
     * Check every Pontif file of the project {@code folder} is in, as each is on disk ({@link CheckProject}): what is
     * open is checked as it is typed ({@link Check}), and this finds the rest. {@code asked} counts the questions, so
     * an answer to any but the last is left.
     */
    public static final Topic<ProjectCheckWanted> PROJECT_CHECK_WANTED_TOPIC = Topic.edge(ProjectCheckWanted.class);

    public record ProjectCheckWanted(Path folder, long asked) {
    }

    /**
     * What {@link ProjectCheckWanted} found: the project's root, empty when {@code folder} is in no Pontif project, and
     * each of its files that does not compile, by path order. No problems when every one compiles.
     */
    public static final Topic<ProjectChecked> PROJECT_CHECKED_TOPIC = Topic.edge(ProjectChecked.class);

    public record ProjectChecked(Path folder, long asked, Optional<Path> project, List<FileProblem> problems) {
        public ProjectChecked {
            problems = List.copyOf(problems);
        }
    }

    /**
     * A file that does not compile, and the compiler's first error in it. {@code file} is empty for an error that
     * belongs to the project rather than to one of its files.
     */
    public record FileProblem(Optional<Path> file, String message) {
    }

    /**
     * Go to the definition of the name at {@code caret}, or import it ({@link NavigateText}): Ctrl+Enter in a document,
     * with its text as of {@code version}, as the file at {@code path}. {@code from} is empty for Ctrl+Enter itself,
     * and names a module when the person chose it from a {@link Navigated.Kind#CHOOSE}'s menu: then the answer is the
     * edit that requires the name from that module.
     */
    public static final Topic<Navigate> NAVIGATE_TOPIC = Topic.edge(Navigate.class);

    public record Navigate(String field, String text, long version, int caret, Path path, String from) {

        /** Ctrl+Enter: go to the name at the caret, or import it from the one module that exports it. */
        public Navigate(String field, String text, long version, int caret, Path path) {
            this(field, text, version, caret, path, "");
        }

        /** The same question, answered by requiring the name from {@code module}. */
        public Navigate from(String module) {
            return new Navigate(field, text, version, caret, path, module);
        }
    }

    /**
     * What {@link Navigate} found, for the text as of {@code version}: a place in this document ({@link Kind#HERE},
     * {@code [start, end)}), a place in another file ({@link Kind#THERE}, {@code file} and {@code [start, end)} in it),
     * an edit that adds the import ({@link Kind#IMPORT}: {@code [start, end)} of this text becomes {@code insert}), the
     * modules that export the name, to choose which to import it from ({@link Kind#CHOOSE}: {@code choices}, this
     * project's first, and {@code [start, end)} the name, where the choice is offered), or only something to say
     * ({@link Kind#SAY}). {@code message} is said on the status line in every case, and is empty when there is
     * nothing to say.
     */
    public static final Topic<Navigated> NAVIGATED_TOPIC = Topic.edge(Navigated.class);

    public record Navigated(String field, long version, Kind kind, Optional<Path> file, int start, int end,
                            String insert, String message, List<String> choices) {

        public Navigated {
            choices = List.copyOf(choices);
        }

        /** An answer with nothing to choose from: every kind but {@link Kind#CHOOSE}. */
        public Navigated(String field, long version, Kind kind, Optional<Path> file, int start, int end,
                         String insert, String message) {
            this(field, version, kind, file, start, end, insert, message, List.of());
        }

        /** What was found; each kind hands the answer to its own method of a {@link Sink}, so nothing switches on it. */
        public enum Kind {
            HERE {
                @Override
                void to(Navigated m, Sink sink) {
                    sink.here(m);
                }
            },
            THERE {
                @Override
                void to(Navigated m, Sink sink) {
                    sink.there(m);
                }
            },
            IMPORT {
                @Override
                void to(Navigated m, Sink sink) {
                    sink.imported(m);
                }
            },
            CHOOSE {
                @Override
                void to(Navigated m, Sink sink) {
                    sink.choose(m);
                }
            },
            SAY {
                @Override
                void to(Navigated m, Sink sink) {
                    sink.say(m);
                }
            };

            abstract void to(Navigated m, Sink sink);
        }

        /** Whoever acts on an answer: one method a kind. */
        public interface Sink {
            void here(Navigated m);

            void there(Navigated m);

            void imported(Navigated m);

            void choose(Navigated m);

            void say(Navigated m);
        }

        /** Hand this answer to {@code sink}, by its kind. */
        public void to(Sink sink) {
            kind.to(this, sink);
        }

        static Navigated say(Navigate n, String message) {
            return new Navigated(n.field(), n.version(), Kind.SAY, Optional.empty(), 0, 0, "", message);
        }
    }

    /**
     * Read a Markdown document as blocks for its formatted view ({@link FormatText}): its text as of {@code version}.
     * Asked when the view is switched on, and again when the text changes under it.
     */
    public static final Topic<Format> FORMAT_TOPIC = Topic.edge(Format.class);

    public record Format(String field, String text, long version) implements Addressed {
        /** The field's address, {@code "main.buffer.<n>"}: what the formatting flow keys its runs by. */
        @Override
        public String address() {
            return field;
        }
    }

    public static final Topic<Formatted> FORMATTED_TOPIC = Topic.edge(Formatted.class);

    public record Formatted(String field, long version, List<Markdown.Block> blocks) {
        public Formatted {
            blocks = List.copyOf(blocks);
        }
    }

    // ------------------------------------------------------------------ git

    /**
     * What git says of the working tree under {@code folder} ({@link ReadGitStatus}), for the navigator's colours. Asked
     * by the view when a folder is shown and after a save; {@code asked} counts the questions, so an answer to an
     * older one, slower than a newer, is left.
     */
    public static final Topic<GitStatusWanted> GIT_STATUS_WANTED_TOPIC = Topic.edge(GitStatusWanted.class);

    public record GitStatusWanted(Path folder, long asked) {
    }

    /**
     * The answer: the repository's top directory, and git's own status text, which {@code Status.parse} reads back.
     * A status is a list, and a list crosses as its text. {@code root} is empty when {@code folder} is in no
     * repository, git is not installed, or it failed: then nothing is coloured.
     */
    public static final Topic<GitStatusRead> GIT_STATUS_READ_TOPIC = Topic.edge(GitStatusRead.class);

    public record GitStatusRead(Path folder, long asked, Optional<Path> root, String text) {
    }

    // ------------------------------------------------------------------ handing things to other programs

    /** A program a row's Open in hands its file or folder to: one of the suite's, or the system's file manager. */
    public enum App {
        VEXPLORE("Vexplore"), MAINFRAME("MainFrame"), RASTERWARE("Rasterware"), HOST("the file manager");

        private final String title;

        App(String title) {
            this.title = title;
        }

        /** What the person calls it, as the status line says it. */
        public String title() {
            return title;
        }
    }

    /**
     * Hand {@code path} to {@code app} ({@code -gui}'s {@code HandOff}), from a row's Open in. Sent by the view: there is
     * nothing for the editor to decide, and what came of it is said in the status line.
     */
    public static final Topic<HandTo> HAND_TO_TOPIC = Topic.edge(HandTo.class);

    public record HandTo(Path path, boolean folder, App app) {
    }

    /** What a {@link HandTo} came to: {@code problem} is why nothing opened, or null when {@code app} was started. */
    public static final Topic<HandedTo> HANDED_TO_TOPIC = Topic.edge(HandedTo.class);

    public record HandedTo(Path path, App app, String problem) {
    }

    // ------------------------------------------------------------------ running things

    /**
     * What the Run menu should offer for the folder shown and the file in front ({@link FindRuns}): asked by the view
     * whenever either changes, and after a save, since what is on disk is what is offered.
     */
    public static final Topic<RunsWanted> RUNS_WANTED_TOPIC = Topic.edge(RunsWanted.class);

    public record RunsWanted(Optional<Path> folder, Optional<Path> file) {
    }

    /**
     * One thing the Run menu offers: what its line says, the shell line that runs it, the folder it runs in, and the
     * group it is listed in (a rule between groups).
     */
    public record Offer(String label, String line, Path dir, int group) {
    }

    /** What {@link RunsWanted} found, for the folder and file it was asked about, in the menu's order. */
    public static final Topic<RunsOffered> RUNS_OFFERED_TOPIC = Topic.edge(RunsOffered.class);

    public record RunsOffered(Optional<Path> folder, Optional<Path> file, List<Offer> offers) {
        public RunsOffered {
            offers = List.copyOf(offers);
        }
    }

    /**
     * The person chose something to run, from the Run menu, Run…, or a console tab's Run again. The editor saves every
     * unsaved file first, since what runs is what is on disk, and then launches it.
     */
    public static final Topic<RunThis> RUN_THIS_TOPIC = Topic.edge(RunThis.class);

    public record RunThis(Offer offer) {
    }

    /**
     * Start {@code line} in {@code dir} on a pseudo-terminal {@code cols} by {@code rows} ({@link Runner}): one run per
     * id, which the console's tab and every message about the run carry.
     */
    public static final Topic<StartRun> START_RUN_TOPIC = Topic.edge(StartRun.class, StartRun::run);

    public record StartRun(long run, Offer offer, int cols, int rows) {
    }

    /** What run {@code run}'s program wrote, as it wrote it: VT sequences and UTF-8, for the console to draw. */
    public static final Topic<Output> OUTPUT_TOPIC = Topic.edge(Output.class);

    public record Output(long run, String text) {
    }

    /**
     * Run {@code run} is over: its program exited with {@code code}, or was stopped. {@code problem} is why it never
     * started, empty when it did.
     */
    public static final Topic<Ended> ENDED_TOPIC = Topic.edge(Ended.class);

    public record Ended(long run, int code, boolean stopped, String problem) {
    }

    /** Stop run {@code run}: its program is ended, and its terminal released. */
    public static final Topic<StopRun> STOP_RUN_TOPIC = Topic.edge(StopRun.class, StopRun::run);

    public record StopRun(long run) {
    }

    /** {@code text} goes to run {@code run}'s program, as if typed: a key, a paste, or the terminal's own answer. */
    public static final Topic<Typed> TYPED_TOPIC = Topic.edge(Typed.class, Typed::run);

    public record Typed(long run, String text) {
    }

    /**
     * What was typed into Run…, to be checked, remembered for next time and made an {@link Offer} ({@link TypeRun}):
     * the command, the folder it runs in, environment variables one {@code NAME=value} a line, and folders to put
     * ahead of the {@code PATH}, one a line.
     */
    public static final Topic<RunTyped> RUN_TYPED_TOPIC = Topic.edge(RunTyped.class);

    public record RunTyped(String command, String dir, String environment, String path) {
    }

    /** What {@link RunTyped} made: the offer to run, or why there is none ({@code problem}, then no offer). */
    public static final Topic<RunChecked> RUN_CHECKED_TOPIC = Topic.edge(RunChecked.class);

    public record RunChecked(Optional<Offer> offer, String problem) {
    }

    /** Run {@code run}'s terminal is now {@code cols} by {@code rows} cells, which its pseudo-terminal is told. */
    public static final Topic<Fitted> FITTED_TOPIC = Topic.edge(Fitted.class, Fitted::run);

    public record Fitted(long run, int cols, int rows) {
    }

    // ------------------------------------------------------------------ Welcome's repositories

    /**
     * Look for git repositories under {@code root}, breadth first, within Welcome's limits ({@link ScanRepos}). One
     * scan at a time: asking again stops the one going and starts afresh.
     */
    public static final Topic<Scan> SCAN_TOPIC = Topic.edge(Scan.class);

    public record Scan(Path root) {
    }

    /** Stop the scan going, if there is one: Welcome has gone. Its {@link Scanned} still comes. */
    public static final Topic<StopScan> STOP_SCAN_TOPIC = Topic.edge(StopScan.class);

    public record StopScan() {
    }

    /**
     * Repositories just found, in the order found, and how many folders the scan has opened so far. Sent as they are
     * found; one with none says only how far it has got.
     */
    public static final Topic<ReposFound> REPOS_FOUND_TOPIC = Topic.edge(ReposFound.class);

    public record ReposFound(List<Path> repositories, int folders) {
        public ReposFound {
            repositories = List.copyOf(repositories);
        }
    }

    /** How a scan ended, and what it came to. */
    public static final Topic<Scanned> SCANNED_TOPIC = Topic.edge(Scanned.class);

    public record Scanned(Repositories.End end, int folders, int found) {
    }

    /**
     * What Welcome lists under Repositories: those found so far that Recent does not already list, in the order found,
     * and a line saying how the looking goes.
     */
    public static final Topic<Repos> REPOS_TOPIC = Topic.edge(Repos.class);

    public record Repos(List<Path> repositories, String note) {
        public Repos {
            repositories = List.copyOf(repositories);
        }
    }

    // ------------------------------------------------------------------ Welcome's Run with

    /**
     * A Java runtime or a Maven installation: the folder it is installed in (above its {@code bin}), its version as it
     * says it, and who made it.
     */
    public record Tool(Path home, String version, String vendor) {
    }

    /** Find the Java runtimes and Maven installations on this machine, and which are chosen ({@link FindTools}). */
    public static final Topic<ToolsWanted> TOOLS_WANTED_TOPIC = Topic.edge(ToolsWanted.class);

    public record ToolsWanted() {
    }

    /**
     * What {@link FindTools} found, newest first, and the ones chosen for Run: empty for the environment's own (the
     * {@code java} and {@code mvn} the {@code PATH} finds), which is also what a choice whose folder has gone becomes.
     */
    public static final Topic<ToolsFound> TOOLS_FOUND_TOPIC = Topic.edge(ToolsFound.class);

    public record ToolsFound(List<Tool> javas, List<Tool> mavens, Optional<Tool> java, Optional<Tool> maven) {
        public ToolsFound {
            javas = List.copyOf(javas);
            mavens = List.copyOf(mavens);
        }
    }

    /** The Java runtime and Maven Run is to use, empty for the environment's own: kept in the settings ({@link KeepTools}). */
    public static final Topic<ToolsChosen> TOOLS_CHOSEN_TOPIC = Topic.edge(ToolsChosen.class);

    public record ToolsChosen(Optional<Tool> java, Optional<Tool> maven) {
    }

    /** What {@link KeepTools} kept: the choice as the settings now hold it, or why it could not ({@code problem}). */
    public static final Topic<ToolsKept> TOOLS_KEPT_TOPIC = Topic.edge(ToolsKept.class);

    public record ToolsKept(Optional<Tool> java, Optional<Tool> maven, String problem) {
    }
}
