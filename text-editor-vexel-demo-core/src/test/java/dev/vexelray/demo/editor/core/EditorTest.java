package dev.vexelray.demo.editor.core;

import dev.vexelray.demo.editor.core.Messages.AddTab;
import dev.vexelray.demo.editor.core.Messages.Caption;
import dev.vexelray.demo.editor.core.Messages.Close;
import dev.vexelray.demo.editor.core.Messages.CloseTabs;
import dev.vexelray.demo.editor.core.Messages.Create;
import dev.vexelray.demo.editor.core.Messages.Created;
import dev.vexelray.demo.editor.core.Messages.Dropping;
import dev.vexelray.demo.editor.core.Messages.Made;
import dev.vexelray.demo.editor.core.Messages.Moved;
import dev.vexelray.demo.editor.core.Messages.Relocated;
import dev.vexelray.demo.editor.core.Messages.Edited;
import dev.vexelray.demo.editor.core.Messages.FileRead;
import dev.vexelray.demo.editor.core.Messages.Find;
import dev.vexelray.demo.editor.core.Messages.Flush;
import dev.vexelray.demo.editor.core.Messages.Found;
import dev.vexelray.demo.editor.core.Messages.FrontTab;
import dev.vexelray.demo.editor.core.Messages.Go;
import dev.vexelray.demo.editor.core.Messages.Kind;
import dev.vexelray.demo.editor.core.Messages.StartRun;
import dev.vexelray.demo.editor.core.Messages.Offer;
import dev.vexelray.demo.editor.core.Messages.RunThis;
import dev.vexelray.demo.editor.core.Messages.Open;
import dev.vexelray.demo.editor.core.Messages.Plain;
import dev.vexelray.demo.editor.core.Messages.ProjectFound;
import dev.vexelray.demo.editor.core.Messages.ProjectWanted;
import dev.vexelray.demo.editor.core.Messages.Read;
import dev.vexelray.demo.editor.core.Messages.Recall;
import dev.vexelray.demo.editor.core.Messages.Recalled;
import dev.vexelray.demo.editor.core.Messages.Recent;
import dev.vexelray.demo.editor.core.Messages.Remember;
import dev.vexelray.demo.editor.core.Messages.Retitle;
import dev.vexelray.demo.editor.core.Messages.RevealAsked;
import dev.vexelray.demo.editor.core.Messages.RevealRow;
import dev.vexelray.demo.editor.core.Messages.Save;
import dev.vexelray.demo.editor.core.Messages.SaveFailed;
import dev.vexelray.demo.editor.core.Messages.ScratchMade;
import dev.vexelray.demo.editor.core.Messages.PathRefused;
import dev.vexelray.demo.editor.core.Messages.ShowFolder;
import dev.vexelray.demo.editor.core.Messages.Status;
import dev.vexelray.demo.editor.core.Messages.Why;
import dev.vexelray.demo.editor.core.Messages.Write;
import dev.vexelray.demo.editor.core.Messages.Written;
import dev.vexelray.demo.editor.core.Messages.OpenProject;
import dev.vexelray.demo.editor.core.Messages.Welcome;
import dev.vexelray.demo.editor.core.Messages.Repos;
import dev.vexelray.demo.editor.core.Messages.ReposFound;
import dev.vexelray.demo.editor.core.Messages.Scan;
import dev.vexelray.demo.editor.core.Messages.Scanned;
import dev.vexelray.demo.editor.core.Messages.StopScan;
import dev.vexelray.runtime.core.Answer;
import dev.vexelray.runtime.core.Ask;
import dev.vexelray.framework.core.CloseAnswer;
import dev.vexelray.framework.core.CloseRequested;
import dev.vexelray.framework.core.WindowClosed;
import dev.vexelray.framework.core.WindowCommand;
import dev.vexelray.framework.core.WindowOpened;
import dev.vexelray.runtime.api.Retrigger;
import dev.vexelray.runtime.flow.Flow;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sibarum.atchung.Atchung;
import sibarum.atchung.Fatal;
import sibarum.atchung.HandClock;
import sibarum.atchung.Inbox;
import sibarum.atchung.Ledger;
import sibarum.atchung.Step;
import sibarum.atchung.TimedOut;
import sibarum.atchung.Tick;
import sibarum.atchung.Topic;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The controller, alone: no window and no jobs. The {@link Editor} owns an inbox on a tick of this test's, as it will
 * own one on the framework's, and each test publishes what the view or a job would and runs the tick, then reads what
 * the editor sent. The jobs' replies are published by hand, which is what makes the interesting orders (a write that
 * fails, an answer to a question already answered) as easy to test as the common one.
 *
 * <p>The close tests are the witness of {@code docs/plans/chains.md}: closing a document with unsaved work is one
 * chain, from the message that asks to its end, whichever way the person answers.
 */
class EditorTest {

    @TempDir
    Path dir;

    private Fatal previous;
    private Atchung bus;
    private Tick tick;
    private HandClock clock;
    private Editor editor;
    /** Everything the editor sent, in order. */
    private final List<Object> sent = new ArrayList<>();
    /** What FindProject answers next, in the reveal flow this test builds. */
    private final java.util.ArrayDeque<ProjectFound> projects = new java.util.ArrayDeque<>();
    /** What ReadSession answers next, in the recall flow this test builds. */
    private final java.util.ArrayDeque<Recalled> sessions = new java.util.ArrayDeque<>();
    /** How many times ReadSession was asked. */
    private int recalls;
    /** The flows' jobs this test was asked to run, run once the tick that asked them has. */
    private final java.util.ArrayDeque<Runnable> jobs = new java.util.ArrayDeque<>();

    @BeforeEach
    void build() {
        previous = Atchung.fatal();
        Atchung.onFatal(Fatal.THROW);
        bus = Atchung.create();
        clock = new HandClock(bus);
        // Time is the test's: a bound is kept by this clock, and a default bound that runs out fails the test.
        tick = bus.tick(null).alarm(clock).whenOverdue(Tick.Overdue.FAIL);
        editor = wired();
        Inbox heard = tick.inbox("heard");
        for (Topic<?> t : List.of(Messages.SHOW_FOLDER_TOPIC, Messages.PATH_REFUSED_TOPIC, Messages.ADD_TAB_TOPIC, Messages.FRONT_TAB_TOPIC,
                Messages.CLOSE_TABS_TOPIC, Messages.RETITLE_TOPIC, Messages.CAPTION_TOPIC, Messages.STATUS_TOPIC,
                Ask.TOPIC, Messages.FLUSH_TOPIC, Messages.SAVE_FAILED_TOPIC, CloseAnswer.TOPIC,
                Messages.READ_TOPIC, Messages.WRITE_TOPIC, Messages.FIND_TOPIC, Messages.CREATE_TOPIC,
                Messages.RECALL_TOPIC, Messages.REMEMBER_TOPIC, Messages.PLAIN_TOPIC, Messages.RECENT_TOPIC,
                Messages.DROPPING_TOPIC, Messages.MOVED_TOPIC, Messages.START_RUN_TOPIC, Messages.PROJECT_WANTED_TOPIC,
                Messages.REVEAL_ROW_TOPIC, Messages.WELCOME_TOPIC, WindowCommand.TOPIC, Messages.SCAN_TOPIC,
                Messages.STOP_SCAN_TOPIC, Messages.REPOS_TOPIC, Messages.NEW_SCRATCH_TOPIC, dev.vexelray.framework.core.PickFile.TOPIC)) {
            listen(heard, t);
        }
    }

