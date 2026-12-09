package com.editor.ui;

import com.editor.bookmark.Bookmark;
import com.editor.bookmark.BookmarkService;
import com.editor.document.Document;
import com.editor.document.DocumentEvent;
import com.editor.document.DocumentObserver;
import com.editor.editing.CommandHistory;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.fxmisc.richtext.CodeArea;


public class BookmarkPanel extends VBox implements DocumentObserver {

    private final ListView<Bookmark> listView;
    private final Document documentModel;
    private final CodeArea codeArea;
    private final CommandHistory commandHistory;
    private final BookmarkService bookmarkService;
    private final Label hintLabel;

    public BookmarkPanel(Document documentModel, CodeArea codeArea,
                         CommandHistory commandHistory, BookmarkService bookmarkService) {
        this.documentModel = documentModel;
        this.codeArea = codeArea;
        this.commandHistory = commandHistory;
        this.bookmarkService = bookmarkService;
        this.setMinWidth(170);
        this.setPrefWidth(210);
        this.getStyleClass().add("bookmark-panel");

        Label title = new Label("📌 Закладки");
        title.getStyleClass().add("bookmark-panel-title");
        title.setPadding(new Insets(8, 8, 4, 8));

        hintLabel = new Label("Встановіть закладку:\nCtrl+F2 на потрібному рядку\nабо кнопка «+ Додати»");
        hintLabel.setStyle("-fx-text-fill: #777777; -fx-font-size: 11px; -fx-padding: 10;");
        hintLabel.setWrapText(true);

        listView = new ListView<>();
        VBox.setVgrow(listView, Priority.ALWAYS);
        listView.setPlaceholder(hintLabel);

        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Bookmark item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String label = item.getLabel() != null && !item.getLabel().isBlank()
                            ? item.getLabel() : "(без назви)";
                    setText("▶ Рядок " + (item.getLineNumber() + 1) + "\n  " + label);
                    setStyle("-fx-padding: 5 8;");
                }
            }
        });

        listView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) goToSelected();
        });
        listView.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) goToSelected();
        });

        ContextMenu contextMenu = new ContextMenu();
        MenuItem goItem = new MenuItem("➡ Перейти");
        goItem.setOnAction(e -> goToSelected());
        MenuItem renameItem = new MenuItem("✏ Перейменувати");
        renameItem.setOnAction(e -> renameSelected());
        MenuItem removeItem = new MenuItem("🗑 Видалити");
        removeItem.setOnAction(e -> {
            Bookmark sel = listView.getSelectionModel().getSelectedItem();
            if (sel != null) {
                bookmarkService.removeBookmark(documentModel, sel.getLineNumber(), commandHistory);
            }
        });
        contextMenu.getItems().addAll(goItem, renameItem, new SeparatorMenuItem(), removeItem);
        listView.setContextMenu(contextMenu);

        Button btnAdd = new Button("+ Додати");
        btnAdd.setTooltip(new Tooltip("Додати закладку на поточний рядок (Ctrl+F2)"));
        btnAdd.setMaxWidth(Double.MAX_VALUE);
        btnAdd.setOnAction(e -> {
            int line = codeArea.getCurrentParagraph();
            TextInputDialog dlg = new TextInputDialog();
            dlg.setTitle("Нова закладка");
            dlg.setHeaderText("Рядок " + (line + 1));
            dlg.setContentText("Назва (необов'язково):");
            dlg.showAndWait().ifPresent(name -> bookmarkService.addBookmark(
                    documentModel, line,
                    name.isBlank() ? "Закладка " + (line + 1) : name,
                    commandHistory));
        });

        Button btnClear = new Button("Очистити");
        btnClear.setTooltip(new Tooltip("Видалити всі закладки"));
        btnClear.setMaxWidth(Double.MAX_VALUE);
        btnClear.setOnAction(e -> {
            if (documentModel.getBookmarks().isEmpty()) return;
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Видалити всі закладки?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(bt -> {
                if (bt == ButtonType.YES) {
                    bookmarkService.clearAllBookmarks(documentModel, commandHistory);
                }
            });
        });

        HBox buttons = new HBox(4, btnAdd, btnClear);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(btnAdd, Priority.ALWAYS);
        HBox.setHgrow(btnClear, Priority.ALWAYS);

        this.getChildren().addAll(title, listView, buttons);
        documentModel.addObserver(this);
        listView.getItems().setAll(documentModel.getBookmarks());
    }

    private void goToSelected() {
        Bookmark sel = listView.getSelectionModel().getSelectedItem();
        if (sel != null) {
            codeArea.moveTo(sel.getLineNumber(), 0);
            codeArea.requestFollowCaret();
            codeArea.requestFocus();
        }
    }

    private void renameSelected() {
        Bookmark sel = listView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        TextInputDialog dlg = new TextInputDialog(sel.getLabel() != null ? sel.getLabel() : "");
        dlg.setTitle("Перейменувати закладку");
        dlg.setHeaderText("Рядок " + (sel.getLineNumber() + 1));
        dlg.setContentText("Нова назва:");
        dlg.showAndWait().ifPresent(newName -> bookmarkService.renameBookmark(
                documentModel, sel.getLineNumber(),
                newName.isBlank() ? "Закладка " + (sel.getLineNumber() + 1) : newName,
                commandHistory));
    }


    @Override public void onTextChanged(DocumentEvent event) {}
    @Override public void onCursorMoved(int line, int column) {}

    @Override
    public void onBookmarkChanged(DocumentEvent event) {
        listView.getItems().setAll(documentModel.getBookmarks());
    }

    @Override
    public void onDocumentLoaded(DocumentEvent event) {
        listView.getItems().setAll(documentModel.getBookmarks());
    }

    @Override public void onModifiedStateChanged(boolean modified) {}
}
