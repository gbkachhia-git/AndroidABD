package com.fr3ts0n.ecu.gui.androbd.cng.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AlertEvaluator {
    private final double coolantWarnC;
    private final double coolantCritC;
    private final double rpmWarn;
    private final double lowVoltWarn;
    private final double highVoltWarn;
    private final AltoSettingsManager settings;

    public AlertEvaluator(AltoSettingsManager settings) {
        this.settings = settings;
        this.coolantWarnC = 98.0;
        this.coolantCritC = 105.0;
        this.rpmWarn = 4500.0;
        this.lowVoltWarn = 12.1;
        this.highVoltWarn = 14.8;
    }

    public AlertEvaluator(double coolantWarnC, double coolantCritC, double rpmWarn,
                          double lowVoltWarn, double highVoltWarn) {
        this.settings = null;
        this.coolantWarnC = coolantWarnC;
        this.coolantCritC = coolantCritC;
        this.rpmWarn = rpmWarn;
        this.lowVoltWarn = lowVoltWarn;
        this.highVoltWarn = highVoltWarn;
    }

    public List<String> evaluate(double rpm, double coolantC, double voltageV, boolean connected) {
        List<String> alerts = new ArrayList<>();
        if (!connected) return alerts;

        double cWarn = settings != null ? settings.getCoolantWarnC() : coolantWarnC;
        double cCrit = settings != null ? settings.getCoolantCritC() : coolantCritC;
        double rWarn = settings != null ? settings.getRpmWarn() : rpmWarn;
        double vLow = settings != null ? settings.getLowVoltWarn() : lowVoltWarn;
        double vHigh = settings != null ? settings.getHighVoltWarn() : highVoltWarn;

        if (coolantC >= cCrit) {
            alerts.add(String.format(Locale.US, "CRITICAL OVERHEAT: %.0f°C", coolantC));
        } else if (coolantC >= cWarn) {
            alerts.add(String.format(Locale.US, "HIGH COOLANT: %.0f°C", coolantC));
        }
        if (rpm >= rWarn) {
            alerts.add(String.format(Locale.US, "HIGH RPM: %.0f", rpm));
        }
        if (voltageV > 1.0 && voltageV < vLow) {
            alerts.add(String.format(Locale.US, "LOW BATTERY: %.1fV", voltageV));
        } else if (voltageV > vHigh) {
            alerts.add(String.format(Locale.US, "HIGH VOLTAGE: %.1fV", voltageV));
        }
        return alerts;
    }
}
