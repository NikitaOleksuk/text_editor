package com.editor.observer;

import com.editor.model.DocumentEvent;

/**
 * Observer interface for document changes.
 * UI components implement this to react to model changes.
 * 
 * Інтерфейс спостерігача для змін у документі.
 * UI компоненти реалізують його для реакції на зміни в моделі.
 */
public interface DocumentObserver {
    void onTextChanged(DocumentEvent event);
    void onCursorMoved(int line, int column);
    void onBookmarkChanged(DocumentEvent event);
    void onDocumentLoaded(DocumentEvent event);
    void onModifiedStateChanged(boolean modified);
}
