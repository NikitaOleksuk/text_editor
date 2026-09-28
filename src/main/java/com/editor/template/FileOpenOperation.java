package com.editor.template;

import com.editor.model.Document;


public abstract class FileOpenOperation {


    public final Document openFile(String filePath) throws Exception {
        validate(filePath);
        byte[] rawBytes = readBytes(filePath);
        String encoding = detectEncoding(rawBytes);
        String content = decode(rawBytes, encoding);
        return initializeModel(filePath, content, encoding);
    }

    protected abstract void validate(String filePath) throws Exception;
    protected abstract byte[] readBytes(String filePath) throws Exception;
    protected abstract String detectEncoding(byte[] data);
    protected abstract String decode(byte[] data, String encoding) throws Exception;
    protected abstract Document initializeModel(String filePath, String content, String encoding);
}
