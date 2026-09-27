package com.editor.command;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Історія команд для підтримки Undo/Redo.
 * 
 * Manages undo and redo stacks with a maximum history size.
 */
public class CommandHistory {
    private static final int MAX_HISTORY_SIZE = 100;
    
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public void executeCommand(Command cmd) {
        cmd.execute();
        undoStack.push(cmd);
        redoStack.clear();
        trimHistory();
    }

    public void undo() {
        if (canUndo()) {
            Command cmd = undoStack.pop();
            cmd.undo();
            redoStack.push(cmd);
        }
    }

    public void redo() {
        if (canRedo()) {
            Command cmd = redoStack.pop();
            cmd.execute();
            undoStack.push(cmd);
        }
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }

    public String getUndoDescription() {
        if (canUndo()) {
            return undoStack.peek().getDescription();
        }
        return null;
    }

    public String getRedoDescription() {
        if (canRedo()) {
            return redoStack.peek().getDescription();
        }
        return null;
    }

    private void trimHistory() {
        while (undoStack.size() > MAX_HISTORY_SIZE) {
            undoStack.removeLast(); // removes the oldest command at the bottom of the stack
        }
    }
}
