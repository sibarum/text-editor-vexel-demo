package dev.vexelray.demo.editor;

import dev.vexelray.demo.editor.core.Messages.Made;
import sibarum.atchung.Topic;

/**
 * What a key chord asks of the {@link View}: the message the gesture was declared to send.
 *
 * <p>A chord is a declaration (a keymap action's {@code sends(sender, message)}, threading.md T7.5): the dispatcher
 * sends this when the chord is pressed and runs nothing of the application's, and the view hears it in the frame, on
 * the GUI thread, like any other message.
 */
record Intent(Command command) {

    static final Topic<Intent> INTENTS = Topic.edge(Intent.class);

    /** Each command is a method on the view, so there is no switch to keep in step with this list. */
    enum Command {
        SAVE_FRONT {
            @Override
            void on(View view) {
                view.saveFront();
            }
        },
        CLOSE_FRONT {
            @Override
            void on(View view) {
                view.closeFront();
            }
        },
        NEXT_TAB {
            @Override
            void on(View view) {
                view.cycle(1);
            }
        },
        PREVIOUS_TAB {
            @Override
            void on(View view) {
                view.cycle(-1);
            }
        },
        TOGGLE_FORMATTED {
            @Override
            void on(View view) {
                view.toggleFormatted();
            }
        },
        TOGGLE_WRAP {
            @Override
            void on(View view) {
                view.wrap(!view.wrapping());
            }
        },
        WRAP_ON {
            @Override
            void on(View view) {
                view.wrap(true);
            }
        },
        WRAP_OFF {
            @Override
            void on(View view) {
                view.wrap(false);
            }
        },
        TOGGLE_NAVIGATOR {
            @Override
            void on(View view) {
                view.toggleNavigator();
            }
        },
        NAVIGATOR_ON {
            @Override
            void on(View view) {
                view.navigator(true);
            }
        },
        NAVIGATOR_OFF {
            @Override
            void on(View view) {
                view.navigator(false);
            }
        },
        TOGGLE_OPEN {
            @Override
            void on(View view) {
                view.toggleOpen();
            }
        },
        LEAVE_OPEN {
            @Override
            void on(View view) {
                view.leaveOpen();
            }
        },
        LEAVE_PATH {
            @Override
            void on(View view) {
                view.leavePath();
            }
        },
        NEW_FILE {
            @Override
            void on(View view) {
                view.newHere(Made.FILE);
            }
        },
        NEW_PROJECT {
            @Override
            void on(View view) {
                view.newHere(Made.PROJECT);
            }
        },
        NEW_MODULE {
            @Override
            void on(View view) {
                view.newHere(Made.MODULE);
            }
        },
        NEW_INDEX {
            @Override
            void on(View view) {
                view.indexHere();
            }
        },
        NEW_SCRATCH {
            @Override
            void on(View view) {
                view.newScratch();
            }
        },
        TOGGLE_SCRATCHES {
            @Override
            void on(View view) {
                view.toggleScratches();
            }
        },
        TOGGLE_SYMBOLS {
            @Override
            void on(View view) {
                view.toggleSymbols();
            }
        },
        SYMBOLS_DOWN {
            @Override
            void on(View view) {
                view.symbolsDown();
            }
        },
        LEAVE_SYMBOLS {
            @Override
            void on(View view) {
                view.leaveSymbols();
            }
        },
        LEAVE_RENAME {
            @Override
            void on(View view) {
                view.leaveRename();
            }
        },
        GO_TO_DEFINITION {
            @Override
            void on(View view) {
                view.goToDefinition();
            }
        },
        RUN_MENU {
            @Override
            void on(View view) {
                view.runMenu();
            }
        },
        FOCUS_PATH {
            @Override
            void on(View view) {
                view.focusPath();
            }
        },
        FOCUS_TREE {
            @Override
            void on(View view) {
                view.focusTree();
            }
        },
        ZOOM_IN {
            @Override
            void on(View view) {
                view.zoom(1);
            }
        },
        ZOOM_OUT {
            @Override
            void on(View view) {
                view.zoom(-1);
            }
        },
        ZOOM_RESET {
            @Override
            void on(View view) {
                view.zoom(0);
            }
        };

        abstract void on(View view);
    }
}
