package com.editor.ui;

import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import javafx.scene.input.KeyCode;
import org.fxmisc.richtext.CodeArea;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.ArrayList;
import java.util.List;

/**
 * Bar for Find and Replace functionality.
 */
public class FindReplaceBar extends HBox {

    private final TextField searchField;
    private final TextField replaceField;
    private final CheckBox matchCaseCheck;
    private final CheckBox wholeWordCheck;
    private final CheckBox regexCheck;
    private final Label resultLabel;
    
    private final CodeArea codeArea;
    
    private List<Integer> matchIndices = new ArrayList<>();
    private List<Integer> matchLengths = new ArrayList<>();
    private int currentMatchIndex = -1;

    public FindReplaceBar(CodeArea codeArea) {
        this.codeArea = codeArea;
        this.setSpacing(10);
        this.setPadding(new Insets(5, 10, 5, 10));
        this.setStyle("-fx-background-color: #333333;");
        this.managedProperty().bind(this.visibleProperty());

        searchField = new TextField();
        searchField.setPromptText("Find");
        
        replaceField = new TextField();
        replaceField.setPromptText("Replace");
        
        Button findNextBtn = new Button("Find Next");
        Button findPrevBtn = new Button("Find Prev");
        Button replaceBtn = new Button("Replace");
        Button replaceAllBtn = new Button("Replace All");
        Button closeBtn = new Button("X");

        matchCaseCheck = new CheckBox("Match Case");
        matchCaseCheck.setStyle("-fx-text-fill: white;");
        wholeWordCheck = new CheckBox("Whole Word");
        wholeWordCheck.setStyle("-fx-text-fill: white;");
        regexCheck = new CheckBox("Regex");
        regexCheck.setStyle("-fx-text-fill: white;");
        
        resultLabel = new Label();
        resultLabel.setStyle("-fx-text-fill: white;");

        this.getChildren().addAll(
            searchField, findPrevBtn, findNextBtn, 
            replaceField, replaceBtn, replaceAllBtn,
            matchCaseCheck, wholeWordCheck, regexCheck,
            resultLabel, closeBtn
        );

        searchField.textProperty().addListener((obs, oldV, newV) -> performSearch());
        matchCaseCheck.selectedProperty().addListener((obs, oldV, newV) -> performSearch());
        wholeWordCheck.selectedProperty().addListener((obs, oldV, newV) -> performSearch());
        regexCheck.selectedProperty().addListener((obs, oldV, newV) -> performSearch());

        findNextBtn.setOnAction(e -> nextMatch());
        findPrevBtn.setOnAction(e -> prevMatch());
        replaceBtn.setOnAction(e -> replaceCurrent());
        replaceAllBtn.setOnAction(e -> replaceAll());
        closeBtn.setOnAction(e -> this.setVisible(false));
        
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                if (e.isShiftDown()) prevMatch();
                else nextMatch();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                this.setVisible(false);
                codeArea.requestFocus();
            }
        });
    }
    
    public void focusSearch() {
        searchField.requestFocus();
        searchField.selectAll();
    }

    private void performSearch() {
        String query = searchField.getText();
        String text = codeArea.getText();
        matchIndices.clear();
        matchLengths.clear();
        currentMatchIndex = -1;

        if (query == null || query.isEmpty()) {
            resultLabel.setText("0 of 0");
            return;
        }

        try {
            String patternString = query;
            if (!regexCheck.isSelected()) {
                patternString = Pattern.quote(patternString);
            }
            if (wholeWordCheck.isSelected()) {
                patternString = "\\b" + patternString + "\\b";
            }
            int flags = matchCaseCheck.isSelected() ? 0 : Pattern.CASE_INSENSITIVE;
            Pattern pattern = Pattern.compile(patternString, flags);
            Matcher matcher = pattern.matcher(text);

            while (matcher.find()) {
                matchIndices.add(matcher.start());
                matchLengths.add(matcher.end() - matcher.start());
            }

            if (!matchIndices.isEmpty()) {
                currentMatchIndex = 0;
                selectCurrentMatch();
            }
            updateResultLabel();
        } catch (Exception ex) {
            resultLabel.setText("Invalid regex");
        }
    }

    private void updateResultLabel() {
        if (matchIndices.isEmpty()) {
            resultLabel.setText("0 of 0");
        } else {
            resultLabel.setText((currentMatchIndex + 1) + " of " + matchIndices.size());
        }
    }

    private void selectCurrentMatch() {
        if (currentMatchIndex >= 0 && currentMatchIndex < matchIndices.size()) {
            int start = matchIndices.get(currentMatchIndex);
            int len = matchLengths.get(currentMatchIndex);
            codeArea.selectRange(start, start + len);
            codeArea.requestFollowCaret();
        }
    }

    private void nextMatch() {
        if (matchIndices.isEmpty()) return;
        currentMatchIndex = (currentMatchIndex + 1) % matchIndices.size();
        selectCurrentMatch();
        updateResultLabel();
    }

    private void prevMatch() {
        if (matchIndices.isEmpty()) return;
        currentMatchIndex = (currentMatchIndex - 1 + matchIndices.size()) % matchIndices.size();
        selectCurrentMatch();
        updateResultLabel();
    }

    private void replaceCurrent() {
        if (currentMatchIndex >= 0 && currentMatchIndex < matchIndices.size()) {
            int start = matchIndices.get(currentMatchIndex);
            int len = matchLengths.get(currentMatchIndex);
            String replacement = replaceField.getText();
            codeArea.replaceText(start, start + len, replacement);
            performSearch();
        }
    }

    private void replaceAll() {
        if (matchIndices.isEmpty()) return;
        String replacement = replaceField.getText();
        
        // Reverse order to not mess up indices
        for (int i = matchIndices.size() - 1; i >= 0; i--) {
            int start = matchIndices.get(i);
            int len = matchLengths.get(i);
            codeArea.replaceText(start, start + len, replacement);
        }
        performSearch();
    }
}
