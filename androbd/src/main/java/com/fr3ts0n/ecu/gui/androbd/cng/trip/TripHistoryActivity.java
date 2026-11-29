package com.fr3ts0n.ecu.gui.androbd.cng.trip;

import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.fr3ts0n.ecu.gui.androbd.cng.engine.AltoObdHub;
import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager.FuelMode;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TripHistoryActivity extends AppCompatActivity {
    private AltoObdHub hub;
    private List<TripRecord> trips = new ArrayList<>();
    private TextView tvSummary;
    private ListView lvTrips;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hub = AltoObdHub.getInstance(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        tvSummary = new TextView(this);
        tvSummary.setTextSize(14f);
        tvSummary.setPadding(0, 0, 0, 12);
        root.addView(tvSummary);

        LinearLayout btnBar = new LinearLayout(this);
        Button btnSaveLive = new Button(this);
        btnSaveLive.setText("Save Live Trip");
        Button btnCsv = new Button(this);
        btnCsv.setText("Export CSV");
        Button btnCal = new Button(this);
        btnCal.setText("Calibrate");
        btnBar.addView(btnSaveLive);
        btnBar.addView(btnCsv);
        btnBar.addView(btnCal);
        root.addView(btnBar);

        lvTrips = new ListView(this);
        root.addView(lvTrips);
        setContentView(root);

        btnSaveLive.setOnClickListener(v -> {
            long id = hub.getTripComputer().resetTrip(true);
            Toast.makeText(this, id > 0 ? "Trip saved & reset" : "Drive further before saving", Toast.LENGTH_SHORT).show();
            reload();
        });

        btnCsv.setOnClickListener(v -> {
            if (trips.isEmpty()) {
                Toast.makeText(this, "No saved trips to export", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                File csv = TripCsvExporter.exportToCsv(this, trips);
                TripCsvExporter.shareCsv(this, csv);
            } catch (Exception e) {
                Toast.makeText(this, "CSV export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnCal.setOnClickListener(v -> showCalibrationDialog());

        lvTrips.setOnItemLongClickListener((p, v, pos, id) -> {
            TripRecord r = trips.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle("Delete Saved Trip?")
                    .setMessage(String.format(Locale.US, "Remove %.1f km trip record?", r.getTotalDistKm()))
                    .setPositiveButton("Delete", (d, w) -> {
                        hub.getTripComputer().getDbHelper().deleteTrip(r.id);
                        reload();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });

        reload();
    }

    private void reload() {
        trips = hub.getTripComputer().getDbHelper().getAllTrips();
        double totKm = 0, pKm = 0, pL = 0, cKm = 0, cKg = 0, totCost = 0;
        List<String> rows = new ArrayList<>();
        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm", Locale.US);
        for (TripRecord r : trips) {
            totKm += r.getTotalDistKm();
            pKm += r.petrolDistKm;
            pL += r.petrolUsedL;
            cKm += r.cngDistKm;
            cKg += r.cngUsedKg;
            totCost += r.getTotalCost();
            rows.add(String.format(Locale.US,
                    "%s | %.1f km (P:%.1f C:%.1f)
P: %.1f km/L (%.2fL) | CNG%s: %.1f km/kg (%.2fkg) | Rs %.0f",
                    fmt.format(new Date(r.startTimeMs)),
                    r.getTotalDistKm(), r.petrolDistKm, r.cngDistKm,
                    r.getPetrolAvgKmL(), r.petrolUsedL,
                    r.cngCalibrated ? "" : "(EST)",
                    r.getCngAvgKmKg(), r.cngUsedKg, r.getTotalCost()));
        }
        double avgP = pL > 0.05 ? pKm / pL : 0.0;
        double avgC = cKg > 0.05 ? cKm / cKg : 0.0;
        TripRecord live = hub.getTripComputer().getSnapshot();
        tvSummary.setText(String.format(Locale.US,
                "Active Trip: %.2f km | P: %.2fL | CNG%s: %.2fkg | Rs %.0f
"
                        + "History (%d trips): %.1f km | Total Spend: Rs %.0f
"
                        + "Lifetime Avg -> Petrol: %.1f km/L | CNG%s: %.1f km/kg",
                live.getTotalDistKm(), live.petrolUsedL, hub.getFuelManager().getCngSuffix(),
                live.cngUsedKg, live.getTotalCost(),
                trips.size(), totKm, totCost,
                avgP, hub.getFuelManager().getCngSuffix(), avgC));
        lvTrips.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
    }

    private void showCalibrationDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 16, 36, 16);

        TripRecord live = hub.getTripComputer().getSnapshot();
        EditText etEst = new EditText(this);
        etEst.setHint("App estimated fuel used (L or kg)");
        etEst.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        double suggestedEst = hub.getFuelManager().getActiveMode() == FuelMode.CNG ? live.cngUsedKg : live.petrolUsedL;
        if (suggestedEst > 0.05) etEst.setText(String.format(Locale.US, "%.2f", suggestedEst));

        EditText etAct = new EditText(this);
        etAct.setHint("Actual pump refuel amount (L or kg)");
        etAct.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(etEst);
        box.addView(etAct);

        new AlertDialog.Builder(this)
                .setTitle("Tank-to-Tank Calibration")
                .setMessage("Enter app-estimated consumption and actual refuelled amount to calibrate.")
                .setView(box)
                .setPositiveButton("Calibrate CNG", (d, w) -> applyCal(FuelMode.CNG, etEst, etAct))
                .setNeutralButton("Calibrate Petrol", (d, w) -> applyCal(FuelMode.PETROL, etEst, etAct))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyCal(FuelMode mode, EditText etEst, EditText etAct) {
        try {
            double est = Double.parseDouble(etEst.getText().toString().trim());
            double act = Double.parseDouble(etAct.getText().toString().trim());
            double k = hub.getFuelManager().applyRefuelCalibration(mode, est, act);
            Toast.makeText(this, String.format(Locale.US, "%s calibrated (K=%.3f)", mode.name(), k), Toast.LENGTH_LONG).show();
            reload();
        } catch (Exception e) {
            Toast.makeText(this, "Enter valid numeric values (> 0.05)", Toast.LENGTH_SHORT).show();
        }
    }
}
