package com.editor.strategy;

/**
 * Encoding detection using Byte Order Mark (BOM).
 *
 * Визначення кодування за допомогою маркера послідовності байтів (BOM).
 */
public class BomDetectionStrategy implements EncodingDetectionStrategy {

    @Override
    public String detectEncoding(byte[] data) {
        if (data == null || data.length < 2) {
            return null;
        }

        if (data.length >= 4) {
            if (data[0] == (byte) 0x00 && data[1] == (byte) 0x00 &&
                data[2] == (byte) 0xFE && data[3] == (byte) 0xFF) {
                return "UTF-32BE";
            }
            if (data[0] == (byte) 0xFF && data[1] == (byte) 0xFE &&
                data[2] == (byte) 0x00 && data[3] == (byte) 0x00) {
                return "UTF-32LE";
            }
        }

        if (data.length >= 3) {
            if (data[0] == (byte) 0xEF && data[1] == (byte) 0xBB && data[2] == (byte) 0xBF) {
                return "UTF-8";
            }
        }

        if (data[0] == (byte) 0xFE && data[1] == (byte) 0xFF) {
            return "UTF-16BE";
        }
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xFE) {
            return "UTF-16LE";
        }

        return null;
    }

    @Override
    public String getStrategyName() {
        return "BOM Detection";
    }

    @Override
    public int getPriority() {
        return 1;
    }
}
