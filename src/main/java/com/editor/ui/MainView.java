package com.editor.ui;

import com.editor.command.CommandHistory;
import com.editor.command.InsertTextCommand;
import com.editor.command.DeleteTextCommand;
import com.editor.model.Bookmark;
import com.editor.model.Document;
import com.editor.model.DocumentEvent;
import com.editor.observer.DocumentObserver;
import com.editor.service.FileService;
import com.editor.service.MacroService;
import com.editor.service.SnippetService;
import com.editor.service.SyntaxService;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.LineNumberFactory;
import org.fxmisc.richtext.model.StyleSpans;
import java.io.File;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Головне вікно редактора (MainView).
 * Implements DocumentObserver (Observer pattern) для реакції на зміни моделі.
 */
public class MainView extends BorderPane implements DocumentObserver {

    private final Stage stage;
    private final Document documentModel;
    private final CommandHistory commandHistory;
    private final FileService fileService;
    private final SyntaxService syntaxService;
    private final SnippetService snippetService;
    private final MacroService macroService;

    private final CodeArea codeArea;
    private final StatusBar statusBar;
    private final BookmarkPanel bookmarkPanel;
    private final FindReplaceBar findReplaceBar;
    private final AutocompletePopup autocompletePopup;
    private final SplitPane splitPane;

    private String currentFileName = "Untitled";
    private String currentEncoding = "UTF-8";
    private double currentFontSize = 14.0;
    
    private boolean isProgrammaticChange = false;

    public MainView(Stage stage, Document documentModel, CommandHistory commandHistory,
                    FileService fileService, SyntaxService syntaxService,
                    SnippetService snippetService, MacroService macroService) {
        this.stage = stage;
        this.documentModel = documentModel;
        this.commandHistory = commandHistory;
        this.fileService = fileService;
        this.syntaxService = syntaxService;
        this.snippetService = snippetService;
        this.macroService = macroService;

        // Initialize UI components
        codeArea = new CodeArea();
        codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
        
        statusBar = new StatusBar();
        bookmarkPanel = new BookmarkPanel(documentModel, codeArea);
        findReplaceBar = new FindReplaceBar(codeArea);
        findReplaceBar.setVisible(false);
        autocompletePopup = new AutocompletePopup(codeArea);
        
        splitPane = new SplitPane();
        VirtualizedScrollPane<CodeArea> scrollPane = new VirtualizedScrollPane<>(codeArea);
        splitPane.getItems().addAll(bookmarkPanel, scrollPane);
        splitPane.setDividerPositions(0.2);
        
        // Setup top area (Menu, Toolbar, FindReplaceBar)
        VBox topBox = new VBox();
        topBox.getChildren().addAll(createMenuBar(), createToolBar(), findReplaceBar);

        this.setTop(topBox);
        this.setCenter(splitPane);
        this.setBottom(statusBar);

        // Register as observer
        documentModel.addObserver(this);
        documentModel.addObserver(statusBar);

        setupCodeArea();
        setupDragAndDrop();
        updateStatusBar();
    }

