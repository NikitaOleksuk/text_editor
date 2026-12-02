package com.editor.service;

import com.editor.command.AddBookmarkCommand;
import com.editor.command.CommandHistory;
import com.editor.command.MacroCommand;
import com.editor.command.RemoveBookmarkCommand;
import com.editor.model.Bookmark;
import com.editor.model.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервіс закладок (SOA). Усі зміни закладок проходять через Command + CommandHistory,
 * тому підтримують Undo/Redo так само, як редагування тексту.
 */
public class BookmarkService {

    /** Поставити закладку, якщо її немає, або зняти, якщо вона вже є. */
    public void toggleBookmark(Document doc, int line, CommandHistory history) {
        if (hasBookmark(doc, line)) {
            history.executeCommand(new RemoveBookmarkCommand(doc, line));
        } else {
            history.executeCommand(new AddBookmarkCommand(doc, line, "Закладка " + (line + 1)));
        }
    }

    /** Додати закладку з назвою. Якщо на рядку вже є закладка — просто міняє її назву. */
    public void addBookmark(Document doc, int line, String label, CommandHistory history) {
        if (hasBookmark(doc, line)) {
            renameBookmark(doc, line, label, history);
            return;
        }
        history.executeCommand(new AddBookmarkCommand(doc, line, label));
    }

    public void removeBookmark(Document doc, int line, CommandHistory history) {
        if (hasBookmark(doc, line)) {
            history.executeCommand(new RemoveBookmarkCommand(doc, line));
        }
    }

    /** Перейменування = видалити + додати, згруповано в одну команду (один Ctrl+Z). */
    public void renameBookmark(Document doc, int line, String newLabel, CommandHistory history) {
        if (!hasBookmark(doc, line)) return;
        MacroCommand rename = new MacroCommand("Перейменування закладки");
        rename.addCommand(new RemoveBookmarkCommand(doc, line));
        rename.addCommand(new AddBookmarkCommand(doc, line, newLabel));
        history.executeCommand(rename);
    }

    public List<Bookmark> getBookmarks(Document doc) {
        return new ArrayList<>(doc.getBookmarks());
    }

    public int goToBookmark(Bookmark bookmark) {
        return bookmark.getLineNumber();
    }

    /** Очистити всі закладки однією командою (один Ctrl+Z поверне всі). */
    public void clearAllBookmarks(Document doc, CommandHistory history) {
        if (doc.getBookmarks().isEmpty()) return;
        MacroCommand clear = new MacroCommand("Очищення закладок");
        for (Bookmark b : new ArrayList<>(doc.getBookmarks())) {
            clear.addCommand(new RemoveBookmarkCommand(doc, b.getLineNumber()));
        }
        history.executeCommand(clear);
    }

    public boolean hasBookmark(Document doc, int line) {
        return doc.getBookmarks().stream().anyMatch(b -> b.getLineNumber() == line);
    }
}
