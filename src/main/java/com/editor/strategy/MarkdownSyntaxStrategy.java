package com.editor.strategy;

import com.editor.flyweight.StyleFactory;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import java.util.Collection;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class MarkdownSyntaxStrategy implements SyntaxHighlightStrategy {

    private static final String HEADING_PATTERN = "(?m)^#{1,6}\\s+.*$";
    private static final String BOLD_PATTERN = "(\\*\\*|__)(.*?)\\1";
    private static final String ITALIC_PATTERN = "(\\*|_)(.*?)\\1";
    private static final String CODE_PATTERN = "(`[^`]*`)|(```(.|\\R)*?```)";
    private static final String LINK_PATTERN = "\\[[^\\]]*\\]\\([^\\)]*\\)";
    private static final String IMAGE_PATTERN = "!\\[[^\\]]*\\]\\([^\\)]*\\)";
    private static final String LIST_PATTERN = "(?m)^\\s*([-*]|\\d+\\.)\\s+";
    private static final String BLOCKQUOTE_PATTERN = "(?m)^>.*$";
    private static final String HR_PATTERN = "(?m)^(-{3,}|\\*{3,})$";

    private static final Pattern PATTERN = Pattern.compile(
            "(?<HEADING>" + HEADING_PATTERN + ")"
            + "|(?<BOLD>" + BOLD_PATTERN + ")"
            + "|(?<ITALIC>" + ITALIC_PATTERN + ")"
            + "|(?<CODE>" + CODE_PATTERN + ")"
            + "|(?<IMAGE>" + IMAGE_PATTERN + ")"
            + "|(?<LINK>" + LINK_PATTERN + ")"
            + "|(?<LIST>" + LIST_PATTERN + ")"
            + "|(?<BLOCKQUOTE>" + BLOCKQUOTE_PATTERN + ")"
            + "|(?<HR>" + HR_PATTERN + ")"
    );

    @Override
    public StyleSpans<Collection<String>> computeHighlighting(String text) {
        Matcher matcher = PATTERN.matcher(text);
        int lastKwEnd = 0;
        StyleSpansBuilder<Collection<String>> spansBuilder = new StyleSpansBuilder<>();
        
        while (matcher.find()) {
            String styleClass =
                    matcher.group("HEADING") != null ? "md-heading" :
                    matcher.group("BOLD") != null ? "md-bold" :
                    matcher.group("ITALIC") != null ? "md-italic" :
                    matcher.group("CODE") != null ? "md-code" :
                    matcher.group("IMAGE") != null ? "md-image" :
                    matcher.group("LINK") != null ? "md-link" :
                    matcher.group("LIST") != null ? "md-list" :
                    matcher.group("BLOCKQUOTE") != null ? "md-blockquote" :
                    matcher.group("HR") != null ? "md-hr" :
                    null; /* never happens */

            if (styleClass != null) {
                spansBuilder.add(Collections.emptyList(), matcher.start() - lastKwEnd);
                // Flyweight: спільний TextStyle з кешу StyleFactory
                String css = StyleFactory.INSTANCE.getStyle(styleClass).getCssClass();
                spansBuilder.add(Collections.singleton(css), matcher.end() - matcher.start());
                lastKwEnd = matcher.end();
            }
        }
        spansBuilder.add(Collections.emptyList(), text.length() - lastKwEnd);
        return spansBuilder.create();
    }

    @Override
    public String getLanguageName() {
        return "Markdown";
    }

    @Override
    public String[] getFileExtensions() {
        return new String[]{".md", ".markdown"};
    }
}
