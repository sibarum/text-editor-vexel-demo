# Retrospective

What each milestone of **VexelRay IDE** showed when it was read back: the shapes in
[framework-notes.md](framework-notes.md) since the last one, what would stop each, what went wrong in how the work
was done, and what to keep. The notes are written one at a time, as each workaround is written. This file is the pass
over them, and it is where the framework takes its proposals from.

**When.** At the end of every milestone, before the next one starts, and always before a rebuild or an archive. A
milestone with no new findings gets one line saying so. The framework's `docs/developers/retrospective.md` has the
reasons and the full method.

**Never delete a section.** Newest milestone first. A rebuild carries this file over.

## How to write one

    ## Milestone name · 2026-10-22
    
    The count: N findings (FN-a to FN-b), how many of them architectural.
    
    ### The shapes
    | | The promise | What happened | How it looked |
    
    ### What would stop each
    1. One structural change per shape, numbered so a plan can cite it.
    
    ### My own mistakes
    What was trusted, what it turned out to be, and the rule that covers it.
    
    ### What to keep exactly as it is
    What carried the milestone, and why.

## Milestones

## The navigator's path · 2026-11-30

The count: 1 finding (FN-20), architectural, and one gap fixed upstream instead of noted: a breadcrumb with a menu on
each segment and no ellipsis (`Breadcrumb.action`, `hides`, `ellipsis(false)`, vexelray-gui `c0d61dcf`). One slice,
proposed before its messages and reviewed: the chip, the always-shown path bar and Open's way up became one path of
breadcrumbs in both modes, typed by its pencil; Open keeps only Recent, with the scratches last in it; every folder has
one menu wherever it is; and a swap of the folder shown, and Open coming and going, are in the window's history
(`Placing`). Then the first local install of the native build since, which took six runs.

### The shapes

