package com.editor.encoding;


public interface EncodingDetectionStrategy {
    String detectEncoding(byte[] data);
    String getStrategyName();
    int getPriority(); // lower = higher priority
}
