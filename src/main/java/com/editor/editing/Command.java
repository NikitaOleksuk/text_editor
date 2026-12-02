package com.editor.editing;


public interface Command {
    void execute();
    void undo();
    String getDescription();
}
