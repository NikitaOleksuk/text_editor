package com.editor.command;

/**
 * Command pattern interface for all editor actions.
 * Supports undo/redo and macro recording.
 */
public interface Command {
    void execute();
    void undo();
    String getDescription();
}
