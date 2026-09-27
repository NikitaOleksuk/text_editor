package com.editor.flyweight;

import java.util.Objects;

/**
 * Flyweight object representing a shared text style.
 * Immutable to ensure safe sharing across the editor.
 */
public final class TextStyle {
    private final String cssClass;
    private final String color;
    private final boolean bold;
    private final boolean italic;
    private final String fontFamily;

    // Package-private constructor - only StyleFactory creates these
    TextStyle(String cssClass, String color, boolean bold, boolean italic, String fontFamily) {
        this.cssClass = cssClass;
        this.color = color;
        this.bold = bold;
        this.italic = italic;
        this.fontFamily = fontFamily;
    }

    public String getCssClass() {
        return cssClass;
    }

    public String getColor() {
        return color;
    }

    public boolean isBold() {
        return bold;
    }

    public boolean isItalic() {
        return italic;
    }

    public String getFontFamily() {
        return fontFamily;
    }

    public String toCssStyle() {
        StringBuilder sb = new StringBuilder();
        if (color != null && !color.isEmpty()) {
            sb.append("-fx-fill: ").append(color).append("; ");
        }
        if (bold) {
            sb.append("-fx-font-weight: bold; ");
        }
        if (italic) {
            sb.append("-fx-font-style: italic; ");
        }
        if (fontFamily != null && !fontFamily.isEmpty()) {
            sb.append("-fx-font-family: '").append(fontFamily).append("'; ");
        }
        return sb.toString().trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TextStyle textStyle = (TextStyle) o;
        return bold == textStyle.bold &&
                italic == textStyle.italic &&
                Objects.equals(cssClass, textStyle.cssClass) &&
                Objects.equals(color, textStyle.color) &&
                Objects.equals(fontFamily, textStyle.fontFamily);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cssClass, color, bold, italic, fontFamily);
    }

    @Override
    public String toString() {
        return "TextStyle{" +
                "cssClass='" + cssClass + '\'' +
                ", color='" + color + '\'' +
                ", bold=" + bold +
                ", italic=" + italic +
                ", fontFamily='" + fontFamily + '\'' +
                '}';
    }
}
