package com.editor.service;

import com.editor.model.Document;
import com.editor.template.DefaultFileOpenOperation;
import com.editor.template.DefaultFileSaveOperation;


public class FileService {
    
    private final EncodingService encodingService;
    
    public FileService(EncodingService encodingService) {
        this.encodingService = encodingService;
    }


    public Document openFile(String path) throws Exception {
        DefaultFileOpenOperation openOperation = new DefaultFileOpenOperation(encodingService);
        return openOperation.openFile(path);
    }


    public void saveFile(Document doc, String path, String encoding) throws Exception {
        DefaultFileSaveOperation saveOperation = new DefaultFileSaveOperation();
        saveOperation.saveFile(doc, path, encoding);
    }


    public void saveFile(Document doc) throws Exception {
        if (doc.getFilePath() == null || doc.getEncoding() == null) {
            throw new IllegalArgumentException("Document must have a file path and encoding set for quick save.");
        }
        saveFile(doc, doc.getFilePath(), doc.getEncoding());
    }


    public Document createNewDocument() {
        return new Document();
    }
}
