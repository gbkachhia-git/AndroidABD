package com.fr3ts0n.ecu.gui.androbd.cng.fuel;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manages Petrol/CNG operating mode, Alto 800 volumetric efficiency,
 * tank-to-tank calibration multipliers, fuel prices, and Lovato EXR EST flag.
 */
public class FuelModeManager {
    public enum FuelMode { PETROL, CNG }

    private static final String PREFS = "alto_cng_fuel_prefs";
    private static final String KEY_MODE = "active_fuel_mode";
    private static final String KEY_VE = "engine_ve_percent";
    private static final String KEY_PETROL_K = "petrol_calibration_k";
    private static final String KEY_CNG_K = "cng_calibration_k";
    private static final String KEY_CNG_VALIDATED = "cng_validated";
    private static final String KEY_PETROL_PRICE = "petrol_price_inr";
    private static final String KEY_CNG_PRICE = "cng_price_inr";
    private static final String KEY_PETROL_REM_L = "petrol_rem_l";
    private static final String KEY_CNG_REM_KG = "cng_rem_kg";
    private static final String KEY_SWITCH_TEMP = "lovato_switch_temp_c";

    private final SharedPreferences prefs;

    public FuelModeManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public FuelMode getActiveMode() {
        String raw = prefs.getString(KEY_MODE, FuelMode.CNG.name());
        try {
            return FuelMode.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return FuelMode.CNG;
        }
    }

    public void setActiveMode(FuelMode mode) {
        prefs.edit().putString(KEY_MODE, mode.name()).apply();
    }

    public FuelMode toggleMode() {
        FuelMode next = (getActiveMode() == FuelMode.CNG) ? FuelMode.PETROL : FuelMode.CNG;
        setActiveMode(next);
        return next;
    }

    public double getVolumetricEfficiency() { return prefs.getFloat(KEY_VE, 82.0f); }
    public double getPetrolFactor() { return prefs.getFloat(KEY_PETROL_K, 1.0f); }
    public double getCngFactor() { return prefs.getFloat(KEY_CNG_K, 1.0f); }
    public boolean isCngCalibrated() { return prefs.getBoolean(KEY_CNG_VALIDATED, false); }
    public double getPetrolPrice() { return prefs.getFloat(KEY_PETROL_PRICE, 94.65f); }
    public double getCngPrice() { return prefs.getFloat(KEY_CNG_PRICE, 76.50f); }
    public double getPetrolRemainingL() { return prefs.getFloat(KEY_PETROL_REM_L, 12.0f); }
    public double getCngRemainingKg() { return prefs.getFloat(KEY_CNG_REM_KG, 7.5f); }
    public double getSwitchoverPromptTempC() { return prefs.getFloat(KEY_SWITCH_TEMP, 40.0f); }

    public void saveConfig(float ve, float petrolK, float cngK, float petrolPrice,
                           float cngPrice, float petrolRemL, float cngRemKg, float switchTemp) {
        prefs.edit()
                .putFloat(KEY_VE, Math.max(50f, Math.min(110f, ve)))
                .putFloat(KEY_PETROL_K, Math.max(0.4f, Math.min(2.5f, petrolK)))
                .putFloat(KEY_CNG_K, Math.max(0.4f, Math.min(2.5f, cngK)))
                .putFloat(KEY_PETROL_PRICE, Math.max(0f, petrolPrice))
                .putFloat(KEY_CNG_PRICE, Math.max(0f, cngPrice))
                .putFloat(KEY_PETROL_REM_L, Math.max(0f, petrolRemL))
                .putFloat(KEY_CNG_REM_KG, Math.max(0f, cngRemKg))
                .putFloat(KEY_SWITCH_TEMP, Math.max(20f, Math.min(80f, switchTemp)))
                .apply();
    }

    public void setRemainingFuel(FuelMode mode, double amount) {
        String key = (mode == FuelMode.PETROL) ? KEY_PETROL_REM_L : KEY_CNG_REM_KG;
        prefs.edit().putFloat(key, (float) Math.max(0.0, amount)).apply();
    }

    public void deductRemainingFuel(FuelMode mode, double delta) {
        if (delta <= 0.0) return;
        double curr = (mode == FuelMode.PETROL) ? getPetrolRemainingL() : getCngRemainingKg();
        setRemainingFuel(mode, Math.max(0.0, curr - delta));
    }

    /**
     * Updates fuel calibration multiplier from real tank-to-tank refuelling:
     * K_new = K_old * (actualFilled / estimatedUsed)
     */
    public double applyRefuelCalibration(FuelMode mode, double estimatedUsed, double actualFilled) {
        if (estimatedUsed <= 0.05 || actualFilled <= 0.05) {
            return (mode == FuelMode.PETROL) ? getPetrolFactor() : getCngFactor();
        }
        double ratio = Math.max(0.5, Math.min(1.8, actualFilled / estimatedUsed));
        SharedPreferences.Editor ed = prefs.edit();
        double updated;
        if (mode == FuelMode.PETROL) {
            updated = getPetrolFactor() * ratio;
            ed.putFloat(KEY_PETROL_K, (float) updated);
        } else {
            updated = getCngFactor() * ratio;
            ed.putFloat(KEY_CNG_K, (float) updated);
            ed.putBoolean(KEY_CNG_VALIDATED, true);
        }
        ed.apply();
        return updated;
    }

    public void resetCngValidationFlag() {
        prefs.edit().putBoolean(KEY_CNG_VALIDATED, false).apply();
    }

    public String getCngSuffix() {
        return isCngCalibrated() ? "" : " (EST)";
    }
}
