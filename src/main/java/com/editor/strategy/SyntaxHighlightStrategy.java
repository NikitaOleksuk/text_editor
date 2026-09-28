package com.editor.strategy;

import org.fxmisc.richtext.model.StyleSpans;
import java.util.Collection;


public interface SyntaxHighlightStrategy {
    StyleSpans<Collection<String>> computeHighlighting(String text);
    String getLanguageName();
    String[] getFileExtensions();
}
