package com.fr3ts0n.ecu.gui.androbd.cng.trip;

public class TripRecord {
    public long id;
    public long startTimeMs;
    public long endTimeMs;
    public long durationSec;
    public double petrolDistKm;
    public double cngDistKm;
    public double petrolUsedL;
    public double cngUsedKg;
    public double petrolCost;
    public double cngCost;
    public boolean cngCalibrated;
    public double maxSpeedKmh;
    public double maxRpm;
    public double maxCoolantC;
    public String notes = "";

    public double getTotalDistKm() { return petrolDistKm + cngDistKm; }
    public double getTotalCost() { return petrolCost + cngCost; }
    public double getPetrolAvgKmL() { return petrolUsedL > 0.005 ? (petrolDistKm / petrolUsedL) : 0.0; }
    public double getCngAvgKmKg() { return cngUsedKg > 0.005 ? (cngDistKm / cngUsedKg) : 0.0; }
}
