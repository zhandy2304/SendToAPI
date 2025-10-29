package senddatatoapi_trueblue;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class LogHelper {
    private static final String LOG_FOLDER = "logs/";
    private static final String META_FOLDER = "logs/meta/";

    public static void log(String message) {
        try {
            Date now = new Date();

            // Format nama hari dan tanggal hari ini
            String dayName = new SimpleDateFormat("EEEE", new Locale("id", "ID")).format(now); // contoh: "Jumat"
            String todayDate = new SimpleDateFormat("yyyy-MM-dd").format(now); // contoh: "2025-05-23"
            String logFilename = LOG_FOLDER + dayName + ".txt";
            String metaFilename = META_FOLDER + dayName + ".meta";

            // Buat folder jika belum ada
            new File(LOG_FOLDER).mkdirs();
            new File(META_FOLDER).mkdirs();

            File metaFile = new File(metaFilename);
            boolean shouldClearLog = true;

            // Jika file meta ada, cek tanggalnya
            if (metaFile.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(metaFile))) {
                    String lastDate = reader.readLine();
                    if (todayDate.equals(lastDate)) {
                        shouldClearLog = false; // Tidak perlu kosongkan log
                    }
                }
            }

            // Jika perlu kosongkan log
            if (shouldClearLog) {
                try (FileWriter clearWriter = new FileWriter(logFilename, false)) {
                    clearWriter.write(""); // kosongkan file log
                }
                // Simpan tanggal hari ini ke file meta
                try (FileWriter metaWriter = new FileWriter(metaFile)) {
                    metaWriter.write(todayDate);
                }
            }

            // Tulis pesan log
            String time = new SimpleDateFormat("HH:mm:ss").format(now);
            String fullMessage = "[" + time + "] " + message;

            try (FileWriter writer = new FileWriter(logFilename, true)) {
                writer.write(fullMessage + "\n");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
