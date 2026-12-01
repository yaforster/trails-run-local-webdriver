package io.github.yaforster.trails.adapter.localwebdriver.internal.document;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

/** Locates the first matching page and the top edge of its matching text. */
final class PdfTextMatchLocator extends PDFTextStripper {

    private final String expectedText;
    private final boolean caseSensitive;
    private final Map<Integer, List<TextPosition>> positionsByPage = new LinkedHashMap<>();

    PdfTextMatchLocator(String expectedText, boolean caseSensitive) throws IOException {
        this.expectedText = expectedText;
        this.caseSensitive = caseSensitive;
        setSortByPosition(true);
    }

    Optional<TextMatch> findFirstMatch(PDDocument document) throws IOException {
        // Asking PDFBox for text triggers writeString, which also supplies the positions
        // needed to scroll the later image to the matching words.
        getText(document);
        if (expectedText == null || expectedText.isBlank()) {
            return Optional.empty();
        }
        String searchText = normalizeSearchText();
        for (Map.Entry<Integer, List<TextPosition>> page : positionsByPage.entrySet()) {
            Optional<TextMatch> match = findOnPage(page.getKey(), page.getValue(), searchText);
            if (match.isPresent()) {
                return match;
            }
        }
        return Optional.empty();
    }

    @Override
    protected void writeString(String text, List<TextPosition> positions) {
        // PDFBox numbers pages from one; its image renderer indexes them from zero.
        positionsByPage.computeIfAbsent(getCurrentPageNo() - 1, ignored -> new ArrayList<>())
                       .addAll(positions);
    }

    private Optional<TextMatch> findOnPage(int pageIndex, List<TextPosition> positions, String searchText) {
        List<PositionedCharacter> characters = indexSearchableCharacters(positions);
        String pageText = searchablePageText(characters);
        int matchStart = pageText.indexOf(searchText);
        if (matchStart < 0) {
            return Optional.empty();
        }
        float topEdge = topEdgeOfMatch(characters.subList(matchStart, matchStart + searchText.length()));
        return Optional.of(new TextMatch(pageIndex, topEdge));
    }

    private List<PositionedCharacter> indexSearchableCharacters(List<TextPosition> positions) {
        List<PositionedCharacter> characters = new ArrayList<>();
        for (TextPosition position : positions) {
            for (char character : position.getUnicode()
                                          .toCharArray()) {
                if (!Character.isWhitespace(character)) {
                    characters.add(new PositionedCharacter(normalizeCase(character), position));
                }
            }
        }
        return characters;
    }

    private String searchablePageText(List<PositionedCharacter> characters) {
        StringBuilder text = new StringBuilder(characters.size());
        for (PositionedCharacter character : characters) {
            text.append(character.value());
        }
        return text.toString();
    }

    private String normalizeSearchText() {
        StringBuilder text = new StringBuilder(expectedText.length());
        for (char character : expectedText.toCharArray()) {
            if (!Character.isWhitespace(character)) {
                text.append(normalizeCase(character));
            }
        }
        return text.toString();
    }

    private float topEdgeOfMatch(List<PositionedCharacter> characters) {
        // PDFBox reports the text baseline. Subtracting the letter height gives its
        // upper edge, so the proof shows the whole word rather than cutting it off.
        return characters.stream()
                         .map(character -> character.position()
                                                    .getYDirAdj()
                                 - character.position()
                                            .getHeightDir())
                         .min(Float::compare)
                         .orElse(0F);
    }

    private char normalizeCase(char character) {
        return caseSensitive ? character : Character.toLowerCase(character);
    }

}
