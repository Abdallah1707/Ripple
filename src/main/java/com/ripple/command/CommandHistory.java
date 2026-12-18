package com.ripple.command;

import java.util.ArrayDeque;
import java.util.Deque;

/** Command pattern invoker that keeps undo and redo stacks for this session. */
public class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void execute(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public Command undo() {
        Command command = undoStack.peek();
        if (command == null) {
            return null;
        }
        command.undo();
        redoStack.push(undoStack.pop());
        return command;
    }

    public Command redo() {
        Command command = redoStack.peek();
        if (command == null) {
            return null;
        }
        command.execute();
        undoStack.push(redoStack.pop());
        return command;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }
}
