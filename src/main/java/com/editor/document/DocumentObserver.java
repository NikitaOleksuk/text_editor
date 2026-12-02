package com.editor.document;


public interface DocumentObserver {
    void onTextChanged(DocumentEvent event);
    void onCursorMoved(int line, int column);
    void onBookmarkChanged(DocumentEvent event);
    void onDocumentLoaded(DocumentEvent event);
    void onModifiedStateChanged(boolean modified);
}
