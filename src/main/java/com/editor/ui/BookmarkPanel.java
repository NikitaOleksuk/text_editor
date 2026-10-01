package com.editor.ui;

import com.editor.model.Bookmark;
import com.editor.model.Document;
import com.editor.model.DocumentEvent;
import com.editor.observer.DocumentObserver;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.fxmisc.richtext.CodeArea;
import java.util.Optional;

/**
 * Покращена панель закладок.
 * Показує список закладок, дозволяє переходити, додавати, видаляти та перейменовувати.
 */
public class BookmarkPanel extends VBox implements DocumentObserver {

    private final ListView<Bookmark> listView;
    private final Document documentModel;
    private final CodeArea codeArea;
    private final Label hintLabel;

    public BookmarkPanel(Document documentModel, CodeArea codeArea) {
        this.documentModel = documentModel;
        this.codeArea = codeArea;
        this.setMinWidth(170);
        this.setPrefWidth(210);
        this.getStyleClass().add("bookmark-panel");

        // Заголовок
        Label title = new Label("📌 Закладки");
        title.getStyleClass().add("bookmark-panel-title");
        title.setPadding(new Insets(8, 8, 4, 8));

        // Підказка коли список порожній
        hintLabel = new Label("Встановіть закладку:\nCtrl+F2 на потрібному рядку");
        hintLabel.setStyle("-fx-text-fill: #777777; -fx-font-size: 11px; -fx-padding: 10;");
        hintLabel.setWrapText(true);

        // Список
        listView = new ListView<>();
        VBox.setVgrow(listView, Priority.ALWAYS);
        listView.setPlaceholder(hintLabel);

        // Відображення закладок: "Рядок 5 — мітка"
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

        // Подвійний клік → перехід до рядка
        listView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                goToSelected();
            }
        });

        // Enter → перехід
        listView.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) goToSelected();
        });

        // Контекстне меню
        ContextMenu contextMenu = new ContextMenu();

        MenuItem goItem = new MenuItem("➡ Перейти");
        goItem.setOnAction(e -> goToSelected());

        MenuItem renameItem = new MenuItem("✏ Перейменувати");
        renameItem.setOnAction(e -> renameSelected());

        MenuItem removeItem = new MenuItem("🗑 Видалити");
        removeItem.setOnAction(e -> {
            Bookmark sel = listView.getSelectionModel().getSelectedItem();
            if (sel != null) documentModel.removeBookmark(sel.getLineNumber());
        });

        contextMenu.getItems().addAll(goItem, renameItem, new SeparatorMenuItem(), removeItem);
        listView.setContextMenu(contextMenu);

        // Панель кнопок внизу
        Button btnAdd = new Button("+ Додати");
        btnAdd.setTooltip(new Tooltip("Додати закладку на поточний рядок (Ctrl+F2)"));
        btnAdd.setMaxWidth(Double.MAX_VALUE);
        btnAdd.setOnAction(e -> {
            int line = codeArea.getCurrentParagraph();
            // Запросити назву
            TextInputDialog dlg = new TextInputDialog();
            dlg.setTitle("Нова закладка");
            dlg.setHeaderText("Рядок " + (line + 1));
            dlg.setContentText("Назва (необов'язково):");
            dlg.showAndWait().ifPresent(name ->
                documentModel.addBookmark(line, name.isBlank() ? "Закладка " + (line + 1) : name)
            );
        });

        Button btnClear = new Button("Очистити");
        btnClear.setTooltip(new Tooltip("Видалити всі закладки"));
        btnClear.setMaxWidth(Double.MAX_VALUE);
        btnClear.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Видалити всі закладки?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText(null);
            confirm.showAndWait().ifPresent(bt -> {
                if (bt == ButtonType.YES) {
                    new java.util.ArrayList<>(documentModel.getBookmarks())
                            .forEach(b -> documentModel.removeBookmark(b.getLineNumber()));
                }
            });
        });

        HBox buttons = new HBox(4, btnAdd, btnClear);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(btnAdd, Priority.ALWAYS);
        HBox.setHgrow(btnClear, Priority.ALWAYS);

        this.getChildren().addAll(title, listView, buttons);
        documentModel.addObserver(this);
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
        dlg.showAndWait().ifPresent(newName -> {
            documentModel.removeBookmark(sel.getLineNumber());
            documentModel.addBookmark(sel.getLineNumber(), newName.isBlank() ? "Закладка" : newName);
        });
    }

    @Override public void onTextChanged(DocumentEvent event) {}
    @Override public void onCursorMoved(int line, int column) {}

    @Override
    public void onBookmarkChanged(DocumentEvent event) {
        listView.getItems().setAll(documentModel.getBookmarks());
    }

    @Override
    public void onDocumentLoaded(DocumentEvent event) {
        listView.getItems().clear();
    }

    @Override public void onModifiedStateChanged(boolean modified) {}
}
