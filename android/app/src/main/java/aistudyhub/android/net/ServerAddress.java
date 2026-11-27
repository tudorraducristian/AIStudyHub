package aistudyhub.android.net;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Adresa serverului, asa cum o scrie omul pe telefon: "192.168.137.1:8083", "localhost",
 * "http://10.0.0.5:8083/api/". Toate devin aceeasi gazda si acelasi port (D59).
 * Clasa nu stie nimic de Android, deci se testeaza cu JUnit simplu.
 */
public final class ServerAddress {

    public static final int DEFAULT_PORT = 8083;
    private static final String INVALID = "Adresa serverului nu e validă";

    private final String host;
    private final int port;

    private ServerAddress(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public static ServerAddress parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException(INVALID);
        }
        String text = input.trim();
        if (!text.startsWith("http://") && !text.startsWith("https://")) {
            text = "http://" + text;
        }
        URI uri;
        try {
            uri = new URI(text);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(INVALID);
        }
        // Daca portul nu e numar, URI nu gaseste gazda si getHost() da null.
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException(INVALID);
        }
        int port = uri.getPort() == -1 ? DEFAULT_PORT : uri.getPort();
        // Calea ("/", "/api", "/api/") se ignora: adresele de mai jos o pun singure.
        return new ServerAddress(host, port);
    }

    /** Baza pentru Retrofit; Retrofit cere "/" la final. */
    public String apiBaseUrl() {
        return "http://" + display() + "/api/";
    }

    public String webSocketUrl() {
        return "ws://" + display() + "/ws";
    }

    public String display() {
        return host + ":" + port;
    }
}
