package com.fr3ts0n.ecu.gui.androbd.cng;

import com.fr3ts0n.ecu.gui.androbd.cng.fuel.FuelModeManager.FuelMode;
import com.fr3ts0n.ecu.gui.androbd.cng.trip.FuelCalculator;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FuelCalculatorTest {
    @Test
    public void alto800SpeedDensityCruiseSanity() {
        // 2500 RPM, 48 kPa MAP, 35C IAT, 82% VE on 796cc F8D
        double maf = FuelCalculator.estimateMafFromSpeedDensity(2500.0, 48.0, 35.0, 82.0);
        assertTrue("Expected realistic 796cc MAF 5..11 g/s, got " + maf, maf > 5.0 && maf < 11.0);

        double petrolLh = FuelCalculator.computeFuelRatePerHour(FuelMode.PETROL, 0.0, maf, 1.0);
        double petrolKmL = FuelCalculator.computeInstantEconomy(60.0, petrolLh);
        assertTrue("Expected Alto petrol cruise 15..30 km/L, got " + petrolKmL, petrolKmL > 15.0 && petrolKmL < 30.0);

        double cngKgh = FuelCalculator.computeFuelRatePerHour(FuelMode.CNG, 0.0, maf, 1.0);
        double cngKmKg = FuelCalculator.computeInstantEconomy(60.0, cngKgh);
        assertTrue("Expected Alto CNG cruise 22..45 km/kg, got " + cngKmKg, cngKmKg > 22.0 && cngKmKg < 45.0);
    }

    @Test
    public void directObdFuelRateTakesPrecedenceForPetrol() {
        double rate = FuelCalculator.computeFuelRatePerHour(FuelMode.PETROL, 3.2, 12.0, 1.05);
        assertEquals(3.36, rate, 0.001);
    }

    @Test
    public void stationaryVehicleReturnsZeroInstantEconomy() {
        assertEquals(0.0, FuelCalculator.computeInstantEconomy(0.5, 0.8), 0.0001);
    }
}
