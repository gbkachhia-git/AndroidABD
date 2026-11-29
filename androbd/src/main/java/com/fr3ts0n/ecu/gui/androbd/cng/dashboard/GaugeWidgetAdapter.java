package com.fr3ts0n.ecu.gui.androbd.cng.dashboard;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.fr3ts0n.ecu.gui.androbd.R;
import com.fr3ts0n.ecu.gui.androbd.cng.engine.AltoObdHub;
import com.fr3ts0n.ecu.gui.androbd.cng.trip.TripRecord;
import com.github.anastr.speedviewlib.AwesomeSpeedometer;
import com.google.android.material.card.MaterialCardView;

import java.util.Collections;
import java.util.Locale;

public class GaugeWidgetAdapter extends RecyclerView.Adapter<GaugeWidgetAdapter.VH> {
    public interface OnWidgetClickListener {
        void onWidgetClick(int position);
    }

    private DashboardProfile profile;
    private final AltoObdHub hub;
    private final OnWidgetClickListener clickListener;

    public GaugeWidgetAdapter(DashboardProfile profile, AltoObdHub hub, OnWidgetClickListener listener) {
        this.profile = profile;
        this.hub = hub;
        this.clickListener = listener;
    }

    public void setProfile(DashboardProfile profile) {
        this.profile = profile;
        notifyDataSetChanged();
    }

    public void swap(int from, int to) {
        if (from < 0 || to < 0 || from >= profile.widgets.size() || to >= profile.widgets.size()) return;
        Collections.swap(profile.widgets, from, to);
        notifyItemMoved(from, to);
    }

    static class VH extends RecyclerView.ViewHolder {
        MaterialCardView card;
        TextView title;
        TextView value;
        TextView unit;
        AwesomeSpeedometer gauge;

        VH(View v) {
            super(v);
            card = v.findViewById(R.id.card_root);
            title = v.findViewById(R.id.tv_widget_title);
            value = v.findViewById(R.id.tv_widget_value);
            unit = v.findViewById(R.id.tv_widget_unit);
            gauge = v.findViewById(R.id.analog_gauge);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dashboard_widget, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DashboardProfile.GaugeWidget w = profile.widgets.get(position);
        int accent = w.customAccent != 0 ? w.customAccent : profile.accentColor;
        h.card.setCardBackgroundColor(profile.cardColor);
        Typeface tf = resolveFont(profile.fontFamily);

        h.title.setTypeface(tf, Typeface.BOLD);
        h.value.setTypeface(tf, Typeface.BOLD);
        h.unit.setTypeface(tf);
        h.title.setTextColor(accent);
        h.value.setTextColor(profile.textColor);
        h.unit.setTextColor((profile.textColor & 0x00FFFFFF) | 0xB3000000);

        float sizeBoost = "LARGE".equals(profile.gaugeSize) ? 1.2f
                : ("COMPACT".equals(profile.gaugeSize) ? 0.85f : 1.0f);
        h.title.setTextSize(12f * profile.textScale);
        h.value.setTextSize(26f * profile.textScale * sizeBoost);
        h.unit.setTextSize(11f * profile.textScale);

        h.card.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (clickListener != null && pos != RecyclerView.NO_POSITION) {
                clickListener.onWidgetClick(pos);
            }
        });

        MetricView m = readMetric(w.metricId);
        h.title.setText(m.label);

