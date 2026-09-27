package com.editor.ui;

import com.editor.model.Bookmark;
import com.editor.model.Document;
import com.editor.model.DocumentEvent;
import com.editor.observer.DocumentObserver;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.control.Label;
import javafx.geometry.Insets;
import org.fxmisc.richtext.CodeArea;
import java.util.Optional;

/**
 * Панель закладок для відображення списку закладок документа.
 * Implements DocumentObserver (Observer pattern) для автоматичного оновлення.
 */
public class BookmarkPanel extends VBox implements DocumentObserver {

    private final ListView<Bookmark> listView;
    private final Document documentModel;
    private final CodeArea codeArea;

    public BookmarkPanel(Document documentModel, CodeArea codeArea) {
        this.documentModel = documentModel;
        this.codeArea = codeArea;
        this.setMinWidth(150);
        this.setPrefWidth(200);

        Label title = new Label("Bookmarks");
        title.setPadding(new Insets(5));
        title.setStyle("-fx-font-weight: bold;");

        listView = new ListView<>();
        VBox.setVgrow(listView, Priority.ALWAYS);

        listView.setCellFactory(lv -> new ListCell<Bookmark>() {
            @Override
            protected void updateItem(Bookmark item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("Line " + (item.getLineNumber() + 1) + 
                           (item.getLabel() != null && !item.getLabel().isEmpty() 
                            ? " - " + item.getLabel() : ""));
                }
            }
        });

        listView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Bookmark selected = listView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    codeArea.moveTo(selected.getLineNumber(), 0);
                    codeArea.requestFollowCaret();
                    codeArea.requestFocus();
                }
            }
        });

        ContextMenu contextMenu = new ContextMenu();
        MenuItem removeItem = new MenuItem("Remove bookmark");
        removeItem.setOnAction(e -> {
            Bookmark selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                documentModel.removeBookmark(selected.getLineNumber());
            }
        });

        contextMenu.getItems().add(removeItem);
        listView.setContextMenu(contextMenu);

        this.getChildren().addAll(title, listView);
        
        documentModel.addObserver(this);
    }

    // === DocumentObserver implementation ===

    @Override
    public void onTextChanged(DocumentEvent event) {}

    @Override
    public void onCursorMoved(int line, int column) {}

    @Override
    public void onBookmarkChanged(DocumentEvent event) {
        listView.getItems().setAll(documentModel.getBookmarks());
    }

    @Override
    public void onDocumentLoaded(DocumentEvent event) {
        listView.getItems().clear();
    }

    @Override
    public void onModifiedStateChanged(boolean modified) {}
}
