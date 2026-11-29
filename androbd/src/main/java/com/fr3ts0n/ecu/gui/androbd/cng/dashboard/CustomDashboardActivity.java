package com.fr3ts0n.ecu.gui.androbd.cng.dashboard;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.fr3ts0n.ecu.gui.androbd.R;
import com.fr3ts0n.ecu.gui.androbd.cng.engine.AltoObdHub;
import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager.FuelMode;
import com.fr3ts0n.ecu.gui.androbd.cng.settings.AltoSettingsActivity;
import com.fr3ts0n.ecu.gui.androbd.cng.settings.AltoSettingsManager;
import com.fr3ts0n.ecu.gui.androbd.cng.settings.DiagnosticsActivity;
import com.fr3ts0n.ecu.gui.androbd.cng.trip.TripHistoryActivity;

import java.util.List;

public class CustomDashboardActivity extends AppCompatActivity {
    private AltoObdHub hub;
    private AltoSettingsManager settings;
    private DashboardProfile activeProfile;
    private GridLayoutManager gridLayout;
    private GaugeWidgetAdapter adapter;
    private View rootView;
    private Button btnFuelMode;
    private Button btnTripToggle;
    private TextView tvAlertBanner;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private long lastBeepMs = 0L;

    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            hub.refreshFromPidPvs(System.currentTimeMillis());
            adapter.notifyDataSetChanged();
            updateFuelButton();
            updateAlerts();
            uiHandler.postDelayed(this, 500L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_custom_dashboard);

        hub = AltoObdHub.getInstance(this);
        settings = hub.getSettingsManager();
        activeProfile = settings.loadActiveProfile();

        rootView = findViewById(R.id.dash_root);
        btnFuelMode = findViewById(R.id.btn_fuel_mode);
        btnTripToggle = findViewById(R.id.btn_trip_toggle);
        tvAlertBanner = findViewById(R.id.tv_alert_banner);
        RecyclerView rv = findViewById(R.id.rv_dashboard);

        gridLayout = new GridLayoutManager(this, resolveSpanCount());
        rv.setLayoutManager(gridLayout);
        adapter = new GaugeWidgetAdapter(activeProfile, hub, this::showWidgetActionDialog);
        rv.setAdapter(adapter);
        applyProfileStyling();

