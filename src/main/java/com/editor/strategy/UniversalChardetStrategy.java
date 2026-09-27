package com.editor.strategy;

import org.mozilla.universalchardet.UniversalDetector;

/**
 * Encoding detection using UniversalChardet library.
 *
 * Визначення кодування за допомогою бібліотеки UniversalChardet.
 */
public class UniversalChardetStrategy implements EncodingDetectionStrategy {

    @Override
    public String detectEncoding(byte[] data) {
        UniversalDetector detector = new UniversalDetector(null);
        detector.handleData(data, 0, data.length);
        detector.dataEnd();
        String encoding = detector.getDetectedCharset();
        detector.reset();
        return encoding;
    }

    @Override
    public String getStrategyName() {
        return "UniversalChardet";
    }

    @Override
    public int getPriority() {
        return 10;
    }
}
