package aistudyhub.android.live;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Reconectarea WebSocket-ului: la 3 secunde, cu oprire dupa 5 esecuri la rand (D50, D56). */
public class ReconnectPolicyTest {

    @Test
    public void retriesUntilFiveFailuresInARow() {
        ReconnectPolicy p = new ReconnectPolicy();
        for (int i = 0; i < 4; i++) {
            p.onFailure();
        }
        assertTrue(p.shouldRetry());
        p.onFailure();
        assertFalse(p.shouldRetry());
    }

    @Test
    public void openResetsTheCounter() {
        ReconnectPolicy p = new ReconnectPolicy();
        for (int i = 0; i < 4; i++) {
            p.onFailure();
        }
        p.onOpen();
        for (int i = 0; i < 4; i++) {
            p.onFailure();
        }
        assertTrue(p.shouldRetry());
    }

    @Test
    public void stopIsFinal() {
        ReconnectPolicy p = new ReconnectPolicy();
        p.stop();
        p.onOpen();
        assertFalse(p.shouldRetry());
    }
}