        if (w.analog && m.supportsAnalog) {
            h.gauge.setVisibility(View.VISIBLE);
            h.value.setVisibility(View.GONE);
            h.unit.setVisibility(View.GONE);
            int densityPx = (int) (h.itemView.getResources().getDisplayMetrics().density
                    * ("LARGE".equals(profile.gaugeSize) ? 160 : ("COMPACT".equals(profile.gaugeSize) ? 105 : 130)));
            ViewGroup.LayoutParams lp = h.gauge.getLayoutParams();
            if (lp.height != densityPx) {
                lp.height = densityPx;
                h.gauge.setLayoutParams(lp);
            }
            h.gauge.setTrianglesColor(accent);
            h.gauge.setBackgroundCircleColor((accent & 0x00FFFFFF) | 0x20000000);
            h.gauge.setUnit(m.unit);
            final String fmtStr = m.gaugeFormat;
            h.gauge.setSpeedTextListener(aFloat -> String.format(Locale.US, fmtStr, aFloat));
            h.gauge.setMinSpeed(m.min);
            h.gauge.setMaxSpeed(m.max);
            float clamped = Math.max(m.min, Math.min(m.max, (float) m.numeric));
            h.gauge.speedTo(clamped);
        } else {
            h.gauge.setVisibility(View.GONE);
            h.value.setVisibility(View.VISIBLE);
            h.unit.setVisibility(View.VISIBLE);
            h.value.setText(m.formatted);
            h.unit.setText(m.unit);
        }
    }

    @Override
    public int getItemCount() {
        return profile.widgets.size();
    }

    private Typeface resolveFont(String f) {
        if ("MONOSPACE".equals(f)) return Typeface.MONOSPACE;
        if ("SERIF".equals(f)) return Typeface.SERIF;
        return Typeface.SANS_SERIF;
    }

    private static class MetricView {
        String label, formatted, unit, gaugeFormat;
        double numeric;
        float min, max;
        boolean supportsAnalog;

        MetricView(String l, String f, String u, String gf, double n, float mn, float mx, boolean a) {
            label = l; formatted = f; unit = u; gaugeFormat = gf;
            numeric = n; min = mn; max = mx; supportsAnalog = a;
        }
    }

    private MetricView readMetric(String id) {
        TripRecord t = hub.getTripComputer().getSnapshot();
        String cngTag = hub.getFuelManager().getCngSuffix();
        switch (id) {
            case "RPM":
                return new MetricView("Engine RPM", fmt("%.0f", hub.rpm), "RPM", "%.0f", hub.rpm, 0, 7000, true);
            case "SPEED":
                return new MetricView("Speed", fmt("%.0f", hub.speedKmh), "km/h", "%.0f", hub.speedKmh, 0, 140, true);
            case "COOLANT":
                return new MetricView("Coolant Temp", fmt("%.0f", hub.coolantC), "°C", "%.0f", hub.coolantC, 20, 120, true);
            case "VOLTAGE":
                return new MetricView("Battery", fmt("%.1f", hub.voltageV), "V", "%.1f", hub.voltageV, 10, 16, true);
            case "MAP":
                return new MetricView("Intake MAP", fmt("%.0f", hub.mapKpa), "kPa", "%.0f", hub.mapKpa, 10, 110, true);
            case "IAT":
                return new MetricView("Intake Temp", fmt("%.0f", hub.iatC), "°C", "%.0f", hub.iatC, 0, 80, false);
            case "THROTTLE":
                return new MetricView("Throttle", fmt("%.0f", hub.throttlePct), "%", "%.0f", hub.throttlePct, 0, 100, true);
            case "LOAD":
                return new MetricView("Engine Load", fmt("%.0f", hub.engineLoadPct), "%", "%.0f", hub.engineLoadPct, 0, 100, true);
            case "FUEL_MODE":
                return new MetricView("Fuel Mode", hub.getFuelManager().getActiveMode().name(), cngTag.isEmpty() ? "Active" : "CNG Estimated", "%.0f", 0, 0, 1, false);
            case "PETROL_INST":
                return new MetricView("Petrol Inst", fmt("%.1f", hub.getTripComputer().getInstantPetrolKmL()), "km/L", "%.1f", hub.getTripComputer().getInstantPetrolKmL(), 0, 35, true);
            case "PETROL_AVG":
                return new MetricView("Petrol Avg", fmt("%.1f", t.getPetrolAvgKmL()), "km/L", "%.1f", t.getPetrolAvgKmL(), 0, 35, false);
            case "PETROL_USED":
                return new MetricView("Petrol Used", fmt("%.2f", t.petrolUsedL), "Litres", "%.2f", t.petrolUsedL, 0, 35, false);
            case "PETROL_COST":
                return new MetricView("Petrol Cost", fmt("Rs %.0f", t.petrolCost), "Trip", "%.0f", t.petrolCost, 0, 1000, false);
            case "PETROL_RANGE":
                return new MetricView("Petrol Range", fmt("%.0f", hub.getTripComputer().getEstimatedPetrolRangeKm()), "km (opt)", "%.0f", hub.getTripComputer().getEstimatedPetrolRangeKm(), 0, 500, false);
            case "CNG_INST":
                return new MetricView("CNG Inst" + cngTag, fmt("%.1f", hub.getTripComputer().getInstantCngKmKg()), "km/kg", "%.1f", hub.getTripComputer().getInstantCngKmKg(), 0, 45, true);
            case "CNG_AVG":
                return new MetricView("CNG Avg" + cngTag, fmt("%.1f", t.getCngAvgKmKg()), "km/kg", "%.1f", t.getCngAvgKmKg(), 0, 45, false);
            case "CNG_USED":
                return new MetricView("CNG Used" + cngTag, fmt("%.2f", t.cngUsedKg), "kg", "%.2f", t.cngUsedKg, 0, 12, false);
            case "CNG_COST":
                return new MetricView("CNG Cost" + cngTag, fmt("Rs %.0f", t.cngCost), "Trip", "%.0f", t.cngCost, 0, 1000, false);
            case "CNG_RANGE":
                return new MetricView("CNG Range" + cngTag, fmt("%.0f", hub.getTripComputer().getEstimatedCngRangeKm()), "km (opt)", "%.0f", hub.getTripComputer().getEstimatedCngRangeKm(), 0, 350, false);
            case "TRIP_DIST":
                return new MetricView("Trip Distance", fmt("%.2f", t.getTotalDistKm()), String.format(Locale.US, "P:%.1f C:%.1f km", t.petrolDistKm, t.cngDistKm), "%.1f", t.getTotalDistKm(), 0, 500, false);
            case "TOTAL_COST":
                return new MetricView("Total Cost", fmt("Rs %.0f", t.getTotalCost()), "Petrol + CNG", "%.0f", t.getTotalCost(), 0, 2000, false);
            case "LOVATO_GAS":
                return new MetricView("Lovato EXR", "N/A", "No diagnostic cable", "%.0f", 0, 0, 1, false);
            default:
                return new MetricView("OBD Link", hub.getCommQualityLabel(), hub.connectionLabel, "%.0f", 0, 0, 1, false);
        }
    }

    private String fmt(String f, double v) {
        return String.format(Locale.US, f, v);
    }
}
