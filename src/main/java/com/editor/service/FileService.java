package com.editor.service;

import com.editor.model.Document;
import com.editor.template.DefaultFileOpenOperation;
import com.editor.template.DefaultFileSaveOperation;

/**
 * Сервіс для роботи з файлами (FileService).
 * Відповідає за відкриття, збереження та створення нових документів.
 */
public class FileService {
    
    private final EncodingService encodingService;
    
    public FileService(EncodingService encodingService) {
        this.encodingService = encodingService;
    }

    /**
     * Відкриває файл за вказаним шляхом, використовуючи Template Method.
     * @param path шлях до файлу
     * @return об'єкт Document
     */
    public Document openFile(String path) throws Exception {
        DefaultFileOpenOperation openOperation = new DefaultFileOpenOperation(encodingService);
        return openOperation.openFile(path);
    }

    /**
     * Зберігає документ за вказаним шляхом із заданим кодуванням.
     */
    public void saveFile(Document doc, String path, String encoding) throws Exception {
        DefaultFileSaveOperation saveOperation = new DefaultFileSaveOperation();
        saveOperation.saveFile(doc, path, encoding);
    }

    /**
     * Зберігає документ за поточним шляхом і з поточним кодуванням.
     */
    public void saveFile(Document doc) throws Exception {
        if (doc.getFilePath() == null || doc.getEncoding() == null) {
            throw new IllegalArgumentException("Document must have a file path and encoding set for quick save.");
        }
        saveFile(doc, doc.getFilePath(), doc.getEncoding());
    }

    /**
     * Створює новий порожній документ.
     */
    public Document createNewDocument() {
        return new Document();
    }
}
