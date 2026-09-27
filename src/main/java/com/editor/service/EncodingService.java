package com.editor.service;

import com.editor.strategy.EncodingDetectionStrategy;
import com.editor.strategy.BomDetectionStrategy;
import com.editor.strategy.UniversalChardetStrategy;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Сервіс для роботи з кодуваннями.
 * Визначає кодування тексту, перекодовує дані.
 */
public class EncodingService {

    private final List<EncodingDetectionStrategy> strategies;

    public EncodingService() {
        this.strategies = new ArrayList<>();
        // Priority sorted by insertion order
        this.strategies.add(new BomDetectionStrategy()); // Priority 1
        this.strategies.add(new UniversalChardetStrategy()); // Priority 10
    }

    /**
     * Визначає кодування масиву байтів.
     * @param data байти файлу
     * @return визначене кодування або "UTF-8" за замовчуванням
     */
    public String detectEncoding(byte[] data) {
        for (EncodingDetectionStrategy strategy : strategies) {
            String encoding = strategy.detectEncoding(data);
            if (encoding != null) {
                return encoding;
            }
        }
        return "UTF-8";
    }

    /**
     * Повертає список підтримуваних кодувань.
     * @return список кодувань
     */
    public List<String> getSupportedEncodings() {
        return Arrays.asList("UTF-8", "UTF-16", "UTF-16BE", "UTF-16LE", "ISO-8859-1", "Windows-1251", "KOI8-R", "KOI8-U", "ASCII");
    }

    /**
     * Кодує текст у байти з використанням вказаного кодування.
     * @param text текст
     * @param encoding кодування
     * @return масив байтів
     */
    public byte[] encode(String text, String encoding) {
        return text.getBytes(Charset.forName(encoding));
    }

    /**
     * Декодує байти у текст з використанням вказаного кодування.
     * @param data масив байтів
     * @param encoding кодування
     * @return декодований текст
     */
    public String decode(byte[] data, String encoding) {
        return new String(data, Charset.forName(encoding));
    }
}
