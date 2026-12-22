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
 * or an address mistyped, would be a control that does nothing. The framework knows both halves
 * ({@code Frames.unanswered}); a family, {@code "main.buffer.*"}, it leaves alone, since having none is ordinary.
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

    /** Open's tree is made for the folder it starts at, so Open is opened first. */
    @Test
    void everyFlowStartsOnAWidget() {
        wiring.ui().navigator().picker().startAt(dir, null);
        assertEquals(List.of(), VexelApplication.frames(shell).unanswered());
    }

    @Test
    void theFamilies() {
        assertEquals(DocumentFlows.BUFFERS.replace("*", "7"),
                wiring.ui().workspace().add(7, dir.resolve("a.txt"), "", true).address());
        assertEquals(ConsoleFlows.TERMINALS.replace("*", "3"), wiring.console().entry(3).screen.address());
    }
}
