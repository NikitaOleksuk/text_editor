package com.editor.editing;

import com.editor.document.Document;


public class ReplaceTextCommand implements Command {
    private final Document document;
    private final int offset;
    private final int length;
    private final String newText;
    private String oldText;

    public ReplaceTextCommand(Document document, int offset, int length, String newText) {
        this.document = document;
        this.offset = offset;
        this.length = length;
        this.newText = newText;
    }

    @Override
    public void execute() {
        this.oldText = document.getText().substring(offset, offset + length);
        document.replaceText(offset, length, newText);
    }

    @Override
    public void undo() {
        if (oldText != null) {
            document.replaceText(offset, newText.length(), oldText);
        }
    }

    @Override
    public String getDescription() {
        return "Replace text at offset " + offset;
    }
}
