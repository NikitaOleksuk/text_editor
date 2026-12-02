package com.editor.editing;

import com.editor.document.Document;


public class DeleteTextCommand implements Command {
    private final Document document;
    private final int offset;
    private final int length;
    private String savedText;

    public DeleteTextCommand(Document document, int offset, int length) {
        this.document = document;
        this.offset = offset;
        this.length = length;
    }

    @Override
    public void execute() {
        this.savedText = document.getText().substring(offset, offset + length);
        document.deleteText(offset, length);
    }

    @Override
    public void undo() {
        if (savedText != null) {
            document.insertText(offset, savedText);
        }
    }

    public int getOffset()       { return offset; }
    public String getSavedText() { return savedText; }

    @Override
    public String getDescription() {
        return "Delete " + length + " characters at offset " + offset;
    }
}
