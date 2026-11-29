package com.fr3ts0n.ecu.gui.androbd.cng.settings;

import android.content.Context;
import android.content.SharedPreferences;

import com.fr3ts0n.ecu.gui.androbd.cng.dashboard.DashboardProfile;
import com.fr3ts0n.ecu.gui.androbd.cng.dashboard.DashboardTemplates;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AltoSettingsManager {
    private static final String PREFS = "alto_cng_settings";
    private final SharedPreferences prefs;

    public AltoSettingsManager(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isAutoReconnectEnabled() { return prefs.getBoolean("auto_reconnect", true); }
    public boolean isAudibleAlertEnabled() { return prefs.getBoolean("audible_alert", true); }
    public double getCoolantWarnC() { return prefs.getFloat("coolant_warn", 98.0f); }
    public double getCoolantCritC() { return prefs.getFloat("coolant_crit", 105.0f); }
    public double getRpmWarn() { return prefs.getFloat("rpm_warn", 4500.0f); }
    public double getLowVoltWarn() { return prefs.getFloat("volt_low", 12.1f); }
    public double getHighVoltWarn() { return prefs.getFloat("volt_high", 14.8f); }

    public void saveAlerts(boolean autoReconnect, boolean audible, float coolWarn,
                           float coolCrit, float rpmWarn, float lowV, float highV) {
        prefs.edit()
                .putBoolean("auto_reconnect", autoReconnect)
                .putBoolean("audible_alert", audible)
                .putFloat("coolant_warn", coolWarn)
                .putFloat("coolant_crit", coolCrit)
                .putFloat("rpm_warn", rpmWarn)
                .putFloat("volt_low", lowV)
                .putFloat("volt_high", highV)
                .apply();
    }

    public void saveProfile(DashboardProfile p) {
        try {
            Set<String> names = new HashSet<>(prefs.getStringSet("profile_names", new HashSet<>()));
            names.add(p.name);
            prefs.edit()
                    .putString("profile_" + p.name, p.toJson().toString())
                    .putStringSet("profile_names", names)
                    .apply();
        } catch (Exception ignored) {}
    }

    public void deleteProfile(String name) {
        Set<String> names = new HashSet<>(prefs.getStringSet("profile_names", new HashSet<>()));
        if (names.size() <= 1) return;
        names.remove(name);
        SharedPreferences.Editor ed = prefs.edit()
                .remove("profile_" + name)
                .putStringSet("profile_names", names);
        if (name.equals(prefs.getString("active_profile", "Classic"))) {
            ed.putString("active_profile", names.iterator().next());
        }
        ed.apply();
    }

    public void setActiveProfileName(String name) {
        prefs.edit().putString("active_profile", name).apply();
    }

    public List<String> listProfileNames() {
        Set<String> set = prefs.getStringSet("profile_names", null);
        List<String> out = new ArrayList<>();
        if (set == null || set.isEmpty()) {
            saveProfile(DashboardTemplates.classic());
            saveProfile(DashboardTemplates.sport());
            saveProfile(DashboardTemplates.minimal());
            saveProfile(DashboardTemplates.digital());
            out.add("Classic");
            out.add("Sport");
            out.add("Minimal");
            out.add("Digital");
        } else {
            out.addAll(set);
            Collections.sort(out);
        }
        return out;
    }

    public DashboardProfile loadActiveProfile() {
        listProfileNames();
        String name = prefs.getString("active_profile", "Classic");
        String raw = prefs.getString("profile_" + name, null);
        if (raw == null) return DashboardTemplates.classic();
        try {
            return DashboardProfile.fromJson(new JSONObject(raw));
        } catch (Exception e) {
            return DashboardTemplates.classic();
        }
    }
}
