package com.editor.editing;

import com.editor.document.Document;


public class InsertTextCommand implements Command {
    private final Document document;
    private final int offset;
    private final String text;

    public InsertTextCommand(Document document, int offset, String text) {
        this.document = document;
        this.offset = offset;
        this.text = text;
    }

    @Override
    public void execute() {
        document.insertText(offset, text);
    }

    @Override
    public void undo() {
        document.deleteText(offset, text.length());
    }

    public int getOffset()  { return offset; }
    public String getText() { return text; }

    @Override
    public String getDescription() {
        return "Insert text at offset " + offset;
    }
}
