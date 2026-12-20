package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.BuildIndex;
import dev.vexelray.demo.editor.core.CheckProject;
import dev.vexelray.demo.editor.core.CheckText;
import dev.vexelray.demo.editor.core.FindRuns;
import dev.vexelray.demo.editor.core.FindScratches;
import dev.vexelray.demo.editor.core.FindSymbols;
import dev.vexelray.demo.editor.core.FindTools;
import dev.vexelray.demo.editor.core.FormatText;
import dev.vexelray.demo.editor.core.KeepTools;
import dev.vexelray.demo.editor.core.ListFolder;
import dev.vexelray.demo.editor.core.MakeScratchFolder;
import dev.vexelray.demo.editor.core.MarkText;
import dev.vexelray.demo.editor.core.Messages.Check;
import dev.vexelray.demo.editor.core.Messages.Checked;
import dev.vexelray.demo.editor.core.Messages.Format;
import dev.vexelray.demo.editor.core.Messages.Formatted;
import dev.vexelray.demo.editor.core.Messages.GitStatusRead;
import dev.vexelray.demo.editor.core.Messages.GitStatusWanted;
import dev.vexelray.demo.editor.core.Messages.HandTo;
import dev.vexelray.demo.editor.core.Messages.HandedTo;
import dev.vexelray.demo.editor.core.Messages.IndexWanted;
import dev.vexelray.demo.editor.core.Messages.Indexed;
import dev.vexelray.demo.editor.core.Messages.Listed;
import dev.vexelray.demo.editor.core.Messages.Listing;
import dev.vexelray.demo.editor.core.Messages.Mark;
import dev.vexelray.demo.editor.core.Messages.Marked;
import dev.vexelray.demo.editor.core.Messages.Navigate;
import dev.vexelray.demo.editor.core.Messages.Navigated;
import dev.vexelray.demo.editor.core.Messages.Picture;
import dev.vexelray.demo.editor.core.Messages.Pictured;
import dev.vexelray.demo.editor.core.Messages.ProjectCheckWanted;
import dev.vexelray.demo.editor.core.Messages.ProjectChecked;
import dev.vexelray.demo.editor.core.Messages.RunChecked;
import dev.vexelray.demo.editor.core.Messages.RunTyped;
import dev.vexelray.demo.editor.core.Messages.RunsOffered;
import dev.vexelray.demo.editor.core.Messages.RunsWanted;
import dev.vexelray.demo.editor.core.Messages.ScratchFolderMade;
import dev.vexelray.demo.editor.core.Messages.ScratchFolderWanted;
import dev.vexelray.demo.editor.core.Messages.ScratchesFound;
import dev.vexelray.demo.editor.core.Messages.ScratchesWanted;
import dev.vexelray.demo.editor.core.Messages.SymbolsFound;
import dev.vexelray.demo.editor.core.Messages.SymbolsWanted;
import dev.vexelray.demo.editor.core.Messages.ToolsChosen;
import dev.vexelray.demo.editor.core.Messages.ToolsFound;
import dev.vexelray.demo.editor.core.Messages.ToolsKept;
import dev.vexelray.demo.editor.core.Messages.ToolsWanted;
import dev.vexelray.demo.editor.core.NavigateText;
import dev.vexelray.demo.editor.core.ReadGitStatus;
import dev.vexelray.demo.editor.core.SurveyFolder;
import dev.vexelray.demo.editor.core.TypeRun;
import dev.vexelray.runtime.api.Flow;
import dev.vexelray.runtime.api.Flows;
import dev.vexelray.runtime.api.Retrigger;

/**
 * The views' requests to the jobs, each a flow (runtime flows plan F5): a view sends a request, a job works it on the
 * offload lane, and the answer is told to the view that asked, on the GUI thread. Nobody routes the answer: the flow
 * hands it on, so no view has a mailbox for it and nothing else can hear it.
 *
 * <p>How a flow takes a request while an older one is out:
 * <ul>
 *   <li>{@link Retrigger#RESTART} where only the newest answer is wanted and nothing waits on an older one: the older
 *   run is cut and its job's late answer dropped, so it is never told. A document's colours and its formatted view are
 *   keyed by the document's field ({@code "main.buffer.<n>"}), so one document's newer request cuts only its own.</li>
 *   <li>{@link Retrigger#MANY} everywhere else: every request is answered, as before. Some views pace themselves
 *   (a check, a picture, the project check and the index are each asked again only when the last is answered), and
 *   cutting a run would leave one waiting forever; others want every answer (a folder's listing, each hand-off).</li>
 * </ul>
 *
 * <p>A view still checks that an answer is about what it shows (a document's {@code version}, the git and symbol
 * {@code asked} numbers): the coordinator tells the view an answer before the GUI thread drains it, and a newer
 * request can go out in between. Every job may take as long as it takes, as it could when it answered on its own
 * topic: the step waits {@link Flow#forever}, and the run ends when the view has been told.
 */
