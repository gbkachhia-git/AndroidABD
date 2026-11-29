package com.fr3ts0n.ecu.gui.androbd.cng.trip;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class TripDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "alto_cng_trips.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "trips";

    public TripDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "start_ms INTEGER, end_ms INTEGER, duration_sec INTEGER,"
                + "petrol_dist REAL, cng_dist REAL,"
                + "petrol_used REAL, cng_used REAL,"
                + "petrol_cost REAL, cng_cost REAL,"
                + "cng_calibrated INTEGER,"
                + "max_speed REAL, max_rpm REAL, max_coolant REAL, notes TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    public long insertTrip(TripRecord r) {
        ContentValues cv = new ContentValues();
        cv.put("start_ms", r.startTimeMs);
        cv.put("end_ms", r.endTimeMs);
        cv.put("duration_sec", r.durationSec);
        cv.put("petrol_dist", r.petrolDistKm);
        cv.put("cng_dist", r.cngDistKm);
        cv.put("petrol_used", r.petrolUsedL);
        cv.put("cng_used", r.cngUsedKg);
        cv.put("petrol_cost", r.petrolCost);
        cv.put("cng_cost", r.cngCost);
        cv.put("cng_calibrated", r.cngCalibrated ? 1 : 0);
        cv.put("max_speed", r.maxSpeedKmh);
        cv.put("max_rpm", r.maxRpm);
        cv.put("max_coolant", r.maxCoolantC);
        cv.put("notes", r.notes == null ? "" : r.notes);
        return getWritableDatabase().insert(TABLE, null, cv);
    }

    public List<TripRecord> getAllTrips() {
        List<TripRecord> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                TABLE, null, null, null, null, null, "start_ms DESC")) {
            while (c.moveToNext()) {
                TripRecord r = new TripRecord();
                r.id = c.getLong(0);
                r.startTimeMs = c.getLong(1);
                r.endTimeMs = c.getLong(2);
                r.durationSec = c.getLong(3);
                r.petrolDistKm = c.getDouble(4);
                r.cngDistKm = c.getDouble(5);
                r.petrolUsedL = c.getDouble(6);
                r.cngUsedKg = c.getDouble(7);
                r.petrolCost = c.getDouble(8);
                r.cngCost = c.getDouble(9);
                r.cngCalibrated = c.getInt(10) == 1;
                r.maxSpeedKmh = c.getDouble(11);
                r.maxRpm = c.getDouble(12);
                r.maxCoolantC = c.getDouble(13);
                r.notes = c.getString(14);
                list.add(r);
            }
        }
        return list;
    }

    public void deleteTrip(long id) {
        getWritableDatabase().delete(TABLE, "id=?", new String[]{String.valueOf(id)});
    }
}
