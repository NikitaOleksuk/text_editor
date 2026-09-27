package com.editor;

import com.editor.command.CommandHistory;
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

/**
 * Головний клас програми Text Editor Pro.
 */
public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        // Ініціалізація сервісів (SOA)
        Document document = new Document();
        CommandHistory commandHistory = new CommandHistory();
        EncodingService encodingService = new EncodingService();
        FileService fileService = new FileService(encodingService);
        SyntaxService syntaxService = new SyntaxService();
        SnippetService snippetService = new SnippetService();
        MacroService macroService = new MacroService();

        // Створення головного вигляду
        MainView mainView = new MainView(
                primaryStage,
                document,
                commandHistory,
                fileService,
                syntaxService,
                snippetService,
                macroService
        );

        Scene scene = new Scene(mainView, 1200, 800);
        
        // Завантаження таблиці стилів
        String css = getClass().getResource("/styles/editor.css") != null 
                ? getClass().getResource("/styles/editor.css").toExternalForm() 
                : null;
        if (css != null) {
            scene.getStylesheets().add(css);
        }

        primaryStage.setTitle("Text Editor Pro");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