@Flows
final class Requests {

    private Requests() {
    }

    // ------------------------------------------------------------------ a document's field

    /** A document's colours: {@link MarkText} over its text, then drawn. */
    static Flow marking() {
        return Flow.on(Mark.class, "main.buffer.*").keyedByAddress().retrigger(Retrigger.RESTART)
                .then(Mark.class, Flow.work(MarkText.class)).forever()
                .then(Marked.class, Flow.tell(View.class, Requests::marked));
    }

    /** A Markdown document, formatted: {@link FormatText}, then shown in its formatted view. */
    static Flow formatting() {
        return Flow.on(Format.class, "main.buffer.*").keyedByAddress().retrigger(Retrigger.RESTART)
                .then(Format.class, Flow.work(FormatText.class)).forever()
                .then(Formatted.class, Flow.tell(View.class, Requests::formatted));
    }

    /** A document's problems: {@link CheckText}, then shown. The view asks again only when one is answered. */
    static Flow checking() {
        return Flow.on(Check.class).retrigger(Retrigger.MANY)
                .then(Check.class, Flow.work(CheckText.class)).forever()
                .then(Checked.class, Flow.tell(View.class, Requests::checked));
    }

    /** Where a name in a document leads: {@link NavigateText}, then gone to. Only the newest is wanted. */
    static Flow navigating() {
        return Flow.on(Navigate.class).retrigger(Retrigger.RESTART)
                .then(Navigate.class, Flow.work(NavigateText.class)).forever()
                .then(Navigated.class, Flow.tell(View.class, Requests::navigated));
    }

    // ------------------------------------------------------------------ the navigator and its folder

    /** A folder's children, in whichever tree asked: {@link ListFolder}. Every folder opened is listed. */
    static Flow listing() {
        return Flow.on(Listing.class).retrigger(Retrigger.MANY)
                .then(Listing.class, Flow.work(ListFolder.class)).forever()
                .then(Listed.class, Flow.tell(View.class, Requests::listed));
    }

    /** A folder's picture for the preview: {@link SurveyFolder}. The preview asks again only when one has landed. */
    static Flow picturing() {
        return Flow.on(Picture.class).retrigger(Retrigger.MANY)
                .then(Picture.class, Flow.work(SurveyFolder.class)).forever()
                .then(Pictured.class, Flow.tell(View.class, Requests::pictured));
    }

    /** Which of the folder's Pontif files compile: {@link CheckProject}. Asked again only when one is answered. */
    static Flow checkingTheProject() {
        return Flow.on(ProjectCheckWanted.class).retrigger(Retrigger.MANY)
                .then(ProjectCheckWanted.class, Flow.work(CheckProject.class)).forever()
                .then(ProjectChecked.class, Flow.tell(View.class, Requests::projectChecked));
    }

    /** What git says of the folder: {@link ReadGitStatus}. Only the newest is wanted. */
    static Flow readingGit() {
        return Flow.on(GitStatusWanted.class).retrigger(Retrigger.RESTART)
                .then(GitStatusWanted.class, Flow.work(ReadGitStatus.class)).forever()
                .then(GitStatusRead.class, Flow.tell(View.class, Requests::gitStatusRead));
    }

    /** A project's index, built: {@link BuildIndex}. The view queues the rest and asks for one at a time. */
    static Flow indexing() {
        return Flow.on(IndexWanted.class).retrigger(Retrigger.MANY)
                .then(IndexWanted.class, Flow.work(BuildIndex.class)).forever()
                .then(Indexed.class, Flow.tell(View.class, Requests::indexed));
    }

    /** The symbols matching what was typed: {@link FindSymbols}. Only the newest is wanted. */
    static Flow findingSymbols() {
        return Flow.on(SymbolsWanted.class).retrigger(Retrigger.RESTART)
                .then(SymbolsWanted.class, Flow.work(FindSymbols.class)).forever()
                .then(SymbolsFound.class, Flow.tell(View.class, Requests::symbolsFound));
    }

