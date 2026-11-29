package com.fr3ts0n.ecu.gui.androbd.cng.trip;

import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager.FuelMode;

/**
 * 3-tier fuel consumption engine tailored for Maruti Alto 800 (796cc F8D) + Lovato EXR.
 * Tier 1: Direct OBD-II Fuel Rate (PID 0x5E) [Petrol]
 * Tier 2: Direct OBD-II MAF sensor (PID 0x10)
 * Tier 3: Speed-Density virtual MAF from MAP (0x0B), IAT (0x0F), RPM (0x0C)
 *         with closed-loop STFT + LTFT trim adjustment.
 */
public final class FuelCalculator {
    public static final double ALTO_800_DISPLACEMENT_L = 0.796;
    private static final double M_AIR = 28.97;        // g/mol
    private static final double R_GAS = 8.314;        // J/(mol*K)
    private static final double AFR_PETROL = 14.7;    // stoichiometric petrol AFR
    private static final double PETROL_DENSITY_GL = 745.0; // g/L
    private static final double AFR_CNG = 17.2;       // stoichiometric CNG AFR

    private FuelCalculator() {}

    public static double estimateMafFromSpeedDensity(
            double rpm, double mapKpa, double iatC, double vePercent) {
        if (rpm <= 100.0 || mapKpa <= 5.0 || vePercent <= 0.0) return 0.0;
        double iatK = (iatC > -35.0 && iatC < 120.0) ? (iatC + 273.15) : 298.15;
        double imap = (rpm * mapKpa) / iatK;
        return (imap / 120.0) * (vePercent / 100.0) * ALTO_800_DISPLACEMENT_L * (M_AIR / R_GAS);
    }

    public static double resolveEffectiveMaf(
            double directMafGs, double rpm, double mapKpa, double iatC,
            double vePercent, double stftPct, double ltftPct) {
        double baseMaf = (directMafGs > 0.05)
                ? directMafGs
                : estimateMafFromSpeedDensity(rpm, mapKpa, iatC, vePercent);
        if (baseMaf <= 0.0) return 0.0;
        double trim = Math.max(-0.25, Math.min(0.25, (stftPct + ltftPct) / 100.0));
        return baseMaf * (1.0 + trim);
    }

    /** Returns instantaneous rate: Litres/hour for PETROL, kg/hour for CNG. */
    public static double computeFuelRatePerHour(
            FuelMode mode, double obdFuelRateLh, double effectiveMafGs, double calibrationK) {
        if (mode == FuelMode.PETROL && obdFuelRateLh > 0.01) {
            return obdFuelRateLh * calibrationK;
        }
        if (effectiveMafGs <= 0.0) return 0.0;
        if (mode == FuelMode.PETROL) {
            return ((effectiveMafGs * 3600.0) / (AFR_PETROL * PETROL_DENSITY_GL)) * calibrationK;
        } else {
            return ((effectiveMafGs * 3.6) / AFR_CNG) * calibrationK;
        }
    }

    /** Returns instantaneous fuel economy: km/L (PETROL) or km/kg (CNG). */
    public static double computeInstantEconomy(double speedKmh, double ratePerHour) {
        if (speedKmh < 2.0 || ratePerHour <= 0.01) return 0.0;
        return Math.min(99.9, speedKmh / ratePerHour);
    }
}
