package com.editor.strategy;

/**
 * Strategy for detecting text file encoding.
 * 
 * Стратегія для визначення кодування текстових файлів.
 */
public interface EncodingDetectionStrategy {
    String detectEncoding(byte[] data);
    String getStrategyName();
    int getPriority(); // lower = higher priority
}
