package com.editor.strategy;

import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import java.util.Collection;
import java.util.Collections;

/**
 * Strategy for plain text without highlighting.
 *
 * Стратегія для звичайного тексту без підсвічування.
 */
public class PlainTextStrategy implements SyntaxHighlightStrategy {

    @Override
    public StyleSpans<Collection<String>> computeHighlighting(String text) {
        StyleSpansBuilder<Collection<String>> spansBuilder = new StyleSpansBuilder<>();
        spansBuilder.add(Collections.emptyList(), text.length());
        return spansBuilder.create();
    }

    @Override
    public String getLanguageName() {
        return "Plain Text";
    }

    @Override
    public String[] getFileExtensions() {
        return new String[]{".txt", ".log", ".cfg", ".ini", ".properties"};
    }
}
