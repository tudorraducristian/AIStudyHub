package aistudyhub.android.live;

/**
 * Cand si daca reincercam WebSocket-ul, ca pe web (D50): la 3 secunde, cu oprire dupa
 * 5 esecuri la rand. O conexiune reusita sterge contorul. Dupa stop() nu se mai reincearca deloc.
 * Clasa nu stie nimic de Android, deci se testeaza cu JUnit simplu.
 */
public class ReconnectPolicy {

    public static final long DELAY_MS = 3000;
    public static final int MAX_FAILURES = 5;

    private int failures;
    private boolean stopped;

    public void onOpen() {
        failures = 0;
    }

    public void onFailure() {
        failures++;
    }

    public boolean shouldRetry() {
        return !stopped && failures < MAX_FAILURES;
    }

    public void stop() {
        stopped = true;
    }
}
