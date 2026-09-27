package com.editor.strategy;

import org.fxmisc.richtext.model.StyleSpans;
import java.util.Collection;

/**
 * Strategy interface for syntax highlighting.
 * Different implementations handle different languages.
 *
 * Стратегія для підсвічування синтаксису.
 * Різні реалізації обробляють різні мови програмування.
 */
public interface SyntaxHighlightStrategy {
    StyleSpans<Collection<String>> computeHighlighting(String text);
    String getLanguageName();
    String[] getFileExtensions();
}
