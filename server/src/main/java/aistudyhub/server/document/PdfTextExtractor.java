package aistudyhub.server.document;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

/** Scoate textul si numarul de pagini dintr-un PDF, cu PDFBox. Fara OCR: un PDF scanat nu are text. */
@Component
public class PdfTextExtractor {
    /** Sub atatea caractere de text in tot documentul, PDF-ul e considerat scanat. */
    static final int MIN_TEXT_CHARS = 100;

    public PdfTextExtractor() {
    }

    public ExtractedPdf extract(Path pdf) {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            String text = new PDFTextStripper().getText(document);
            if (text.strip().length() < MIN_TEXT_CHARS) {
                throw new PdfExtractionException("PDF-ul pare scanat");
            }
            return new ExtractedPdf(text, document.getNumberOfPages());
        } catch (InvalidPasswordException e) {
            throw new PdfExtractionException("PDF-ul e protejat cu parolă", e);
        } catch (IOException e) {
            throw new PdfExtractionException("PDF-ul nu poate fi citit", e);
        }
    }
}
