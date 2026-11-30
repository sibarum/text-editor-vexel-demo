package dev.vexelray.demo.editor.core;

import dev.vexelray.demo.editor.core.Messages.Add;
import dev.vexelray.demo.editor.core.Messages.AddTab;
import dev.vexelray.demo.editor.core.Messages.Caption;
import dev.vexelray.demo.editor.core.Messages.Close;
import dev.vexelray.demo.editor.core.Messages.CloseTabs;
import dev.vexelray.demo.editor.core.Messages.Create;
import dev.vexelray.demo.editor.core.Messages.Created;
import dev.vexelray.demo.editor.core.Messages.Dropping;
import dev.vexelray.demo.editor.core.Messages.Edited;
import dev.vexelray.demo.editor.core.Messages.FileRead;
import dev.vexelray.demo.editor.core.Messages.Find;
import dev.vexelray.demo.editor.core.Messages.Flush;
import dev.vexelray.demo.editor.core.Messages.Found;
import dev.vexelray.demo.editor.core.Messages.FrontTab;
import dev.vexelray.demo.editor.core.Messages.Fronted;
import dev.vexelray.demo.editor.core.Messages.Go;
import dev.vexelray.demo.editor.core.Messages.Kind;
import dev.vexelray.demo.editor.core.Messages.StartRun;
import dev.vexelray.demo.editor.core.Messages.Made;
import dev.vexelray.demo.editor.core.Messages.Moved;
import dev.vexelray.demo.editor.core.Messages.Offer;
import dev.vexelray.demo.editor.core.Messages.Open;
import dev.vexelray.demo.editor.core.Messages.OpenProject;
import dev.vexelray.demo.editor.core.Messages.ProjectFound;
import dev.vexelray.demo.editor.core.Messages.ProjectWanted;
import dev.vexelray.demo.editor.core.Messages.Read;
import dev.vexelray.demo.editor.core.Messages.Recent;
import dev.vexelray.demo.editor.core.Messages.Recall;
import dev.vexelray.demo.editor.core.Messages.Plain;
import dev.vexelray.demo.editor.core.Messages.Recalled;
import dev.vexelray.demo.editor.core.Messages.Relocated;
import dev.vexelray.demo.editor.core.Messages.Remember;
import dev.vexelray.demo.editor.core.Messages.Retitle;
import dev.vexelray.demo.editor.core.Messages.RevealAsked;
import dev.vexelray.demo.editor.core.Messages.RevealRow;
import dev.vexelray.demo.editor.core.Messages.RunThis;
import dev.vexelray.demo.editor.core.Messages.Save;
import dev.vexelray.demo.editor.core.Messages.SaveFailed;
import dev.vexelray.demo.editor.core.Messages.ScratchMade;
import dev.vexelray.demo.editor.core.Messages.PathRefused;
import dev.vexelray.demo.editor.core.Messages.ShowFolder;
import dev.vexelray.demo.editor.core.Messages.Status;
import dev.vexelray.demo.editor.core.Messages.Welcome;
import dev.vexelray.demo.editor.core.Messages.WelcomeAsked;
import dev.vexelray.demo.editor.core.Messages.NewFileAsked;
import dev.vexelray.demo.editor.core.Messages.NewScratch;
import dev.vexelray.demo.editor.core.Messages.Repos;
import dev.vexelray.demo.editor.core.Messages.ReposFound;
import dev.vexelray.demo.editor.core.Messages.Scan;
import dev.vexelray.demo.editor.core.Messages.Scanned;
import dev.vexelray.demo.editor.core.Messages.StopScan;
import dev.vexelray.demo.editor.core.Messages.Why;
import dev.vexelray.demo.editor.core.Messages.Write;
import dev.vexelray.demo.editor.core.Messages.Written;
import dev.vexelray.framework.api.Component;
import dev.vexelray.framework.api.Hears;
import dev.vexelray.framework.api.Publishes;
import dev.vexelray.framework.api.Withers;
import dev.vexelray.framework.core.Answer;
import dev.vexelray.framework.core.Ask;
import dev.vexelray.framework.core.CloseAnswer;
import dev.vexelray.framework.core.CloseRequested;
import dev.vexelray.framework.core.PickFile;
import dev.vexelray.framework.core.Picked;
import dev.vexelray.framework.core.WindowClosed;
import dev.vexelray.framework.core.WindowCommand;
import dev.vexelray.framework.core.WindowOpened;
import sibarum.atchung.Chain;
import sibarum.atchung.TimedOut;
import sibarum.atchung.Inbox;
import sibarum.atchung.Ledger;
import sibarum.atchung.Out;
import sibarum.atchung.Step;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The controller: every decision the editor makes, as declared steps on one state, reached only by messages.
 *
 * <h2>A state, and the steps that change it</h2>
 *
 * <p>Everything the editor knows is one immutable value, a {@link State}, held by a {@link Ledger}. Nothing changes it
 * but a step declared below, and a step is a static method of the shape {@code (state, message, out) → next state}:
 * it reads the state and the message, says what it sends through its {@link Out}, and returns what the state is now.
 * The ledger runs one step at a time on the editor's lane and commits what it returns, so no step sees another
 * half-done, nothing needs a lock, and a step that throws changes nothing and sends nothing. The processor reads each
 * step's body and refuses one that captures, waits or touches the disk (chains.md's rule 1, design F): a step sees its
 * state, its message and its {@code Out}, and that is all.
 *
 * <p>So the editor holds no maps of callbacks, no flags and no counters outside its state: a question waiting for an
 * answer, a set of saves waiting to land and the session being restored are all in the {@link State}, as values.
 *
 * <h2>What it hears</h2>
 *
 * <p>Each message the editor acts on runs one step ({@link Ledger.Builder#on}): what the view reports, and what the
 * jobs reply. The sender publishes a plain message and does not know which step runs; the list in the constructor is
 * the whole of what the editor hears, the way a component's {@code @Subscribe} methods are.
 *
 * <h2>Closing is a chain</h2>
 *
 * <p>Closing tabs and quitting ask the same question and wait on the same saves, so they are one {@link Chain} with two
 * ways in ({@link #closing}): its first step decides whether anything is unsaved, the next asks, the person's answer
 * picks a branch (save, discard, cancel), and the last closes the tabs or answers the close gate. Read top to bottom,
 * it is the whole of what a close does, with every step it takes named; each run has one id, which is the question's
 * number and what a trace groups its steps by. A step that waits (on the person, on the disk) holds the run and keeps
 * the {@link Chain.Resume} in the state; the answer resumes it. Nothing waits on a thread, and nothing waits forever:
 * the question is held for the person ({@code holdForPerson}), whose dialog always answers, and the saves are held
 * within the tick's default bound, after which the run goes on with a {@code TimedOut} that {@link #late} takes.
 *
 * <h2>Effects are jobs</h2>
 *
 * <p>The disk is the jobs' ({@link ReadFile}, {@link WriteFile}, {@link FindPath}, {@link CreateFile},
 * {@link ReadSession}, {@link WriteSession}, {@link DropScratch}, {@link FindProject}): a step sends a request and a
 * later step acts on the reply, as it acts on {@link MakeScratch}'s and {@link MoveScratch}'s, which the view asked for. A slow disk is
 * a slow answer, never a stalled lane. Jobs are not in order with each other, so the restored session asks for one
 * file at a time and asks for the next when the last is answered.
 *
 * <h2>Where it is built</h2>
 *
 * <p>A {@code @Component} that takes an {@link Inbox} is given its own, on the framework's logic lane: that is where
 * its messages arrive and where its steps run, on one thread with every other such component and never two at once.
 * So it declares no {@code @Subscribe}: what it hears is the list above, declared again as {@code @Hears} for the
 * processor, which cannot read a constructor (the lane checks at startup that the two agree). {@link Core} lists it, so
 * {@code -gui}'s generated wiring builds it; {@code EditorTest} builds it on a tick of its own, which is the same
 * thing without a window.
 */
@Component
@Hears({WindowOpened.class, Recalled.class, Go.class, Add.class, Open.class, FileRead.class, Found.class,
        Created.class, ScratchMade.class, Relocated.class, Fronted.class, Edited.class, Save.class, Written.class,
        Answer.class, Close.class, CloseRequested.class, RunThis.class, RevealAsked.class, ProjectFound.class,
        OpenProject.class, WindowClosed.class, ReposFound.class, Scanned.class, WelcomeAsked.class, NewFileAsked.class,
        Picked.class})
@Publishes({ShowFolder.class, PathRefused.class, AddTab.class, FrontTab.class, CloseTabs.class, Retitle.class, Moved.class,
        Caption.class, Status.class, Ask.class, Flush.class, SaveFailed.class, CloseAnswer.class,
        Read.class, Write.class, Find.class, Create.class, Recall.class, Remember.class, Plain.class, Recent.class,
        Dropping.class, StartRun.class, ProjectWanted.class, RevealRow.class, Welcome.class, WindowCommand.class,
        Scan.class, StopScan.class, Repos.class, NewScratch.class, PickFile.class})
public final class Editor {

    /**
     * How many of each message the editor's inbox holds before a sender is refused. A person sends one at a time; the
     * most that arrive at once are a closing's saves, a {@code Save} and then a {@code Written} for each unsaved tab,
     * because each file is its own write. The view's mailbox for {@code Written} holds as many, for the same closing.
     */
    public static final int CAPACITY = 256;

    /** No close gate: the closing is of tabs, not of the window. */
    static final long NO_GATE = -1;

    // ------------------------------------------------------------------ the state

    /**
     * Everything the editor knows, in one value.
     *
     * @param doc       the session's shape: the tabs, the one in front, the folder shown
     * @param ids       the last tab id given out; ids are never reused, so a late message about a closed tab finds none
     * @param reading   files asked of {@link ReadFile} and not yet answered, so a second click opens no second tab
     * @param closings  each close or quit waiting on the person or the disk, by its run's id
     * @param restoring what is left of bringing the last session back, one request at a time
     * @param front     the tab to put in front when the restore is done
     * @param started   the folder the application started in, shown when there is no other
     * @param armed     whether the restore is done: before then a write would overwrite what is being restored
     * @param keeps     whether this window's session is kept: not when the command line named what to open
     * @param last      the session last sent to be remembered, so an unchanged one is not written again
     * @param fresh     scratches this run made and nothing has been written to since: closed like that, they go again
     * @param welcoming what Welcome is waiting on: the session brought back and the repositories found, while it is up
     *                  and nothing is chosen yet
     * @param home      the person's home folder, which Welcome looks in for repositories; known once the session is
     *                  recalled
     * @param untitled  Welcome's new files open now ({@code Untitled.txt}): saved, each asks where it goes first
     * @param savingAs  the text of each untitled tab whose save waits on the Save dialog, by its id
     */
    @Withers
    record State(Doc doc, long ids, Set<Path> reading, Map<Long, Closing> closings, List<Restore> restoring,
                 Optional<Path> front, Optional<Path> started, boolean armed, boolean keeps,
                 Optional<Remember> last, Set<Path> fresh, Optional<Welcoming> welcoming, Optional<Path> home,
                 Set<Path> untitled, Map<Long, String> savingAs)
            implements EditorStateWithers {

        State {
            reading = Set.copyOf(reading);
            closings = Map.copyOf(closings);
            restoring = List.copyOf(restoring);
            fresh = Set.copyOf(fresh);
            untitled = Set.copyOf(untitled);
            savingAs = Map.copyOf(savingAs);
        }

        static State initial() {
            return new State(Doc.initial(), 0, Set.of(), Map.of(), List.of(), Optional.empty(), Optional.empty(),
                    false, true, Optional.empty(), Set.of(), Optional.empty(), Optional.empty(), Set.of(), Map.of());
        }

        /** {@code file} counted as untitled, or no longer. */
        State untitled(Path file, boolean value) {
            return withUntitled(with(untitled, file, value));
        }

        /** Tab {@code id}'s text held while the Save dialog asks where it goes, or (null) no longer. */
        State savingAs(long id, String text) {
            Map<Long, String> next = new HashMap<>(savingAs);
            if (text == null) {
                next.remove(id);
            } else {
                next.put(id, text);
            }
            return withSavingAs(next);
        }

        // One wither per component (withDoc, withIds, ... withFresh) is generated for @Withers. These are the ones
        // that mean more than "replace this field".

        /** A new tab's id, taken. */
        State withNextId() {
            return withIds(ids + 1);
        }

        State reading(Path file, boolean asked) {
            return withReading(with(reading, file, asked));
        }

        State withClosing(long run, Closing value) {
            Map<Long, Closing> next = new HashMap<>(closings);
            next.put(run, value);
            return withClosings(next);
        }

        State withoutClosing(long run) {
            Map<Long, Closing> next = new HashMap<>(closings);
            next.remove(run);
            return withClosings(next);
        }

        State withRestoring(List<Restore> steps, Optional<Path> inFront, Path startedIn, boolean keeping) {
            return withRestoring(steps).withFront(inFront).withStarted(Optional.of(startedIn)).withKeeps(keeping);
        }

        State withArmed() {
            return withFront(Optional.empty()).withArmed(true);
        }

        State withLast(Remember value) {
            return withLast(Optional.of(value));
        }

        /** {@code scratch} counted as fresh, or no longer. */
        State fresh(Path scratch, boolean value) {
            return withFresh(with(fresh, scratch, value));
        }

        private static Set<Path> with(Set<Path> paths, Path path, boolean in) {
            Set<Path> next = new HashSet<>(paths);
            if (in) {
                next.add(path);
            } else {
                next.remove(path);
            }
            return next;
        }
    }

    /**
     * One close, quit or run in flight: whatever waits on unsaved work being saved first.
     *
     * @param tabs    the tabs it closes; none for a quit, which closes the window instead, or a run
     * @param unsaved those of them with unsaved work, which the question is about; for a run, every unsaved tab
     * @param gate    the close gate to answer, or {@link #NO_GATE}
     * @param held    the run, held while it waits for the person's answer or for its saves to land
     * @param waiting the tabs whose saves have still to land
     * @param launch  what a run starts once its saves have landed; empty for a close or a quit
     */
    record Closing(List<Long> tabs, List<Long> unsaved, long gate, Optional<Chain.Resume> held, Set<Long> waiting,
                   Optional<Offer> launch) {

        Closing {
            tabs = List.copyOf(tabs);
            unsaved = List.copyOf(unsaved);
            waiting = Set.copyOf(waiting);
        }

        /** A close or a quit: nothing to launch. */
        Closing(List<Long> tabs, List<Long> unsaved, long gate, Optional<Chain.Resume> held, Set<Long> waiting) {
            this(tabs, unsaved, gate, held, waiting, Optional.empty());
        }

        Closing holding(Chain.Resume run, Set<Long> saves) {
            return new Closing(tabs, unsaved, gate, Optional.of(run), saves, launch);
        }

        Closing landed(long id) {
            Set<Long> next = new HashSet<>(waiting);
            next.remove(id);
            return new Closing(tabs, unsaved, gate, held, next, launch);
        }

        Closing released() {
            return new Closing(tabs, unsaved, gate, Optional.empty(), Set.of(), launch);
        }
    }

    /** One request of the restore: a file to read, or a path to look at first. */
    record Restore(Why why, Path path) {
    }

    /**
     * Welcome, up and waiting for a choice.
     *
     * @param session what the last session left, which comes back if its folder is chosen; or, asked for again, the
     *                session as it is, its folder and recent ones
     * @param repos   the repositories found so far that Recent does not list, in the order found
     * @param atStart whether the application opened on it, with the main window hidden: then a choice brings the
     *                session back and closing it quits; asked for again (Welcome…), a choice shows a folder and closing
     *                it changes nothing
     */
    record Welcoming(Recalled session, List<Path> repos, boolean atStart) {
        Welcoming {
            repos = List.copyOf(repos);
        }
    }

    // ------------------------------------------------------------------ what a closing run goes on with

    /** Something is unsaved: ask. */
    record Unsaved() {
    }

    /** Save, then close. */
    record Confirmed() {
    }

    /** Close without saving. */
    record Declined() {
    }

    /** Everything is saved or let go: close. */
    record Ready() {
    }

    /** What ends a closing without closing: the person cancelled, or a save did not land. */
    interface Stop {
    }

    record Cancelled() implements Stop {
    }

    record Failed() implements Stop {
    }

    /**
     * The buttons of a closing's question, in the order the {@link Ask} lists them: its first, its second, and Cancel,
     * which the framework makes Escape and the close box. Each carries what the run goes on with, so an {@link Answer}
     * becomes the next step without a switch.
     */
    enum Choice {
        CONFIRM(new Confirmed()), OTHER(new Declined()), CANCEL(new Cancelled());

        final Object outcome;

        Choice(Object outcome) {
            this.outcome = outcome;
        }

        /** The question's buttons: {@code confirm}, {@code other}, and Cancel. */
        static List<String> labels(String confirm, String other) {
            return List.of(confirm, other, "Cancel");
        }

        /** The choice the button at {@code index} stands for; anything unknown is a cancel. */
        static Choice of(int index) {
            Choice[] all = values();
            return index >= 0 && index < all.length ? all[index] : CANCEL;
        }
    }

    // ------------------------------------------------------------------ the declarations

    private final Ledger<State> ledger;

    public Editor(Inbox inbox) {
        Ledger.Builder<State> b = Ledger.of(State.initial());

        Step<State, WindowOpened> begin = b.step("begin", Editor::begin);
        Step<State, Recalled> recalled = b.step("recalled", Editor::recalled);
        Step<State, Go> go = b.step("go", Editor::go);
        Step<State, Add> add = b.step("add", Editor::add);
        Step<State, Open> open = b.step("open", Editor::open);
        Step<State, FileRead> fileRead = b.step("fileRead", Editor::fileRead);
        Step<State, Found> found = b.step("found", Editor::found);
        Step<State, Created> created = b.step("created", Editor::created);
        Step<State, ScratchMade> scratchMade = b.step("scratchMade", Editor::scratchMade);
        Step<State, Relocated> relocated = b.step("relocated", Editor::relocated);
        Step<State, Fronted> fronted = b.step("fronted", Editor::fronted);
        Step<State, Edited> edited = b.step("edited", Editor::edited);
        Step<State, Save> save = b.step("save", Editor::save);
        Step<State, Written> written = b.step("written", Editor::written);
        Step<State, Answer> answered = b.step("answered", Editor::answered);
        Step<State, RevealAsked> revealAsked = b.step("revealAsked", Editor::revealAsked);
        Step<State, ProjectFound> projectFound = b.step("projectFound", Editor::projectFound);
        Step<State, OpenProject> chosen = b.step("chosen", Editor::chosen);
        Step<State, WindowClosed> windowClosed = b.step("windowClosed", Editor::windowClosed);
        Step<State, ReposFound> reposFound = b.step("reposFound", Editor::reposFound);
        Step<State, Scanned> scanned = b.step("scanned", Editor::scanned);
        Step<State, WelcomeAsked> welcomeAsked = b.step("welcomeAsked", Editor::welcomeAsked);
        Step<State, NewFileAsked> newFileAsked = b.step("newFileAsked", Editor::newFileAsked);
        Step<State, Picked> picked = b.step("picked", Editor::picked);

        Step<State, Close> closeAsked = b.step("closeAsked", Editor::closeAsked);
        Step<State, CloseRequested> quitAsked = b.step("quitAsked", Editor::quitAsked);
        Step<State, Unsaved> ask = b.step("ask", Editor::ask);
        Step<State, Confirmed> saveThem = b.step("saveThem", Editor::saveThem);
        Step<State, Declined> discard = b.step("discard", Editor::discard);
        Step<State, Ready> finish = b.step("finish", Editor::finish);
        Step<State, Stop> stop = b.step("stop", Editor::stop);
        Step<State, TimedOut> late = b.step("late", Editor::late);

        Step<State, RunThis> runAsked = b.step("runAsked", Editor::runAsked);
        Step<State, Ready> launch = b.step("launch", Editor::launch);
        Step<State, Failed> notRun = b.step("notRun", Editor::notRun);
        Step<State, TimedOut> runLate = b.step("runLate", Editor::runLate);

        b.on(WindowOpened.TOPIC, begin)
                .on(Messages.RECALLED_TOPIC, recalled)
                .on(Messages.GO_TOPIC, go)
                .on(Messages.ADD_TOPIC, add)
                .on(Messages.OPEN_TOPIC, open)
                .on(Messages.FILE_READ_TOPIC, fileRead)
                .on(Messages.FOUND_TOPIC, found)
                .on(Messages.CREATED_TOPIC, created)
                .on(Messages.SCRATCH_MADE_TOPIC, scratchMade)
                .on(Messages.RELOCATED_TOPIC, relocated)
                .on(Messages.FRONTED_TOPIC, fronted)
                .on(Messages.EDITED_TOPIC, edited)
                .on(Messages.SAVE_TOPIC, save)
                .on(Messages.WRITTEN_TOPIC, written)
                .on(Answer.TOPIC, answered)
                .on(Messages.REVEAL_ASKED_TOPIC, revealAsked)
                .on(Messages.PROJECT_FOUND_TOPIC, projectFound)
                .on(Messages.OPEN_PROJECT_TOPIC, chosen)
                .on(WindowClosed.TOPIC, windowClosed)
                .on(Messages.REPOS_FOUND_TOPIC, reposFound)
                .on(Messages.SCANNED_TOPIC, scanned)
                .on(Messages.WELCOME_ASKED_TOPIC, welcomeAsked)
                .on(Messages.NEW_FILE_ASKED_TOPIC, newFileAsked)
                .on(Picked.TOPIC, picked);
        ledger = b.build(inbox, "editor", CAPACITY);

        closing(Chain.start("close tabs", ledger, closeAsked).on(Messages.CLOSE_TOPIC), ask, saveThem, discard, finish,
                stop, late);
        closing(Chain.start("quit", ledger, quitAsked).on(CloseRequested.TOPIC), ask, saveThem, discard, finish, stop,
                late);

        // Running: save what is unsaved, then launch. No question: what runs is what is on disk, so a run saves first.
        Chain.start("run", ledger, runAsked).on(Messages.RUN_THIS_TOPIC)
                .then(Ready.class, ledger, launch)
                .or(Failed.class, ledger, notRun)
                .or(TimedOut.class, ledger, runLate)
                .build();
    }

    /**
     * The rest of a close, after its first step: ask; then save, discard or stop on the answer; then close, or stop if
     * a save did not land. The same for closing tabs and for quitting, which differ only in how they start and in
     * what {@link #finish} does at the end.
     */
    private <A> void closing(Chain.Builder<State, A> start, Step<State, Unsaved> ask, Step<State, Confirmed> saveThem,
                             Step<State, Declined> discard, Step<State, Ready> finish, Step<State, Stop> stop,
                             Step<State, TimedOut> late) {
        start.then(Unsaved.class, ledger, ask)
                .then(Confirmed.class, ledger, saveThem)
                .or(Declined.class, ledger, discard)
                .or(Cancelled.class, ledger, stop)
                .then(Ready.class, ledger, finish)
                .or(Failed.class, ledger, stop)
                .or(TimedOut.class, ledger, late)
                .build();
    }

    /** The editor's state, as last committed: for reading, from any thread. */
    public State state() {
        return ledger.state().value();
    }

    // ------------------------------------------------------------------ the session, brought back

    /**
     * The main window exists: ask what there is to bring back. Heard from the framework, so a test that builds the tree
     * headless, which never opens a window, restores nothing and writes no settings. Any other window opening (the
     * framework's About) changes nothing here.
     */
    private static State begin(State s, WindowOpened opened, Out out) {
        if (!opened.main()) {
            return s;
        }
        out.send(Messages.RECALL_TOPIC, new Recall());
        return s;
    }

    /**
     * What the last session left, and what the command line named. With nothing named, the Welcome window comes up
     * and the main window stays hidden until a folder is chosen there ({@link #chosen}); the session is held until
     * then, since which of it comes back depends on the choice.
     *
     * <p>Bringing it back is the folder, then the files that were open, in that order and one at a time, so the tabs
     * come back as they were. A remembered file that has gone is skipped and a folder that has gone is forgotten; the
     * person moved them, and an editor should not complain about it.
     *
     * <p>A window the command line named things for ({@code vex notes.md}) is about those, not the last session: it
     * brings nothing back and keeps nothing, so opening a file from a shell leaves the session alone. It is plain, the
     * navigator out of the way, until a folder is shown in it, which a folder among the arguments does. Said before the
     * first argument is looked at, so the navigator is never seen to go.
     */
    private static State recalled(State s, Recalled r, Out out) {
        State known = s.withHome(Optional.of(r.home()));
        if (r.arguments().isEmpty()) {
            out.send(Messages.WELCOME_TOPIC, new Welcome(welcomed(r)));
            out.send(Messages.SCAN_TOPIC, new Scan(r.home()));
            return known.withWelcoming(Optional.of(new Welcoming(r, List.of(), true)));
        }
        out.send(WindowCommand.TOPIC, WindowCommand.show(CloseRequested.MAIN));
        return restore(known, r, out);
    }

    /**
     * Welcome…: Welcome again, over the main window, listing the folder shown and the recent ones, and looking for
     * repositories afresh. Asked while it is up, it is only brought to the front.
     */
    private static State welcomeAsked(State s, WelcomeAsked m, Out out) {
        if (s.welcoming().isPresent()) {
            out.send(Messages.WELCOME_TOPIC, new Welcome(welcomed(s.welcoming().get().session())));
            return s;
        }
        Path started = s.started().orElse(null);
        Path home = s.home().orElse(started);
        if (started == null || home == null) {
            return s;   // nothing recalled yet: a test's headless tree, which has no session to welcome
        }
        Recalled now = new Recalled(Optional.ofNullable(s.doc().folder()), List.of(), Optional.empty(),
                s.doc().recent(), List.of(), started, home);
        out.send(Messages.WELCOME_TOPIC, new Welcome(welcomed(now)));
        out.send(Messages.SCAN_TOPIC, new Scan(home));
        return s.withWelcoming(Optional.of(new Welcoming(now, List.of(), false)));
    }

    /**
     * What Welcome lists: the folder last shown, the ones before it, and the folder the application started in, so
     * there is always one to choose. Each once, newest first.
     */
    static List<Path> welcomed(Recalled r) {
        List<Path> out = new ArrayList<>();
        r.folder().ifPresent(out::add);
        out.addAll(r.recent());
        out.add(r.started());
        return out.stream().distinct().toList();
    }

    /**
     * Welcome's New file: a new, empty {@code Untitled.txt} in the main window, whose first save asks where it goes
     * ({@link #save}). At start the window is about that file alone, as when the command line names one: plain, the
     * navigator out of the way, and nothing of the session brought back or kept. From Welcome… it is one more tab.
     */
    private static State newFileAsked(State s, NewFileAsked m, Out out) {
        State next = s;
        if (s.welcoming().isPresent()) {
            Welcoming w = s.welcoming().get();
            next = s.withWelcoming(Optional.empty());
            out.send(Messages.STOP_SCAN_TOPIC, new StopScan());
            out.send(WindowCommand.TOPIC, WindowCommand.show(CloseRequested.MAIN));
            if (w.atStart()) {
                out.send(Messages.PLAIN_TOPIC, new Plain());
                next = next(next.withRestoring(List.of(), Optional.empty(), w.session().started(), false), out);
            }
        }
        out.send(Messages.NEW_SCRATCH_TOPIC, new NewScratch(Optional.empty(), true));
        return next;
    }

    /**
     * A folder chosen in Welcome: the main window comes up on it. The last session's folder brings its tabs back with
     * it (or, with none, the folder started in, as before); any other opens alone, and the last session's folder
     * becomes recent, as leaving it would have made it. Asked for again (Welcome…), it is shown as the path bar shows
     * one, the tabs left as they are; the folder already shown changes nothing.
     * Heard only while Welcome is waiting; a second choice, or a late one, changes nothing.
     */
    private static State chosen(State s, OpenProject m, Out out) {
        if (s.welcoming().isEmpty()) {
            return s;
        }
        Welcoming w = s.welcoming().get();
        Recalled r = w.session();
        State next = s.withWelcoming(Optional.empty());
        out.send(Messages.STOP_SCAN_TOPIC, new StopScan());
        out.send(WindowCommand.TOPIC, WindowCommand.show(CloseRequested.MAIN));
        if (!w.atStart()) {
            if (!m.folder().equals(s.doc().folder())) {
                out.send(Messages.FIND_TOPIC, new Find(m.folder(), Why.GO));
            }
            return next;
        }
        if (m.folder().equals(r.folder().orElse(r.started()))) {
            return restore(next, r, out);
        }
        List<Path> recent = new ArrayList<>();
        r.folder().ifPresent(recent::add);
        recent.addAll(r.recent());
        return restore(next, new Recalled(Optional.of(m.folder()), List.of(), Optional.empty(), recent, List.of(),
                r.started(), r.home()), out);
    }

    /**
     * Welcome closed with nothing chosen. At start there is nothing to work on, so the application goes; asked for
     * again, the main window is still there, and nothing changes but the looking, which stops.
     */
    private static State windowClosed(State s, WindowClosed m, Out out) {
        if (!m.window().equals(Messages.WELCOME) || s.welcoming().isEmpty()) {
            return s;
        }
        out.send(Messages.STOP_SCAN_TOPIC, new StopScan());
        if (s.welcoming().get().atStart()) {
            out.send(WindowCommand.TOPIC, WindowCommand.close(CloseRequested.MAIN));
            return s;
        }
        return s.withWelcoming(Optional.empty());
    }

    /**
     * Repositories found under the home folder: those Recent does not already list join Welcome's, in the order found.
     * Heard only while Welcome is up; a late batch, after a choice, changes nothing.
     */
    private static State reposFound(State s, ReposFound m, Out out) {
        if (s.welcoming().isEmpty()) {
            return s;
        }
        Welcoming w = s.welcoming().get();
        List<Path> recent = welcomed(w.session());
        List<Path> repos = new ArrayList<>(w.repos());
        for (Path p : m.repositories()) {
            if (!recent.contains(p) && !repos.contains(p)) {
                repos.add(p);
            }
        }
        out.send(Messages.REPOS_TOPIC, new Repos(repos, "Looking… " + count(m.folders(), "folder", "folders")
                + " so far"));
        return s.withWelcoming(Optional.of(new Welcoming(w.session(), repos, w.atStart())));
    }

    /** The scan has ended: Welcome says what it came to. */
    private static State scanned(State s, Scanned m, Out out) {
        if (s.welcoming().isEmpty()) {
            return s;
        }
        out.send(Messages.REPOS_TOPIC, new Repos(s.welcoming().get().repos(), scanNote(m)));
        return s;
    }

    /** What a finished scan says under the repositories. */
    static String scanNote(Scanned m) {
        String found = m.found() == 0 ? "No repositories" : count(m.found(), "repository", "repositories");
        return m.end().says(found, count(m.folders(), "folder", "folders"));
    }

    /** {@code n}, grouped by thousands, and {@code one} or {@code many} after it. */
    static String count(int n, String one, String many) {
        return String.format(java.util.Locale.ROOT, "%,d %s", n, n == 1 ? one : many);
    }

    /** Bring back what {@code r} names, as {@link #recalled} describes. */
    private static State restore(State s, Recalled r, Out out) {
        List<Restore> steps = new ArrayList<>();
        // The recent folders are history rather than this window's tabs, so a window on files alone offers them too.
        State next = s.withDoc(s.doc().withRecent(r.recent()));
        out.send(Messages.RECENT_TOPIC, new Recent(next.doc().recent()));
        if (!r.arguments().isEmpty()) {
            out.send(Messages.PLAIN_TOPIC, new Plain());
            for (Path p : r.arguments()) {
                steps.add(new Restore(Why.ARGUMENT, p));
            }
            return next(next.withRestoring(steps, Optional.empty(), r.started(), false), out);
        }
        if (r.folder().isPresent()) {
            steps.add(new Restore(Why.RESTORE_FOLDER, r.folder().get()));
        } else {
            next = showFolder(next, r.started(), out);
        }
        for (Path p : r.files()) {
            steps.add(new Restore(Why.RESTORE_FILE, p));
        }
        return next(next.withRestoring(steps, r.front(), r.started(), true), out);
    }

    /** The restore's next request, or, when there is none left, the front tab and the end of the restore. */
    private static State next(State s, Out out) {
        if (s.armed()) {
            return s;
        }
        if (!s.restoring().isEmpty()) {
            Restore r = s.restoring().getFirst();
            State rest = s.withRestoring(s.restoring().subList(1, s.restoring().size()));
            if (r.why() == Why.RESTORE_FILE) {
                return read(rest, r.path(), Why.RESTORE_FILE, true, out);
            }
            out.send(Messages.FIND_TOPIC, new Find(r.path(), r.why()));
            return rest;
        }
        State done = s;
        Doc.Entry front = s.front().map(p -> s.doc().entry(p)).orElse(null);
        if (front != null) {
            done = frontTab(done, front.id(), true, out);
        }
        return remember(done.withArmed(), out);
    }

    /**
     * Send the session to be remembered if it differs from what was last sent. Unsaved work is not part of it, so
     * this runs when the set of files, the one in front or the folder changes, not on every keystroke.
     */
    private static State remember(State s, Out out) {
        if (!s.armed() || !s.keeps()) {
            return s;
        }
        Doc d = s.doc();
        Doc.Entry f = d.front();
        // An untitled file is not kept: it has no place yet, and what is typed in it lives only in its tab.
        List<Path> files = d.files().stream().filter(p -> !s.untitled().contains(p)).toList();
        Optional<Path> front = f == null || s.untitled().contains(f.path()) ? Optional.empty() : Optional.of(f.path());
        Remember now = new Remember(Optional.ofNullable(d.folder()), files, front, d.recent());
        if (s.last().equals(Optional.of(now))) {
            return s;
        }
        out.send(Messages.REMEMBER_TOPIC, now);
        return s.withLast(now);
    }

    // ------------------------------------------------------------------ opening

    /**
     * What the path bar was given: a folder to show, a file to open, or a name that is not there yet, to create. A
     * relative path is relative to the folder shown. An undo or redo's is a folder shown before, and only that.
     */
    private static State go(State s, Go go, Out out) {
        String text = go.text().strip();
        Path target = typed(s, text, out);
        if (target != null) {
            boolean folder = text.endsWith("/") || text.endsWith("\\");
            Why why = !go.undoable() ? Why.GO_BACK : folder ? Why.GO_FOLDER : Why.GO;
            out.send(Messages.FIND_TOPIC, new Find(target, why));
        }
        return s;
    }

    /**
     * What the path bar named, to make what a row's menu asked for: straight to the job, which makes nothing over what
     * is there and says so.
     */
    private static State add(State s, Add a, Out out) {
        Path target = typed(s, a.text().strip(), out);
        if (target != null) {
            out.send(Messages.CREATE_TOPIC, new Create(target, a.what(), a.from()));
        }
        return s;
    }

    /** The path {@code text} names, relative to the folder shown; null, and said, when it names none. */
    private static Path typed(State s, String text, Out out) {
        if (text.isEmpty()) {
            return null;
        }
        Path typed;
        try {
            typed = Path.of(text);
        } catch (InvalidPathException e) {
            refusePath(out, "Not a path: " + text);
            return null;
        }
        Path base = s.doc().folder();
        return (typed.isAbsolute() || base == null ? typed : base.resolve(typed)).toAbsolutePath().normalize();
    }

    private static State open(State s, Open open, Out out) {
        Path file = open.path().toAbsolutePath().normalize();
        Doc.Entry already = s.doc().entry(file);
        if (already != null) {
            return frontTab(s, already.id(), open.focus(), out);
        }
        return read(s, file, Why.OPEN, open.focus(), out);
    }

    /** Ask for a file, unless it is open or already asked for; a restore that skips one goes on to the next. */
    private static State read(State s, Path file, Why why, boolean focus, Out out) {
        if (s.doc().entry(file) != null || s.reading().contains(file)) {
            return why == Why.RESTORE_FILE ? next(s, out) : s;
        }
        out.send(Messages.READ_TOPIC, new Read(file, why, focus));
        return s.reading(file, true);
    }

    /** What {@link ReadFile} made of a file: a new tab, or a reason on the status line. */
    private static State fileRead(State s, FileRead r, Out out) {
        State next = s.reading(r.path(), false);
        boolean restoring = r.why() == Why.RESTORE_FILE;
        String name = String.valueOf(r.path().getFileName());
        if (!r.problem().isEmpty()) {
            if (!restoring) {
                refuse(out, "Could not open " + name + ": " + r.problem());
            }
        } else if (next.doc().entry(r.path()) == null) {
            next = addTab(next, r.path(), r.text(), r.crlf(), r.focus(), out);
            say(out, r.notes().isEmpty() ? "Opened " + name : "Opened " + name + " (" + r.notes() + ")");
        }
        return restoring ? next(next, out) : next;
    }

    /** What {@link FindPath} found at a path, acted on for whoever asked. */
    private static State found(State s, Found f, Out out) {
        if (f.why() == Why.RESTORE_FOLDER) {
            Path shown = f.kind() == Kind.FOLDER ? f.path() : s.started().orElse(f.path());
            return next(showFolder(s, shown, out), out);
        }
        if (f.why() == Why.ARGUMENT) {
            if (f.kind() == Kind.FILE) {
                return read(s, f.path(), Why.RESTORE_FILE, true, out);
            }
            return next(f.kind() == Kind.FOLDER ? showFolder(s, f.path(), out) : s, out);
        }
        if (f.kind() == Kind.FOLDER) {
            return showFolder(s, f.path(), f.why() == Why.GO || f.why() == Why.GO_FOLDER, out);
        }
        if (f.why() == Why.GO_BACK) {
            // An undo going back to a folder that has since gone: nothing is made where it was.
            refuse(out, "Not there any more: " + f.path());
            return s;
        }
        boolean folder = f.why() == Why.GO_FOLDER;
        if (f.kind() == Kind.FILE) {
            if (folder) {
                refusePath(out, "A file is there, not a folder: " + f.path().getFileName());
                return s;
            }
            return open(s, new Open(f.path(), true), out);
        }
        if (f.kind() == Kind.NEW) {
            out.send(Messages.CREATE_TOPIC, new Create(f.path(), folder ? Made.FOLDER : Made.FILE));
            return s;
        }
        refusePath(out, "No such folder: " + f.path().getParent());
        return s;
    }

    /**
     * What the path bar named into being: list the folder again, and open a file with the text its template gave it.
     */
    private static State created(State s, Created c, Out out) {
        String name = String.valueOf(c.path().getFileName());
        if (!c.problem().isEmpty()) {
            refusePath(out, "Could not create " + name + ": " + c.problem());
            return s;
        }
        if (s.doc().folder() != null) {
            out.send(Messages.SHOW_FOLDER_TOPIC, new ShowFolder(s.doc().folder()));
        }
        if (c.what() != Made.FILE) {
            String kind = switch (c.what()) {
                case FOLDER -> "folder ";
                case LINK -> "link ";
                default -> "";
            };
            say(out, "Created " + kind + name + (c.note().isEmpty() ? "" : ", " + c.note()));
            return s;
        }
        State next = addTab(s, c.path(), c.text(), c.crlf(), true, out);
        say(out, "Created " + name);
        return next;
    }

    /**
     * A new scratch is made: open it, empty, in front, and count it fresh until something is written to it. The folder
     * shown is listed again if the scratch is in it, as when the scratches are the folder shown. Welcome's new file is
     * counted untitled besides, so its first save asks where it goes.
     */
    private static State scratchMade(State s, ScratchMade m, Out out) {
        if (!m.problem().isEmpty()) {
            refuse(out, (m.untitled() ? "Could not make a new file: " : "Could not make a scratch: ") + m.problem());
            return s;
        }
        Path folder = s.doc().folder();
        if (folder != null && m.path().startsWith(folder)) {
            out.send(Messages.SHOW_FOLDER_TOPIC, new ShowFolder(folder));
        }
        State next = addTab(s.fresh(m.path(), true).untitled(m.path(), m.untitled()), m.path(), "", m.crlf(), true,
                out);
        say(out, (m.untitled() ? "New file " : "New scratch ") + m.path().getFileName());
        return next;
    }

    /**
     * A scratch, or a folder of them, moved or was renamed: every tab open on it, or on anything under it, follows it
     * there, unsaved work and all, and the folder shown and the recent ones do too. A scratch filed away or given a name
     * is one somebody means to keep, so closed empty it stays. The folder shown is listed again when the move was in
     * it, as when the scratches are the folder shown.
     */
    private static State relocated(State s, Relocated r, Out out) {
        Path from = r.from().toAbsolutePath().normalize();
        Path to = r.to().toAbsolutePath().normalize();
        boolean renamed = from.getParent().equals(to.getParent());
        if (!r.problem().isEmpty()) {
            refuse(out, "Could not " + (renamed ? "rename " : "move ") + from.getFileName() + ": " + r.problem());
            return s;
        }
        Doc before = s.doc();
        Doc after = before.relocated(from, to);
        State next = s.withDoc(after);
        for (Doc.Entry e : before.tabs()) {
            if (e.path().startsWith(from)) {
                out.send(Messages.MOVED_TOPIC, new Moved(e.id(), Doc.moved(e.path(), from, to)));
                out.send(Messages.RETITLE_TOPIC, new Retitle(e.id(), after.entry(e.id()).title()));
            }
        }
        for (Path p : s.fresh()) {
            if (p.startsWith(from)) {
                next = next.fresh(p, false);
            }
        }
        Path folder = after.folder();
        if (folder != null && (!folder.equals(before.folder()) || from.startsWith(folder) || to.startsWith(folder))) {
            out.send(Messages.SHOW_FOLDER_TOPIC, new ShowFolder(folder));
        }
        if (!after.recent().equals(before.recent())) {
            out.send(Messages.RECENT_TOPIC, new Recent(after.recent()));
        }
        caption(next, out);
        say(out, (renamed ? "Renamed " : "Moved ") + to.getFileName());
        return remember(next, out);
    }

    private static State addTab(State s, Path path, String text, boolean crlf, boolean focus, Out out) {
        State next = s.withNextId();
        long id = next.ids();
        next = next.withDoc(next.doc().withTab(new Doc.Entry(id, path, false, crlf)).withActive(id));
        out.send(Messages.ADD_TAB_TOPIC, new AddTab(id, path, text, focus));
        caption(next, out);
        return remember(next, out);
    }

    private static State frontTab(State s, long id, boolean focus, Out out) {
        State next = s.withDoc(s.doc().withActive(id));
        out.send(Messages.FRONT_TAB_TOPIC, new FrontTab(id, focus));
        caption(next, out);
        return remember(next, out);
    }

    /** Reveal in navigator: which project the file is in is the disk's to say. */
    private static State revealAsked(State s, RevealAsked r, Out out) {
        out.send(Messages.PROJECT_WANTED_TOPIC, new ProjectWanted(r.file()));
        return s;
    }

    /**
     * The project a file to reveal is in: shown, unless it is shown already, and then the file's row revealed in it.
     * A file in no project stays in the folder shown if it is in it, and otherwise shows the folder it is in.
     */
    private static State projectFound(State s, ProjectFound p, Out out) {
        Path file = p.file();
        Path shown = s.doc().folder();
        Path root = p.project().orElse(shown != null && file.startsWith(shown) ? shown : file.getParent());
        State next = root.equals(shown) ? s : showFolder(s, root, true, out);
        out.send(Messages.REVEAL_ROW_TOPIC, new RevealRow(file));
        return next;
    }

    /** Show a folder the person did not ask for just now: a session restored, or a command line's. */
    private static State showFolder(State s, Path folder, Out out) {
        return showFolder(s, folder, false, out);
    }

    /**
     * Show a folder; the one it replaces becomes recent, and the view hears the recent folders when they change.
     * {@code undoable}: the person swapped it, which the view puts in the window's history.
     */
    private static State showFolder(State s, Path folder, boolean undoable, Out out) {
        State next = s.withDoc(s.doc().withFolder(folder));
        out.send(Messages.SHOW_FOLDER_TOPIC, new ShowFolder(folder, undoable));
        if (!next.doc().recent().equals(s.doc().recent())) {
            out.send(Messages.RECENT_TOPIC, new Recent(next.doc().recent()));
        }
        return remember(next, out);
    }

    // ------------------------------------------------------------------ what the view reports

    private static State fronted(State s, Fronted f, Out out) {
        if (s.doc().entry(f.id()) == null || s.doc().active() == f.id()) {
            return s;
        }
        State next = s.withDoc(s.doc().withActive(f.id()));
        caption(next, out);
        return remember(next, out);
    }

    private static State edited(State s, Edited e, Out out) {
        Doc.Entry entry = s.doc().entry(e.id());
        if (entry == null || entry.dirty() == e.dirty()) {
            return s;
        }
        State next = s.withDoc(s.doc().withDirty(e.id(), e.dirty()));
        out.send(Messages.RETITLE_TOPIC, new Retitle(e.id(), next.doc().entry(e.id()).title()));
        if (next.doc().active() == e.id()) {
            caption(next, out);
        }
        return next;
    }

    // ------------------------------------------------------------------ saving

    /**
     * Write a tab's text, whether the view sent it of its own accord (Ctrl+S) or because a close asked for it. An
     * untitled one asks where first: the native Save dialog, in the folder shown or else the home folder, with its name
     * filled in, and its text is held until the answer ({@link #picked}). Asked again while the dialog is up, the newer
     * text is held instead, and nothing is asked twice.
     */
    private static State save(State s, Save save, Out out) {
        Doc.Entry entry = s.doc().entry(save.id());
        if (!save.open() || entry == null) {
            // The tab went while its text was asked for: there is nothing left to write, and nothing lost by not.
            return landed(s, save.id(), out);
        }
        if (s.untitled().contains(entry.path())) {
            if (!s.savingAs().containsKey(save.id())) {
                String start = Optional.ofNullable(s.doc().folder()).or(s::home).or(s::started)
                        .map(Path::toString).orElse("");
                out.send(PickFile.TOPIC, PickFile.save(save.id(), start, entry.name(), List.of()));
            }
            return s.savingAs(save.id(), save.text());
        }
        out.send(Messages.WRITE_TOPIC, new Write(save.id(), entry.path(), save.text(), entry.crlf()));
        return s;
    }

    /**
     * Where an untitled tab goes, from the Save dialog: its held text is written there, and once that lands the tab is
     * on that file ({@link #written}). Cancelled, nothing is written, the tab stays unsaved, and a closing waiting on
     * it stops, as when a write fails.
     */
    private static State picked(State s, Picked m, Out out) {
        String text = s.savingAs().get(m.id());
        Doc.Entry entry = s.doc().entry(m.id());
        if (text == null) {
            return s;   // not a save of ours, or its tab has gone
        }
        State next = s.savingAs(m.id(), null);
        Optional<Path> to = m.isCancelled() ? Optional.empty() : ReadSession.path(m.path());
        if (entry == null || to.isEmpty()) {
            if (entry != null) {
                out.send(Messages.SAVE_FAILED_TOPIC, new SaveFailed(m.id()));
                say(out, "Not saved: " + entry.name());
            }
            return failed(next, m.id(), out);
        }
        out.send(Messages.WRITE_TOPIC, new Write(m.id(), to.get(), text, entry.crlf()));
        return next;
    }

    private static State written(State s, Written w, Out out) {
        String name = String.valueOf(w.path().getFileName());
        if (!w.problem().isEmpty()) {
            out.send(Messages.SAVE_FAILED_TOPIC, new SaveFailed(w.id()));
            refuse(out, "Could not save " + name + ": " + w.problem());
            return failed(s, w.id(), out);
        }
        say(out, "Saved " + name);
        State next = s;
        Doc.Entry entry = s.doc().entry(w.id());
        if (entry != null && !entry.path().equals(w.path()) && s.untitled().contains(entry.path())) {
            next = savedAs(s, entry, w.path(), out);
        }
        // A scratch written to is one somebody means to keep: closed empty after all, it stays.
        return landed(next.fresh(w.path(), false), w.id(), out);
    }

    /**
     * An untitled tab's first save landed at {@code to}: the tab is on that file now, titled by it, and the untitled
     * file, never written, goes. What is in front and the session follow.
     */
    private static State savedAs(State s, Doc.Entry entry, Path to, Out out) {
        Path from = entry.path();
        State next = s.withDoc(s.doc().relocated(from, to)).untitled(from, false).fresh(from, false);
        out.send(Messages.MOVED_TOPIC, new Moved(entry.id(), to));
        out.send(Messages.RETITLE_TOPIC, new Retitle(entry.id(), next.doc().entry(entry.id()).title()));
        out.send(Messages.DROPPING_TOPIC, new Dropping(from));
        caption(next, out);
        return remember(next, out);
    }

    /** A save landed: the closing waiting on it goes on once it waits on nothing else. */
    private static State landed(State s, long id, Out out) {
        for (Map.Entry<Long, Closing> e : s.closings().entrySet()) {
            Closing c = e.getValue();
            if (c.waiting().contains(id)) {
                Closing next = c.landed(id);
                if (next.waiting().isEmpty()) {
                    out.resume(c.held().orElseThrow(), new Ready());
                    next = next.released();
                }
                return s.withClosing(e.getKey(), next);
            }
        }
        return s;
    }

    /** A save did not land: the closing waiting on it stops, and nothing it would have closed is closed. */
    private static State failed(State s, long id, Out out) {
        for (Map.Entry<Long, Closing> e : s.closings().entrySet()) {
            Closing c = e.getValue();
            if (c.waiting().contains(id)) {
                out.resume(c.held().orElseThrow(), new Failed());
                return s.withClosing(e.getKey(), c.released());
            }
        }
        return s;
    }

    // ------------------------------------------------------------------ closing and quitting: the chain's steps

    /** Close these tabs: at once if none is unsaved, else ask. */
    private static State closeAsked(State s, Close close, Out out) {
        List<Long> tabs = new ArrayList<>();
        List<Long> unsaved = new ArrayList<>();
        for (long id : close.tabs()) {
            Doc.Entry entry = s.doc().entry(id);
            if (entry != null) {
                tabs.add(id);
                if (entry.dirty()) {
                    unsaved.add(id);
                }
            }
        }
        Closing c = new Closing(tabs, unsaved, NO_GATE, Optional.empty(), Set.of());
        if (unsaved.isEmpty()) {
            return close(s, c, out);
        }
        out.result(new Unsaved());
        return s.withClosing(out.run(), c);
    }

    /**
     * The framework's question before a window closes: let it, or keep it. The window is still open and drawing while
     * it is unanswered, and every way through the chain answers exactly once. Only the main window's close is a quit;
     * any other (the framework's About) holds nothing of the editor's, so it closes at once.
     */
    private static State quitAsked(State s, CloseRequested quit, Out out) {
        if (!quit.main()) {
            out.send(CloseAnswer.TOPIC, new CloseAnswer(quit.ticket(), true));
            return s;
        }
        List<Long> unsaved = new ArrayList<>();
        for (Doc.Entry e : s.doc().tabs()) {
            if (e.dirty()) {
                unsaved.add(e.id());
            }
        }
        Closing c = new Closing(List.of(), unsaved, quit.ticket(), Optional.empty(), Set.of());
        if (unsaved.isEmpty()) {
            return close(s, c, out);
        }
        out.result(new Unsaved());
        return s.withClosing(out.run(), c);
    }

    /** Ask about the unsaved tabs, and hold the run for the answer. The question's number is the run's. */
    private static State ask(State s, Unsaved u, Out out) {
        Closing c = s.closings().get(out.run());
        String names = names(s.doc(), c.unsaved());
        String several = c.unsaved().size() == 1
                ? names + " has unsaved changes."
                : c.unsaved().size() + " files have unsaved changes: " + names + ".";
        Ask question;
        if (c.gate() != NO_GATE) {
            question = new Ask(out.run(), "Quit with unsaved changes?", several,
                    Choice.labels("Save all", "Discard"), Editor.class);
        } else if (c.tabs().size() == 1) {
            question = new Ask(out.run(), "Unsaved changes", "Save the changes to " + names + " before closing it?",
                    Choice.labels("Save", "Don't save"), Editor.class);
        } else {
            question = new Ask(out.run(), "Unsaved changes", several, Choice.labels("Save all", "Discard"),
                    Editor.class);
        }
        out.send(Ask.TOPIC, question);
        return s.withClosing(out.run(), c.holding(out.holdForPerson(), Set.of()));
    }

    /**
     * The person answered: the run goes on with what the answer means. Only a question still waiting is answered; once
     * its saves are under way the run waits on them, and a second answer finds nothing to resume.
     */
    private static State answered(State s, Answer a, Out out) {
        Closing c = s.closings().get(a.id());
        if (c == null || c.held().isEmpty() || !c.waiting().isEmpty()) {
            return s;
        }
        out.resume(c.held().get(), Choice.of(a.button()).outcome);
        return s.withClosing(a.id(), c.released());
    }

    /** Ask the view for every unsaved tab's text, in one message, and hold the run until every write has landed. */
    private static State saveThem(State s, Confirmed yes, Out out) {
        Closing c = s.closings().get(out.run());
        out.send(Messages.FLUSH_TOPIC, new Flush(c.unsaved()));
        return s.withClosing(out.run(), c.holding(out.hold(), Set.copyOf(c.unsaved())));
    }

    private static State discard(State s, Declined no, Out out) {
        out.result(new Ready());
        return s;
    }

    private static State finish(State s, Ready ready, Out out) {
        Closing c = s.closings().get(out.run());
        return close(s.withoutClosing(out.run()), c, out);
    }

    /** The person cancelled, or a save did not land: close nothing, and keep the window if it was a quit. */
    private static State stop(State s, Stop why, Out out) {
        Closing c = s.closings().get(out.run());
        if (c.gate() != NO_GATE) {
            out.send(CloseAnswer.TOPIC, new CloseAnswer(c.gate(), false));
        }
        return s.withoutClosing(out.run());
    }

    /**
     * The saves did not all land within the chain's bound (the tick's default: writing a file takes far less, so this
     * means the disk is stuck): stop as a failed save does, and say so. A write that lands later says it was saved and
     * finds no closing waiting on it.
     */
    private static State late(State s, TimedOut late, Out out) {
        refuse(out, "Saving took too long, so nothing was closed");
        return stop(s, new Failed(), out);
    }

    /**
     * What a closing does at its end: close its tabs, or let the window close. A fresh scratch among what closes goes
     * again; the job looks first, and leaves one that is not empty after all.
     */
    private static State close(State s, Closing c, Out out) {
        if (c.gate() != NO_GATE) {
            State next = s;
            for (Doc.Entry e : s.doc().tabs()) {
                next = drop(next, e.path(), out);
            }
            out.send(CloseAnswer.TOPIC, new CloseAnswer(c.gate(), true));
            return next;
        }
        State next = s;
        List<Long> closed = new ArrayList<>();
        for (long id : c.tabs()) {
            Doc.Entry entry = next.doc().entry(id);
            if (entry != null) {
                next = drop(next.withDoc(next.doc().without(id)), entry.path(), out);
                closed.add(id);
            }
        }
        if (!closed.isEmpty()) {
            out.send(Messages.CLOSE_TABS_TOPIC, new CloseTabs(closed));
        }
        caption(next, out);
        return remember(next, out);
    }

    // ------------------------------------------------------------------ running: the chain's steps

    /** The console's size when a run starts; it is told its real size as soon as its tab is laid out. */
    static final int COLS = 120;
    static final int ROWS = 30;

    /**
     * Run what was chosen: at once if nothing is unsaved, else save every unsaved tab first and hold the run until the
     * writes land, as a close does. The run's id is the chain's, which the console's tab is known by.
     */
    private static State runAsked(State s, RunThis r, Out out) {
        List<Long> unsaved = new ArrayList<>();
        for (Doc.Entry e : s.doc().tabs()) {
            if (e.dirty()) {
                unsaved.add(e.id());
            }
        }
        Closing c = new Closing(List.of(), unsaved, NO_GATE, Optional.empty(), Set.of(), Optional.of(r.offer()));
        if (unsaved.isEmpty()) {
            out.result(new Ready());
            return s.withClosing(out.run(), c);
        }
        out.send(Messages.FLUSH_TOPIC, new Flush(unsaved));
        return s.withClosing(out.run(), c.holding(out.hold(), Set.copyOf(unsaved)));
    }

    /** Everything is saved: start it. */
    private static State launch(State s, Ready ready, Out out) {
        Closing c = s.closings().get(out.run());
        Offer offer = c.launch().orElseThrow();
        out.send(Messages.START_RUN_TOPIC, new StartRun(out.run(), offer, COLS, ROWS));
        say(out, "Running " + offer.label());
        return s.withoutClosing(out.run());
    }

    /** A save did not land, and said so: what would have run on it is not run. */
    private static State notRun(State s, Failed why, Out out) {
        return s.withoutClosing(out.run());
    }

    /** The saves did not land in time: nothing is run, and the status line says why. */
    private static State runLate(State s, TimedOut late, Out out) {
        refuse(out, "Saving took too long, so nothing was run");
        return s.withoutClosing(out.run());
    }

    /** {@code file} has closed: if it is a fresh scratch, it goes; an untitled file is untitled no longer. */
    private static State drop(State s, Path file, Out out) {
        State next = s.untitled(file, false);
        if (!next.fresh().contains(file)) {
            return next;
        }
        out.send(Messages.DROPPING_TOPIC, new Dropping(file));
        return next.fresh(file, false);
    }

    private static String names(Doc doc, List<Long> ids) {
        List<String> names = new ArrayList<>();
        for (long id : ids) {
            Doc.Entry e = doc.entry(id);
            if (e != null) {
                names.add(e.name());
            }
        }
        return String.join(", ", names);
    }

    // ------------------------------------------------------------------ the status line and the caption

    private static void say(Out out, String message) {
        out.send(Messages.STATUS_TOPIC, new Status(message, false));
    }

    /** Say why on the status line, and draw the eye to it. A refusal is not worth a dialog. */
    private static void refuse(Out out, String why) {
        out.send(Messages.STATUS_TOPIC, new Status(why, true));
    }

    /** What the path bar asked for refused: said, and the view opens the bar again on what was typed. */
    private static void refusePath(Out out, String why) {
        refuse(out, why);
        out.send(Messages.PATH_REFUSED_TOPIC, new PathRefused(why));
    }

    private static void caption(State s, Out out) {
        Doc.Entry f = s.doc().front();
        out.send(Messages.CAPTION_TOPIC, new Caption(f == null ? "" : f.title()));
    }
}
