package com.editor.model;

import com.editor.observer.DocumentObserver;
import com.editor.observer.DocumentSubject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The core document model containing text content and managing state.
 * 
 * Основна модель документа, що містить текстовий вміст та керує станом.
 */
public class Document implements DocumentSubject {
    private StringBuilder content;
    private String filePath;
    private String fileName;
    private String encoding;
    private boolean modified;
    private final List<Bookmark> bookmarks;
    private final List<DocumentObserver> observers;

    public Document() {
        this.content = new StringBuilder();
        this.bookmarks = new ArrayList<>();
        this.observers = new ArrayList<>();
        this.encoding = "UTF-8";
        this.modified = false;
    }

    public String getText() {
        return content.toString();
    }

    public void setText(String text) {
        this.content = new StringBuilder(text == null ? "" : text);
        setModified(false);
        DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.DOCUMENT_LOADED)
                .text(text)
                .build();
        notifyDocumentLoaded(event);
    }

    public void insertText(int offset, String text) {
        if (text == null || text.isEmpty()) return;
        content.insert(offset, text);
        setModified(true);
        DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.TEXT_INSERT)
                .offset(offset)
                .length(text.length())
                .text(text)
                .build();
        notifyTextChanged(event);
    }

    public void deleteText(int offset, int length) {
        if (length <= 0) return;
        String oldText = content.substring(offset, offset + length);
        content.delete(offset, offset + length);
        setModified(true);
        DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.TEXT_DELETE)
                .offset(offset)
                .length(length)
                .oldText(oldText)
                .build();
        notifyTextChanged(event);
    }

    public void replaceText(int offset, int length, String text) {
        String oldText = content.substring(offset, offset + length);
        content.replace(offset, offset + length, text);
        setModified(true);
        DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.TEXT_REPLACE)
                .offset(offset)
                .length(text.length())
                .text(text)
                .oldText(oldText)
                .build();
        notifyTextChanged(event);
    }

    public void addBookmark(int line, String label) {
        Bookmark bookmark = new Bookmark(line, label, System.currentTimeMillis());
        if (!bookmarks.contains(bookmark)) {
            bookmarks.add(bookmark);
            Collections.sort(bookmarks);
            DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.BOOKMARK_ADDED)
                    .offset(line)
                    .build();
            notifyBookmarkChanged(event);
        }
    }

    public void removeBookmark(int line) {
        boolean removed = bookmarks.removeIf(b -> b.getLineNumber() == line);
        if (removed) {
            DocumentEvent event = new DocumentEvent.Builder(DocumentEvent.EventType.BOOKMARK_REMOVED)
                    .offset(line)
                    .build();
            notifyBookmarkChanged(event);
        }
    }

    public List<Bookmark> getBookmarks() {
        return Collections.unmodifiableList(bookmarks);
    }

    public void toggleBookmark(int line) {
        boolean exists = bookmarks.stream().anyMatch(b -> b.getLineNumber() == line);
        if (exists) {
            removeBookmark(line);
        } else {
            addBookmark(line, "Bookmark " + line);
        }
    }

    public boolean isModified() {
        return modified;
    }

    public void setModified(boolean modified) {
        if (this.modified != modified) {
            this.modified = modified;
            notifyModifiedStateChanged(modified);
        }
    }

    public int getLineCount() {
        if (content.length() == 0) return 1;
        int count = 1;
        for (int i = 0; i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                count++;
            }
        }
        return count;
    }

    public int getWordCount() {
        String text = content.toString();
        if (text.trim().isEmpty()) return 0;
        return text.trim().split("\\s+").length;
    }

    public int getCharCount() {
        return content.length();
    }

    public int getLineAtOffset(int offset) {
        if (offset < 0) return 0;
        int line = 1;
        for (int i = 0; i < offset && i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    public int getColumnAtOffset(int offset) {
        if (offset < 0) return 0;
        int column = 0;
        for (int i = 0; i < offset && i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                column = 0;
            } else {
                column++;
            }
        }
        return column;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getEncoding() {
        return encoding;
    }

    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    @Override
    public void addObserver(DocumentObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(DocumentObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyTextChanged(DocumentEvent event) {
        for (DocumentObserver observer : observers) {
            observer.onTextChanged(event);
        }
    }

    @Override
    public void notifyCursorMoved(int line, int column) {
        for (DocumentObserver observer : observers) {
            observer.onCursorMoved(line, column);
        }
    }

    @Override
    public void notifyBookmarkChanged(DocumentEvent event) {
        for (DocumentObserver observer : observers) {
            observer.onBookmarkChanged(event);
        }
    }

    @Override
    public void notifyDocumentLoaded(DocumentEvent event) {
        for (DocumentObserver observer : observers) {
            observer.onDocumentLoaded(event);
        }
    }

    @Override
    public void notifyModifiedStateChanged(boolean modified) {
        for (DocumentObserver observer : observers) {
            observer.onModifiedStateChanged(modified);
        }
    }
}
