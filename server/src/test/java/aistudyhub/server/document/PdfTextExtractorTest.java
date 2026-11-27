package aistudyhub.server.document;

import aistudyhub.server.PdfFixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfTextExtractorTest {
    @TempDir Path dir;
    PdfTextExtractor extractor = new PdfTextExtractor();

    @Test void textPdfGivesTextAndPageCount() throws IOException {
        String page = "Sisteme distribuite. Un socket este capatul unei conexiuni intre doua programe care comunica.";
        Path pdf = write(PdfFixtures.textPdf(page + " Pagina unu.", page + " Pagina doi."));

        ExtractedPdf result = extractor.extract(pdf);

        assertThat(result.pageCount()).isEqualTo(2);
        assertThat(result.text()).contains("Sisteme distribuite", "Pagina unu", "Pagina doi");
    }

    @Test void pdfWithLittleTextLooksScanned() throws IOException {
        Path pdf = write(PdfFixtures.blankPdf());
        assertThatThrownBy(() -> extractor.extract(pdf))
                .isInstanceOf(PdfExtractionException.class)
                .hasMessage("PDF-ul pare scanat");
    }

    @Test void encryptedPdfIsReported() throws IOException {
        Path pdf = write(PdfFixtures.encryptedPdf("Un text secret despre sisteme distribuite, destul de lung ca sa treaca de pragul de o suta de caractere."));
        assertThatThrownBy(() -> extractor.extract(pdf))
                .isInstanceOf(PdfExtractionException.class)
                .hasMessage("PDF-ul e protejat cu parolă");
    }

    @Test void corruptPdfIsReported() throws IOException {
        Path pdf = write("%PDF-1.7 stricat".getBytes(StandardCharsets.US_ASCII));
        assertThatThrownBy(() -> extractor.extract(pdf))
                .isInstanceOf(PdfExtractionException.class)
                .hasMessage("PDF-ul nu poate fi citit");
    }

    private Path write(byte[] bytes) throws IOException {
        Path pdf = dir.resolve("test.pdf");
        Files.write(pdf, bytes);
        return pdf;
    }
}
