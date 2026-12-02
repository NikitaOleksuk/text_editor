package com.editor.syntax;

import org.fxmisc.richtext.model.StyleSpans;
import java.util.Collection;


public interface SyntaxHighlightStrategy {
    StyleSpans<Collection<String>> computeHighlighting(String text);
    String getLanguageName();
    String[] getFileExtensions();
}
