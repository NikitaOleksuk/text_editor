package com.editor.command;

import com.editor.model.Document;

/**
 * Команда для видалення закладки.
 */
public class RemoveBookmarkCommand implements Command {
    private final Document document;
    private final int line;
    private String savedLabel;

    public RemoveBookmarkCommand(Document document, int line) {
        this.document = document;
        this.line = line;
    }

    @Override
    public void execute() {
        this.savedLabel = document.getBookmarks().stream()
                .filter(b -> b.getLineNumber() == line)
                .map(b -> b.getLabel())
                .findFirst()
                .orElse("Bookmark " + line);
        document.removeBookmark(line);
    }

    @Override
    public void undo() {
        if (savedLabel != null) {
            document.addBookmark(line, savedLabel);
        }
    }

    @Override
    public String getDescription() {
        return "Remove bookmark at line " + line;
    }
}
