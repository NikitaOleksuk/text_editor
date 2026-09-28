package com.editor.service;

import com.editor.strategy.EncodingDetectionStrategy;
import com.editor.strategy.BomDetectionStrategy;
import com.editor.strategy.UniversalChardetStrategy;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class EncodingService {

    private final List<EncodingDetectionStrategy> strategies;

    public EncodingService() {
        this.strategies = new ArrayList<>();

        this.strategies.add(new BomDetectionStrategy()); // Priority 1
        this.strategies.add(new UniversalChardetStrategy()); // Priority 10
    }


    public String detectEncoding(byte[] data) {
        for (EncodingDetectionStrategy strategy : strategies) {
            String encoding = strategy.detectEncoding(data);
            if (encoding != null) {
                return encoding;
            }
        }
        return "UTF-8";
    }


    public List<String> getSupportedEncodings() {
        return Arrays.asList("UTF-8", "UTF-16", "UTF-16BE", "UTF-16LE", "ISO-8859-1", "Windows-1251", "KOI8-R", "KOI8-U", "ASCII");
    }


    public byte[] encode(String text, String encoding) {
        return text.getBytes(Charset.forName(encoding));
    }


    public String decode(byte[] data, String encoding) {
        return new String(data, Charset.forName(encoding));
    }
}