| | The promise | What happened | How it looked |
| --- | --- | --- | --- |
| A popup owns the keys while it is up | A context menu claims Escape while open, and dismissal is claims | A `FOCUSED` claim under it outranks the menu's `VISIBLE` one | Escape on a folder's menu in Open closed the menu and left Open too (FN-20) |
| One build, every checkout as it is | `local-apps.ps1` builds the stack from the sibling checkouts and installs the apps | Uncommitted work in one checkout (vexelray's `SectionShareTest`, Linux-only, unguarded) stops every app's install, and there is no way to set one test aside | Skipping it took a scratch copy of `build.cmd` |
| `-Dtest` narrows the tests | Surefire runs what `-Dtest` names | It replaces a module's own includes and executions, so tests set up in their own run break | atchung's LiveSink and vexelray's `TracedRunTest` failed only when one unrelated test was excluded this way |
| A pushed commit's tests pass | Each commit is tested where it changed | `26d0feeb` changed `TextFaces.standard()` and left `StyledTextTest` expecting the old last family | Found only by the dist build, three days later (`8fcf74c6`) |

### What would stop each

1. While a menu or another popup is open, its claims outrank every claim under it: a popup scope above `FOCUSED`, or
   the menu holding focus while open (FN-20).
2. A Linux-only test is guarded as one (`@EnabledOnOs(LINUX)`), as the other OS modules' are, so a Windows build never
   runs it; and `local-apps.ps1` / `build.cmd` take a named test to leave out of one library's build, passed as
   `-Dsurefire.excludesFile`, which only adds an exclusion.
3. The same: setting a test aside is an exclusions file, never `-Dtest`, wherever the stack's scripts do it.
4. A commit that changes a library's behaviour runs that module's tests before it is committed; the preflight already
   would have caught it, so the gap is only in the everyday loop.

### My own mistakes

- **I said every test passed when the GUI tests did not compile, and pushed it.** My check grepped for test counts
  and failures, so `COMPILATION ERROR` never reached me, and the 207 core tests' line read as the whole answer. The
  broken test was on `develop` for three days, until the install's build hit it (`8791023`). Rule: a test run is
  read by its `BUILD SUCCESS` or its exit code, never by filtering for failures.
- **The cause was a regex edit of a Java string with a backslash, a third milestone running.** `"C:\\else"` went
  through Perl and came out `"C:\else"`, and in the same hour `sed` mangled the paths in a copy of `build.cmd`. The
  rule from the last two retrospectives stands and I did not keep it: a line with backslashes is changed with the Edit
  tool, or in PowerShell with a literal string.
- **`EditorTest`'s `took` clears everything sent, again.** A second `took` after the first saw nothing, the same slip
  as last milestone. Rule: collect what is wanted from `sent` in one pass, then assert.
- **I excluded one test by `MAVEN_ARGS=-Dtest=!...`, for every library at once**, and it broke atchung's tests, then
  `-Dtest` on vexelray alone broke `TracedRunTest`. Two wasted rebuilds of the stack. Rule: shape 3.
- **An edit left an `if (false) { ... }` in `View.listed`** to get a replacement to apply, caught on reading it back.
  Rule: when a replacement goes wrong, rewrite the method from the file as it is, not around it.
- **ottermate's `type` raced the click that opened the field**, so the first refusal check typed into nothing. Rule:
  `settle` after anything that moves the keyboard, before typing.

### What to keep exactly as it is

- **The proposal before the change**, as CLAUDE.md asks for `Messages`: the review turned "a parent swaps the root"
  into "a parent browses", which is cheaper to try and easy to change, and kept the undo for the swaps that remain.
- **One list of a folder's actions** (`Navigator.ROW_MENU`) and one handler (`View.rowChosen`) for the files tree, Open's
  tree and the path: the person's rule (the same menu wherever a folder is) holds by construction.
- **`Placing` copying `Moving`**: a change sends a message and the view does what a person would, unrecorded, so
  undo across a swap waits on the editor's answer like everything else.
- **The live check finding what the tests could not**: the red ring was a pulse gone before anyone could read it, so
  the reason became a line under the bar; and the keyboard landed on the pencil after a swap, so it goes to the tree.
- **Fixing `Breadcrumb` where the gap was**, with its own tests, rather than an ellipsis hidden by hand beside a
  pencil.

## Welcome · 2026-11-20

The count: 1 finding (FN-19), architectural, and one gap fixed upstream instead of noted: a main window that starts
hidden (`@VexelApp(startsHidden)`, vexelray-framework `31cb143`). FN-16 to FN-18 are older and not read back here. Six
slices, each proposed before its messages: Welcome with Recent and the main window hidden until a choice; the home
folder's git repositories (`ScanRepos`, the application's first `@Source`); the JDK and Maven found and chosen
(`Toolchains`); Run's Maven and `java` lines using them (`Runs.withTools`); Welcome… from the View menu; and New file,
an untitled scratch whose first save goes through the native Save dialog, the application's first picker.

### The shapes

| | The promise | What happened | How it looked |
| --- | --- | --- | --- |
| A script does what a person does | ottermate reaches everything on screen through the trees and the landmarks | The two native parts of a window, the Save dialog and the close box, are in no tree | New file's save and closing Welcome are held only by `EditorTest`; the live checks stop short of both (FN-19, TODO) |
| A background run leaves the desk alone | A run the agent starts is cloaked, never focused, deaf to the real keyboard | A native picker opened by that run is the OS's window, in front, with the keyboard | Ctrl+S could not be pressed in a check at all (FN-19) |
| Waiting on a person inside a chain | A closing holds for the person's answer as long as it takes (`holdForPerson`) | Its saves are held only the tick's default bound, and an untitled save is now a dialog | Save at the close question, with the dialog left open, ends the close as late (TODO) |
| What ran is the console's first line | The line itself carries the environment, so the first line is the whole of it | The line is written wrapped at the terminal's first width, and nothing scrolls back to it | With the chosen JDK and Maven in front, a 960x600 console shows only its tail (TODO) |

