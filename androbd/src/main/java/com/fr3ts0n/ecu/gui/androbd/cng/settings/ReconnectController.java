package com.fr3ts0n.ecu.gui.androbd.cng.settings;

import android.os.Handler;
import android.os.Looper;

/**
 * Exponential-backoff automatic reconnect scheduler for ELM327 Bluetooth drops.
 */
public class ReconnectController {
    private static final long[] BACKOFF_MS = {3000L, 6000L, 12000L, 20000L};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int attempt = 0;
    private boolean userDisconnected = false;

    public void onUserDisconnect() {
        userDisconnected = true;
        cancel();
    }

    public void onConnected() {
        userDisconnected = false;
        attempt = 0;
        cancel();
    }

    public void scheduleReconnect(Runnable action) {
        if (userDisconnected || action == null) return;
        long delay = BACKOFF_MS[Math.min(attempt, BACKOFF_MS.length - 1)];
        attempt++;
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(action, delay);
    }

    public void cancel() {
        handler.removeCallbacksAndMessages(null);
    }
}
