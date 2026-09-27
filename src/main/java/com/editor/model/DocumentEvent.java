package com.editor.model;

/**
 * Represents an event that occurred in the document.
 * Includes information about the type of change, offset, length, and text involved.
 * 
 * Представляє подію, що відбулася в документі.
 * Включає інформацію про тип зміни, зміщення, довжину та залучений текст.
 */
public class DocumentEvent {

    public enum EventType {
        TEXT_INSERT,
        TEXT_DELETE,
        TEXT_REPLACE,
        BOOKMARK_ADDED,
        BOOKMARK_REMOVED,
        DOCUMENT_LOADED,
        STYLE_CHANGED
    }

    private final EventType type;
    private final int offset;
    private final int length;
    private final String text;
    private final String oldText;

    private DocumentEvent(Builder builder) {
        this.type = builder.type;
        this.offset = builder.offset;
        this.length = builder.length;
        this.text = builder.text;
        this.oldText = builder.oldText;
    }

    public EventType getType() {
        return type;
    }

    public int getOffset() {
        return offset;
    }

    public int getLength() {
        return length;
    }

    public String getText() {
        return text;
    }

    public String getOldText() {
        return oldText;
    }

    public static class Builder {
        private EventType type;
        private int offset;
        private int length;
        private String text;
        private String oldText;

        public Builder(EventType type) {
            this.type = type;
        }

        public Builder offset(int offset) {
            this.offset = offset;
            return this;
        }

        public Builder length(int length) {
            this.length = length;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder oldText(String oldText) {
            this.oldText = oldText;
            return this;
        }

        public DocumentEvent build() {
            return new DocumentEvent(this);
        }
    }
}