### What would stop each

1. Under automation, `PickFile` answered from the driving socket (an ottermate `pick <path>` / `pick cancel` for the
   next request), and a `close` verb for the chosen window's close box (FN-19). Both of this milestone's untested paths
   would then have a script.
2. A background run never opens a native picker: it answers a cancel and logs why (FN-19).
3. A closing's wait for a save that is itself waiting on the person held as the question is, for the person rather
   than the tick's bound. Either the chain learns that a save can be a question, or the editor asks the dialog before
   the closing holds its saves.
4. The console's terminal re-wraps what it holds when it is resized, and keeps a scrollback, so the first line is
   never lost to the first width.

### My own mistakes

- **I ran a check against the person's real settings.** Choosing a folder in Welcome rewrote the saved session, and a
  background-run bug (below) flipped `window.main.maximized`. Rebuilt by hand from what the screenshots showed, and
  confirmed by restoring it. Rule: a check that changes what is open runs in a throwaway home
  (`-Dapp.jvmArgs=-Dtext-editor-vexel-demo.home=...`), kept as a memory.
- **I trusted that maximizing a hidden window kept it hidden.** `SW_MAXIMIZE` puts it on screen behind the platform
  window's back, and the show after it (`SW_SHOWNOACTIVATE` in a background run) restored it to normal size. Tests
  passed; only the live check and the settings file showed it. Rule: a window-state change is checked in a real run,
  and in the settings it leaves.
- **Regex edits on files with backslashes and quotes again**, after the last milestone's rule said not to: a
  `settings.properties` line came out unescaped and a Java string came out broken. Caught each time, at the cost of a
  rerun. The rule stands; I did not keep it.
- **Three slips from not reading the API first**: `EditorTest`'s `took` clears everything sent, so a second `took` saw
  nothing (twice); `ListView.order()` is an `Order`, not a list; a variable named `java` hid the `java.util` package.
- **A `git stash` to compare against the last commit** left the new untracked files behind, so the stashed tree could
  not build and proved nothing. The question (was a warning new?) was answered by an older log's date. Rule: look for
  evidence that exists before rebuilding a past state.
- **A test run failed when another process reinstalled the whole stack under it.** Not a mistake in the code, but I
  read it correctly only because a memory said what a mid-run jar swap looks like. Rule kept: a `NoClassDefFoundError`
  from a stack jar means check the local repository's timestamps, then wait for it to go quiet.

### What to keep exactly as it is

- **The slow, disk-bound logic as plain classes with what they look at handed in** (`Repositories`, `Toolchains`),
  tested against folders made in a temp directory; the job or source around each is a few lines.
- **The editor decides, the view shows.** Which of the session comes back, what closing Welcome means, and whether a
  save needs a dialog are all steps on `Editor.State`; `WelcomeView` only shows and tells.
- **Reusing the scratch machinery for the untitled file.** A real file in a hidden folder gave the tab its title and
  the closed-empty cleanup for nothing, and `Doc` kept its shape.
- **The environment in the Run line**, so the console shows exactly what ran with the chosen JDK and Maven, which is
  also how the live check proved it.
- **Fixing the framework where the gap was** (`startsHidden`, three files and a test) rather than hiding the main
  window a frame late.

## Pontif, milestone 1 · 2026-11-05

The count: 4 findings (FN-12 to FN-15), two of them architectural (FN-12 and FN-15, both about matching an answer to
slow work with the question it answers). FN-1 to FN-11 came from earlier work that has no section here, and are not
read back in this one. Four slices, each proposed and approved before its messages were written: highlighting (Pontif's
own token scan), Run a `.ptf` or its project (`pontif run`), checking as you type (`CheckText`), and Ctrl+Enter's
navigate-or-import (`NavigateText`). On the Pontif side, `pontif-compiler` and `pontif-tooling` were split out so the IDE
carries no Truffle and no toolkit, and the Pontif Editor's error placement became `PontifProblems`, shared.

