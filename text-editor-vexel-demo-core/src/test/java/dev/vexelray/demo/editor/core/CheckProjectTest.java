package dev.vexelray.demo.editor.core;

import dev.vexelray.demo.editor.core.Messages.FileProblem;
import dev.vexelray.demo.editor.core.Messages.ProjectCheckWanted;
import dev.vexelray.demo.editor.core.Messages.ProjectChecked;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every Pontif file of a project checked from disk: which do not compile, open or not. */
class CheckProjectTest {

    private static final String BOOKS = "module my.books\nexports @.{total}\n\nfunction total(n:Int):Int -> n + 1\n";
    private static final String APP = "module my.app\nrequires my.books.{total}\n\ntotal(41)\n";

    @TempDir
    Path dir;

    private Path root;

    @BeforeEach
    void setUp() throws IOException {
        root = dir.toRealPath();
        Files.writeString(root.resolve("module.toml"), "name = \"app\"\n");
    }

    private Path write(String path, String text) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, text);
    }

    private ProjectChecked check(Path folder) {
        return new CheckProject().run(new ProjectCheckWanted(folder, 7));
    }

    private static List<Path> files(ProjectChecked c) {
        return c.problems().stream().map(FileProblem::file).flatMap(Optional::stream).toList();
    }

    @Test
    void aProjectThatCompilesHasNoProblemsEvenWithNoMain() throws IOException {
        write("lib/money/books.ptf", BOOKS);   // a library: no main, which compileProjectDir would refuse
        ProjectChecked c = check(root);
        assertEquals(Optional.of(root), c.project());
        assertEquals(7, c.asked());
        assertEquals(List.of(), c.problems());
    }

    @Test
    void aBrokenFileDeepInTheProjectIsFoundFromAnyFolderInIt() throws IOException {
        write("lib/money/books.ptf", BOOKS);
        write("src/app.ptf", APP);
        Path bad = write("src/deep/er/bad.ptf", "module my.bad\n\nnowhere(1)\n");
        ProjectChecked c = check(root.resolve("lib"));
        assertEquals(Optional.of(root), c.project(), "the project around the folder asked about");
        assertEquals(List.of(bad), files(c));
        assertTrue(c.problems().get(0).message().contains("nowhere"), c.problems().get(0).message());
    }

    @Test
    void aBrokenLibraryIsItsOwnProblemNotEveryUsersToo() throws IOException {
        Path books = write("lib/books.ptf", BOOKS.replace("n + 1", "n +"));
        write("src/app.ptf", APP);
        write("src/other.ptf", APP.replace("my.app", "my.other"));
        assertEquals(List.of(books), files(check(root)));
    }

    @Test
    void everyBrokenFileIsFoundInPathOrder() throws IOException {
        Path a = write("a.ptf", "module my.a\n\nnowhere(1)\n");
        Path b = write("b/b.ptf", "module my.b\n\nfunction f(n:Int):Int -> \n");
        write("c.ptf", "module my.c\n\n1 + 1\n");
        assertEquals(List.of(a, b), files(check(root)));
    }

    @Test
    void twoFilesOfOneModuleThatDeclareTheSameNameAreAProblem() throws IOException {
        write("one.ptf", BOOKS);
        write("two.ptf", BOOKS);
        ProjectChecked c = check(root);
        assertFalse(c.problems().isEmpty(), "a clash between files is found");
    }

    @Test
    void aFolderInNoPontifProjectHasNothingToCheck() throws IOException {
        Path elsewhere = Files.createDirectories(dir.resolve("..").resolve(dir.getFileName() + "-none")).toRealPath();
        try {
            ProjectChecked c = check(elsewhere);
            assertEquals(Optional.empty(), c.project());
            assertEquals(List.of(), c.problems());
        } finally {
            Files.deleteIfExists(elsewhere);
        }
    }
}
