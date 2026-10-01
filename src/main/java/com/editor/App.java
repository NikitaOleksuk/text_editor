package com.editor;

import com.editor.command.CommandHistory;
import com.editor.db.DatabaseService;
import com.editor.model.Document;
import com.editor.service.EncodingService;
import com.editor.service.FileService;
import com.editor.service.MacroService;
import com.editor.service.SnippetService;
import com.editor.service.SyntaxService;
import com.editor.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private DatabaseService dbService;

    @Override
    public void start(Stage primaryStage) {
        // ─── Ініціалізація сервісів (SOA) ────────────────────────────────────
        dbService = new DatabaseService();

        Document document          = new Document();
        CommandHistory history     = new CommandHistory();
        EncodingService encoding   = new EncodingService();
        FileService fileService    = new FileService(encoding);
        SyntaxService syntaxService = new SyntaxService();
        SnippetService snippets    = new SnippetService();
        MacroService macros        = new MacroService(dbService, document);

        // ─── Головне вікно ───────────────────────────────────────────────────
        MainView mainView = new MainView(
                primaryStage, document, history,
                fileService, syntaxService, snippets, macros,
                dbService);

        Scene scene = new Scene(mainView, 1280, 820);

        // ─── Тема (завантажуємо збережену з БД) ──────────────────────────────
        String savedTheme = dbService.loadSetting("theme", "dark");
        String cssFile = savedTheme.equals("light") ? "/styles/light-theme.css" : "/styles/editor.css";
        var cssUrl = getClass().getResource(cssFile);
        if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());

        // ─── Розмір шрифту ────────────────────────────────────────────────────
        String savedFont = dbService.loadSetting("fontSize", "14");
        try {
            double fs = Double.parseDouble(savedFont);
            mainView.lookup(".code-area");   // підказка JVM — нічого не ламає
            // Шрифт застосовується через mainView після показу сцени
        } catch (NumberFormatException ignored) {}

        primaryStage.setTitle("Text Editor Pro");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(500);
        primaryStage.show();
    }

    @Override
    public void stop() {
        // Закриваємо з'єднання з БД при виході
        if (dbService != null) dbService.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
