package dev.vexelray.demo.editor;

import dev.vexelray.framework.shell.Shell;
import dev.vexelray.framework.shell.VexelApplication;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every address a flow starts on is one a widget answers to. A flow names its widget by a string, so a widget renamed,
 * or an address mistyped, would be a control that does nothing and says nothing.
 */
class AddressesTest {

    private static final String HOME = TextEditor.APP + ".home";

    @TempDir
    Path dir;

    private TextEditorAppWiring wiring;
    private Shell shell;

    @BeforeEach
    void build() {
        System.setProperty(HOME, dir.resolve("home").toString());
        wiring = new TextEditorAppWiring();
        shell = VexelApplication.tree(wiring, new String[0]);
    }

    @AfterEach
    void dispose() {
        shell.disposer().close();
        System.clearProperty(HOME);
    }

    @Test
    void theMainWindow() {
        Navigator nav = wiring.ui().navigator();
        assertEquals(List.of(NavigatorFlows.PATH, NavigatorFlows.CRUMBS, NavigatorFlows.EDIT_PATH, NavigatorFlows.FILES,
                        NavigatorFlows.SCRATCHES, NavigatorFlows.NEW_SCRATCH, NavigatorFlows.RENAME,
                        NavigatorFlows.SYMBOLS, NavigatorFlows.SYMBOL_LIST, NavigatorFlows.INDEX),
                List.of(nav.pathAddress(), nav.crumbsAddress(), nav.editAddress(), nav.treeAddress(),
                        nav.scratchAddress(), nav.newScratchAddress(), nav.renameAddress(),
                        nav.symbolFieldAddress(), nav.symbolListAddress(), nav.indexButtonAddress()));
        assertEquals(DocumentFlows.TABS, wiring.ui().workspace().address());
        assertEquals(DocumentFlows.BUFFERS.replace("*", "7"),
                wiring.ui().workspace().add(7, dir.resolve("a.txt"), "", true).address());
    }

    /** Open makes its tree anew for each folder it starts at, and each answers to the same name. */
    @Test
    void open() {
        Picker picker = wiring.ui().navigator().picker();
        assertEquals(OpenFlows.RECENT, picker.recentAddress());
        for (int i = 0; i < 2; i++) {
            picker.startAt(dir, null);
            assertEquals(OpenFlows.TREE, picker.treeAddress());
        }
    }

    @Test
    void theOtherWindows() {
        assertEquals(ConsoleFlows.TABS, wiring.console().address());
        assertEquals(ConsoleFlows.TERMINALS.replace("*", "3"), wiring.console().entry(3).screen.address());
        assertEquals(List.of(RunFlows.GO, RunFlows.COMMAND, RunFlows.DIR), wiring.runDialog().addresses());
        assertEquals(List.of(WelcomeFlows.RECENT, WelcomeFlows.REPOS, WelcomeFlows.JAVA, WelcomeFlows.MAVEN,
                WelcomeFlows.LOOK_AGAIN, WelcomeFlows.NEW_FILE), wiring.welcome().addresses());
    }
}
