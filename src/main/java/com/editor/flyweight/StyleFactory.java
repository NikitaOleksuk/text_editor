package com.editor.flyweight;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Flyweight factory for managing and caching TextStyle instances.
 */
public enum StyleFactory {
    INSTANCE;

    private final Map<String, TextStyle> styleCache = new ConcurrentHashMap<>();

    private String generateKey(String cssClass, String color, boolean bold, boolean italic, String fontFamily) {
        return String.format("%s|%s|%b|%b|%s", cssClass, color, bold, italic, fontFamily);
    }

    public TextStyle getStyle(String cssClass, String color, boolean bold, boolean italic, String fontFamily) {
        String key = generateKey(cssClass, color, bold, italic, fontFamily);
        return styleCache.computeIfAbsent(key, k -> new TextStyle(cssClass, color, bold, italic, fontFamily));
    }

    public TextStyle getStyle(String cssClass) {
        switch (cssClass) {
            case "keyword":
                return getStyle("keyword", "#CC7832", true, false, null);
            case "string":
                return getStyle("string", "#6A8759", false, false, null);
            case "comment":
                return getStyle("comment", "#808080", false, true, null);
            case "annotation":
                return getStyle("annotation", "#BBB529", false, false, null);
            case "number":
                return getStyle("number", "#6897BB", false, false, null);
            case "type":
                return getStyle("type", "#A9B7C6", false, false, null);
            case "method":
                return getStyle("method", "#FFC66D", false, false, null);
            case "md-heading":
                return getStyle("md-heading", "#FFC66D", true, false, null);
            case "md-bold":
                return getStyle("md-bold", "#A9B7C6", true, false, null);
            case "md-italic":
                return getStyle("md-italic", "#A9B7C6", false, true, null);
            case "md-code":
                return getStyle("md-code", "#6A8759", false, false, null);
            case "md-link":
                return getStyle("md-link", "#6897BB", false, false, null);
            default:
                return getStyle(cssClass, "#A9B7C6", false, false, null); // Default generic style
        }
    }

    public int getCacheSize() {
        return styleCache.size();
    }

    public void clearCache() {
        styleCache.clear();
    }
}
