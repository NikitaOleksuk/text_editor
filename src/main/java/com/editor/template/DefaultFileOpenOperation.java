package com.editor.template;

import com.editor.model.Document;
import com.editor.service.EncodingService;

import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Concrete implementation of FileOpenOperation.
 */
public class DefaultFileOpenOperation extends FileOpenOperation {

    private final EncodingService encodingService;

    public DefaultFileOpenOperation(EncodingService encodingService) {
        this.encodingService = encodingService;
    }

    @Override
    protected void validate(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IllegalArgumentException("File does not exist: " + filePath);
        }
        if (!file.canRead()) {
            throw new IllegalArgumentException("File is not readable: " + filePath);
        }
        if (file.isDirectory()) {
            throw new IllegalArgumentException("Path is a directory: " + filePath);
        }
    }

    @Override
    protected byte[] readBytes(String filePath) throws Exception {
        Path path = Paths.get(filePath);
        return Files.readAllBytes(path);
    }

    @Override
    protected String detectEncoding(byte[] data) {
        if (encodingService != null) {
            return encodingService.detectEncoding(data);
        }
        return "UTF-8"; // Fallback encoding
    }

    @Override
    protected String decode(byte[] data, String encoding) throws Exception {
        return new String(data, Charset.forName(encoding));
    }

    @Override
    protected Document initializeModel(String filePath, String content, String encoding) {
        Document document = new Document();
        document.setFilePath(filePath);
        document.setText(content);
        document.setEncoding(encoding);
        document.setModified(false);
        return document;
    }
}
