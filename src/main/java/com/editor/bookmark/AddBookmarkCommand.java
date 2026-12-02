package com.editor.bookmark;

import com.editor.document.Document;
import com.editor.editing.Command;

public class AddBookmarkCommand implements Command {
    private final Document document;
    private final int line;
    private final String label;

    public AddBookmarkCommand(Document document, int line, String label) {
        this.document = document;
        this.line = line;
        this.label = label;
    }

    @Override
    public void execute() {
        document.addBookmark(line, label);
    }

    @Override
    public void undo() {
        document.removeBookmark(line);
    }

    @Override
    public String getDescription() {
        return "Add bookmark '" + label + "' at line " + line;
    }
}
