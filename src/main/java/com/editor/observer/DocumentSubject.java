package com.editor.observer;


public interface DocumentSubject {
    void addObserver(DocumentObserver observer);
    void removeObserver(DocumentObserver observer);
    void notifyTextChanged(com.editor.model.DocumentEvent event);
    void notifyCursorMoved(int line, int column);
    void notifyBookmarkChanged(com.editor.model.DocumentEvent event);
    void notifyDocumentLoaded(com.editor.model.DocumentEvent event);
    void notifyModifiedStateChanged(boolean modified);
}
