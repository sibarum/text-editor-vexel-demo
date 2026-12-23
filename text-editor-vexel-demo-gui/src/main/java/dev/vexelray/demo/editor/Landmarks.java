package dev.vexelray.demo.editor;

/**
 * Every name an automation script may write down, in one place.
 *
 * <p><b>A ref is minted per run; a landmark still means something tomorrow.</b> That is the whole distinction
 * (vexelray-gui/docs/automation.md 5), and it is why these are constants rather than string literals scattered
 * through the view: a landmark is a published contract, so renaming one breaks a script somebody else wrote, and
 * the compiler should be the thing that notices.
 *
 * <p>Where you can, carry <em>state in the accessible name</em>. {@code await <landmark> <text>} is how a driver
 * waits for the application to be ready, and it needs no hook when readiness is declared somewhere the read-model
 * can already see. {@link #STATUS_FILE} works that way: its name is the front tab's title, dot and all, so
 * {@code await status.file notes.md} waits for a file to open and {@code await status.file •} for it to go
 * unsaved.
 */
final class Landmarks {

    /** The tab bar and its pages. */
    static final String TABS = "tabs";

    /** What the editor area shows when no file is open. */
    static final String EMPTY = "empty";

    /** The navigator's path bar: type a folder to show it, a file to open it, a new name to create it. */
    static final String PATH = "path";

    /** The navigator's tree. */
    static final String TREE = "navigator";

    /**
     * The navigator's path: the folder shown (in Open, where its tree starts) and the folder above, a button that goes
     * up into Open; and the pencil beside it, which turns the path into the path bar.
     */
    static final String CRUMBS = "crumbs";
    static final String EDIT_PATH = "edit-path";
    /** Why the path bar's last Enter was refused, in red under it until its text changes. */
    static final String PATH_PROBLEM = "path.problem";

    /** Open's recent folders (the scratches last, once there is one) and its tree of folders. */
    static final String RECENT = "recent";
    static final String PICKER = "picker";

    /** The scratches' heading, in the path's place while they are laid over the files. */
    static final String SCRATCH_MODE = "scratches.mode";

    /** The scratches' tree, laid over the navigator's by Alt+N, and its New scratch button. */
    static final String SCRATCHES = "scratches";
    static final String NEW_SCRATCH = "new-scratch";

    /** The name field Rename… puts above the scratches' tree. */
    static final String RENAME_SCRATCH = "rename-scratch";

    /**
     * Symbols, laid over the navigator's files by Ctrl+T: the name field, the declarations it finds, the line under
     * them saying how many (or that there is no index yet: await it for the answer), and the button that indexes.
     */
    static final String SYMBOLS = "symbols";
    static final String SYMBOL_LIST = "symbols.list";
    static final String SYMBOL_NOTE = "symbols.note";
    static final String INDEX_PROJECT = "symbols.index";
    /** Symbols' header, in the path's place while it is up: there and shown only in Symbols. */
    static final String SYMBOL_MODE = "symbols.mode";

    /** Open's picture of a folder, where the editor stands, and its list of the folder's files. */
    static final String PREVIEW = "preview";
    static final String CONTENTS = "preview.files";

    /** The status line, and its five slots. */
    static final String STATUS = "status";
    static final String STATUS_FILE = "status.file";
    static final String STATUS_MESSAGE = "status.message";
    /** What is wrong with the file in front, as checking it found (Pontif); empty when nothing is. */
    static final String STATUS_PROBLEM = "status.problem";
    static final String STATUS_LANGUAGE = "status.language";
    static final String STATUS_POSITION = "status.position";

    /** The title bar's wordmark: IDE in Jacquard 24's pixel blackletter ({@link Wordmark}). */
    static final String WORDMARK = "wordmark";

    /** The application's New menu in the title bar ({@code TitleBar.menuLandmark}); its items are {@code menu.<label>}. */
    static final String NEW_MENU = "titlebar-menu.new";

    /** The application's View menu in the title bar ({@code TitleBar.menuLandmark}); its items are {@code menu.<label>}. */
    static final String VIEW_MENU = "titlebar-menu.view";

    /** The application's Run menu in the title bar ({@code TitleBar.menuLandmark}); its items are {@code menu.<label>}. */
    static final String RUN_MENU = "titlebar-menu.run";

    /** The console window's tab bar, one tab per run ({@code ottermate --window console}). */
    static final String CONSOLE_TABS = "console.tabs";

    /** Run…'s window ({@code ottermate --window run}): its fields and its Run button. */
    static final String RUN_COMMAND = "run.command";
    static final String RUN_DIR = "run.dir";
    static final String RUN_ENVIRONMENT = "run.environment";
    static final String RUN_PATH = "run.path";
    static final String RUN_GO = "run.go";

    /** The Welcome window's list of recent folders ({@code ottermate --window welcome}). */
    static final String WELCOME_RECENT = "welcome.recent";
    /** Welcome's list of git repositories found in the home folder, and the line under it saying how the looking goes. */
    static final String WELCOME_REPOS = "welcome.repos";
    static final String WELCOME_NOTE = "welcome.note";
    /** Welcome's Run with: the Java runtime and the Maven Run uses, and the button that looks for them again. */
    static final String WELCOME_JAVA = "welcome.java";
    static final String WELCOME_MAVEN = "welcome.maven";
    static final String WELCOME_LOOK_AGAIN = "welcome.look-again";
    /** Welcome's New file: a new, empty file in the main window, untitled until saved. */
    static final String WELCOME_NEW_FILE = "welcome.new-file";
    /** Welcome's Open folder…: any folder, from the system's own picker, which no script can answer (FN-19). */
    static final String WELCOME_OPEN_FOLDER = "welcome.open-folder";

    private Landmarks() {
    }
}