        // Long-press drag-and-drop gauge rearrangement
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView r,
                                  @NonNull RecyclerView.ViewHolder a,
                                  @NonNull RecyclerView.ViewHolder b) {
                adapter.swap(a.getBindingAdapterPosition(), b.getBindingAdapterPosition());
                settings.saveProfile(activeProfile);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {}
        }).attachToRecyclerView(rv);

        btnFuelMode.setOnClickListener(v -> {
            hub.getFuelManager().toggleMode();
            updateFuelButton();
        });

        btnTripToggle.setText(hub.getTripComputer().isRunning() ? "Pause" : "Resume");
        btnTripToggle.setOnClickListener(v -> {
            if (hub.getTripComputer().isRunning()) {
                hub.getTripComputer().pause();
                btnTripToggle.setText("Resume");
            } else {
                hub.getTripComputer().start();
                btnTripToggle.setText("Pause");
            }
        });

        findViewById(R.id.btn_trip_reset).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Trip Reset")
                .setMessage("Save current Petrol/CNG trip to history before resetting?")
                .setPositiveButton("Save & Reset", (d, w) -> {
                    hub.getTripComputer().resetTrip(true);
                    Toast.makeText(this, "Trip saved to history", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Reset Only", (d, w) -> hub.getTripComputer().resetTrip(false))
                .setNegativeButton("Cancel", null)
                .show());

        findViewById(R.id.btn_customize).setOnClickListener(v -> showCustomizeMenu());
    }

    @Override
    protected void onResume() {
        super.onResume();
        uiHandler.post(refreshTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        uiHandler.removeCallbacks(refreshTask);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        gridLayout.setSpanCount(resolveSpanCount());
    }

    private int resolveSpanCount() {
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        return landscape ? activeProfile.landscapeColumns : activeProfile.portraitColumns;
    }

    private void applyProfileStyling() {
        setTitle("Dashboard: " + activeProfile.name);
        rootView.setBackgroundColor(activeProfile.backgroundColor);
        gridLayout.setSpanCount(resolveSpanCount());
        adapter.setProfile(activeProfile);
    }

    private void updateFuelButton() {
        FuelMode m = hub.getFuelManager().getActiveMode();
        if (m == FuelMode.CNG) {
            btnFuelMode.setText("CNG" + hub.getFuelManager().getCngSuffix());
            btnFuelMode.setBackgroundColor(Color.parseColor("#00897B"));
        } else {
            btnFuelMode.setText("PETROL");
            btnFuelMode.setBackgroundColor(Color.parseColor("#EF6C00"));
        }
    }

    private void updateAlerts() {
        List<String> alerts = hub.getActiveAlerts();
        if (!alerts.isEmpty()) {
            tvAlertBanner.setVisibility(View.VISIBLE);
            tvAlertBanner.setBackgroundColor(Color.parseColor("#B71C1C"));
            tvAlertBanner.setText(TextUtils.join("  |  ", alerts));
            if (settings.isAudibleAlertEnabled() && System.currentTimeMillis() - lastBeepMs > 5000L) {
                lastBeepMs = System.currentTimeMillis();
                ToneGenerator tg = null;
                try {
                    tg = new ToneGenerator(AudioManager.STREAM_ALARM, 80);
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200);
                } catch (Exception ignored) {
                }
            }
        } else if (hub.shouldPromptCngSwitchover()) {
            tvAlertBanner.setVisibility(View.VISIBLE);
            tvAlertBanner.setBackgroundColor(Color.parseColor("#1B5E20"));
            tvAlertBanner.setText("Engine warm (>40°C) — tap PETROL if Lovato EXR switched to CNG");
        } else {
            tvAlertBanner.setVisibility(View.GONE);
        }
    }

    private void showWidgetActionDialog(int position) {
        if (position < 0 || position >= activeProfile.widgets.size()) return;
        DashboardProfile.GaugeWidget w = activeProfile.widgets.get(position);
        String[] actions = {
            w.analog ? "Switch to Digital Card" : "Switch to Analog Gauge",
            "Change Gauge Accent Color",
            "Remove Gauge from Dashboard"
        };
        new AlertDialog.Builder(this)
                .setTitle("Gauge: " + w.metricId)
                .setItems(actions, (d, idx) -> {
                    if (idx == 0) {
                        w.analog = !w.analog;
                        settings.saveProfile(activeProfile);
                        adapter.notifyItemChanged(position);
                    } else if (idx == 1) {
                        pickSingleGaugeColor(w, position);
                    } else {
                        activeProfile.widgets.remove(position);
                        settings.saveProfile(activeProfile);
                        adapter.notifyItemRemoved(position);
                    }
                }).show();
    }

    private void pickSingleGaugeColor(DashboardProfile.GaugeWidget w, int pos) {
        String[] labels = {"Profile Default", "Cyan", "Amber", "Emerald", "Crimson", "White"};
        int[] colors = {0, 0xFF00E5FF, 0xFFFFB300, 0xFF00E676, 0xFFFF1744, 0xFFFFFFFF};
        new AlertDialog.Builder(this).setTitle("Gauge Color").setItems(labels, (d, i) -> {
            w.customAccent = colors[i];
            settings.saveProfile(activeProfile);
            adapter.notifyItemChanged(pos);
        }).show();
    }

    private void showCustomizeMenu() {
        String[] options = {
            "Switch Template (Classic / Sport / Minimal / Digital)",
            "Add / Remove Gauges",
            "Columns (1-4 for Current Orientation)",
            "Gauge Size, Font & Text Scale",
            "Theme Colors (Background / Card / Accent)",
            "Profiles (Switch / Save As / Delete)",
            "Open Trip History & CSV Export",
            "Open Vehicle Diagnostics & DTCs",
            "Open Alto CNG Settings & Alerts"
        };
        new AlertDialog.Builder(this)
                .setTitle("Dashboard & Tools")
                .setItems(options, (d, which) -> {
                    switch (which) {
                        case 0: pickTemplate(); break;
                        case 1: editWidgetSelection(); break;
                        case 2: pickColumns(); break;
                        case 3: pickStyleOptions(); break;
                        case 4: pickColorTheme(); break;
                        case 5: manageProfiles(); break;
                        case 6: startActivity(new Intent(this, TripHistoryActivity.class)); break;
                        case 7: startActivity(new Intent(this, DiagnosticsActivity.class)); break;
                        case 8: startActivity(new Intent(this, AltoSettingsActivity.class)); break;
                        default: break;
                    }
                }).show();
    }

    private void pickTemplate() {
        String[] names = {"Classic", "Sport", "Minimal", "Digital"};
        new AlertDialog.Builder(this).setTitle("Select Template").setItems(names, (d, i) -> {
            activeProfile = (i == 0) ? DashboardTemplates.classic()
                    : (i == 1) ? DashboardTemplates.sport()
                    : (i == 2) ? DashboardTemplates.minimal()
                    : DashboardTemplates.digital();
            settings.saveProfile(activeProfile);
            settings.setActiveProfileName(activeProfile.name);
            applyProfileStyling();
        }).show();
    }

    private void editWidgetSelection() {
        boolean[] checked = new boolean[DashboardTemplates.ALL_METRIC_IDS.length];
        for (int i = 0; i < DashboardTemplates.ALL_METRIC_IDS.length; i++) {
            String id = DashboardTemplates.ALL_METRIC_IDS[i];
            for (DashboardProfile.GaugeWidget w : activeProfile.widgets) {
                if (w.metricId.equals(id)) {
                    checked[i] = true;
                    break;
                }
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Add / Remove Gauges (Drag cards to reorder)")
                .setMultiChoiceItems(DashboardTemplates.ALL_METRIC_IDS, checked,
                        (d, idx, isChecked) -> checked[idx] = isChecked)
                .setPositiveButton("Apply", (d, w) -> {
                    activeProfile.widgets.clear();
                    for (int i = 0; i < DashboardTemplates.ALL_METRIC_IDS.length; i++) {
                        if (checked[i]) {
                            String id = DashboardTemplates.ALL_METRIC_IDS[i];
                            boolean defaultAnalog = "RPM".equals(id) || "SPEED".equals(id) || "COOLANT".equals(id);
                            activeProfile.widgets.add(new DashboardProfile.GaugeWidget(id, defaultAnalog, 0));
                        }
                    }
                    settings.saveProfile(activeProfile);
                    applyProfileStyling();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickColumns() {
        String[] cols = {"1 Column", "2 Columns", "3 Columns", "4 Columns"};
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        new AlertDialog.Builder(this)
                .setTitle(land ? "Landscape Columns (1-4)" : "Portrait Columns (1-4)")
                .setItems(cols, (d, i) -> {
                    if (land) activeProfile.landscapeColumns = i + 1;
                    else activeProfile.portraitColumns = i + 1;
                    settings.saveProfile(activeProfile);
                    applyProfileStyling();
                }).show();
    }

    private void pickStyleOptions() {
        String[] choices = {
            "Gauge Size: Compact", "Gauge Size: Normal", "Gauge Size: Large",
            "Font: Sans-Serif", "Font: Monospace", "Font: Serif",
            "Text Size: Small (0.85x)", "Text Size: Normal (1.0x)", "Text Size: Large (1.25x)"
        };
        new AlertDialog.Builder(this).setTitle("Size, Font & Text Scale").setItems(choices, (d, i) -> {
            if (i == 0) activeProfile.gaugeSize = "COMPACT";
            else if (i == 1) activeProfile.gaugeSize = "NORMAL";
            else if (i == 2) activeProfile.gaugeSize = "LARGE";
            else if (i == 3) activeProfile.fontFamily = "SANS_SERIF";
            else if (i == 4) activeProfile.fontFamily = "MONOSPACE";
            else if (i == 5) activeProfile.fontFamily = "SERIF";
            else if (i == 6) activeProfile.textScale = 0.85f;
            else if (i == 7) activeProfile.textScale = 1.0f;
            else activeProfile.textScale = 1.25f;
            settings.saveProfile(activeProfile);
            applyProfileStyling();
        }).show();
    }

    private void pickColorTheme() {
        String[] themes = {"Midnight Cyan", "Racing Red", "CNG Emerald", "Daylight High-Contrast"};
        new AlertDialog.Builder(this).setTitle("Dashboard Color Theme").setItems(themes, (d, i) -> {
            if (i == 0) {
                activeProfile.backgroundColor = 0xFF10141A;
                activeProfile.cardColor = 0xFF1B222C;
                activeProfile.accentColor = 0xFF00E5FF;
                activeProfile.textColor = Color.WHITE;
            } else if (i == 1) {
                activeProfile.backgroundColor = 0xFF0A0A0D;
                activeProfile.cardColor = 0xFF1E1316;
                activeProfile.accentColor = 0xFFFF1744;
                activeProfile.textColor = Color.WHITE;
            } else if (i == 2) {
                activeProfile.backgroundColor = 0xFF071A15;
                activeProfile.cardColor = 0xFF102E26;
                activeProfile.accentColor = 0xFF00E676;
                activeProfile.textColor = Color.WHITE;
            } else {
                activeProfile.backgroundColor = 0xFFF2F4F7;
                activeProfile.cardColor = Color.WHITE;
                activeProfile.accentColor = 0xFF1565C0;
                activeProfile.textColor = 0xFF111111;
            }
            settings.saveProfile(activeProfile);
            applyProfileStyling();
        }).show();
    }

    private void manageProfiles() {
        String[] actions = {"Switch Profile", "Save Current Layout As New Profile", "Delete Current Profile"};
        new AlertDialog.Builder(this).setTitle("Dashboard Profiles").setItems(actions, (d, idx) -> {
            if (idx == 0) {
                List<String> names = settings.listProfileNames();
                String[] arr = names.toArray(new String[0]);
                new AlertDialog.Builder(this).setTitle("Select Profile").setItems(arr, (d2, i) -> {
                    settings.setActiveProfileName(arr[i]);
                    activeProfile = settings.loadActiveProfile();
                    applyProfileStyling();
                }).show();
            } else if (idx == 1) {
                EditText et = new EditText(this);
                et.setHint("Profile name (e.g., Highway Night)");
                new AlertDialog.Builder(this).setTitle("Save Profile As").setView(et)
                        .setPositiveButton("Save", (d2, w) -> {
                            String n = et.getText().toString().trim();
                            if (!n.isEmpty()) {
                                activeProfile.name = n;
                                settings.saveProfile(activeProfile);
                                settings.setActiveProfileName(n);
                                applyProfileStyling();
                                Toast.makeText(this, "Saved profile: " + n, Toast.LENGTH_SHORT).show();
                            }
                        }).setNegativeButton("Cancel", null).show();
            } else {
                settings.deleteProfile(activeProfile.name);
                activeProfile = settings.loadActiveProfile();
                applyProfileStyling();
            }
        }).show();
    }
}
