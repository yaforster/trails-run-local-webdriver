package io.github.yaforster.trails.adapter.localwebdriver.internal.document;

import io.github.yaforster.trails.core.test.FileData;
import io.github.yaforster.trails.core.test.action.document.DocumentExecution;
import io.github.yaforster.trails.core.test.action.document.DocumentTextExtractionException;
import io.github.yaforster.trails.core.test.action.document.ExtractedDocumentContent;
import io.github.yaforster.trails.core.test.action.document.PdfVisualProof;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/** Extracts text and visual proofs from downloaded PDF documents. */
public class PdfBoxDocumentExecution implements DocumentExecution {

    private static final byte[] PDF_HEADER = "%PDF".getBytes(StandardCharsets.US_ASCII);
    private static final float PROOF_DPI = 150F;
    private static final float PDF_POINTS_PER_INCH = 72F;

    /** Creates the stateless PDF document executor. */
    public PdfBoxDocumentExecution() {}

    @Override
    public boolean isPdf(FileData file) {
        String fileName = file.fileName() == null
                ? ""
                : file.fileName()
                      .toLowerCase(Locale.ROOT);
        return fileName.endsWith(".pdf") || hasPdfHeader(file.content() == null ? new byte[0] : file.content());
    }

    @Override
    public ExtractedDocumentContent extract(FileData file) throws DocumentTextExtractionException {
        requireDocumentContent(file);
        if (!isPdf(file)) {
            return new ExtractedDocumentContent(file.fileName(), new String(file.content(), StandardCharsets.UTF_8),
                    "Plain text");
        }
        return extractPdfText(file);
    }

    private void requireDocumentContent(FileData file) throws DocumentTextExtractionException {
        if (file.content() == null || file.content().length == 0) {
            throw new DocumentTextExtractionException("The downloaded document is empty.");
        }
    }

    private ExtractedDocumentContent extractPdfText(FileData file) throws DocumentTextExtractionException {
        try (PDDocument document = PDDocument.load(file.content())) {
            ensureUnencrypted(document);
            return new ExtractedDocumentContent(file.fileName(), new PDFTextStripper().getText(document), "PDF");
        } catch (IOException exception) {
            throw new DocumentTextExtractionException("The PDF document could not be parsed.", exception);
        }
    }

    @Override
    public Optional<PdfVisualProof> renderPdfProof(FileData file, String expectedText, boolean caseSensitive)
            throws DocumentTextExtractionException {
        try (PDDocument document = PDDocument.load(file.content())) {
            ensureUnencrypted(document);
            Optional<TextMatch> match = new PdfTextMatchLocator(expectedText, caseSensitive).findFirstMatch(document);
            if (match.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(renderMatchingPage(document, file.fileName(), expectedText, match.get()));
        } catch (IOException exception) {
            throw new DocumentTextExtractionException("The PDF document could not be parsed.", exception);
        }
    }

    private PdfVisualProof renderMatchingPage(PDDocument document, String fileName, String expectedText,
            TextMatch match) throws IOException {
        BufferedImage image = new PDFRenderer(document).renderImageWithDPI(match.pageIndex(), PROOF_DPI, ImageType.RGB);
        int scrollTop = imagePixelsFromPdfPoints(match.topEdgePoints());
        return new PdfVisualProof(fileName, expectedText, match.pageIndex() + 1, scrollTop, image.getWidth(),
                image.getHeight(), encodePng(image));
    }

    private int imagePixelsFromPdfPoints(float points) {
        // PDF positions use 72 points per inch; the rendered image uses 150 pixels per
        // inch. Convert between them to scroll to the same place in the page image.
        return Math.round(points * PROOF_DPI / PDF_POINTS_PER_INCH);
    }

    private void ensureUnencrypted(PDDocument document) throws DocumentTextExtractionException {
        if (document.isEncrypted()) {
            throw new DocumentTextExtractionException("Encrypted PDF documents are not supported.");
        }
    }

    private boolean hasPdfHeader(byte[] content) {
        if (content.length < PDF_HEADER.length) {
            return false;
        }
        for (int index = 0; index < PDF_HEADER.length; index++) {
            if (content[index] != PDF_HEADER[index]) {
                return false;
            }
        }
        return true;
    }

    private String encodePng(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return Base64.getEncoder()
                     .encodeToString(output.toByteArray());
    }

}
