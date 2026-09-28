package com.editor.service;

import com.editor.strategy.SyntaxHighlightStrategy;
import com.editor.strategy.JavaSyntaxStrategy;
import com.editor.strategy.MarkdownSyntaxStrategy;
import com.editor.strategy.PlainTextStrategy;
import org.fxmisc.richtext.model.StyleSpans;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class SyntaxService {

    private final Map<String, SyntaxHighlightStrategy> strategies;

    public SyntaxService() {
        this.strategies = new HashMap<>();
        registerStrategy(new JavaSyntaxStrategy());
        registerStrategy(new MarkdownSyntaxStrategy());
        registerStrategy(new PlainTextStrategy());
    }


    public void registerStrategy(SyntaxHighlightStrategy strategy) {
        if (strategy != null) {
            strategies.put(strategy.getLanguageName(), strategy);
        }
    }


    public SyntaxHighlightStrategy getStrategyForFile(String fileName) {
        if (fileName == null) {
            return getStrategyByName("Plain Text");
        }
        String lowerName = fileName.toLowerCase();
        for (SyntaxHighlightStrategy strategy : strategies.values()) {
            for (String ext : strategy.getFileExtensions()) {
                if (lowerName.endsWith(ext)) {
                    return strategy;
                }
            }
        }
        return getStrategyByName("Plain Text");
    }


    public SyntaxHighlightStrategy getStrategyByName(String languageName) {
        return strategies.get(languageName);
    }


    public List<String> getAvailableLanguages() {
        return new ArrayList<>(strategies.keySet());
    }


    public StyleSpans<Collection<String>> highlight(String text, String fileName) {
        SyntaxHighlightStrategy strategy = getStrategyForFile(fileName);
        if (strategy != null) {
            return strategy.computeHighlighting(text);
        }
        return null;
    }
}
