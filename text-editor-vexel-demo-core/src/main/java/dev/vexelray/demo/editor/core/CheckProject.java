package dev.vexelray.demo.editor.core;

import dev.vexelray.demo.editor.core.Messages.FileProblem;
import dev.vexelray.demo.editor.core.Messages.ProjectCheckWanted;
import dev.vexelray.demo.editor.core.Messages.ProjectChecked;
import dev.vexelray.framework.api.Job;
import sibarum.pontif.core.Origin;
import sibarum.pontif.ir.CompileException;
import sibarum.pontif.parser.ParseException;
import sibarum.pontif.runtime.PontifCompiler;
import sibarum.pontif.runtime.RunResult;
import sibarum.pontif.runtime.module.ModuleLoader;
import sibarum.probe.Log;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Every Pontif file of a project checked, as each is on disk: so a file that does not compile is found without being
 * open. What is open is checked as it is typed ({@link CheckText}), and this is the same compile, file by file.
 *
 * <p><b>File by file, not {@code compileProjectDir}.</b> That is the compile {@code pontif run} makes of a project,
 * but it stops at the first error in the whole project, and a library, with no {@code main}, fails it for having no
 * entry module. Compiling each file as {@link CheckText} would gives the first error in each, and reaches a file that
 * nothing requires. Then the project is loaded whole once ({@link ModuleLoader}), for what belongs to no one file
 * alone, such as two files of one module that declare the same name.
 *
 * <p><b>Where an error belongs.</b> An error the compiler places in another file than the one compiled, a module it
 * requires, is that file's; and one the compiler places at a {@code requires} because the module it names will not
 * parse is left to that module's file. A broken library is one red row, not one for everything that uses it.
 *
 * <p>A compile is well under a millisecond for a small file and 70 ms or so for a large module, so a project of a few
 * dozen files is checked in well under a second, on the offload lane.
 */
@Job
public final class CheckProject {

    private static final Log LOG = Log.of("text-editor-vexel-demo.check");

    public ProjectChecked run(ProjectCheckWanted w) {
        Path root = root(w.folder());
        if (root == null) {
            return new ProjectChecked(w.folder(), w.asked(), Optional.empty(), List.of());
        }
        return new ProjectChecked(w.folder(), w.asked(), Optional.of(root), problems(root));
    }

    /** The Pontif project {@code folder} is in: the nearest folder at or above it with a {@code module.toml}, or null. */
    static Path root(Path folder) {
        Path at = folder.toAbsolutePath().normalize();
        return Runs.pontifRoot(at, at.resolve(Runs.MODULE_TOML));
    }

    /** Each file under {@code root} that does not compile, in path order, then any error of the project's own. */
    static List<FileProblem> problems(Path root) {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(Files::isRegularFile).filter(CheckText::checks).sorted().toList();
        } catch (IOException | UncheckedIOException e) {
            return List.of(new FileProblem(Optional.empty(), "The project could not be read: " + e.getMessage()));
        }
        Map<Path, String> found = new LinkedHashMap<>();
        PontifCompiler compiler = new PontifCompiler();
        for (Path file : files) {
            String text;
            try {
                text = Files.readString(file);
            } catch (IOException | UncheckedIOException e) {
                found.putIfAbsent(file, "Not readable: " + e.getMessage());
                continue;
            }
            try {
                if (compiler.compile(text, CheckText.label(root, file), root)
                        instanceof PontifCompiler.CompileResult.Failed failed) {
                    found.putIfAbsent(owner(root, file, failed.error().origin()), failed.error().text());
                }
            } catch (RuntimeException | LinkageError | StackOverflowError e) {
                LOG.warn("the Pontif compiler failed on {}: {}", file, e.toString());
                found.putIfAbsent(file, "The Pontif compiler failed: " + e);
            }
        }
        List<FileProblem> problems = new ArrayList<>();
        found.keySet().stream().sorted()   // in path order, whichever file's compile found it
                .filter(file -> !throughAnother(root, file, found))
                .forEach(file -> problems.add(new FileProblem(Optional.of(file), found.get(file))));
        whole(root, found, problems);
        return problems;
    }

    /**
     * Whether {@code file}'s error is only another file's, met through a {@code requires}: a module that will not
     * parse is reported at the {@code requires} that reached it, naming its file, and that file's own compile has
     * found it already.
     */
    private static boolean throughAnother(Path root, Path file, Map<Path, String> found) {
        String message = found.get(file);
        for (Path other : found.keySet()) {
            if (!other.equals(file) && message.contains("(" + CheckText.label(root, other) + ")")) {
                return true;
            }
        }
        return false;
    }

    /** What loading the project whole finds that no file's own compile did: added to {@code problems}. */
    private static void whole(Path root, Map<Path, String> found, List<FileProblem> problems) {
        RunResult error;
        try {
            ModuleLoader.load(root);
            return;
        } catch (ParseException e) {
            error = RunResult.error("Parse error: " + e.getMessage(), e.origin());
        } catch (CompileException e) {
            error = RunResult.error("Link error: " + e.getMessage(), e.origin());
        } catch (IOException | RuntimeException | LinkageError | StackOverflowError e) {
            LOG.warn("the Pontif project {} could not be loaded: {}", root, e.toString());
            error = RunResult.error("The project could not be loaded: " + e.getMessage());
        }
        Path file = owner(root, null, error.origin());
        if (file == null) {
            problems.add(new FileProblem(Optional.empty(), error.text()));
        } else if (!found.containsKey(file)) {
            problems.add(new FileProblem(Optional.of(file), error.text()));
        }
    }

    /**
     * The file an error is in: the one its origin names under {@code root}, when that is a file there, else
     * {@code compiled}, the file whose compile found it (null for the project's own).
     */
    private static Path owner(Path root, Path compiled, Optional<Origin> origin) {
        if (origin.isPresent() && origin.get().isPresent()) {
            String source = origin.get().source();
            if (source != null && !source.isBlank()) {
                try {
                    Path named = root.resolve(source).normalize();
                    if (named.startsWith(root) && Files.isRegularFile(named)) {
                        return named;
                    }
                } catch (RuntimeException e) {
                    // a source that is no path, a built-in's: the compiled file's own
                }
            }
        }
        return compiled;
    }
}
