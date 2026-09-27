package com.editor.ui;

import com.editor.observer.DocumentObserver;
import com.editor.model.DocumentEvent;
import javafx.scene.layout.HBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.geometry.Insets;

/**
 * StatusBar для відображення інформації про стан редактора.
 * Implements DocumentObserver (Observer pattern) для реактивного оновлення.
 */
public class StatusBar extends HBox implements DocumentObserver {

    private final Label cursorLabel;
    private final Label encodingLabel;
    private final Label languageLabel;
    private final Label wordCharCountLabel;
    private final Label modifiedLabel;
    private final Label macroLabel;

    public StatusBar() {
        this.setSpacing(10);
        this.setPadding(new Insets(3, 10, 3, 10));
        this.getStyleClass().add("status-bar");

        cursorLabel = new Label("1:1");
        encodingLabel = new Label("UTF-8");
        languageLabel = new Label("Plain Text");
        wordCharCountLabel = new Label("0 words | 0 chars");
        modifiedLabel = new Label("");
        macroLabel = new Label("");
        macroLabel.setStyle("-fx-text-fill: red;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        this.getChildren().addAll(
                cursorLabel, new Separator(),
                encodingLabel, new Separator(),
                languageLabel, new Separator(),
                wordCharCountLabel,
                spacer,
                macroLabel, new Separator(),
                modifiedLabel
        );
    }

    public void updateCursor(int line, int col) {
        cursorLabel.setText((line + 1) + ":" + (col + 1));
    }

    public void updateCounts(int words, int chars) {
        wordCharCountLabel.setText(words + " words | " + chars + " chars");
    }

    public void updateEncoding(String enc) {
        encodingLabel.setText(enc);
    }

    public void updateLanguage(String lang) {
        languageLabel.setText(lang);
    }

    public void updateModified(boolean mod) {
        modifiedLabel.setText(mod ? "*" : "");
    }

    public void updateMacroRecording(boolean recording) {
        macroLabel.setText(recording ? "Recording Macro..." : "");
    }

    // === DocumentObserver implementation ===

    @Override
    public void onTextChanged(DocumentEvent event) {
        // Text counts are updated via updateCounts() from MainView
    }

    @Override
    public void onCursorMoved(int line, int column) {
        updateCursor(line, column);
    }

    @Override
    public void onBookmarkChanged(DocumentEvent event) {
        // No status bar update needed for bookmarks
    }

    @Override
    public void onDocumentLoaded(DocumentEvent event) {
        // Reset counts on document load
    }

    @Override
    public void onModifiedStateChanged(boolean modified) {
        updateModified(modified);
    }

    private static class Separator extends Label {
        Separator() {
            super("|");
            this.setStyle("-fx-text-fill: #666666; -fx-padding: 0 5 0 5;");
        }
    }
}
