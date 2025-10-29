package senddatatoapi_trueblue;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class ConfigLoader {

    private static Properties properties = new Properties();

    public ConfigLoader(String filePath) {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            properties.load(fis);
        } catch (IOException e) {
            System.err.println("Gagal membaca file konfigurasi: " + e.getMessage());
        }
    }

    public String get(String key) {
        return properties.getProperty(key);
    }
}
