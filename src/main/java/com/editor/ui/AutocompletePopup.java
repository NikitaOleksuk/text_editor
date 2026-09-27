package com.editor.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Popup;
import org.fxmisc.richtext.CodeArea;
import java.util.List;

/**
 * Autocomplete Popup window for code suggestions.
 */
public class AutocompletePopup extends Popup {

    private final ListView<String> suggestionList;
    private final ObservableList<String> items;
    private final CodeArea codeArea;
    private String currentPrefix = "";
    private int replaceStartIndex = -1;

    public AutocompletePopup(CodeArea codeArea) {
        this.codeArea = codeArea;
        this.items = FXCollections.observableArrayList();
        this.suggestionList = new ListView<>(items);
        this.suggestionList.setPrefHeight(150);
        this.suggestionList.setPrefWidth(200);
        
        this.getContent().add(suggestionList);
        this.setAutoHide(true);

        suggestionList.setOnKeyPressed(this::handleKeyPress);
        suggestionList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                applySuggestion();
            }
        });
    }

    private void handleKeyPress(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.TAB) {
            applySuggestion();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            this.hide();
            codeArea.requestFocus();
            event.consume();
        }
    }

    private void applySuggestion() {
        String selected = suggestionList.getSelectionModel().getSelectedItem();
        if (selected != null && replaceStartIndex != -1) {
            int currentPos = codeArea.getCaretPosition();
            codeArea.replaceText(replaceStartIndex, currentPos, selected);
            this.hide();
            codeArea.requestFocus();
        }
    }

    public void showSuggestions(List<String> suggestions, String prefix, int replaceStart, double screenX, double screenY) {
        this.currentPrefix = prefix;
        this.replaceStartIndex = replaceStart;
        this.items.setAll(suggestions);
        
        if (!items.isEmpty()) {
            suggestionList.getSelectionModel().selectFirst();
            if (!this.isShowing()) {
                this.show(codeArea, screenX, screenY);
            }
            suggestionList.requestFocus();
        } else {
            this.hide();
        }
    }
}
