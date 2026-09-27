package com.editor.template;

import com.editor.model.Document;

/**
 * Template Method pattern: abstract pipeline for saving files.
 */
public abstract class FileSaveOperation {

    // Template method - final, defines the algorithm skeleton
    public final void saveFile(Document document, String filePath, String encoding) throws Exception {
        validateForSave(document, filePath);
        byte[] data = encodeContent(document.getText(), encoding);
        writeBytes(filePath, data);
        updateModel(document, filePath);
    }

    protected abstract void validateForSave(Document document, String filePath) throws Exception;
    protected abstract byte[] encodeContent(String content, String encoding) throws Exception;
    protected abstract void writeBytes(String filePath, byte[] data) throws Exception;
    protected abstract void updateModel(Document document, String filePath);
}