    /** What may be run in a folder or a file: {@link FindRuns}, for the Run menu or a row's run. */
    static Flow findingRuns() {
        return Flow.on(RunsWanted.class).retrigger(Retrigger.MANY)
                .then(RunsWanted.class, Flow.work(FindRuns.class)).forever()
                .then(RunsOffered.class, Flow.tell(View.class, Requests::runsOffered));
    }

    /** A file or folder handed to another program: {@link HandOff}. Each is reported. */
    static Flow handingOff() {
        return Flow.on(HandTo.class).retrigger(Retrigger.MANY)
                .then(HandTo.class, Flow.work(HandOff.class)).forever()
                .then(HandedTo.class, Flow.tell(View.class, Requests::handedTo));
    }

    // ------------------------------------------------------------------ scratches

    /** Whether there are scratches, for Open: {@link FindScratches}. */
    static Flow findingScratches() {
        return Flow.on(ScratchesWanted.class).retrigger(Retrigger.MANY)
                .then(ScratchesWanted.class, Flow.work(FindScratches.class)).forever()
                .then(ScratchesFound.class, Flow.tell(View.class, Requests::scratchesFound));
    }

    /** A new folder among the scratches: {@link MakeScratchFolder}, then renamed in place. */
    static Flow makingAScratchFolder() {
        return Flow.on(ScratchFolderWanted.class).retrigger(Retrigger.MANY)
                .then(ScratchFolderWanted.class, Flow.work(MakeScratchFolder.class)).forever()
                .then(ScratchFolderMade.class, Flow.tell(View.class, Requests::scratchFolderMade));
    }

    // ------------------------------------------------------------------ Welcome and the Run dialog

    /** The Java runtimes and Mavens installed: {@link FindTools}, for Welcome's Run with. */
    static Flow findingTools() {
        return Flow.on(ToolsWanted.class).retrigger(Retrigger.MANY)
                .then(ToolsWanted.class, Flow.work(FindTools.class)).forever()
                .then(ToolsFound.class, Flow.tell(WelcomeView.class, Requests::tools));
    }

    /** The tools chosen on Welcome, kept: {@link KeepTools}. */
    static Flow keepingTools() {
        return Flow.on(ToolsChosen.class).retrigger(Retrigger.MANY)
                .then(ToolsChosen.class, Flow.work(KeepTools.class)).forever()
                .then(ToolsKept.class, Flow.tell(WelcomeView.class, Requests::kept));
    }

    /** A command typed in the Run dialog, checked: {@link TypeRun}, then run or its problem shown. */
    static Flow typingARun() {
        return Flow.on(RunTyped.class).retrigger(Retrigger.MANY)
                .then(RunTyped.class, Flow.work(TypeRun.class)).forever()
                .then(RunChecked.class, Flow.tell(RunView.class, Requests::runChecked));
    }

    // ------------------------------------------------------------------ told: each a view's own handler

    static void marked(View view, Marked m) {
        view.marked(m);
    }

    static void formatted(View view, Formatted m) {
        view.formatted(m);
    }

    static void checked(View view, Checked m) {
        view.checked(m);
    }

    static void navigated(View view, Navigated m) {
        view.navigated(m);
    }

    static void listed(View view, Listed m) {
        view.listed(m);
    }

    static void pictured(View view, Pictured m) {
        view.pictured(m);
    }

    static void projectChecked(View view, ProjectChecked m) {
        view.projectChecked(m);
    }

    static void gitStatusRead(View view, GitStatusRead m) {
        view.gitStatusRead(m);
    }

    static void indexed(View view, Indexed m) {
        view.indexed(m);
    }

    static void symbolsFound(View view, SymbolsFound m) {
        view.symbolsFound(m);
    }

    static void runsOffered(View view, RunsOffered m) {
        view.runsOffered(m);
    }

    static void handedTo(View view, HandedTo m) {
        view.handedTo(m);
    }

    static void scratchesFound(View view, ScratchesFound m) {
        view.scratchesFound(m);
    }

    static void scratchFolderMade(View view, ScratchFolderMade m) {
        view.scratchFolderMade(m);
    }

    static void tools(WelcomeView view, ToolsFound m) {
        view.tools(m);
    }

    static void kept(WelcomeView view, ToolsKept m) {
        view.kept(m);
    }

    static void runChecked(RunView view, RunChecked m) {
        view.checked(m);
    }
}
