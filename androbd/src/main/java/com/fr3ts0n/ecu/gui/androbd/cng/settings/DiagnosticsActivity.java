package com.fr3ts0n.ecu.gui.androbd.cng.settings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.fr3ts0n.ecu.EcuCodeItem;
import com.fr3ts0n.ecu.gui.androbd.CommService;
import com.fr3ts0n.ecu.gui.androbd.cng.engine.AltoObdHub;
import com.fr3ts0n.ecu.prot.obd.ObdProt;

import java.util.List;
import java.util.Locale;

public class DiagnosticsActivity extends AppCompatActivity {
    private AltoObdHub hub;
    private TextView tvSensors;
    private TextView tvDtcs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 750L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hub = AltoObdHub.getInstance(this);

        ScrollView sc = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        LinearLayout bar = new LinearLayout(this);
        Button btnRead = new Button(this);
        btnRead.setText("Read DTCs");
        Button btnClear = new Button(this);
        btnClear.setText("Clear DTCs");
        Button btnLive = new Button(this);
        btnLive.setText("Live PIDs");
        bar.addView(btnRead);
        bar.addView(btnClear);
        bar.addView(btnLive);
        root.addView(bar);

        tvSensors = new TextView(this);
        tvSensors.setTextSize(14f);
        tvSensors.setPadding(0, 16, 0, 0);
        tvDtcs = new TextView(this);
        tvDtcs.setTextSize(14f);
        tvDtcs.setPadding(0, 24, 0, 0);
        root.addView(tvSensors);
        root.addView(tvDtcs);
        sc.addView(root);
        setContentView(sc);

        btnRead.setOnClickListener(v -> {
            CommService.elm.setService(ObdProt.OBD_SVC_READ_CODES);
            Toast.makeText(this, "Reading ECU fault codes...", Toast.LENGTH_SHORT).show();
        });

        btnLive.setOnClickListener(v -> {
            CommService.elm.setService(ObdProt.OBD_SVC_DATA);
            Toast.makeText(this, "Resuming live sensor stream", Toast.LENGTH_SHORT).show();
        });

        btnClear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Clear Fault Codes")
                .setMessage("Reset MIL and clear stored OBD-II fault codes from the Alto 800 ECU?")
                .setPositiveButton("Clear Codes", (d, w) -> {
                    CommService.elm.setService(ObdProt.OBD_SVC_CLEAR_CODES);
                    CommService.elm.setService(ObdProt.OBD_SVC_READ_CODES);
                    Toast.makeText(this, "Clear fault codes command sent", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(poll);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(poll);
    }

    private void render() {
        hub.refreshFromPidPvs(System.currentTimeMillis());
        List<String> alerts = hub.getActiveAlerts();
        String alertText = alerts.isEmpty() ? "None" : TextUtils.join("; ", alerts);

        tvSensors.setText(String.format(Locale.US,
                "CONNECTION & COMM QUALITY
"
                        + "• Adapter: %s | ELM State: %s
"
                        + "• Communication Quality: %s

"
                        + "ALTO 800 LIVE SENSORS
"
                        + "• RPM: %.0f rpm | Speed: %.0f km/h
"
                        + "• Coolant Temp: %.1f °C | Intake Air Temp: %.1f °C
"
                        + "• Intake MAP: %.1f kPa | Direct MAF: %.2f g/s
"
                        + "• Effective MAF (SD/Trim): %.2f g/s
"
                        + "• Throttle: %.1f%% | Engine Load: %.1f%%
"
                        + "• STFT B1: %.1f%% | LTFT B1: %.1f%%
"
                        + "• ECU Battery Voltage: %.2f V
"
                        + "• Lovato EXR Gas Pressure/Temp: N/A (No diagnostic cable)
"
                        + "• Active Alerts: %s",
                hub.connectionLabel, hub.getElmStatus(), hub.getCommQualityLabel(),
                hub.rpm, hub.speedKmh, hub.coolantC, hub.iatC,
                hub.mapKpa, hub.directMafGs, hub.effectiveMafGs,
                hub.throttlePct, hub.engineLoadPct, hub.stftPct, hub.ltftPct,
                hub.voltageV, alertText));

        StringBuilder sb = new StringBuilder("DIAGNOSTIC TROUBLE CODES (DTC)
");
        if (ObdProt.tCodes.isEmpty()) {
            sb.append("• No fault codes currently loaded (tap Read DTCs while connected).");
        } else {
            for (Object obj : ObdProt.tCodes.values()) {
                if (obj instanceof EcuCodeItem) {
                    EcuCodeItem item = (EcuCodeItem) obj;
                    sb.append("• ")
                            .append(item.get(EcuCodeItem.FID_CODE))
                            .append(" — ")
                            .append(item.get(EcuCodeItem.FID_DESCRIPT))
                            .append("
");
                }
            }
        }
        tvDtcs.setText(sb.toString());
    }
}
