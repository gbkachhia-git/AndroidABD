package com.fr3ts0n.ecu.gui.androbd.cng;

import com.fr3ts0n.ecu.gui.androbd.cng.settings.AlertEvaluator;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AlertEvaluatorTest {
    @Test
    public void triggersOverheatHighRpmAndLowVoltage() {
        AlertEvaluator ev = new AlertEvaluator(98.0, 105.0, 4500.0, 12.1, 14.8);
        List<String> alerts = ev.evaluate(4800.0, 107.0, 11.7, true);
        assertEquals(3, alerts.size());
        assertTrue(alerts.get(0).contains("CRITICAL OVERHEAT"));
        assertTrue(alerts.get(1).contains("HIGH RPM"));
        assertTrue(alerts.get(2).contains("LOW BATTERY"));
    }

    @Test
    public void silentWhenDisconnected() {
        AlertEvaluator ev = new AlertEvaluator(98.0, 105.0, 4500.0, 12.1, 14.8);
        assertTrue(ev.evaluate(6000.0, 115.0, 10.5, false).isEmpty());
    }
}
