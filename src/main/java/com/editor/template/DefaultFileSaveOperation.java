package com.editor.template;

import com.editor.model.Document;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Concrete implementation of FileSaveOperation.
 */
public class DefaultFileSaveOperation extends FileSaveOperation {

    @Override
    protected void validateForSave(Document document, String filePath) throws Exception {
        if (document == null) {
            throw new IllegalArgumentException("Document cannot be null");
        }
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("File path cannot be null or empty");
        }
    }

    @Override
    protected byte[] encodeContent(String content, String encoding) throws Exception {
        String safeContent = content != null ? content : "";
        String safeEncoding = encoding != null && !encoding.isEmpty() ? encoding : "UTF-8";
        return safeContent.getBytes(Charset.forName(safeEncoding));
    }

    @Override
    protected void writeBytes(String filePath, byte[] data) throws Exception {
        Path path = Paths.get(filePath);
        Files.write(path, data);
    }

    @Override
    protected void updateModel(Document document, String filePath) {
        document.setModified(false);
        document.setFilePath(filePath);
    }
}
