package com.editor.ui;

import com.editor.bookmark.Bookmark;
import com.editor.bookmark.BookmarkService;
import com.editor.document.Document;
import com.editor.document.DocumentEvent;
import com.editor.document.DocumentObserver;
import com.editor.editing.CommandHistory;
import com.editor.editing.DeleteTextCommand;
import com.editor.editing.InsertTextCommand;
import com.editor.file.FileService;
import com.editor.macro.MacroService;
import com.editor.persistence.DatabaseService;
import com.editor.snippet.SnippetService;
import com.editor.syntax.SyntaxService;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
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


public class MainView extends BorderPane implements DocumentObserver {

    private final Stage stage;
    private final Document documentModel;
    private final CommandHistory commandHistory;
    private final FileService fileService;
    private final SyntaxService syntaxService;
    private final SnippetService snippetService;
    private final MacroService macroService;
    private final DatabaseService dbService;
    private final BookmarkService bookmarkService;


    private static final int PAGE_SIZE = 40;

    private final CodeArea codeArea;
    private final StatusBar statusBar;
    private final BookmarkPanel bookmarkPanel;
    private final FindReplaceBar findReplaceBar;
    private final AutocompletePopup autocompletePopup;
    private final SplitPane splitPane;

    private String currentFileName = "Без назви";
    private String currentEncoding = "UTF-8";
    private double currentFontSize = 14.0;
    private boolean isProgrammaticChange = false;
    private boolean isDarkTheme = true;

    public MainView(Stage stage, Document documentModel, CommandHistory commandHistory,
                    FileService fileService, SyntaxService syntaxService,
                    SnippetService snippetService, MacroService macroService,
                    DatabaseService dbService, BookmarkService bookmarkService) {
        this.stage = stage;
        this.documentModel = documentModel;
        this.commandHistory = commandHistory;
        this.fileService = fileService;
        this.syntaxService = syntaxService;
        this.snippetService = snippetService;
        this.macroService = macroService;
        this.dbService = dbService;
        this.bookmarkService = bookmarkService;


        isDarkTheme = !"light".equals(dbService.loadSetting("theme", "dark"));
        try {
            currentFontSize = Double.parseDouble(dbService.loadSetting("fontSize", "14"));
        } catch (NumberFormatException ignored) {
            currentFontSize = 14.0;
        }

        codeArea = new CodeArea();
        codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
        codeArea.setStyle("-fx-font-size: " + currentFontSize + "px;");

        statusBar = new StatusBar();
        bookmarkPanel = new BookmarkPanel(documentModel, codeArea, commandHistory, bookmarkService);
        findReplaceBar = new FindReplaceBar(codeArea);
        findReplaceBar.setVisible(false);
        autocompletePopup = new AutocompletePopup(codeArea);

        splitPane = new SplitPane();
        VirtualizedScrollPane<CodeArea> scrollPane = new VirtualizedScrollPane<>(codeArea);
        splitPane.getItems().addAll(bookmarkPanel, scrollPane);
        splitPane.setDividerPositions(0.22);

        VBox topBox = new VBox(createMenuBar(), createToolBar(), findReplaceBar);

        this.setTop(topBox);
        this.setCenter(splitPane);
        this.setBottom(statusBar);

        documentModel.addObserver(this);
        documentModel.addObserver(statusBar);

        setupCodeArea();
        setupDragAndDrop();
        updateStatusBar();
    }



