package io.github.yaforster.trails.adapter.localwebdriver.internal.document;

import org.apache.pdfbox.text.TextPosition;

record PositionedCharacter(char value, TextPosition position) {
}
