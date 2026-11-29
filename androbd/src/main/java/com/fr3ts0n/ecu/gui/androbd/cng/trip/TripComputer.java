package com.fr3ts0n.ecu.gui.androbd.cng.trip;

import android.content.Context;

import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager;
import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager.FuelMode;

public class TripComputer {
    private final FuelModeManager fuelManager;
    private final TripDbHelper dbHelper;
    private TripRecord current = new TripRecord();
    private boolean running = true;
    private long lastTickMs = 0L;
    private double instantPetrolKmL = 0.0;
    private double instantCngKmKg = 0.0;
    private double lastFuelRatePerHour = 0.0;

    public TripComputer(Context context, FuelModeManager fuelManager) {
        this.fuelManager = fuelManager;
        this.dbHelper = new TripDbHelper(context.getApplicationContext());
        resetTrip(false);
    }

    public synchronized void onTelemetrySample(
            long nowMs, double speedKmh, double rpm, double coolantC,
            double obdFuelRateLh, double effectiveMafGs) {
        FuelMode mode = fuelManager.getActiveMode();
        double calK = (mode == FuelMode.PETROL) ? fuelManager.getPetrolFactor() : fuelManager.getCngFactor();
        double ratePerHour = FuelCalculator.computeFuelRatePerHour(mode, obdFuelRateLh, effectiveMafGs, calK);
        double instantEcon = FuelCalculator.computeInstantEconomy(speedKmh, ratePerHour);

        lastFuelRatePerHour = ratePerHour;
        if (mode == FuelMode.PETROL) {
            instantPetrolKmL = instantEcon;
            instantCngKmKg = 0.0;
        } else {
            instantCngKmKg = instantEcon;
            instantPetrolKmL = 0.0;
        }

        if (!running) {
            lastTickMs = nowMs;
            return;
        }
        if (lastTickMs == 0L) {
            lastTickMs = nowMs;
            return;
        }
        long dtMs = nowMs - lastTickMs;
        lastTickMs = nowMs;
        if (dtMs <= 0L || dtMs > 10_000L) return;

        double dtHours = dtMs / 3_600_000.0;
        double deltaKm = Math.max(0.0, speedKmh) * dtHours;
        double deltaFuel = Math.max(0.0, ratePerHour) * dtHours;

        current.durationSec += Math.max(0L, dtMs / 1000L);
        current.maxSpeedKmh = Math.max(current.maxSpeedKmh, speedKmh);
        current.maxRpm = Math.max(current.maxRpm, rpm);
        current.maxCoolantC = Math.max(current.maxCoolantC, coolantC);
        current.cngCalibrated = fuelManager.isCngCalibrated();

        if (mode == FuelMode.PETROL) {
            current.petrolDistKm += deltaKm;
            current.petrolUsedL += deltaFuel;
            current.petrolCost = current.petrolUsedL * fuelManager.getPetrolPrice();
        } else {
            current.cngDistKm += deltaKm;
            current.cngUsedKg += deltaFuel;
            current.cngCost = current.cngUsedKg * fuelManager.getCngPrice();
        }
        fuelManager.deductRemainingFuel(mode, deltaFuel);
    }

    public synchronized void start() { running = true; lastTickMs = System.currentTimeMillis(); }
    public synchronized void pause() { running = false; }
    public synchronized boolean isRunning() { return running; }

    public synchronized long resetTrip(boolean saveBeforeReset) {
        long savedId = -1L;
        if (saveBeforeReset && (current.getTotalDistKm() >= 0.02 || current.durationSec >= 5)) {
            current.endTimeMs = System.currentTimeMillis();
            savedId = dbHelper.insertTrip(current);
        }
        current = new TripRecord();
        current.startTimeMs = System.currentTimeMillis();
        current.cngCalibrated = fuelManager.isCngCalibrated();
        lastTickMs = 0L;
        return savedId;
    }

    public synchronized TripRecord getSnapshot() {
        TripRecord copy = new TripRecord();
        copy.startTimeMs = current.startTimeMs;
        copy.endTimeMs = System.currentTimeMillis();
        copy.durationSec = current.durationSec;
        copy.petrolDistKm = current.petrolDistKm;
        copy.cngDistKm = current.cngDistKm;
        copy.petrolUsedL = current.petrolUsedL;
        copy.cngUsedKg = current.cngUsedKg;
        copy.petrolCost = current.petrolCost;
        copy.cngCost = current.cngCost;
        copy.cngCalibrated = fuelManager.isCngCalibrated();
        copy.maxSpeedKmh = current.maxSpeedKmh;
        copy.maxRpm = current.maxRpm;
        copy.maxCoolantC = current.maxCoolantC;
        return copy;
    }

    public double getInstantPetrolKmL() { return instantPetrolKmL; }
    public double getInstantCngKmKg() { return instantCngKmKg; }
    public double getLastFuelRatePerHour() { return lastFuelRatePerHour; }
    public TripDbHelper getDbHelper() { return dbHelper; }

    public double getEstimatedPetrolRangeKm() {
        double avg = current.getPetrolAvgKmL() > 2.0 ? current.getPetrolAvgKmL() : 17.5;
        return fuelManager.getPetrolRemainingL() * avg;
    }

    public double getEstimatedCngRangeKm() {
        double avg = current.getCngAvgKmKg() > 2.0 ? current.getCngAvgKmKg() : 25.0;
        return fuelManager.getCngRemainingKg() * avg;
    }
}