    /**
     * The editor as the generated wiring builds it (runtime flows plan F6): its ledger's builder made from
     * {@link Editor.State#INITIAL}, the steps of {@code -gui}'s {@code Closings} declared on it first, and those flows'
     * coordinators on this test's tick. The flows' links are written again here as {@code Closings} writes them, since a
     * {@code -core} test cannot reach the wiring {@code -gui} generates; {@code ViewTest} runs the generated ones.
     */
    private Editor wired() {
        Ledger.Builder<Editor.State> b = Ledger.of(Editor.State.INITIAL);
        Step<Editor.State, Close> closeAsked = b.step("closeTabs.closeAsked", Editor::closeAsked);
        Step<Editor.State, Editor.Unsaved> ask = b.step("closeTabs.ask", Editor::ask);
        Step<Editor.State, Editor.Confirmed> saveThem = b.step("closeTabs.saveThem", Editor::saveThem);
        Step<Editor.State, Editor.Declined> discard = b.step("closeTabs.discard", Editor::discard);
        Step<Editor.State, Editor.Stop> stop = b.step("closeTabs.stop", Editor::stop);
        Step<Editor.State, Editor.Ready> finish = b.step("closeTabs.finish", Editor::finish);
        Step<Editor.State, TimedOut> late = b.step("closeTabs.late", Editor::late);
        Step<Editor.State, CloseRequested> quitAsked = b.step("quitting.quitAsked", Editor::quitAsked);
        Step<Editor.State, Editor.Unsaved> quitAsk = b.step("quitting.ask", Editor::ask);
        Step<Editor.State, Editor.Confirmed> quitSave = b.step("quitting.saveThem", Editor::saveThem);
        Step<Editor.State, Editor.Declined> quitDiscard = b.step("quitting.discard", Editor::discard);
        Step<Editor.State, Editor.Stop> quitStop = b.step("quitting.stop", Editor::stop);
        Step<Editor.State, Editor.Ready> quitFinish = b.step("quitting.finish", Editor::finish);
        Step<Editor.State, TimedOut> quitLate = b.step("quitting.late", Editor::late);
        Step<Editor.State, RunThis> runAsked = b.step("run.runAsked", Editor::runAsked);
        Step<Editor.State, Editor.Ready> launch = b.step("run.launch", Editor::launch);
        Step<Editor.State, Editor.Failed> notRun = b.step("run.notRun", Editor::notRun);
        Step<Editor.State, TimedOut> runLate = b.step("run.runLate", Editor::runLate);
        Step<Editor.State, ProjectFound> projectFound = b.step("reveal.projectFound", Editor::projectFound);
        Step<Editor.State, Recalled> recalled = b.step("recall.recalled", Editor::recalled);
        Step<Editor.State, FileRead> fileRead = b.step("open.fileRead", Editor::fileRead);
        Step<Editor.State, Found> found = b.step("find.found", Editor::found);
        Step<Editor.State, Created> created = b.step("create.created", Editor::created);

        Editor built = new Editor(tick.inbox("editor"), b);
        Ledger<Editor.State> ledger = b.built();
        Flow.on("closeTabs", Messages.CLOSE_TOPIC)
                .then(Close.class, Flow.mutate(ledger, closeAsked))
                .then(Editor.Unsaved.class, Flow.mutate(ledger, ask))
                .then(Editor.Confirmed.class, Flow.mutate(ledger, saveThem))
                .or(Editor.Declined.class, Flow.mutate(ledger, discard))
                .or(Editor.Cancelled.class, Flow.mutate(ledger, stop))
                .then(Editor.Ready.class, Flow.mutate(ledger, finish))
                .or(Editor.Failed.class, Flow.mutate(ledger, stop))
                .or(TimedOut.class, Flow.mutate(ledger, late))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("closeTabs"), bus);
        // The framework asks the quit by its address; this test's requests are addressed to no one, as a test's are.
        Flow.on("quitting", CloseRequested.TOPIC)
                .then(CloseRequested.class, Flow.mutate(ledger, quitAsked))
                .then(Editor.Unsaved.class, Flow.mutate(ledger, quitAsk))
                .then(Editor.Confirmed.class, Flow.mutate(ledger, quitSave))
                .or(Editor.Declined.class, Flow.mutate(ledger, quitDiscard))
                .or(Editor.Cancelled.class, Flow.mutate(ledger, quitStop))
                .then(Editor.Ready.class, Flow.mutate(ledger, quitFinish))
                .or(Editor.Failed.class, Flow.mutate(ledger, quitStop))
                .or(TimedOut.class, Flow.mutate(ledger, quitLate))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("quitting"), bus);
        Flow.on("run", Messages.RUN_THIS_TOPIC)
                .then(RunThis.class, Flow.mutate(ledger, runAsked))
                .then(Editor.Ready.class, Flow.mutate(ledger, launch))
                .or(Editor.Failed.class, Flow.mutate(ledger, notRun))
                .or(TimedOut.class, Flow.mutate(ledger, runLate))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("run"), bus);
        // The job is this test's: what it was asked is sent, and it answers what the test queued, or no project.
        Flow.on("recall", WindowOpened.TOPIC)
                .then(WindowOpened.class, Flow.decide((WindowOpened o) -> o.main() ? new Recall() : o))
                .then(Recall.class, Flow.work((Recall r) -> {
                    recalls++;
                    return java.util.Objects.requireNonNull(sessions.poll(), "no session queued for ReadSession");
                })).forever()
                .then(Recalled.class, Flow.mutate(ledger, recalled))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("recall"), bus, jobs::add);
        Flow.on("reveal", Messages.REVEAL_ASKED_TOPIC)
                .then(RevealAsked.class, Flow.decide((RevealAsked r) -> new ProjectWanted(r.file())))
                .then(ProjectWanted.class, Flow.work((ProjectWanted w) -> {
                    sent.add(w);
                    ProjectFound queued = projects.poll();
                    return queued != null ? queued : new ProjectFound(w.file(), Optional.empty());
                })).forever()
                .then(ProjectFound.class, Flow.mutate(ledger, projectFound))
                .retrigger(Retrigger.RESTART)
                .build(tick.inbox("reveal"), bus, jobs::add);
        // The trips that start on the editor's own request (open, find, create): the test tells the job's answer, as the job would give
        // it, whether or not the editor asked, and it goes to the step the trip's flow hands it to.
        Flow.on("open", Messages.FILE_READ_TOPIC)
                .then(FileRead.class, Flow.mutate(ledger, fileRead))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("open"), bus);
        Flow.on("find", Messages.FOUND_TOPIC)
                .then(Found.class, Flow.mutate(ledger, found))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("find"), bus);
        Flow.on("create", Messages.CREATED_TOPIC)
                .then(Created.class, Flow.mutate(ledger, created))
                .retrigger(Retrigger.MANY)
                .build(tick.inbox("create"), bus);
        return built;
    }

    @AfterEach
    void restoreTheFatalPolicy() {
        Atchung.onFatal(previous);
    }

    private <T> void listen(Inbox heard, Topic<T> topic) {
        heard.subscribe(topic, sent::add, 256);
    }

    /** Publish {@code message} as its sender would, and run the tick until nothing is left to deliver. */
    private <T> void tell(Topic<T> topic, T message) {
        bus.publish(topic, message);
        tick.run(System.nanoTime() + 60_000_000_000L);
        while (!jobs.isEmpty()) {   // a flow's job answers later, as on the job lane: after the tick that asked it
            jobs.poll().run();
            tick.run(System.nanoTime() + 60_000_000_000L);
        }
    }

    /** What was sent of one kind, in order, and forget everything sent so far. */
    private <T> List<T> took(Class<T> kind) {
        List<T> out = sent.stream().filter(kind::isInstance).map(kind::cast).toList();
        sent.clear();
        return out;
    }

    /** The main window opens, and ReadSession answers {@code r}. */
    private void recall(Recalled r) {
        sessions.add(r);
        tell(WindowOpened.TOPIC, new WindowOpened(CloseRequested.MAIN));
    }

    /** What ReadSession would answer, with no recent folders and started in {@code dir}. */
    private Recalled recalled(Optional<Path> folder, List<Path> files, Optional<Path> front, List<Path> arguments) {
        return new Recalled(folder, files, front, List.of(), arguments, dir, dir);
    }

    /**
     * Start as a launch with nothing named does: the session recalled, Welcome up, and the person choosing the folder
     * the last session showed (or the one started in). Forgets what Welcome sent.
     */
    private void start(Recalled r) {
        recall(r);
        chosen(r);
    }

    /** The person chooses the folder {@code r} would show in Welcome. Forgets what was sent before. */
    private void chosen(Recalled r) {
        sent.clear();
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(r.folder().orElse(r.started())));
        sent.removeIf(m -> m instanceof WindowCommand || m instanceof StopScan);
    }

    private Path file(String name) {
        return dir.resolve(name).toAbsolutePath().normalize();
    }

    /** Open {@code name} as the reader would answer it, and return the new tab's id. */
    private long opened(String name, String text) {
        Path file = file(name);
        tell(Messages.OPEN_TOPIC, new Open(file, true));
        assertEquals(List.of(new Read(file, Why.OPEN, true)), took(Read.class));
        tell(Messages.FILE_READ_TOPIC, new FileRead(file, Why.OPEN, true, text, false, "", ""));
        List<AddTab> added = took(AddTab.class);
        assertEquals(1, added.size());
        return added.getFirst().id();
    }

    /** Open {@code name} and type into it. */
    private long unsaved(String name) {
        long id = opened(name, name);
        tell(Messages.EDITED_TOPIC, new Edited(id, true));
        sent.clear();
        return id;
    }

    // ------------------------------------------------------------------ opening

    @Test
    void openingReadsTheFileThenAddsATabInFront() {
        Path file = file("a.txt");
        tell(Messages.OPEN_TOPIC, new Open(file, true));
        assertEquals(List.of(new Read(file, Why.OPEN, true)), took(Read.class));
        tell(Messages.FILE_READ_TOPIC, new FileRead(file, Why.OPEN, true, "hello", false, "", ""));
        assertTrue(sent.contains(new AddTab(1, file, "hello", true)));
        assertTrue(sent.contains(new Caption("a.txt")));
        assertTrue(sent.contains(new Status("Opened a.txt", false)));
    }

    @Test
    void openingAnOpenFileFrontsItRatherThanReadingItAgain() {
        long a = opened("a.txt", "a");
        opened("b.txt", "b");
        tell(Messages.OPEN_TOPIC, new Open(dir.resolve("a.txt"), true));
        assertEquals(List.of(new FrontTab(a, true)), took(FrontTab.class));
        assertTrue(took(Read.class).isEmpty());
    }

    @Test
    void aSecondClickWhileTheFirstIsBeingReadReadsNothingMore() {
        Path file = file("a.txt");
        tell(Messages.OPEN_TOPIC, new Open(file, true));
        tell(Messages.OPEN_TOPIC, new Open(file, true));
        assertEquals(1, took(Read.class).size());
    }

    @Test
    void aFileThatCannotBeOpenedIsRefusedOnTheStatusLine() {
        Path blob = file("blob.bin");
        tell(Messages.OPEN_TOPIC, new Open(blob, true));
        tell(Messages.FILE_READ_TOPIC, new FileRead(blob, Why.OPEN, true, "", false, "", "it is binary"));
        assertTrue(sent.contains(new Status("Could not open blob.bin: it is binary", true)));
        assertTrue(took(AddTab.class).isEmpty());
        tell(Messages.OPEN_TOPIC, new Open(blob, true));
        assertEquals(1, took(Read.class).size(), "a refusal does not leave the file marked as being read");
    }

    @Test
    void goingUnsavedRetitlesTheTabAndTheCaption() {
        long a = opened("a.txt", "a");
        tell(Messages.EDITED_TOPIC, new Edited(a, true));
        assertTrue(sent.contains(new Retitle(a, "• a.txt")));
        assertTrue(sent.contains(new Caption("• a.txt")));
    }

    @Test
    void thePathBarCreatesANameThatIsNotThereYetInTheFolderShown() {
        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        sent.clear();
        tell(Messages.GO_TOPIC, new Go("new.txt"));
        Path wanted = file("new.txt");
        assertEquals(List.of(new Find(wanted, Why.GO)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(wanted, Why.GO, Kind.NEW));
        assertEquals(List.of(new Create(wanted, Made.FILE)), took(Create.class));
        tell(Messages.CREATED_TOPIC, new Created(wanted, Made.FILE, "", true, "", ""));
        assertTrue(sent.contains(new ShowFolder(dir)), "the folder is listed again");
        List<AddTab> added = took(AddTab.class);
        assertEquals(1, added.size());
        tell(Messages.SAVE_TOPIC, new Save(added.getFirst().id(), "x", true));
        assertTrue(took(Write.class).getFirst().crlf(), "a new file has the line endings its job said");
    }

    /** A folder the person goes to is a swap the view records; a session's is not. */
    @Test
    void aFolderGoneToIsUndoableAndARestoredOneIsNot() {
        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        assertEquals(List.of(new ShowFolder(dir, false)), took(ShowFolder.class));
        sent.clear();

        Path other = dir.resolve("other");
        tell(Messages.GO_TOPIC, new Go(other.toString()));
        tell(Messages.FOUND_TOPIC, new Found(other, Why.GO, Kind.FOLDER));
        assertEquals(List.of(new ShowFolder(other, true)), took(ShowFolder.class));
    }

    /** An undo's Go only shows a folder shown before: not recorded again, and never made where it has gone. */
    @Test
    void goingBackShowsTheFolderAndMakesNothing() {
        showing(dir);
        Path back = dir.resolve("back");
        tell(Messages.GO_TOPIC, new Go(back.toString(), false));
        assertEquals(List.of(new Find(back, Why.GO_BACK)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(back, Why.GO_BACK, Kind.FOLDER));
        assertEquals(List.of(new ShowFolder(back, false)), took(ShowFolder.class));

        sent.clear();
        tell(Messages.FOUND_TOPIC, new Found(back, Why.GO_BACK, Kind.NEW));
        assertTrue(sent.stream().noneMatch(m -> m instanceof Create), "nothing made where it was");
        assertTrue(sent.stream().noneMatch(m -> m instanceof PathRefused), "not the path bar's to put right");
        assertTrue(sent.stream().anyMatch(m -> m instanceof Status st && st.alert()), "said");
    }

    /** What the path bar asked for and could not have is said, and told to the view so the bar opens again. */
    @Test
    void thePathBarsRefusalsAreToldToTheView() {
        showing(dir);
        Path nowhere = dir.resolve("no/such/thing.txt");
        tell(Messages.FOUND_TOPIC, new Found(nowhere, Why.GO, Kind.NOWHERE));
        assertEquals(1, took(PathRefused.class).size());

        sent.clear();
        Path file = dir.resolve("a.txt");
        tell(Messages.FOUND_TOPIC, new Found(file, Why.GO_FOLDER, Kind.FILE));
        assertEquals(1, took(PathRefused.class).size(), "a file where a folder was asked for");
    }

    @Test
    void aNameEndingInASeparatorIsAFolderToMake() {
        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        sent.clear();
        tell(Messages.GO_TOPIC, new Go("made" + java.io.File.separator));
        Path wanted = file("made");
        assertEquals(List.of(new Find(wanted, Why.GO_FOLDER)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(wanted, Why.GO_FOLDER, Kind.NEW));
        assertEquals(List.of(new Create(wanted, Made.FOLDER)), took(Create.class));
        tell(Messages.CREATED_TOPIC, new Created(wanted, Made.FOLDER, "", true, "", ""));
        assertTrue(sent.contains(new ShowFolder(dir)), "the folder is listed again");
        assertTrue(sent.contains(new Status("Created folder made", false)));
        assertTrue(took(AddTab.class).isEmpty(), "a folder opens no tab");
    }

    @Test
    void aFolderAskedForWhereAFileIsIsRefused() {
        Path there = file("a.txt");
        tell(Messages.FOUND_TOPIC, new Found(there, Why.GO_FOLDER, Kind.FILE));
        assertTrue(sent.contains(new Status("A file is there, not a folder: a.txt", true)));
        assertTrue(took(Read.class).isEmpty(), "the file is not opened");
    }

    // ------------------------------------------------------------------ closing: the witness

    @Test
    void closingASavedTabClosesItWithoutAsking() {
        long a = opened("a.txt", "a");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        assertEquals(List.of(new CloseTabs(List.of(a))), sent.stream().filter(CloseTabs.class::isInstance).toList());
        assertTrue(took(Ask.class).isEmpty());
        assertTrue(editor.state().closings().isEmpty(), "nothing is left waiting");
    }

    @Test
    void closingAnUnsavedTabAsksAndNothingClosesWhileThePersonDecides() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        Ask ask = took(Ask.class).getFirst();
        assertEquals("Unsaved changes", ask.title());
        assertEquals("Save the changes to a.txt before closing it?", ask.message());
        assertEquals(List.of("Save", "Don't save", "Cancel"), ask.buttons(), "default first, cancel last");
        assertEquals(1, editor.state().closings().size());
        assertTrue(editor.state().doc().entry(a) != null, "the tab is still open");
    }

    @Test
    void dontSaveClosesWithoutWriting() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        tell(Answer.TOPIC, took(Ask.class).getFirst().answer(1));
        assertTrue(sent.contains(new CloseTabs(List.of(a))));
        assertTrue(took(Write.class).isEmpty(), "Don't save does not save");
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void saveWritesThenClosesOnceTheWriteHasLanded() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        tell(Answer.TOPIC, took(Ask.class).getFirst().answer(0));
        assertEquals(List.of(new Flush(List.of(a))), took(Flush.class));
        tell(Messages.SAVE_TOPIC, new Save(a, "typed", true));
        Write w = took(Write.class).getFirst();
        assertEquals("typed", w.text());
        assertTrue(editor.state().doc().entry(a) != null, "nothing closes before the write lands");
        tell(Messages.WRITTEN_TOPIC, new Written(a, w.path(), ""));
        assertTrue(sent.contains(new CloseTabs(List.of(a))));
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void cancelClosesNothingAndForgetsTheQuestion() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        Ask question = took(Ask.class).getFirst();
        tell(Answer.TOPIC, question.answer(2));
        assertTrue(took(CloseTabs.class).isEmpty());
        assertTrue(editor.state().closings().isEmpty());
        tell(Answer.TOPIC, question.answer(1));
        assertTrue(took(CloseTabs.class).isEmpty(), "an answer to a question no longer asked does nothing");
    }

    @Test
    void severalTabsAreOneMessageAndOneQuestionAboutTheUnsavedOnes() {
        long a = opened("a.txt", "a");
        long b = unsaved("b.txt");
        long c = unsaved("c.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a, b, c)));
        List<Ask> asked = took(Ask.class);
        assertEquals(1, asked.size());
        assertEquals("2 files have unsaved changes: b.txt, c.txt.", asked.getFirst().message());
        tell(Answer.TOPIC, asked.getFirst().answer(1));
        assertEquals(List.of(new CloseTabs(List.of(a, b, c))), took(CloseTabs.class));
    }

    @Test
    void aSecondAnswerWhileTheSavesAreUnderWayChangesNothing() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        Ask question = took(Ask.class).getFirst();
        tell(Answer.TOPIC, question.answer(0));
        tell(Answer.TOPIC, question.answer(1));
        assertTrue(took(CloseTabs.class).isEmpty(), "the run waits on the write, not on another answer");
    }

    // ------------------------------------------------------------------ scratches

    /** A scratch as {@code MakeScratch} would answer it: opened, and its tab's id returned. */
    private long scratch(String name) {
        Path made = file(name);
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(made, false, ""));
        List<AddTab> added = took(AddTab.class);
        assertEquals(List.of(new AddTab(added.getFirst().id(), made, "", true)), added);
        return added.getFirst().id();
    }

    @Test
    void aNewScratchOpensEmptyInFrontAndIsSaid() {
        Path made = file("2026-11-01-1432.md");
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(made, false, ""));
        assertTrue(sent.contains(new AddTab(1, made, "", true)));
        assertTrue(sent.contains(new Status("New scratch 2026-11-01-1432.md", false)));
        assertEquals(java.util.Set.of(made), editor.state().fresh());
    }

    @Test
    void aScratchThatCouldNotBeMadeIsRefused() {
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(dir, false, "denied"));
        assertTrue(sent.contains(new Status("Could not make a scratch: denied", true)));
        assertTrue(took(AddTab.class).isEmpty());
    }

    @Test
    void aNewScratchInTheFolderShownListsItAgain() {
        start(recalled(Optional.empty(), List.of(), Optional.empty(), List.of()));
        sent.clear();
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(file("t.md"), false, ""));
        assertEquals(List.of(new ShowFolder(dir)), took(ShowFolder.class));
    }

    @Test
    void aFreshScratchClosedGoesAgainAndAnotherFileDoesNot() {
        long s = scratch("s.md");
        long a = opened("a.txt", "a");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(s, a)));
        assertEquals(List.of(new Dropping(file("s.md"))), took(Dropping.class));
        assertTrue(editor.state().fresh().isEmpty());
    }

    @Test
    void aScratchWrittenToIsKeptWhenClosed() {
        long s = scratch("s.md");
        tell(Messages.SAVE_TOPIC, new Save(s, "note", true));
        tell(Messages.WRITTEN_TOPIC, new Written(s, took(Write.class).getFirst().path(), ""));
        tell(Messages.CLOSE_TOPIC, new Close(List.of(s)));
        assertTrue(took(Dropping.class).isEmpty());
    }

    @Test
    void quittingTakesFreshScratchesAway() {
        scratch("s.md");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 5));
        assertEquals(List.of(new Dropping(file("s.md"))), sent.stream().filter(Dropping.class::isInstance).toList());
        assertEquals(List.of(new CloseAnswer(5, true)), took(CloseAnswer.class));
    }

    @Test
    void aTabOnAScratchRenamedFollowsItUnsavedWorkAndAll() {
        long s = scratch("s.md");
        tell(Messages.EDITED_TOPIC, new Edited(s, true));
        sent.clear();
        tell(Messages.RELOCATED_TOPIC, new Relocated(file("s.md"), file("s.java"), true, ""));
        assertEquals(List.of(new Moved(s, file("s.java"))), sent.stream().filter(Moved.class::isInstance).toList());
        assertTrue(sent.contains(new Retitle(s, "• s.java")));
        assertTrue(sent.contains(new Caption("• s.java")));
        assertTrue(sent.contains(new Status("Renamed s.java", false)));
        assertTrue(editor.state().fresh().isEmpty(), "a scratch given a name is kept");
        sent.clear();

        tell(Messages.SAVE_TOPIC, new Save(s, "x", true));
        assertEquals(file("s.java"), took(Write.class).getFirst().path(), "saved to where it is now");
    }

    @Test
    void tabsUnderAFolderMovedFollowIt() {
        Path from = file("notes");
        Path to = file("kept").resolve("notes");
        long a = scratch("notes/a.md");
        long b = opened("b.txt", "b");
        tell(Messages.RELOCATED_TOPIC, new Relocated(from, to, true, ""));
        assertEquals(List.of(new Moved(a, to.resolve("a.md"))),
                sent.stream().filter(Moved.class::isInstance).toList());
        assertTrue(sent.contains(new Status("Moved notes", false)));
        assertEquals(to.resolve("a.md"), editor.state().doc().entry(a).path());
        assertEquals(file("b.txt"), editor.state().doc().entry(b).path(), "another file stays where it was");
    }

    @Test
    void theFolderShownFollowsAMoveOfItAndIsListedAgainForOneInIt() {
        start(recalled(Optional.empty(), List.of(), Optional.empty(), List.of()));
        sent.clear();
        tell(Messages.RELOCATED_TOPIC, new Relocated(file("a.md"), file("b.md"), true, ""));
        assertEquals(List.of(new ShowFolder(dir)), took(ShowFolder.class), "listed again");

        Path elsewhere = dir.resolve("elsewhere").toAbsolutePath().normalize();
        tell(Messages.RELOCATED_TOPIC, new Relocated(dir, elsewhere, true, ""));
        assertEquals(List.of(new ShowFolder(elsewhere)), took(ShowFolder.class));
        assertEquals(elsewhere, editor.state().doc().folder());
    }

    @Test
    void aMoveThatDidNotLandIsSaidAndMovesNoTab() {
        long s = scratch("s.md");
        sent.clear();
        tell(Messages.RELOCATED_TOPIC, new Relocated(file("s.md"), file("t.md"), true, "there is already a t.md there"));
        assertTrue(sent.contains(new Status("Could not rename s.md: there is already a t.md there", true)));
        assertTrue(took(Moved.class).isEmpty());
        assertEquals(file("s.md"), editor.state().doc().entry(s).path());
        assertEquals(java.util.Set.of(file("s.md")), editor.state().fresh(), "still fresh");
    }

    // ------------------------------------------------------------------ quitting: the same run, another way in

    @Test
    void quittingWithNothingUnsavedProceedsWithoutAsking() {
        opened("a.txt", "a");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 7));
        assertEquals(List.of(new CloseAnswer(7, true)), sent.stream().filter(CloseAnswer.class::isInstance).toList());
        assertTrue(took(Ask.class).isEmpty());
    }

    @Test
    void saveAllThenQuitProceedsOnceEveryWriteHasLanded() {
        long a = unsaved("a.txt");
        long c = unsaved("c.txt");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 9));
        Ask ask = took(Ask.class).getFirst();
        assertEquals("Quit with unsaved changes?", ask.title());
        tell(Answer.TOPIC, ask.answer(0));
        assertEquals(List.of(new Flush(List.of(a, c))), took(Flush.class));

        tell(Messages.SAVE_TOPIC, new Save(a, "1a", true));
        tell(Messages.SAVE_TOPIC, new Save(c, "2c", true));
        List<Write> writes = took(Write.class);
        assertEquals(List.of("1a", "2c"), writes.stream().map(Write::text).toList());
        tell(Messages.WRITTEN_TOPIC, new Written(a, writes.get(0).path(), ""));
        assertTrue(took(CloseAnswer.class).isEmpty(), "one of two has landed");
        tell(Messages.WRITTEN_TOPIC, new Written(c, writes.get(1).path(), ""));
        assertEquals(List.of(new CloseAnswer(9, true)), took(CloseAnswer.class));
        assertTrue(editor.state().doc().entry(a) != null, "a quit closes the window, not the tabs");
    }

    @Test
    void aWriteThatFailsCancelsTheQuitAndSaysWhy() {
        long a = unsaved("a.txt");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 3));
        tell(Answer.TOPIC, took(Ask.class).getFirst().answer(0));
        tell(Messages.SAVE_TOPIC, new Save(a, "x", true));
        Write w = took(Write.class).getFirst();
        tell(Messages.WRITTEN_TOPIC, new Written(a, w.path(), "disk full"));
        assertTrue(sent.contains(new SaveFailed(a)));
        assertTrue(sent.contains(new Status("Could not save a.txt: disk full", true)));
        assertEquals(List.of(new CloseAnswer(3, false)), took(CloseAnswer.class));
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void theQuestionWaitsForThePersonHoweverLongTheyTake() {
        long a = unsaved("a.txt");
        tell(Messages.CLOSE_TOPIC, new Close(List.of(a)));
        Ask question = took(Ask.class).getFirst();
        clock.advance(Duration.ofHours(1));
        tell(Answer.TOPIC, question.answer(1));
        assertEquals(List.of(new CloseTabs(List.of(a))), took(CloseTabs.class), "Don't save, an hour later, still closed it");
    }

    @Test
    void savesThatNeverLandStopTheQuitAfterTheDefaultBoundAndSaySo() {
        tick.whenOverdue(Tick.Overdue.TRACE);   // the default running out is what this test is about
        long a = unsaved("a.txt");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 5));
        tell(Answer.TOPIC, took(Ask.class).getFirst().answer(0));
        tell(Messages.SAVE_TOPIC, new Save(a, "x", true));
        Write w = took(Write.class).getFirst();

        clock.advance(Tick.DEFAULT_BOUND);
        tick.run(System.nanoTime() + 60_000_000_000L);

        assertTrue(sent.contains(new Status("Saving took too long, so nothing was closed", true)));
        assertEquals(List.of(new CloseAnswer(5, false)), took(CloseAnswer.class), "the window stays");
        assertTrue(editor.state().closings().isEmpty());
        tell(Messages.WRITTEN_TOPIC, new Written(a, w.path(), ""));
        assertTrue(took(CloseAnswer.class).isEmpty(), "the write that landed late answered nothing a second time");
    }

    @Test
    void cancellingAQuitKeepsTheWindow() {
        unsaved("a.txt");
        tell(CloseRequested.TOPIC, new CloseRequested(CloseRequested.MAIN, 4));
        tell(Answer.TOPIC, took(Ask.class).getFirst().answer(2));
        assertEquals(List.of(new CloseAnswer(4, false)), took(CloseAnswer.class));
    }

    @Test
    void anotherWindowClosesWithoutAskingWhateverIsUnsaved() {
        unsaved("a.txt");
        tell(CloseRequested.TOPIC, new CloseRequested("about", 5));
        assertEquals(List.of(new CloseAnswer(5, true)), took(CloseAnswer.class));
        assertTrue(took(Ask.class).isEmpty(), "closing the About window asked about the editor's files");
        assertTrue(editor.state().closings().isEmpty());
    }

    // ------------------------------------------------------------------ the session

    /** The tabs come back as they were: one file asked for at a time, the next when the last is answered. */
    @Test
    void theSessionComesBackInOrderAndIsRememberedOnlyAfterwards() {
        Path a = file("a.txt");
        Path b = file("b.txt");
        tell(WindowOpened.TOPIC, new WindowOpened("about"));
        assertEquals(0, recalls, "another window opening brought the session back");
        Recalled session = recalled(Optional.of(dir), List.of(a, b), Optional.of(a), List.of());
        recall(session);
        assertEquals(1, recalls, "the main window asked once");
        chosen(session);
        assertEquals(List.of(new Find(dir, Why.RESTORE_FOLDER)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        assertEquals(List.of(new Read(a, Why.RESTORE_FILE, true)), took(Read.class), "only the first file");
        tell(Messages.FILE_READ_TOPIC, new FileRead(a, Why.RESTORE_FILE, true, "a", false, "", ""));
        assertFalse(sent.stream().anyMatch(Remember.class::isInstance), "nothing is remembered mid-restore");
        assertEquals(List.of(new Read(b, Why.RESTORE_FILE, true)), took(Read.class));
        tell(Messages.FILE_READ_TOPIC, new FileRead(b, Why.RESTORE_FILE, true, "b", false, "", ""));
        assertEquals(1, sent.stream().filter(FrontTab.class::isInstance).count(),
                "the remembered front comes back to the front");
        assertEquals(List.of(new Remember(Optional.of(dir), List.of(a, b), Optional.of(a), List.of())),
                took(Remember.class));
    }

    @Test
    void anUnchangedSessionIsNotRememberedTwice() {
        start(recalled(Optional.empty(), List.of(), Optional.empty(), List.of()));
        assertEquals(1, took(Remember.class).size());
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.GO, Kind.FOLDER));
        assertTrue(took(Remember.class).isEmpty(), "the same folder again is the same session");
    }

    /** The recent folders come back with the session, the view hears them, and leaving a folder adds it. */
    @Test
    void recentFoldersAreBroughtBackToldAndRemembered() {
        Path old = dir.resolve("old");
        Path other = dir.resolve("other");
        start(
                new Recalled(Optional.of(dir), List.of(), Optional.empty(), List.of(old), List.of(), dir, dir));
        assertEquals(List.of(new Recent(List.of(old))), took(Recent.class));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        assertTrue(took(Recent.class).isEmpty(), "the first folder shown leaves nothing new behind");

        tell(Messages.FOUND_TOPIC, new Found(other, Why.GO, Kind.FOLDER));
        assertEquals(List.of(new Recent(List.of(dir, old))), sent.stream().filter(Recent.class::isInstance).toList());
        assertEquals(List.of(new Remember(Optional.of(other), List.of(), Optional.empty(), List.of(dir, old))),
                took(Remember.class));
    }

    /**
     * A window the command line named a file for is about that file: plain, said before anything is looked at; the last
     * session is not brought back; and nothing it does is remembered, not even a folder shown in it later.
     */
    @Test
    void aWindowOnFilesAloneIsPlainAndKeepsNoSession() {
        Path a = file("a.txt");
        Path b = file("b.txt");
        recall(recalled(Optional.of(dir), List.of(b), Optional.of(b), List.of(a)));
        assertEquals(List.of(WindowCommand.show(CloseRequested.MAIN), new Recent(List.of()), new Plain(),
                        new Find(a, Why.ARGUMENT)), List.copyOf(sent),
                "no Welcome; the main window up, plain, then only the argument: no folder, no remembered files");
        sent.clear();
        tell(Messages.FOUND_TOPIC, new Found(a, Why.ARGUMENT, Kind.FILE));
        assertEquals(List.of(new Read(a, Why.RESTORE_FILE, true)), took(Read.class));
        tell(Messages.FILE_READ_TOPIC, new FileRead(a, Why.RESTORE_FILE, true, "a", false, "", ""));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.GO, Kind.FOLDER));
        assertEquals(1, sent.stream().filter(ShowFolder.class::isInstance).count(), "a folder still shows");
        assertTrue(took(Remember.class).isEmpty(), "nothing is remembered");
    }

    /** A folder among the arguments is shown, which is what brings a plain window's navigator back. */
    @Test
    void aFolderArgumentIsShown() {
        recall(recalled(Optional.empty(), List.of(), Optional.empty(), List.of(dir)));
        assertEquals(List.of(new Find(dir, Why.ARGUMENT)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.ARGUMENT, Kind.FOLDER));
        assertEquals(List.of(new ShowFolder(dir)), took(ShowFolder.class));
    }

    // ------------------------------------------------------------------ Welcome

    /** With nothing named, Welcome lists the folders worked in lately, and nothing is brought back yet. */
    @Test
    void aLaunchNamingNothingPutsWelcomeUpAndWaits() {
        Path old = dir.resolve("old");
        Path started = dir.resolve("started");
        recall(new Recalled(Optional.of(dir), List.of(file("a.txt")), Optional.empty(), List.of(old, dir), List.of(),
                        started, dir));
        assertEquals(List.of(new Welcome(List.of(dir, old, started)), new Scan(dir)), List.copyOf(sent),
                "Welcome, each folder once and the last session's first, and the home folder scanned for repositories;"
                        + " no folder opened, no main window yet");
    }

    /** The last session's folder chosen: the main window comes up and the session comes back, tabs and all. */
    @Test
    void choosingTheLastSessionsFolderBringsItBack() {
        Path a = file("a.txt");
        recall(recalled(Optional.of(dir), List.of(a), Optional.of(a), List.of()));
        sent.clear();
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(dir));
        assertEquals(List.of(new StopScan(), WindowCommand.show(CloseRequested.MAIN), new Recent(List.of()),
                        new Find(dir, Why.RESTORE_FOLDER)),
                List.copyOf(sent), "the scan stopped, the main window up, then the session's folder looked at");
        sent.clear();
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        assertEquals(List.of(new Read(a, Why.RESTORE_FILE, true)), took(Read.class), "its tabs come back");
    }

    /** Another folder chosen opens alone, and the last session's folder is recent, as leaving it would make it. */
    @Test
    void choosingAnotherFolderOpensItAloneAndTheLastOneIsRecent() {
        Path other = dir.resolve("other");
        Path old = dir.resolve("old");
        recall(new Recalled(Optional.of(dir), List.of(file("a.txt")), Optional.empty(), List.of(old, other), List.of(),
                        dir, dir));
        sent.clear();
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(other));
        assertEquals(List.of(new Find(other, Why.RESTORE_FOLDER)), took(Find.class));
        tell(Messages.FOUND_TOPIC, new Found(other, Why.RESTORE_FOLDER, Kind.FOLDER));
        assertTrue(sent.stream().noneMatch(Read.class::isInstance), "the last session's tabs stay where they were");
        assertEquals(List.of(new Remember(Optional.of(other), List.of(), Optional.empty(), List.of(dir, old))),
                took(Remember.class));
    }

    /**
     * Repositories join Welcome as they are found, without those Recent lists or any found twice; the end says what
     * the scan came to; and once a folder is chosen, nothing more is said.
     */
    @Test
    void repositoriesFoundJoinWelcomeAndTheEndIsSaid() {
        Path old = dir.resolve("old");
        Path a = dir.resolve("a");
        Path b = dir.resolve("b");
        recall(new Recalled(Optional.of(dir), List.of(), Optional.empty(), List.of(old), List.of(), dir, dir));
        sent.clear();
        tell(Messages.REPOS_FOUND_TOPIC, new ReposFound(List.of(a, old), 3));
        tell(Messages.REPOS_FOUND_TOPIC, new ReposFound(List.of(a, b), 1200));
        assertEquals(List.of(new Repos(List.of(a), "Looking… 3 folders so far"),
                new Repos(List.of(a, b), "Looking… 1,200 folders so far")), took(Repos.class));

        tell(Messages.SCANNED_TOPIC, new Scanned(Repositories.End.LIMIT, 20_000, 3));
        assertEquals(List.of(new Repos(List.of(a, b),
                "3 repositories in the first 20,000 folders; stopped looking there")), took(Repos.class));

        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(a));
        sent.clear();
        tell(Messages.REPOS_FOUND_TOPIC, new ReposFound(List.of(dir.resolve("c")), 1300));
        tell(Messages.SCANNED_TOPIC, new Scanned(Repositories.End.STOPPED, 1300, 4));
        assertTrue(took(Repos.class).isEmpty(), "Welcome has gone; nothing more is said to it");
    }

    /**
     * Welcome… over a live session: it lists the folder shown and the recent ones and looks again; a folder chosen is
     * shown as the path bar shows one, tabs and all left alone; closing it, unlike at start, quits nothing.
     */
    @Test
    void welcomeAskedAgainShowsAFolderAndClosingItQuitsNothing() {
        Path old = dir.resolve("old");
        Path other = dir.resolve("other");
        start(new Recalled(Optional.of(dir), List.of(), Optional.empty(), List.of(old), List.of(), dir, dir));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        long tab = opened("a.txt", "a");
        sent.clear();

        tell(Messages.WELCOME_ASKED_TOPIC, new Messages.WelcomeAsked());
        assertEquals(List.of(new Welcome(List.of(dir, old)), new Scan(dir)), List.copyOf(sent),
                "the folder shown, then the recent ones; and the home folder looked through again");
        sent.clear();
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(other));
        assertEquals(List.of(new StopScan(), WindowCommand.show(CloseRequested.MAIN), new Find(other, Why.GO)),
                List.copyOf(sent), "shown as the path bar shows a folder: nothing brought back, nothing closed");
        assertTrue(sent.stream().noneMatch(CloseTabs.class::isInstance));
        assertEquals(tab, editor.state().doc().front().id(), "the tab in front is still there");

        tell(Messages.WELCOME_ASKED_TOPIC, new Messages.WelcomeAsked());
        sent.clear();
        tell(WindowClosed.TOPIC, new WindowClosed(Messages.WELCOME));
        assertEquals(List.of(new StopScan()), List.copyOf(sent), "closed: the looking stops, and nothing else");
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(old));
        assertEquals(List.of(new StopScan()), List.copyOf(sent), "and a late choice changes nothing");
    }

    /**
     * New file at start: the window is about that file alone, plain and keeping no session, as when the command line
     * names one; and an untitled file is asked for.
     */
    @Test
    void aNewFileAtStartIsAPlainWindowOnAnUntitledFile() {
        recall(recalled(Optional.of(dir), List.of(file("a.txt")), Optional.empty(), List.of()));
        sent.clear();
        tell(Messages.NEW_FILE_ASKED_TOPIC, new Messages.NewFileAsked());
        assertEquals(List.of(new StopScan(), WindowCommand.show(CloseRequested.MAIN), new Plain(),
                new Messages.NewScratch(Optional.empty(), true)), List.copyOf(sent),
                "the main window up, plain, nothing of the session looked at; then a new untitled file");
        sent.clear();

        Path untitled = dir.resolve("scratches/.untitled/Untitled.txt");
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(untitled, false, "", true));
        assertEquals(1, took(AddTab.class).size());
        tell(WindowClosed.TOPIC, new WindowClosed(Messages.WELCOME));
        assertTrue(took(WindowCommand.class).isEmpty(), "Welcome is done with: closing it now quits nothing");
        assertTrue(took(Remember.class).isEmpty(), "and nothing of this window is kept");
    }

    /**
     * Ctrl+S on an untitled file asks where it goes, with the native Save dialog, and writes nothing yet; the answer is
     * written, and once it lands the tab is on that file and the untitled one goes. After that a save just saves.
     */
    @Test
    void anUntitledFilesFirstSaveAsksWhereThenTheTabIsOnThatFile() {
        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        tell(Messages.FOUND_TOPIC, new Found(dir, Why.RESTORE_FOLDER, Kind.FOLDER));
        Path untitled = dir.resolve("scratches/.untitled/Untitled.txt");
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(untitled, false, "", true));
        long id = took(AddTab.class).getFirst().id();
        sent.clear();

        tell(Messages.SAVE_TOPIC, new Save(id, "hello", true));
        assertEquals(List.of(dev.vexelray.framework.core.PickFile.save(id, dir.toString(), "Untitled.txt", List.of())),
                List.copyOf(sent), "the Save dialog, in the folder shown, the name filled in; nothing written yet");
        sent.clear();
        tell(Messages.SAVE_TOPIC, new Save(id, "hello there", true));
        assertTrue(sent.isEmpty(), "asked again while the dialog is up: nothing asked twice");

        Path chosen = dir.resolve("notes.txt").toAbsolutePath().normalize();
        tell(dev.vexelray.framework.core.Picked.TOPIC, new dev.vexelray.framework.core.Picked(id, chosen.toString()));
        assertEquals(List.of(new Write(id, chosen, "hello there", false)), took(Write.class), "the newest text, there");
        tell(Messages.WRITTEN_TOPIC, new Written(id, chosen, ""));
        assertEquals(List.of(new Moved(id, chosen)), took(Moved.class));
        sent.clear();
        assertEquals(chosen, editor.state().doc().entry(id).path());

        tell(Messages.SAVE_TOPIC, new Save(id, "again", true));
        assertEquals(List.of(new Write(id, chosen, "again", false)), took(Write.class), "saved: a save just saves");
    }

    /** The Save dialog cancelled: nothing is written, the tab stays unsaved, and a later save asks again. */
    @Test
    void aCancelledSaveDialogWritesNothing() {
        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        Path untitled = dir.resolve("scratches/.untitled/Untitled.txt");
        tell(Messages.SCRATCH_MADE_TOPIC, new ScratchMade(untitled, false, "", true));
        long id = took(AddTab.class).getFirst().id();
        tell(Messages.SAVE_TOPIC, new Save(id, "hello", true));
        sent.clear();
        tell(dev.vexelray.framework.core.Picked.TOPIC, dev.vexelray.framework.core.Picked.cancelled(id));
        assertTrue(sent.stream().noneMatch(Write.class::isInstance), "nothing written");
        assertEquals(List.of(new SaveFailed(id)), took(SaveFailed.class));
        tell(Messages.SAVE_TOPIC, new Save(id, "hello", true));
        assertEquals(1, took(dev.vexelray.framework.core.PickFile.class).size(), "asked again");
    }

    @Test
    void aScanThatFindsNothingSaysSo() {
        assertEquals("No repositories in 1 folder", Editor.scanNote(new Scanned(Repositories.End.DONE, 1, 0)));
        assertEquals("1 repository in 12 folders", Editor.scanNote(new Scanned(Repositories.End.DONE, 12, 1)));
    }

    /** Welcome closed with nothing chosen quits; closed after a choice, or a second choice, changes nothing. */
    @Test
    void closingWelcomeBeforeChoosingQuits() {
        recall(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        sent.clear();
        tell(WindowClosed.TOPIC, new WindowClosed(Messages.WELCOME));
        assertEquals(List.of(WindowCommand.close(CloseRequested.MAIN)), took(WindowCommand.class));

        start(recalled(Optional.of(dir), List.of(), Optional.empty(), List.of()));
        sent.clear();
        tell(WindowClosed.TOPIC, new WindowClosed(Messages.WELCOME));
        tell(Messages.OPEN_PROJECT_TOPIC, new OpenProject(dir.resolve("late")));
        assertTrue(sent.isEmpty(), "Welcome is done with once a folder is chosen: " + sent);
    }

    // ------------------------------------------------------------------ reveal in navigator

    /** Show {@code folder} as the last session's, and forget what that sent. */
    private void showing(Path folder) {
        tell(Messages.FOUND_TOPIC, new Found(folder, Why.RESTORE_FOLDER, Kind.FOLDER));
        sent.clear();
    }

    /** The view asks to reveal {@code found}'s file, and FindProject answers {@code found}. */
    private void revealed(ProjectFound found) {
        projects.add(found);
        tell(Messages.REVEAL_ASKED_TOPIC, new RevealAsked(found.file()));
    }

    @Test
    void revealAsksWhichProjectTheFileIsIn() {
        Path a = file("a.txt");
        tell(Messages.REVEAL_ASKED_TOPIC, new RevealAsked(a));
        assertEquals(List.of(new ProjectWanted(a)), took(ProjectWanted.class));
    }

    /** The project is shown first, and the row revealed after, so the view walks the tree of the project. */
    @Test
    void aFileInAnotherProjectShowsThatProjectThenRevealsItsRow() {
        showing(dir.resolve("elsewhere"));
        Path project = dir.resolve("project");
        Path a = project.resolve("module/src/A.java");
        revealed(new ProjectFound(a, Optional.of(project)));
        List<Object> shown = sent.stream().filter(m -> m instanceof ShowFolder || m instanceof RevealRow).toList();
        assertEquals(List.of(new ShowFolder(project, true), new RevealRow(a)), shown, "a swap the person asked for");
        assertEquals(project, editor.state().doc().folder());
    }

    @Test
    void aFileInTheProjectShownRevealsItsRowWithoutListingAgain() {
        showing(dir);
        Path a = file("src/A.java");
        revealed(new ProjectFound(a, Optional.of(dir)));
        assertTrue(sent.stream().noneMatch(ShowFolder.class::isInstance), "nothing listed again");
        assertEquals(List.of(new RevealRow(a)), took(RevealRow.class));
    }

    @Test
    void aFileInNoProjectStaysInTheFolderShownOrShowsItsOwn() {
        showing(dir);
        Path inside = file("notes/a.md");
        revealed(new ProjectFound(inside, Optional.empty()));
        assertTrue(sent.stream().noneMatch(ShowFolder.class::isInstance), "the folder shown keeps it");
        assertEquals(List.of(new RevealRow(inside)), took(RevealRow.class));

        Path outside = dir.getParent().resolve("loose/b.md");
        revealed(new ProjectFound(outside, Optional.empty()));
        assertEquals(List.of(new ShowFolder(outside.getParent(), true)), took(ShowFolder.class));
    }

    // ------------------------------------------------------------------ running

    private Offer compile() {
        return new Offer("Compile", "mvn compile", dir, 0);
    }

    @Test
    void aRunWithNothingUnsavedLaunchesAtOnce() {
        opened("a.txt", "a");
        sent.clear();
        tell(Messages.RUN_THIS_TOPIC, new RunThis(compile()));
        List<StartRun> launched = took(StartRun.class);
        assertEquals(1, launched.size());
        assertEquals(compile(), launched.getFirst().offer());
        assertTrue(took(Flush.class).isEmpty(), "nothing to save");
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void aRunSavesEveryUnsavedFileFirstThenLaunches() {
        long a = unsaved("a.txt");
        long b = unsaved("b.txt");
        tell(Messages.RUN_THIS_TOPIC, new RunThis(compile()));
        assertEquals(List.of(new Flush(List.of(a, b))), took(Flush.class));
        assertTrue(took(StartRun.class).isEmpty(), "what runs is what is on disk, so nothing runs before the writes");

        tell(Messages.SAVE_TOPIC, new Save(a, "a2", true));
        tell(Messages.SAVE_TOPIC, new Save(b, "b2", true));
        List<Write> writes = took(Write.class);
        tell(Messages.WRITTEN_TOPIC, new Written(a, writes.get(0).path(), ""));
        assertTrue(took(StartRun.class).isEmpty(), "one write still to land");
        tell(Messages.WRITTEN_TOPIC, new Written(b, writes.get(1).path(), ""));
        assertEquals(1, took(StartRun.class).size());
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void aSaveThatFailsRunsNothing() {
        long a = unsaved("a.txt");
        tell(Messages.RUN_THIS_TOPIC, new RunThis(compile()));
        took(Flush.class);
        tell(Messages.SAVE_TOPIC, new Save(a, "a2", true));
        Write w = took(Write.class).getFirst();
        tell(Messages.WRITTEN_TOPIC, new Written(a, w.path(), "disk full"));
        assertTrue(took(StartRun.class).isEmpty());
        assertTrue(editor.state().closings().isEmpty());
    }

    @Test
    void eachRunHasItsOwnId() {
        tell(Messages.RUN_THIS_TOPIC, new RunThis(compile()));
        tell(Messages.RUN_THIS_TOPIC, new RunThis(compile()));
        List<StartRun> launched = took(StartRun.class);
        assertEquals(2, launched.size());
        assertTrue(launched.get(0).run() != launched.get(1).run(), "a console tab is known by its run's id");
    }
}