    private void setupCodeArea() {
        codeArea.multiPlainChanges()
                .successionEnds(Duration.ofMillis(150))
                .subscribe(ignore -> applyHighlighting());

        codeArea.plainTextChanges().subscribe(change -> {
            if (isProgrammaticChange) return;
            String inserted = change.getInserted();
            String removed  = change.getRemoved();
            int pos = change.getPosition();

            if (!removed.isEmpty()) {
                DeleteTextCommand cmd = new DeleteTextCommand(documentModel, pos, removed.length());
                commandHistory.executeCommand(cmd);
                macroService.recordCommand(cmd);
            }
            if (!inserted.isEmpty()) {
                InsertTextCommand cmd = new InsertTextCommand(documentModel, pos, inserted);
                commandHistory.executeCommand(cmd);
                macroService.recordCommand(cmd);
            }
            updateStatusBar();
        });

        codeArea.caretPositionProperty().addListener((obs, o, v) -> updateStatusBar());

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
            if (spans != null) codeArea.setStyleSpans(0, spans);
        }
    }

    private void handleTabKey(KeyEvent event) {
        int caret = codeArea.getCaretPosition();
        String text = codeArea.getText();
        int start = caret - 1;
        while (start >= 0 && Character.isLetterOrDigit(text.charAt(start))) start--;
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
                    if (endPos >= 0) codeArea.moveTo(finalStart + endPos);
                    isProgrammaticChange = false;
                });
                return;
            }
        }
        event.consume();
        codeArea.insertText(codeArea.getCaretPosition(), "    ");
    }

    private void showAutocomplete() {
        int caret = codeArea.getCaretPosition();
        String text = codeArea.getText();
        int start = caret - 1;
        while (start >= 0 && Character.isLetterOrDigit(text.charAt(start))) start--;
        start++;
        String prefix = start < caret ? text.substring(start, caret) : "";
        if (prefix.length() >= 2) {
            List<String> suggestions = new ArrayList<>(snippetService.getMatchingSnippets(prefix));
            Set<String> words = new HashSet<>(Arrays.asList(text.split("\\W+")));
            words.stream().filter(w -> w.startsWith(prefix) && !w.equals(prefix) && w.length() > 2)
                    .sorted().limit(15).forEach(suggestions::add);
            if (!suggestions.isEmpty()) {
                Optional<Bounds> bounds = codeArea.getCaretBounds();
                int finalStart = start;
                bounds.ifPresent(b ->
                        autocompletePopup.showSuggestions(suggestions, prefix, finalStart, b.getMaxX(), b.getMaxY()));
            }
        }
    }



    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();


        Menu fileMenu = new Menu("📁 Файл");
        MenuItem newFile  = mkItem("Новий файл",       "Ctrl+N", this::newFile);
        MenuItem openFile = mkItem("Відкрити...",       "Ctrl+O", this::openFile);
        MenuItem saveFile = mkItem("Зберегти",          "Ctrl+S", this::saveFile);
        MenuItem saveAs   = mkItem("Зберегти як...",    "Ctrl+Shift+S", this::saveAsFile);
        MenuItem exit     = new MenuItem("Вийти");
        exit.setOnAction(e -> {
            if (confirmExit()) Platform.exit();
        });
        fileMenu.getItems().addAll(newFile, openFile, saveFile, saveAs, new SeparatorMenuItem(), exit);


        Menu editMenu = new Menu("✏ Правка");
        MenuItem undo  = mkItem("Скасувати",    "Ctrl+Z", () -> { commandHistory.undo(); syncCodeArea(); });
        MenuItem redo  = mkItem("Повторити",    "Ctrl+Y", () -> { commandHistory.redo(); syncCodeArea(); });
        MenuItem cut   = mkItem("Вирізати",     "Ctrl+X", codeArea::cut);
        MenuItem copy  = mkItem("Копіювати",    "Ctrl+C", codeArea::copy);
        MenuItem paste = mkItem("Вставити",     "Ctrl+V", codeArea::paste);
        MenuItem selAll = mkItem("Виділити все","Ctrl+A", codeArea::selectAll);
        MenuItem find  = mkItem("Пошук і заміна","Ctrl+F", () -> {
            findReplaceBar.setVisible(!findReplaceBar.isVisible());
            if (findReplaceBar.isVisible()) findReplaceBar.focusSearch();
        });
        editMenu.getItems().addAll(undo, redo, new SeparatorMenuItem(),
                cut, copy, paste, new SeparatorMenuItem(), selAll, find);


        Menu viewMenu = new Menu("👁 Вигляд");


        Menu themeMenu = new Menu("🎨 Тема");
        MenuItem darkTheme  = new MenuItem("🌙 Темна (Darcula)");
        MenuItem lightTheme = new MenuItem("☀ Світла");
        darkTheme.setOnAction(e  -> applyTheme("dark"));
        lightTheme.setOnAction(e -> applyTheme("light"));
        themeMenu.getItems().addAll(darkTheme, lightTheme);


        Menu fontMenu = new Menu("🔤 Розмір шрифту");
        int[] sizes = {10, 12, 14, 16, 18, 20, 24};
        for (int sz : sizes) {
            MenuItem fi = new MenuItem(sz + " px");
            fi.setOnAction(e -> setFontSize(sz));
            fontMenu.getItems().add(fi);
        }

        MenuItem togglePanel = new MenuItem("Приховати/Показати панель закладок");
        togglePanel.setOnAction(e -> {
            if (splitPane.getItems().contains(bookmarkPanel)) {
                splitPane.getItems().remove(bookmarkPanel);
            } else {
                splitPane.getItems().add(0, bookmarkPanel);
                splitPane.setDividerPositions(0.22);
            }
        });
        MenuItem toggleNums = new MenuItem("Номери рядків");
        toggleNums.setOnAction(e -> {
            if (codeArea.getParagraphGraphicFactory() != null)
                codeArea.setParagraphGraphicFactory(null);
            else
                codeArea.setParagraphGraphicFactory(LineNumberFactory.get(codeArea));
        });
        MenuItem wordWrap = new MenuItem("Перенос слів");
        wordWrap.setOnAction(e -> codeArea.setWrapText(!codeArea.isWrapText()));
        MenuItem zoomIn  = mkItem("Збільшити шрифт", "Ctrl+=", () -> zoom(1.1));
        MenuItem zoomOut = mkItem("Зменшити шрифт",  "Ctrl+-", () -> zoom(0.9));
        viewMenu.getItems().addAll(themeMenu, fontMenu, new SeparatorMenuItem(),
                togglePanel, toggleNums, wordWrap, new SeparatorMenuItem(), zoomIn, zoomOut);


        Menu navMenu = new Menu("🧭 Навігація");
        MenuItem goToLine    = mkItem("Перейти до рядка...", "Ctrl+G", () ->
                GoToLineDialog.showAndWait(codeArea.getParagraphs().size()).ifPresent(line -> {
                    codeArea.moveTo(line, 0); codeArea.requestFollowCaret();
                }));
        MenuItem nextBm  = mkItem("Наступна закладка",      "F2",          () -> navigateBookmark(1));
        MenuItem prevBm  = mkItem("Попередня закладка",     "Shift+F2",    () -> navigateBookmark(-1));
        MenuItem toggleBm = mkItem("Поставити/зняти закладку","Ctrl+F2",   this::toggleBookmarkAtCaret);

        MenuItem goToPage = mkItem("Перейти до сторінки...", "Ctrl+Shift+G", () -> {
            int cur = codeArea.getCurrentParagraph() / PAGE_SIZE + 1;
            GoToPageDialog.showAndWait(totalPages(), cur, PAGE_SIZE).ifPresent(this::goToPage);
        });
        MenuItem nextPage = new MenuItem("Наступна сторінка");
        nextPage.setAccelerator(new KeyCodeCombination(KeyCode.PAGE_DOWN, KeyCombination.ALT_DOWN));
        nextPage.setOnAction(e -> navigatePage(1));
        MenuItem prevPage = new MenuItem("Попередня сторінка");
        prevPage.setAccelerator(new KeyCodeCombination(KeyCode.PAGE_UP, KeyCombination.ALT_DOWN));
        prevPage.setOnAction(e -> navigatePage(-1));

        navMenu.getItems().addAll(goToLine, goToPage, nextPage, prevPage,
                new SeparatorMenuItem(), nextBm, prevBm, toggleBm);


        Menu macroMenu = new Menu("⏺ Макроси");

        MenuItem startRec = mkItem("▶ Почати запис", "Ctrl+Shift+R", () -> {
            TextInputDialog dlg = new TextInputDialog("Макрос " + (macroService.getMacroNames().size() + 1));
            dlg.setTitle("Новий макрос");
            dlg.setHeaderText("Введіть назву макросу:");
            dlg.setContentText("Назва:");
            dlg.showAndWait().ifPresent(name -> {
                if (!name.isBlank()) {
                    macroService.startRecording(name);
                    statusBar.updateMacroRecording(true);
                }
            });
        });

        MenuItem stopRec = new MenuItem("⏹ Зупинити запис");
        stopRec.setOnAction(e -> {
            macroService.stopRecording();
            statusBar.updateMacroRecording(false);
        });

        MenuItem execMacro = new MenuItem("▶▶ Виконати макрос...");
        execMacro.setOnAction(e -> showMacroDialog());

        MenuItem manageMacros = new MenuItem("⚙ Керування макросами...");
        manageMacros.setOnAction(e -> showMacroManageDialog());

        macroMenu.getItems().addAll(startRec, stopRec, new SeparatorMenuItem(), execMacro, manageMacros);


        Menu encMenu = new Menu("🔠 Кодування");
        for (String enc : new String[]{"UTF-8","UTF-16","ISO-8859-1","Windows-1251","KOI8-U","ASCII"}) {
            MenuItem ei = new MenuItem(enc);
            ei.setOnAction(e -> {
                currentEncoding = enc;
                documentModel.setEncoding(enc);
                statusBar.updateEncoding(enc);
                dbService.saveSetting("encoding", enc);
            });
            encMenu.getItems().add(ei);
        }

        Menu helpMenu = new Menu("❓ Довідка");
        MenuItem shortcuts = new MenuItem("Гарячі клавіші");
        shortcuts.setOnAction(e -> showShortcuts());
        MenuItem about = new MenuItem("Про програму");
        about.setOnAction(e -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Про програму");
            a.setHeaderText("Text Editor Pro v1.0");
            a.setContentText("""
                Розширений текстовий редактор на JavaFX 21.
                
                Патерни проєктування:
                  • Command (Undo/Redo, Макроси)
                  • Strategy (Підсвічування, Кодування)
                  • Observer (StatusBar, Закладки)
                  • Template Method (Відкриття/Збереження)
                  • Flyweight (Стилі тексту)
                  • SOA (Сервісна архітектура)
                
                База даних: SQLite
                Бібліотека: RichTextFX 0.11.3
                """);
            a.showAndWait();
        });
        helpMenu.getItems().addAll(shortcuts, about);

        menuBar.getMenus().addAll(fileMenu, editMenu, viewMenu, navMenu, macroMenu, encMenu, helpMenu);
        return menuBar;
    }


    private ToolBar createToolBar() {
        ToolBar bar = new ToolBar();

        Button btnNew   = toolBtn("📄 Новий",   this::newFile,  "Створити новий файл (Ctrl+N)");
        Button btnOpen  = toolBtn("📂 Відкрити",this::openFile, "Відкрити файл (Ctrl+O)");
        Button btnSave  = toolBtn("💾 Зберегти",this::saveFile, "Зберегти (Ctrl+S)");
        Button btnUndo  = toolBtn("↩ Скасувати",() -> { commandHistory.undo(); syncCodeArea(); }, "Скасувати (Ctrl+Z)");
        Button btnRedo  = toolBtn("↪ Повторити",() -> { commandHistory.redo(); syncCodeArea(); }, "Повторити (Ctrl+Y)");
        Button btnFind  = toolBtn("🔍 Пошук",   () -> { findReplaceBar.setVisible(!findReplaceBar.isVisible()); if(findReplaceBar.isVisible())findReplaceBar.focusSearch(); }, "Пошук і заміна (Ctrl+F)");
        Button btnBm    = toolBtn("📌 Закладка", this::toggleBookmarkAtCaret, "Поставити/зняти закладку (Ctrl+F2)");


        Button btnTheme = toolBtn("🌙/☀ Тема",  () -> applyTheme(isDarkTheme ? "light" : "dark"), "Перемкнути тему");

        bar.getItems().addAll(btnNew, btnOpen, btnSave, new Separator(),
                btnUndo, btnRedo, new Separator(), btnFind, btnBm, new Separator(), btnTheme);
        return bar;
    }

    private Button toolBtn(String text, Runnable action, String tooltip) {
        Button b = new Button(text);
        b.setOnAction(e -> action.run());
        b.setTooltip(new Tooltip(tooltip));
        return b;
    }



    private MenuItem mkItem(String text, String shortcut, Runnable action) {
        MenuItem item = new MenuItem(text);
        if (shortcut != null) {
            try {
                item.setAccelerator(KeyCombination.valueOf(shortcut));
            } catch (Exception ignored) {}
        }
        item.setOnAction(e -> action.run());
        return item;
    }



    private void applyTheme(String theme) {
        isDarkTheme = theme.equals("dark");
        stage.getScene().getStylesheets().clear();
        String css = isDarkTheme ? "/styles/editor.css" : "/styles/light-theme.css";
        String url = getClass().getResource(css) != null
                ? getClass().getResource(css).toExternalForm() : null;
        if (url != null) stage.getScene().getStylesheets().add(url);
        dbService.saveSetting("theme", theme);
        codeArea.setStyle("-fx-font-size: " + currentFontSize + "px;");
    }

    private void setFontSize(int size) {
        currentFontSize = size;
        codeArea.setStyle("-fx-font-size: " + size + "px;");
        dbService.saveSetting("fontSize", String.valueOf(size));
    }

    private void zoom(double factor) {
        currentFontSize = Math.max(8, Math.min(48, currentFontSize * factor));
        codeArea.setStyle("-fx-font-size: " + currentFontSize + "px;");
    }



    private void showMacroDialog() {
        List<String> names = macroService.getMacroNames();
        if (names.isEmpty()) {
            showInfo("Немає макросів", "Спочатку запишіть макрос:\nМакроси → ▶ Почати запис");
            return;
        }
        ChoiceDialog<String> dlg = new ChoiceDialog<>(names.get(0), names);
        dlg.setTitle("Виконати макрос");
        dlg.setHeaderText("Оберіть макрос для виконання:");
        dlg.setContentText("Макрос:");
        dlg.showAndWait().ifPresent(name -> {
            macroService.executeMacro(name, commandHistory);
            syncCodeArea();
        });
    }

    private void showMacroManageDialog() {
        List<String> names = macroService.getMacroNames();
        if (names.isEmpty()) {
            showInfo("Немає макросів", "Спочатку запишіть макрос:\nМакроси → ▶ Почати запис");
            return;
        }

        Dialog<ButtonType> dlg = new Dialog<>();
        dlg.setTitle("Керування макросами");
        dlg.setHeaderText("Список макросів:");
        ListView<String> lv = new ListView<>();
        lv.getItems().addAll(names);
        lv.setPrefHeight(200);

        Button btnRun    = new Button("▶ Виконати");
        Button btnRename = new Button("✏ Перейменувати");
        Button btnDel    = new Button("🗑 Видалити");

        btnRun.setOnAction(e -> {
            String sel = lv.getSelectionModel().getSelectedItem();
            if (sel != null) { macroService.executeMacro(sel, commandHistory); syncCodeArea(); }
        });
        btnRename.setOnAction(e -> {
            String sel = lv.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            TextInputDialog ti = new TextInputDialog(sel);
            ti.setTitle("Перейменувати"); ti.setHeaderText(null); ti.setContentText("Нова назва:");
            ti.showAndWait().ifPresent(newName -> {
                if (!newName.isBlank() && !newName.equals(sel)) {
                    macroService.renameMacro(sel, newName);
                    lv.getItems().setAll(macroService.getMacroNames());
                }
            });
        });
        btnDel.setOnAction(e -> {
            String sel = lv.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Видалити макрос «" + sel + "»?", ButtonType.YES, ButtonType.NO);
            confirm.showAndWait().ifPresent(bt -> {
                if (bt == ButtonType.YES) {
                    macroService.deleteMacro(sel);
                    lv.getItems().setAll(macroService.getMacroNames());
                }
            });
        });

        HBox btnBox = new HBox(8, btnRun, btnRename, btnDel);
        VBox content = new VBox(8, lv, btnBox);
        content.setPadding(new Insets(10));
        dlg.getDialogPane().setContent(content);
        dlg.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dlg.showAndWait();
    }



    private void showShortcuts() {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Гарячі клавіші");
        a.setHeaderText("Список гарячих клавіш редактора");
        a.setContentText("""
            📁 Файл:
              Ctrl+N        — Новий файл
              Ctrl+O        — Відкрити файл
              Ctrl+S        — Зберегти
              Ctrl+Shift+S  — Зберегти як

            ✏ Правка:
              Ctrl+Z        — Скасувати
              Ctrl+Y        — Повторити
              Ctrl+X/C/V    — Вирізати/Копіювати/Вставити
              Ctrl+A        — Виділити все
              Ctrl+F        — Пошук і заміна

            🧭 Навігація:
              Ctrl+G        — Перейти до рядка
              Ctrl+Shift+G  — Перейти до сторінки (40 рядків)
              Alt+PageDown  — Наступна сторінка
              Alt+PageUp    — Попередня сторінка
              Ctrl+F2       — Поставити/зняти закладку
              F2            — Наступна закладка
              Shift+F2      — Попередня закладка

            ⏺ Макроси:
              Ctrl+Shift+R  — Почати запис макросу

            ✨ Редагування:
              Tab           — Розгорнути сніппет або відступ
              Ctrl+Space    — Автодоповнення
              Ctrl+=        — Збільшити шрифт
              Ctrl+-        — Зменшити шрифт
            """);
        a.showAndWait();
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
        int col  = codeArea.getCaretColumn();

        documentModel.notifyCursorMoved(line, col);
        statusBar.updatePage(line / PAGE_SIZE + 1, totalPages());
        String text = codeArea.getText();
        int words = text.trim().isEmpty() ? 0 : text.trim().split("\\s+").length;
        statusBar.updateCounts(words, text.length());
        statusBar.updateModified(documentModel.isModified());
    }



    private void toggleBookmarkAtCaret() {

        bookmarkService.toggleBookmark(documentModel, codeArea.getCurrentParagraph(), commandHistory);
        codeArea.requestFocus();
    }

    private int totalPages() {
        return Math.max(1, (codeArea.getParagraphs().size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }


    private void goToPage(int page) {
        int p = Math.max(0, Math.min(page, totalPages() - 1));
        int line = Math.min(p * PAGE_SIZE, codeArea.getParagraphs().size() - 1);
        jump(line);
        codeArea.requestFocus();
    }

    private void navigatePage(int delta) {
        goToPage(codeArea.getCurrentParagraph() / PAGE_SIZE + delta);
    }

    private void navigateBookmark(int direction) {
        List<Integer> lines = documentModel.getBookmarks().stream()
                .map(Bookmark::getLineNumber).sorted().collect(Collectors.toList());
        if (lines.isEmpty()) {
            showInfo("Немає закладок",
                    "Встановіть закладку на потрібному рядку\nза допомогою Ctrl+F2 або кнопки 📌 на тулбарі.");
            return;
        }
        int cur = codeArea.getCurrentParagraph();
        if (direction > 0) {
            for (int ln : lines) if (ln > cur) { jump(ln); return; }
            jump(lines.get(0));
        } else {
            for (int i = lines.size() - 1; i >= 0; i--)
                if (lines.get(i) < cur) { jump(lines.get(i)); return; }
            jump(lines.get(lines.size() - 1));
        }
    }

    private void jump(int line) {
        codeArea.moveTo(line, 0);
        codeArea.requestFollowCaret();
    }



    private void newFile() {

        if (documentModel.isModified() && !codeArea.getText().isEmpty()) {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                    "Зберегти поточний файл перед створенням нового?",
                    ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);
            a.setTitle("Незбережені зміни");
            a.setHeaderText(null);
            Optional<ButtonType> r = a.showAndWait();
            if (r.isEmpty() || r.get() == ButtonType.CANCEL) return;
            if (r.get() == ButtonType.YES) saveFile();
        }


        ChoiceDialog<String> typeDlg = new ChoiceDialog<>("Java (.java)", List.of(
                "Java (.java)", "Текстовий (.txt)", "Markdown (.md)", "Без назви"));
        typeDlg.setTitle("Новий файл");
        typeDlg.setHeaderText("Оберіть тип нового файлу:");
        typeDlg.setContentText("Тип файлу:");
        typeDlg.showAndWait().ifPresent(type -> {
            String template = switch (type) {
                case "Java (.java)" -> """
                        public class Main {
                            public static void main(String[] args) {
                                // TODO: ваш код
                            }
                        }
                        """;
                case "Markdown (.md)"  -> "# Заголовок\n\nТекст...\n";
                default -> "";
            };
            String ext = switch (type) {
                case "Java (.java)"  -> ".java";
                case "Markdown (.md)"-> ".md";
                case "Текстовий (.txt)"-> ".txt";
                default -> "";
            };
            currentFileName = "Без назви" + ext;
            isProgrammaticChange = true;
            codeArea.replaceText(template);
            isProgrammaticChange = false;
            documentModel.setText(template);
            documentModel.setFilePath(null);
            documentModel.setModified(false);
            commandHistory.clear();
            stage.setTitle("Text Editor Pro — " + currentFileName);
            statusBar.updateLanguage(syntaxService.getStrategyForFile(currentFileName).getLanguageName());
            applyHighlighting();
            updateStatusBar();
        });
    }

    private void openFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Відкрити файл");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Усі файли", "*.*"),
                new FileChooser.ExtensionFilter("Java файли", "*.java"),
                new FileChooser.ExtensionFilter("Markdown", "*.md"),
                new FileChooser.ExtensionFilter("Текстові", "*.txt"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        try {
            Document doc = fileService.openFile(file.getAbsolutePath());
            isProgrammaticChange = true;
            codeArea.replaceText(doc.getText());
            isProgrammaticChange = false;
            documentModel.setText(doc.getText());
            documentModel.setFilePath(doc.getFilePath());
            documentModel.setEncoding(doc.getEncoding());
            documentModel.setFileName(file.getName());
            currentFileName   = file.getName();
            currentEncoding   = doc.getEncoding();
            commandHistory.clear();
            statusBar.updateEncoding(currentEncoding);
            statusBar.updateLanguage(syntaxService.getStrategyForFile(currentFileName).getLanguageName());
            stage.setTitle("Text Editor Pro — " + currentFileName);
            applyHighlighting();
            updateStatusBar();
        } catch (Exception ex) {
            showError("Помилка відкриття файлу", ex.getMessage());
        }
    }

    private void saveFile() {
        if (documentModel.getFilePath() != null) {
            try {
                documentModel.setText(codeArea.getText());
                fileService.saveFile(documentModel);
                stage.setTitle("Text Editor Pro — " + currentFileName);
            } catch (Exception ex) {
                showError("Помилка збереження", ex.getMessage());
            }
        } else {
            saveAsFile();
        }
    }

    private void saveAsFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Зберегти як");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Усі файли", "*.*"),
                new FileChooser.ExtensionFilter("Java файли", "*.java"),
                new FileChooser.ExtensionFilter("Markdown", "*.md"),
                new FileChooser.ExtensionFilter("Текстові", "*.txt"));
        if (!currentFileName.equals("Без назви")) chooser.setInitialFileName(currentFileName);
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        try {
            documentModel.setText(codeArea.getText());
            fileService.saveFile(documentModel, file.getAbsolutePath(), currentEncoding);
            currentFileName = file.getName();
            documentModel.setFileName(currentFileName);
            stage.setTitle("Text Editor Pro — " + currentFileName);
            statusBar.updateLanguage(syntaxService.getStrategyForFile(currentFileName).getLanguageName());
            applyHighlighting();
        } catch (Exception ex) {
            showError("Помилка збереження", ex.getMessage());
        }
    }

    private boolean confirmExit() {
        if (documentModel.isModified()) {
            Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                    "Файл не збережено. Все одно вийти?", ButtonType.YES, ButtonType.NO);
            a.setTitle("Вихід"); a.setHeaderText(null);
            return a.showAndWait().map(b -> b == ButtonType.YES).orElse(false);
        }
        return true;
    }



    private void setupDragAndDrop() {
        codeArea.setOnDragOver(e -> {
            if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        codeArea.setOnDragDropped(e -> {
            Dragboard db = e.getDragboard();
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
                    applyHighlighting(); updateStatusBar();
                } catch (Exception ex) { showError("Помилка відкриття", ex.getMessage()); }
                e.setDropCompleted(true);
            } else { e.setDropCompleted(false); }
            e.consume();
        });
    }



    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg); a.setTitle(title); a.setHeaderText(null); a.showAndWait();
    }

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg); a.setTitle(title); a.setHeaderText(null); a.showAndWait();
    }



    @Override public void onTextChanged(DocumentEvent event) {}
    @Override public void onCursorMoved(int line, int column) {}
    @Override public void onBookmarkChanged(DocumentEvent event) {}
    @Override public void onDocumentLoaded(DocumentEvent event) {}

    @Override
    public void onModifiedStateChanged(boolean modified) {
        String title = "Text Editor Pro — " + currentFileName;
        if (modified) title += " *";
        stage.setTitle(title);
    }
}
