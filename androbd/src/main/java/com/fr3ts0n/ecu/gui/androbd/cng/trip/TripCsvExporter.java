package com.fr3ts0n.ecu.gui.androbd.cng.trip;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class TripCsvExporter {
    private TripCsvExporter() {}

    public static File exportToCsv(Context context, List<TripRecord> trips) throws IOException {
        File dir = new File(context.getCacheDir(), "exports");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File out = new File(dir, "Alto800_Trips_" + ts + ".csv");
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

        try (FileWriter fw = new FileWriter(out)) {
            fw.write("ID,Start,End,DurationSec,TotalKm,PetrolKm,CNGKm,PetrolL,CNGKg,"
                    + "PetrolAvgKmL,CNGAvgKmKg,CNGStatus,PetrolCostINR,CNGCostINR,TotalCostINR,"
                    + "MaxSpeedKmh,MaxRPM,MaxCoolantC
");
            for (TripRecord r : trips) {
                fw.write(String.format(Locale.US,
                        "%d,%s,%s,%d,%.2f,%.2f,%.2f,%.3f,%.3f,%.2f,%.2f,%s,%.2f,%.2f,%.2f,%.1f,%.0f,%.1f
",
                        r.id,
                        fmt.format(new Date(r.startTimeMs)),
                        fmt.format(new Date(r.endTimeMs)),
                        r.durationSec,
                        r.getTotalDistKm(),
                        r.petrolDistKm,
                        r.cngDistKm,
                        r.petrolUsedL,
                        r.cngUsedKg,
                        r.getPetrolAvgKmL(),
                        r.getCngAvgKmKg(),
                        r.cngCalibrated ? "VALIDATED" : "EST",
                        r.petrolCost,
                        r.cngCost,
                        r.getTotalCost(),
                        r.maxSpeedKmh,
                        r.maxRpm,
                        r.maxCoolantC));
            }
        }
        return out;
    }

    public static void shareCsv(Context context, File csvFile) {
        Uri uri = FileProvider.getUriForFile(
                context, context.getPackageName() + ".provider", csvFile);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_SUBJECT, "Alto 800 Petrol/CNG Trip Report");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "Export Trips CSV"));
    }
}
