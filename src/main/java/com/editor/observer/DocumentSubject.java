package com.editor.observer;

/**
 * Subject interface for document changes.
 * Defines methods to manage observers and notify them of events.
 * 
 * Інтерфейс суб'єкта для змін у документі.
 * Визначає методи для управління спостерігачами та повідомлення їх про події.
 */
public interface DocumentSubject {
    void addObserver(DocumentObserver observer);
    void removeObserver(DocumentObserver observer);
    void notifyTextChanged(com.editor.model.DocumentEvent event);
    void notifyCursorMoved(int line, int column);
    void notifyBookmarkChanged(com.editor.model.DocumentEvent event);
    void notifyDocumentLoaded(com.editor.model.DocumentEvent event);
    void notifyModifiedStateChanged(boolean modified);
}
