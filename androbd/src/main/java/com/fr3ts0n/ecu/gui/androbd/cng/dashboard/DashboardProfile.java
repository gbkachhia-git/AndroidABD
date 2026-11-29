package com.fr3ts0n.ecu.gui.androbd.cng.dashboard;

import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class DashboardProfile {
    public String name = "Classic";
    public int portraitColumns = 2;
    public int landscapeColumns = 4;
    public int backgroundColor = Color.parseColor("#11161D");
    public int cardColor = Color.parseColor("#1C2430");
    public int accentColor = Color.parseColor("#29B6F6");
    public int textColor = Color.WHITE;
    public String fontFamily = "SANS_SERIF"; // SANS_SERIF, MONOSPACE, SERIF
    public float textScale = 1.0f;           // 0.85 .. 1.4
    public String gaugeSize = "NORMAL";      // COMPACT, NORMAL, LARGE
    public List<GaugeWidget> widgets = new ArrayList<>();

    public static class GaugeWidget {
        public String metricId;
        public boolean analog;
        public int customAccent; // 0 = inherit profile accent

        public GaugeWidget(String metricId, boolean analog, int customAccent) {
            this.metricId = metricId;
            this.analog = analog;
            this.customAccent = customAccent;
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("name", name);
        o.put("pCols", portraitColumns);
        o.put("lCols", landscapeColumns);
        o.put("bg", backgroundColor);
        o.put("card", cardColor);
        o.put("accent", accentColor);
        o.put("text", textColor);
        o.put("font", fontFamily);
        o.put("scale", textScale);
        o.put("size", gaugeSize);
        JSONArray arr = new JSONArray();
        for (GaugeWidget w : widgets) {
            JSONObject wo = new JSONObject();
            wo.put("id", w.metricId);
            wo.put("analog", w.analog);
            wo.put("accent", w.customAccent);
            arr.put(wo);
        }
        o.put("widgets", arr);
        return o;
    }

    public static DashboardProfile fromJson(JSONObject o) {
        DashboardProfile p = new DashboardProfile();
        p.name = o.optString("name", "Custom");
        p.portraitColumns = Math.max(1, Math.min(4, o.optInt("pCols", 2)));
        p.landscapeColumns = Math.max(1, Math.min(4, o.optInt("lCols", 4)));
        p.backgroundColor = o.optInt("bg", p.backgroundColor);
        p.cardColor = o.optInt("card", p.cardColor);
        p.accentColor = o.optInt("accent", p.accentColor);
        p.textColor = o.optInt("text", p.textColor);
        p.fontFamily = o.optString("font", "SANS_SERIF");
        p.textScale = (float) o.optDouble("scale", 1.0);
        p.gaugeSize = o.optString("size", "NORMAL");
        JSONArray arr = o.optJSONArray("widgets");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject wo = arr.optJSONObject(i);
                if (wo != null) {
                    p.widgets.add(new GaugeWidget(
                            wo.optString("id"),
                            wo.optBoolean("analog", false),
                            wo.optInt("accent", 0)));
                }
            }
        }
        return p;
    }
}