    private void setupCodeArea() {
        // Syntax Highlighting (Strategy pattern applied here)
        codeArea.multiPlainChanges()
                .successionEnds(Duration.ofMillis(100))
                .subscribe(ignore -> applyHighlighting());

        // Text Changes — sync with Document model
        codeArea.plainTextChanges().subscribe(change -> {
            if (isProgrammaticChange) return;

            String inserted = change.getInserted();
            String removed = change.getRemoved();
            int pos = change.getPosition();

            if (!removed.isEmpty()) {
                // Record as command for undo/redo (Command pattern)
                DeleteTextCommand cmd = new DeleteTextCommand(documentModel, pos, removed.length());
                commandHistory.executeCommand(cmd);
                // Also record for macro (Command pattern - macro recording)
                macroService.recordCommand(cmd);
            }
            if (!inserted.isEmpty()) {
                InsertTextCommand cmd = new InsertTextCommand(documentModel, pos, inserted);
                commandHistory.executeCommand(cmd);
                macroService.recordCommand(cmd);
            }
            
            updateStatusBar();
        });

        // Caret changes
        codeArea.caretPositionProperty().addListener((obs, old, val) -> updateStatusBar());

        // Key handlers
        codeArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.TAB && !event.isShiftDown() && !event.isControlDown()) {
                handleTabKey(event);
            } else if (event.isControlDown() && event.getCode() == KeyCode.SPACE) {
                showAutocomplete();
                event.consume();
            }
        });
    }

    private void applyHighlighting() {
        String text = codeArea.getText();
        if (!text.isEmpty()) {
            StyleSpans<Collection<String>> spans = syntaxService.highlight(text, currentFileName);
            if (spans != null) {
                codeArea.setStyleSpans(0, spans);
            }
        }
    }

    private void handleTabKey(KeyEvent event) {
        int caret = codeArea.getCaretPosition();
        String text = codeArea.getText();
        
        // Find word before caret (snippet abbreviation)
        int start = caret - 1;
        while (start >= 0 && Character.isLetterOrDigit(text.charAt(start))) {
            start--;
        }
        start++;
        
        if (start < caret) {
            String word = text.substring(start, caret);
            String snippet = snippetService.expandSnippet(word);
            
            if (snippet != null) {
                event.consume();
                int finalStart = start;
                Platform.runLater(() -> {
                    isProgrammaticChange = true;
                    int endPos = snippet.indexOf("$END$");
                    String expanded = snippet.replace("$END$", "");
                    codeArea.replaceText(finalStart, caret, expanded);
                    if (endPos >= 0) {
                        codeArea.moveTo(finalStart + endPos);
                    }
                    isProgrammaticChange = false;
                });
                return;
            }
        }
        
        // No snippet match — insert regular tab (4 spaces)
        event.consume();
        codeArea.insertText(codeArea.getCaretPosition(), "    ");
    }

    private void showAutocomplete() {
        int caret = codeArea.getCaretPosition();
        String text = codeArea.getText();
        int start = caret - 1;
        while (start >= 0 && Character.isLetterOrDigit(text.charAt(start))) {
            start--;
        }
        start++;
        
        String prefix = start < caret ? text.substring(start, caret) : "";
        if (prefix.length() >= 2) {
            // Collect suggestions: snippets + document words
            List<String> suggestions = new ArrayList<>();
            suggestions.addAll(snippetService.getMatchingSnippets(prefix));
            
            // Document words
            Set<String> words = new HashSet<>(Arrays.asList(text.split("\\W+")));
            words.stream()
                .filter(w -> w.startsWith(prefix) && !w.equals(prefix) && w.length() > 2)
                .sorted()
                .limit(15)
                .forEach(suggestions::add);
            
            if (!suggestions.isEmpty()) {
                Optional<Bounds> bounds = codeArea.getCaretBounds();
                int finalStart = start;
                bounds.ifPresent(b -> 
                    autocompletePopup.showSuggestions(suggestions, prefix, finalStart, b.getMaxX(), b.getMaxY())
                );
            }
        }
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();

        // === File Menu ===
        Menu fileMenu = new Menu("File");
        MenuItem newFile = createMenuItem("New", new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN), this::newFile);
        MenuItem openFile = createMenuItem("Open...", new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN), this::openFile);
        MenuItem saveFile = createMenuItem("Save", new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN), this::saveFile);
        MenuItem saveAs = createMenuItem("Save As...", new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN), this::saveAsFile);
        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(e -> Platform.exit());
        fileMenu.getItems().addAll(newFile, openFile, saveFile, saveAs, new SeparatorMenuItem(), exit);

        // === Edit Menu ===
        Menu editMenu = new Menu("Edit");
        MenuItem undo = createMenuItem("Undo", new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN), () -> {
            commandHistory.undo();
            syncCodeArea();
        });
        MenuItem redo = createMenuItem("Redo", new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN), () -> {
            commandHistory.redo();
            syncCodeArea();
        });
        MenuItem cut = createMenuItem("Cut", new KeyCodeCombination(KeyCode.X, KeyCombination.CONTROL_DOWN), codeArea::cut);
        MenuItem copy = createMenuItem("Copy", new KeyCodeCombination(KeyCode.C, KeyCombination.CONTROL_DOWN), codeArea::copy);
        MenuItem paste = createMenuItem("Paste", new KeyCodeCombination(KeyCode.V, KeyCombination.CONTROL_DOWN), codeArea::paste);
        MenuItem selectAll = createMenuItem("Select All", new KeyCodeCombination(KeyCode.A, KeyCombination.CONTROL_DOWN), codeArea::selectAll);
        MenuItem find = createMenuItem("Find & Replace", new KeyCodeCombination(KeyCode.F, KeyCombination.CONTROL_DOWN), () -> {
            findReplaceBar.setVisible(!findReplaceBar.isVisible());
            if (findReplaceBar.isVisible()) findReplaceBar.focusSearch();
        });
        editMenu.getItems().addAll(undo, redo, new SeparatorMenuItem(), cut, copy, paste, new SeparatorMenuItem(), selectAll, find);

        // === View Menu ===
        Menu viewMenu = new Menu("View");
        MenuItem toggleBookmarkPanel = new MenuItem("Toggle Bookmark Panel");
        toggleBookmarkPanel.setOnAction(e -> {
            if (splitPane.getItems().contains(bookmarkPanel)) {
                splitPane.getItems().remove(bookmarkPanel);
            } else {
                splitPane.getItems().add(0, bookmarkPanel);
                splitPane.setDividerPositions(0.2);
            }
        });
        MenuItem toggleLineNumbers = new MenuItem("Toggle Line Numbers");
        toggleLineNumbers.setOnAction(e -> {
            if (codeArea.getParagraphGraphicFactory() != null) {
                codeArea.setParagraphGraphicFactory(null);
            } else {
                codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
            }
        });
        MenuItem wordWrap = new MenuItem("Word Wrap");
        wordWrap.setOnAction(e -> codeArea.setWrapText(!codeArea.isWrapText()));
        MenuItem zoomIn = createMenuItem("Zoom In", new KeyCodeCombination(KeyCode.EQUALS, KeyCombination.CONTROL_DOWN), () -> zoom(1.1));
        MenuItem zoomOut = createMenuItem("Zoom Out", new KeyCodeCombination(KeyCode.MINUS, KeyCombination.CONTROL_DOWN), () -> zoom(0.9));
        viewMenu.getItems().addAll(toggleBookmarkPanel, toggleLineNumbers, wordWrap, new SeparatorMenuItem(), zoomIn, zoomOut);

        // === Navigate Menu ===
        Menu navMenu = new Menu("Navigate");
        MenuItem goToLine = createMenuItem("Go to Line", new KeyCodeCombination(KeyCode.G, KeyCombination.CONTROL_DOWN), () -> {
            GoToLineDialog.showAndWait(codeArea.getParagraphs().size()).ifPresent(line -> {
                codeArea.moveTo(line, 0);
                codeArea.requestFollowCaret();
            });
        });
        MenuItem nextBookmark = createMenuItem("Next Bookmark", new KeyCodeCombination(KeyCode.F2), () -> navigateBookmark(1));
        MenuItem prevBookmark = createMenuItem("Previous Bookmark", new KeyCodeCombination(KeyCode.F2, KeyCombination.SHIFT_DOWN), () -> navigateBookmark(-1));
        MenuItem toggleBookmark = createMenuItem("Toggle Bookmark", new KeyCodeCombination(KeyCode.F2, KeyCombination.CONTROL_DOWN), () -> {
            int line = codeArea.getCurrentParagraph();
            documentModel.toggleBookmark(line);
        });
        navMenu.getItems().addAll(goToLine, new SeparatorMenuItem(), nextBookmark, prevBookmark, toggleBookmark);

        // === Macros Menu ===
        Menu macroMenu = new Menu("Macros");
        MenuItem startRecording = createMenuItem("Start Recording", new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN), () -> {
            macroService.startRecording("Macro " + (macroService.getMacroNames().size() + 1));
            statusBar.updateMacroRecording(true);
        });
        MenuItem stopRecording = new MenuItem("Stop Recording");
        stopRecording.setOnAction(e -> {
            macroService.stopRecording();
            statusBar.updateMacroRecording(false);
        });
        MenuItem execMacro = new MenuItem("Execute Last Macro");
        execMacro.setOnAction(e -> {
            List<String> names = macroService.getMacroNames();
            if (!names.isEmpty()) {
                macroService.executeMacro(names.get(names.size() - 1), commandHistory);
                syncCodeArea();
            }
        });
        MenuItem manageMacros = new MenuItem("Manage Macros...");
        manageMacros.setOnAction(e -> {
            List<String> names = macroService.getMacroNames();
            if (names.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "No macros recorded.").showAndWait();
            } else {
                ChoiceDialog<String> dialog = new ChoiceDialog<>(names.get(0), names);
                dialog.setTitle("Execute Macro");
                dialog.setHeaderText("Select a macro to execute:");
                dialog.showAndWait().ifPresent(name -> {
                    macroService.executeMacro(name, commandHistory);
                    syncCodeArea();
                });
            }
        });
        macroMenu.getItems().addAll(startRecording, stopRecording, execMacro, new SeparatorMenuItem(), manageMacros);

        // === Encoding Menu ===
        Menu encodingMenu = new Menu("Encoding");
        String[] encodings = {"UTF-8", "UTF-16", "ISO-8859-1", "Windows-1251", "KOI8-U", "ASCII"};
        for (String enc : encodings) {
            MenuItem encItem = new MenuItem(enc);
            encItem.setOnAction(e -> {
                currentEncoding = enc;
                documentModel.setEncoding(enc);
                statusBar.updateEncoding(enc);
            });
            encodingMenu.getItems().add(encItem);
        }

        // === Help Menu ===
        Menu helpMenu = new Menu("Help");
        MenuItem about = new MenuItem("About");
        about.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("About");
            alert.setHeaderText("Text Editor Pro");
            alert.setContentText("Advanced JavaFX Text Editor\nPatterns: Command, Strategy, Observer, Template Method, Flyweight, SOA\nVersion 1.0");
            alert.showAndWait();
        });
        helpMenu.getItems().add(about);

        menuBar.getMenus().addAll(fileMenu, editMenu, viewMenu, navMenu, macroMenu, encodingMenu, helpMenu);
        return menuBar;
    }

    private ToolBar createToolBar() {
        ToolBar toolBar = new ToolBar();
        Button btnNew = new Button("New");
        btnNew.setOnAction(e -> newFile());
        Button btnOpen = new Button("Open");
        btnOpen.setOnAction(e -> openFile());
        Button btnSave = new Button("Save");
        btnSave.setOnAction(e -> saveFile());
        
        toolBar.getItems().addAll(btnNew, btnOpen, btnSave);
        return toolBar;
    }

    private MenuItem createMenuItem(String text, KeyCombination accelerator, Runnable action) {
        MenuItem item = new MenuItem(text);
        if (accelerator != null) item.setAccelerator(accelerator);
        item.setOnAction(e -> action.run());
        return item;
    }

    private void syncCodeArea() {
        isProgrammaticChange = true;
        int caret = codeArea.getCaretPosition();
        codeArea.replaceText(documentModel.getText());
        codeArea.moveTo(Math.min(caret, codeArea.getLength()));
        isProgrammaticChange = false;
        applyHighlighting();
    }

    private void updateStatusBar() {
        int line = codeArea.getCurrentParagraph();
        int col = codeArea.getCaretColumn();
        statusBar.updateCursor(line, col);
        
        String text = codeArea.getText();
        int chars = text.length();
        int words = text.trim().isEmpty() ? 0 : text.trim().split("\\s+").length;
        statusBar.updateCounts(words, chars);
        statusBar.updateModified(documentModel.isModified());
    }

    private void zoom(double factor) {
        currentFontSize = Math.max(8, Math.min(48, currentFontSize * factor));
        codeArea.setStyle("-fx-font-size: " + currentFontSize + "px;");
    }

    private void navigateBookmark(int direction) {
        List<Integer> lines = documentModel.getBookmarks().stream()
                .map(Bookmark::getLineNumber)
                .sorted()
                .collect(Collectors.toList());
        if (lines.isEmpty()) return;
        
        int currentLine = codeArea.getCurrentParagraph();
        if (direction > 0) {
            for (int line : lines) {
                if (line > currentLine) {
                    codeArea.moveTo(line, 0);
                    codeArea.requestFollowCaret();
                    return;
                }
            }
            codeArea.moveTo(lines.get(0), 0);
        } else {
            for (int i = lines.size() - 1; i >= 0; i--) {
                if (lines.get(i) < currentLine) {
                    codeArea.moveTo(lines.get(i), 0);
                    codeArea.requestFollowCaret();
                    return;
                }
            }
            codeArea.moveTo(lines.get(lines.size() - 1), 0);
        }
        codeArea.requestFollowCaret();
    }

    // === File operations ===

    private void newFile() {
        isProgrammaticChange = true;
        codeArea.replaceText("");
        isProgrammaticChange = false;
        documentModel.setText("");
        currentFileName = "Untitled";
        commandHistory.clear();
        stage.setTitle("Text Editor Pro — Untitled");
        updateStatusBar();
    }
    
    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open File");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("All Files", "*.*"),
            new FileChooser.ExtensionFilter("Java Files", "*.java"),
            new FileChooser.ExtensionFilter("Markdown Files", "*.md"),
            new FileChooser.ExtensionFilter("Text Files", "*.txt")
        );
        File file = chooser.showOpenDialog(stage);
        if (file != null) {
            try {
                Document doc = fileService.openFile(file.getAbsolutePath());
                isProgrammaticChange = true;
                codeArea.replaceText(doc.getText());
                isProgrammaticChange = false;
                
                documentModel.setText(doc.getText());
                documentModel.setFilePath(doc.getFilePath());
                documentModel.setEncoding(doc.getEncoding());
                documentModel.setFileName(file.getName());
                
                currentFileName = file.getName();
                currentEncoding = doc.getEncoding();
                commandHistory.clear();
                
                statusBar.updateEncoding(currentEncoding);
                statusBar.updateLanguage(syntaxService.getStrategyForFile(currentFileName).getLanguageName());
                stage.setTitle("Text Editor Pro — " + currentFileName);
                
                applyHighlighting();
                updateStatusBar();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error opening file:\n" + ex.getMessage()).showAndWait();
            }
        }
    }
    
    private void saveFile() {
        if (documentModel.getFilePath() != null) {
            try {
                documentModel.setText(codeArea.getText());
                fileService.saveFile(documentModel);
                stage.setTitle("Text Editor Pro — " + currentFileName);
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error saving file:\n" + ex.getMessage()).showAndWait();
            }
        } else {
            saveAsFile();
        }
    }
    
    private void saveAsFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save As");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("All Files", "*.*"),
            new FileChooser.ExtensionFilter("Java Files", "*.java"),
            new FileChooser.ExtensionFilter("Markdown Files", "*.md"),
            new FileChooser.ExtensionFilter("Text Files", "*.txt")
        );
        if (currentFileName != null && !currentFileName.equals("Untitled")) {
            chooser.setInitialFileName(currentFileName);
        }
        File file = chooser.showSaveDialog(stage);
        if (file != null) {
            try {
                documentModel.setText(codeArea.getText());
                fileService.saveFile(documentModel, file.getAbsolutePath(), currentEncoding);
                currentFileName = file.getName();
                documentModel.setFileName(currentFileName);
                stage.setTitle("Text Editor Pro — " + currentFileName);
                statusBar.updateLanguage(syntaxService.getStrategyForFile(currentFileName).getLanguageName());
                applyHighlighting();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error saving file:\n" + ex.getMessage()).showAndWait();
            }
        }
    }

    private void setupDragAndDrop() {
        codeArea.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });

        codeArea.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            if (db.hasFiles()) {
                File file = db.getFiles().get(0);
                try {
                    Document doc = fileService.openFile(file.getAbsolutePath());
                    isProgrammaticChange = true;
                    codeArea.replaceText(doc.getText());
                    isProgrammaticChange = false;
                    documentModel.setText(doc.getText());
                    documentModel.setFilePath(file.getAbsolutePath());
                    currentFileName = file.getName();
                    currentEncoding = doc.getEncoding();
                    commandHistory.clear();
                    stage.setTitle("Text Editor Pro — " + currentFileName);
                    applyHighlighting();
                    updateStatusBar();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.ERROR, "Error opening file:\n" + ex.getMessage()).showAndWait();
                }
                event.setDropCompleted(true);
            } else {
                event.setDropCompleted(false);
            }
            event.consume();
        });
    }

    // === DocumentObserver implementation ===

    @Override
    public void onTextChanged(DocumentEvent event) {
        // Already handled via codeArea listeners
    }

    @Override
    public void onCursorMoved(int line, int column) {
        // Handled by caretPositionProperty listener
    }

    @Override
    public void onBookmarkChanged(DocumentEvent event) {
        // BookmarkPanel handles this
    }

    @Override
    public void onDocumentLoaded(DocumentEvent event) {
        // Handled in openFile()
    }

    @Override
    public void onModifiedStateChanged(boolean modified) {
        String title = "Text Editor Pro — " + currentFileName;
        if (modified) title += " *";
        stage.setTitle(title);
    }
}
