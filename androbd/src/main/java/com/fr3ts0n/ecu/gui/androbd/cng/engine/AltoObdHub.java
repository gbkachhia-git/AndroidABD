package com.fr3ts0n.ecu.gui.androbd.cng.engine;

import android.content.Context;

import com.fr3ts0n.ecu.EcuDataPv;
import com.fr3ts0n.ecu.gui.androbd.CommService;
import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager;
import com.fr3ts0n.ecu.gui.androbd.cng.settings.AlertEvaluator;
import com.fr3ts0n.ecu.gui.androbd.cng.settings.AltoSettingsManager;
import com.fr3ts0n.ecu.gui.androbd.cng.trip.FuelCalculator;
import com.fr3ts0n.ecu.gui.androbd.cng.trip.TripComputer;
import com.fr3ts0n.ecu.prot.obd.ObdProt;
import com.fr3ts0n.pvs.PvChangeEvent;
import com.fr3ts0n.pvs.PvChangeListener;

import java.util.List;
import java.util.Locale;

/**
 * Non-invasive bridge listening to AndrOBD's ObdProt.PidPvs stream.
 * Feeds live telemetry into TripComputer, FuelCalculator, and AlertEvaluator.
 */
public class AltoObdHub implements PvChangeListener {
    private static AltoObdHub instance;

    private final FuelModeManager fuelManager;
    private final AltoSettingsManager settingsManager;
    private final TripComputer tripComputer;
    private final AlertEvaluator alertEvaluator;

    public volatile double rpm = 0.0;
    public volatile double speedKmh = 0.0;
    public volatile double coolantC = 0.0;
    public volatile double mapKpa = 0.0;
    public volatile double iatC = 25.0;
    public volatile double directMafGs = 0.0;
    public volatile double effectiveMafGs = 0.0;
    public volatile double obdFuelRateLh = 0.0;
    public volatile double throttlePct = 0.0;
    public volatile double engineLoadPct = 0.0;
    public volatile double stftPct = 0.0;
    public volatile double ltftPct = 0.0;
    public volatile double voltageV = 0.0;

    public volatile boolean connected = false;
    public volatile String connectionLabel = "Offline";
    public volatile long lastPacketMs = 0L;
    private int packetsInWindow = 0;
    private long windowStartMs = System.currentTimeMillis();
    public volatile double packetsPerSec = 0.0;

    private AltoObdHub(Context ctx) {
        Context app = ctx.getApplicationContext();
        fuelManager = new FuelModeManager(app);
        settingsManager = new AltoSettingsManager(app);
        tripComputer = new TripComputer(app, fuelManager);
        alertEvaluator = new AlertEvaluator(settingsManager);
        ObdProt.PidPvs.addPvChangeListener(this, PvChangeEvent.PV_ADDED | PvChangeEvent.PV_MODIFIED);
    }

    public static synchronized AltoObdHub getInstance(Context ctx) {
        if (instance == null) {
            instance = new AltoObdHub(ctx);
        }
        return instance;
    }

    public void setConnectionState(boolean isConnected, String label) {
        this.connected = isConnected;
        this.connectionLabel = label != null ? label : (isConnected ? "Connected" : "Offline");
    }

    @Override
    public void pvChanged(PvChangeEvent event) {
        long now = System.currentTimeMillis();
        lastPacketMs = now;
        packetsInWindow++;
        if (now - windowStartMs >= 2000L) {
            packetsPerSec = packetsInWindow / ((now - windowStartMs) / 1000.0);
            packetsInWindow = 0;
            windowStartMs = now;
        }
        refreshFromPidPvs(now);
    }

    public synchronized void refreshFromPidPvs(long now) {
        for (Object obj : ObdProt.PidPvs.values()) {
            if (!(obj instanceof EcuDataPv)) continue;
            EcuDataPv pv = (EcuDataPv) obj;
            Object pidObj = pv.get(EcuDataPv.FID_PID);
            Object valObj = pv.get(EcuDataPv.FID_VALUE);
            if (!(pidObj instanceof Number) || !(valObj instanceof Number)) continue;
            int pid = ((Number) pidObj).intValue();
            double v = ((Number) valObj).doubleValue();
            switch (pid) {
                case 0x04: engineLoadPct = v; break;
                case 0x05: coolantC = v; break;
                case 0x06: stftPct = v; break;
                case 0x07: ltftPct = v; break;
                case 0x0B: mapKpa = v; break;
                case 0x0C: rpm = v; break;
                case 0x0D: speedKmh = v; break;
                case 0x0F: iatC = v; break;
                case 0x10: directMafGs = v; break;
                case 0x11: throttlePct = v; break;
                case 0x42: voltageV = v; break;
                case 0x5E: obdFuelRateLh = v; break;
                default: break;
            }
        }
        effectiveMafGs = FuelCalculator.resolveEffectiveMaf(
                directMafGs, rpm, mapKpa, iatC,
                fuelManager.getVolumetricEfficiency(), stftPct, ltftPct);
        tripComputer.onTelemetrySample(now, speedKmh, rpm, coolantC, obdFuelRateLh, effectiveMafGs);
    }

    public String getCommQualityLabel() {
        if (!connected) return "Offline";
        long age = System.currentTimeMillis() - lastPacketMs;
        if (lastPacketMs == 0L || age > 4000L) {
            return "Stale (" + (age / 1000L) + "s)";
        }
        if (packetsPerSec >= 3.0) {
            return String.format(Locale.US, "Excellent (%.1f Hz)", packetsPerSec);
        }
        return String.format(Locale.US, "Fair (%.1f Hz)", packetsPerSec);
    }

    public List<String> getActiveAlerts() {
        return alertEvaluator.evaluate(rpm, coolantC, voltageV, connected);
    }

    public boolean shouldPromptCngSwitchover() {
        return connected
                && fuelManager.getActiveMode() == FuelModeManager.FuelMode.PETROL
                && coolantC >= fuelManager.getSwitchoverPromptTempC()
                && rpm >= 1500.0;
    }

    public FuelModeManager getFuelManager() { return fuelManager; }
    public AltoSettingsManager getSettingsManager() { return settingsManager; }
    public TripComputer getTripComputer() { return tripComputer; }

    public String getElmStatus() {
        return CommService.elm != null ? String.valueOf(CommService.elm.getStatus()) : "UNKNOWN";
    }
}