### The shapes

| | The promise | What happened | How it looked |
| --- | --- | --- | --- |
| Work as you type | A job is slow work as a declaration: a request in, a reply out | Compiling as you type wants the latest request, one at a time; a job runs every request, stale or not | `Buffer` holds one check in flight by hand and sends the next from the answer (FN-12) |
| Which text an answer is about | A reply names the version it was worked out from, and the view drops a stale one | A field's version moves on every commit, caret moves and spans included, so "stale" was wrong both ways | Answers dropped when the caret moved, a compile per arrow key, and an import refused by Ctrl+Enter's own caret move (FN-15) |
| Marking code | A span carries colour, ground and underline | An underline takes the text's colour, so a problem cannot be red under coloured code | An ink underline on a faint `DANGER` ground, the ground doubling as the tag that tells problem spans from colours (FN-13) |
| A choice at the caret | Menus are declared, and walk from the keyboard | A menu opens only at a pointer click | Several exporters of a name are listed on the status line, and nothing is imported (FN-14) |

### What would stop each

1. A job request that coalesces per key, latest wins and at most one running (FN-12). The buffer would then keep no
   bookkeeping for checks at all.
2. A text version on a field, moving only when the text does (FN-15). With 1, an answer is current by construction.
3. An underline colour and style on `Span` (FN-13): a problem becomes one span laid over the colours, and the buffer's
   "two kinds in one list" partition goes.
4. A menu anchored at a node and an offset in it, opened by a chord (FN-14): the chooser, completion and quick fixes.

### My own mistakes

- **I keyed on `TextField.Changed`'s version as if it named the text**, in slice 3, because `MarkText` already did. It
  is the document's version. A ViewTest moving the caret before Ctrl+Enter showed it in slice 4, and the same fault had
  been costing a compile per arrow key and dropping colours since before this milestone. Rule: before keying on a
  value from the stack, read what bumps it.
- **Slice 3's native check took the shortest happy path.** Its file had no `requires`, so it never loaded the built-in
  modules' sources, which no Pontif native image registered (not the CLI's, not the playground's). Slice 4's check hit
  it, and `CheckText`'s catch missed `ExceptionInInitializerError`, so the IDE stopped. Fixed upstream with
  `pontif-compiler`'s own `reachability-metadata.json`, and the jobs now catch `LinkageError`. Rules: a native check
  goes through every path that loads a resource or initialises a class; a job wrapping another project's code catches
  `LinkageError` too.
- **Positions crossed from disk to a field uncounted.** The navigator counted offsets in source with `\r\n`; the editor
  shows `\n`. Rule: a position is converted where it crosses that boundary (`NavigateText.shown`).
- **Regex edits on CRLF files with `|` as the delimiter** broke the README's `mvn test` line and put a method body at
  the top of `Buffer`. Both were caught before a commit. Rule: the Edit tool for any replacement with punctuation in it.

### What to keep exactly as it is

- **Pontif's editor logic lives in `pontif-tooling`** (`PontifTokens`, `DefinitionNavigator`, `PontifProblems`), shared
  with the Pontif Editor. Each slice was mostly plumbing, and the two editors cannot disagree about where an error or a
  definition is.
- **Messages named for the feature, not the language** (`Check`, `Navigate`), with the language decided in the job.
  Another checker is a new branch in a job, not a new message.
- **Proposing before touching `Messages`.** Both proposals were built as approved; neither needed `Doc`, `Recipes` or a
  lane, because problems and places belong to a version of the text, as the colours do.
- **A reply with kinds hands itself to a sink** (`Navigated.Sink`, after `Picture.Sink`): no switch, and a new kind is a
  compile error in every sink until it is handled.
- **ottermate on the native exe, with the files given on the command line**: it leaves the person's session alone, and
  it is the check that found the missing resources.
