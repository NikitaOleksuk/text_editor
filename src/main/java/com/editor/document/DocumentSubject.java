package com.editor.document;


public interface DocumentSubject {
    void addObserver(DocumentObserver observer);
    void removeObserver(DocumentObserver observer);
    void notifyTextChanged(DocumentEvent event);
    void notifyCursorMoved(int line, int column);
    void notifyBookmarkChanged(DocumentEvent event);
    void notifyDocumentLoaded(DocumentEvent event);
    void notifyModifiedStateChanged(boolean modified);
}
