package com.editor.model;

import java.util.Objects;

/**
 * Represents a bookmark in the document.
 * 
 * Представляє закладку в документі.
 */
public class Bookmark implements Comparable<Bookmark> {
    private final int lineNumber;
    private final String label;
    private final long timestamp;

    public Bookmark(int lineNumber, String label, long timestamp) {
        this.lineNumber = lineNumber;
        this.label = label;
        this.timestamp = timestamp;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getLabel() {
        return label;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public int compareTo(Bookmark o) {
        return Integer.compare(this.lineNumber, o.lineNumber);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Bookmark bookmark = (Bookmark) o;
        return lineNumber == bookmark.lineNumber;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lineNumber);
    }
}
