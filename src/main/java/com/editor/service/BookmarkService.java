package com.editor.service;

import com.editor.model.Bookmark;
import com.editor.model.Document;
import com.editor.command.CommandHistory;
import com.editor.command.AddBookmarkCommand;
import com.editor.command.RemoveBookmarkCommand;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервіс для управління закладками у документі.
 */
public class BookmarkService {

    /**
     * Перемикає стан закладки на вказаному рядку через команду.
     */
    public void toggleBookmark(Document doc, int line, CommandHistory history) {
        boolean exists = doc.getBookmarks().stream()
                .anyMatch(b -> b.getLineNumber() == line);
        if (exists) {
            history.executeCommand(new RemoveBookmarkCommand(doc, line));
        } else {
            history.executeCommand(new AddBookmarkCommand(doc, line, "Bookmark " + (line + 1)));
        }
    }

    /**
     * Повертає відсортований список закладок документа.
     */
    public List<Bookmark> getBookmarks(Document doc) {
        return new ArrayList<>(doc.getBookmarks()); // already sorted by Document
    }

    /**
     * Отримує рядок для переходу до вказаної закладки.
     */
    public int goToBookmark(Bookmark bookmark) {
        return bookmark.getLineNumber();
    }

    /**
     * Видаляє всі закладки з документа.
     */
    public void clearAllBookmarks(Document doc, CommandHistory history) {
        List<Bookmark> bookmarks = new ArrayList<>(doc.getBookmarks());
        for (Bookmark b : bookmarks) {
            history.executeCommand(new RemoveBookmarkCommand(doc, b.getLineNumber()));
        }
    }

    /**
     * Перевіряє, чи є закладка на вказаному рядку документа.
     */
    public boolean hasBookmark(Document doc, int line) {
        return doc.getBookmarks().stream().anyMatch(b -> b.getLineNumber() == line);
    }
}
