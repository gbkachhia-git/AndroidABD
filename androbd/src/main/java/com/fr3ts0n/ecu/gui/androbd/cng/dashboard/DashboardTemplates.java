package com.fr3ts0n.ecu.gui.androbd.cng.dashboard;

import android.graphics.Color;

import com.fr3ts0n.ecu.gui.androbd.cng.dashboard.DashboardProfile.GaugeWidget;

public final class DashboardTemplates {
    public static final String[] ALL_METRIC_IDS = {
        "RPM", "SPEED", "COOLANT", "VOLTAGE", "MAP", "IAT", "THROTTLE", "LOAD",
        "FUEL_MODE",
        "PETROL_INST", "PETROL_AVG", "PETROL_USED", "PETROL_COST", "PETROL_RANGE",
        "CNG_INST", "CNG_AVG", "CNG_USED", "CNG_COST", "CNG_RANGE",
        "TRIP_DIST", "TOTAL_COST", "LOVATO_GAS", "COMM_QUALITY"
    };

    private DashboardTemplates() {}

    public static DashboardProfile classic() {
        DashboardProfile p = new DashboardProfile();
        p.name = "Classic";
        p.portraitColumns = 2;
        p.landscapeColumns = 4;
        p.backgroundColor = Color.parseColor("#11161D");
        p.cardColor = Color.parseColor("#1C2430");
        p.accentColor = Color.parseColor("#29B6F6");
        p.textColor = Color.WHITE;
        p.fontFamily = "SANS_SERIF";
        p.widgets.add(new GaugeWidget("RPM", true, Color.parseColor("#FFA726")));
        p.widgets.add(new GaugeWidget("SPEED", true, Color.parseColor("#29B6F6")));
        p.widgets.add(new GaugeWidget("COOLANT", true, Color.parseColor("#EF5350")));
        p.widgets.add(new GaugeWidget("VOLTAGE", false, Color.parseColor("#66BB6A")));
        p.widgets.add(new GaugeWidget("CNG_INST", false, Color.parseColor("#26A69A")));
        p.widgets.add(new GaugeWidget("CNG_AVG", false, Color.parseColor("#26A69A")));
        p.widgets.add(new GaugeWidget("PETROL_AVG", false, Color.parseColor("#FFCA28")));
        p.widgets.add(new GaugeWidget("TRIP_DIST", false, 0));
        return p;
    }

    public static DashboardProfile sport() {
        DashboardProfile p = new DashboardProfile();
        p.name = "Sport";
        p.portraitColumns = 2;
        p.landscapeColumns = 3;
        p.backgroundColor = Color.parseColor("#0A0A0D");
        p.cardColor = Color.parseColor("#1A1215");
        p.accentColor = Color.parseColor("#FF1744");
        p.textColor = Color.WHITE;
        p.fontFamily = "MONOSPACE";
        p.gaugeSize = "LARGE";
        p.widgets.add(new GaugeWidget("RPM", true, Color.parseColor("#FF1744")));
        p.widgets.add(new GaugeWidget("SPEED", true, Color.parseColor("#FF9100")));
        p.widgets.add(new GaugeWidget("THROTTLE", true, Color.parseColor("#FFD600")));
        p.widgets.add(new GaugeWidget("MAP", false, Color.parseColor("#FF5252")));
        p.widgets.add(new GaugeWidget("COOLANT", false, Color.parseColor("#FF7043")));
        p.widgets.add(new GaugeWidget("CNG_INST", false, Color.parseColor("#00E676")));
        return p;
    }

    public static DashboardProfile minimal() {
        DashboardProfile p = new DashboardProfile();
        p.name = "Minimal";
        p.portraitColumns = 1;
        p.landscapeColumns = 2;
        p.backgroundColor = Color.parseColor("#000000");
        p.cardColor = Color.parseColor("#121212");
        p.accentColor = Color.parseColor("#E0E0E0");
        p.textColor = Color.WHITE;
        p.textScale = 1.25f;
        p.widgets.add(new GaugeWidget("SPEED", false, Color.WHITE));
        p.widgets.add(new GaugeWidget("CNG_AVG", false, Color.parseColor("#69F0AE")));
        p.widgets.add(new GaugeWidget("TRIP_DIST", false, Color.parseColor("#80D8FF")));
        p.widgets.add(new GaugeWidget("COOLANT", false, Color.parseColor("#FFAB40")));
        return p;
    }

    public static DashboardProfile digital() {
        DashboardProfile p = new DashboardProfile();
        p.name = "Digital";
        p.portraitColumns = 2;
        p.landscapeColumns = 4;
        p.backgroundColor = Color.parseColor("#06131A");
        p.cardColor = Color.parseColor("#0D222E");
        p.accentColor = Color.parseColor("#00E5FF");
        p.textColor = Color.WHITE;
        p.fontFamily = "MONOSPACE";
        p.gaugeSize = "COMPACT";
        String[] ids = {
            "RPM", "SPEED", "FUEL_MODE", "COOLANT",
            "PETROL_INST", "PETROL_AVG", "CNG_INST", "CNG_AVG",
            "TRIP_DIST", "TOTAL_COST", "VOLTAGE", "COMM_QUALITY"
        };
        for (String id : ids) {
            p.widgets.add(new GaugeWidget(id, false, 0));
        }
        return p;
    }
}
