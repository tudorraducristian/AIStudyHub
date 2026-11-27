package aistudyhub.android.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/** Adresa scrisa de om pe telefon, in toate formele acceptate (D59). */
public class ServerAddressTest {

    @Test
    public void hostAndPort() {
        ServerAddress a = ServerAddress.parse("192.168.137.1:8083");
        assertEquals("http://192.168.137.1:8083/api/", a.apiBaseUrl());
        assertEquals("ws://192.168.137.1:8083/ws", a.webSocketUrl());
    }

    @Test
    public void missingPortBecomes8083() {
        assertEquals("http://192.168.137.1:8083/api/", ServerAddress.parse("192.168.137.1").apiBaseUrl());
    }

    @Test
    public void schemeAndTrailingSlashAreAccepted() {
        assertEquals("http://192.168.1.10:8083/api/",
                ServerAddress.parse("http://192.168.1.10:8083/").apiBaseUrl());
    }

    @Test
    public void apiSuffixIsRemoved() {
        ServerAddress a = ServerAddress.parse("http://localhost:8083/api");
        assertEquals("http://localhost:8083/api/", a.apiBaseUrl());
        assertEquals("ws://localhost:8083/ws", a.webSocketUrl());
    }

    @Test
    public void spacesAreTrimmed() {
        assertEquals("10.0.0.5:8083", ServerAddress.parse(" 10.0.0.5:8083 ").display());
    }

    @Test
    public void invalidInputIsRejected() {
        for (String bad : new String[]{"", "abc def", "192.168.1.1:port"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> ServerAddress.parse(bad));
            assertEquals("Adresa serverului nu e validă", e.getMessage());
        }
    }
}
