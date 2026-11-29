package com.fr3ts0n.ecu.gui.androbd.cng.settings;

import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fr3ts0n.ecu.gui.androbd.cng.engine.AltoObdHub;
import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager;

public class AltoSettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AltoObdHub hub = AltoObdHub.getInstance(this);
        FuelModeManager fm = hub.getFuelManager();
        AltoSettingsManager sm = hub.getSettingsManager();

        ScrollView sc = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 24, 28, 24);

        CheckBox cbReconnect = new CheckBox(this);
        cbReconnect.setText("Auto-reconnect last ELM327 Bluetooth adapter on drop");
        cbReconnect.setChecked(sm.isAutoReconnectEnabled());
        root.addView(cbReconnect);

        CheckBox cbAudible = new CheckBox(this);
        cbAudible.setText("Play audible beep on active alerts");
        cbAudible.setChecked(sm.isAudibleAlertEnabled());
        root.addView(cbAudible);

        EditText etVe = addField(root, "Alto 800 Volumetric Efficiency (%)", fm.getVolumetricEfficiency());
        EditText etPk = addField(root, "Petrol Calibration Multiplier (K)", fm.getPetrolFactor());
        EditText etCk = addField(root, "CNG Calibration Multiplier (K)", fm.getCngFactor());
        EditText etPPrice = addField(root, "Petrol Price (Rs/L)", fm.getPetrolPrice());
        EditText etCPrice = addField(root, "CNG Price (Rs/kg)", fm.getCngPrice());
        EditText etPRem = addField(root, "Estimated Petrol Remaining (L)", fm.getPetrolRemainingL());
        EditText etCRem = addField(root, "Estimated CNG Remaining (kg)", fm.getCngRemainingKg());
        EditText etSwitch = addField(root, "Lovato EXR Switchover Prompt Coolant (°C)", fm.getSwitchoverPromptTempC());
        EditText etCoolWarn = addField(root, "Coolant Warning Threshold (°C)", sm.getCoolantWarnC());
        EditText etCoolCrit = addField(root, "Coolant Critical Overheat Threshold (°C)", sm.getCoolantCritC());
        EditText etRpm = addField(root, "High RPM Alert Threshold", sm.getRpmWarn());
        EditText etLowV = addField(root, "Low Battery Voltage Alert (V)", sm.getLowVoltWarn());
        EditText etHighV = addField(root, "High Battery Voltage Alert (V)", sm.getHighVoltWarn());

        Button btnSave = new Button(this);
        btnSave.setText("Save Alto CNG Settings");
        btnSave.setOnClickListener(v -> {
            try {
                fm.saveConfig(f(etVe), f(etPk), f(etCk), f(etPPrice), f(etCPrice),
                        f(etPRem), f(etCRem), f(etSwitch));
                sm.saveAlerts(cbReconnect.isChecked(), cbAudible.isChecked(),
                        f(etCoolWarn), f(etCoolCrit), f(etRpm), f(etLowV), f(etHighV));
                Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
                finish();
            } catch (Exception e) {
                Toast.makeText(this, "Please enter valid numeric values", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(btnSave);

        sc.addView(root);
        setContentView(sc);
    }

    private EditText addField(LinearLayout parent, String label, double val) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setPadding(0, 12, 0, 0);
        parent.addView(tv);
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setText(String.valueOf(val));
        parent.addView(et);
        return et;
    }

    private float f(EditText et) {
        return Float.parseFloat(et.getText().toString().trim());
    }
}
