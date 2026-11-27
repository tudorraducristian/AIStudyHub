package aistudyhub.server.document;

import aistudyhub.server.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Dulapul cu PDF-uri: server/uploads/<uuid>.pdf. Numele original sta doar in baza. */
@Component
public class PdfStorage {
    private static final Logger log = LoggerFactory.getLogger(PdfStorage.class);

    private final Path directory;

    public PdfStorage(AppProperties appProperties) {
        this.directory = Path.of(appProperties.uploadsDir()).toAbsolutePath();
    }

    /** Salveaza fisierul sub un nume nou si intoarce numele, de pus in documents.stored_path. */
    public String save(MultipartFile file) {
        String storedPath = UUID.randomUUID() + ".pdf";
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(directory);
            Files.copy(in, resolve(storedPath));
            return storedPath;
        } catch (IOException e) {
            throw new UncheckedIOException("PDF-ul nu a putut fi salvat", e);
        }
    }

    public Path resolve(String storedPath) {
        return directory.resolve(storedPath);
    }

    /** Sterge fisierul. Daca lipseste deja, nu e o eroare. */
    public void delete(String storedPath) {
        try {
            Files.deleteIfExists(resolve(storedPath));
        } catch (IOException e) {
            log.warn("Fisierul {} nu a putut fi sters", storedPath, e);
        }
    }
}
