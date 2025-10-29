package senddatatoapi_thepeak;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.classic.methods.HttpPut;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.json.JSONObject;
import java.io.File;
import java.util.function.Consumer;
import org.apache.hc.core5.http.io.entity.StringEntity;

public class API {
    private final String uid;
    private final String token;
    private final String locCode;

    public API(String uid, String token, String locCode) {
        this.uid = uid;
        this.token = token;
        this.locCode = locCode;
    }

    private File compressImage(File inputFile, Consumer<String> logger) throws IOException {
        BufferedImage image = ImageIO.read(inputFile);
        if (image == null) return inputFile; // File bukan image

        File compressedFile = File.createTempFile("compressed_", ".jpg");
        float quality = 0.7f;

        // Kompres dengan kualitas menurun hingga < 500KB
        while (quality > 0.1f) {
            try (FileOutputStream fos = new FileOutputStream(compressedFile);
                 ImageOutputStream ios = ImageIO.createImageOutputStream(fos)) {
                ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
                writer.setOutput(ios);

                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);

                writer.write(null, new IIOImage(image, null, null), param);
                writer.dispose();
            }

            if (compressedFile.length() < 500_000) {
                logger.accept("Kompresi sukses dengan kualitas: " + quality);
                return compressedFile;
            }

            quality -= 0.1f;
        }

        logger.accept("Tidak bisa dikompresi di bawah 500KB, kirim original.");
        return inputFile;
    }

    public int sendToApiIn(String idTrx, long checkIn, String card_number, String posin, String filename_image,
            String vehicle, String nopol, Consumer<String> logger) throws Exception {
        
        String urlStr = "https://ottoparking.id/api/vendors/parkings/" + uid + "/in";
        HttpPost httpPost = new HttpPost(urlStr);
        
        String imagePathOrigin = null;

        // Build multipart form data
        MultipartEntityBuilder builder = MultipartEntityBuilder.create();
        builder.addTextBody("transaction_id", locCode + idTrx, ContentType.TEXT_PLAIN);
        builder.addTextBody("check_in", String.valueOf(checkIn), ContentType.TEXT_PLAIN);
        builder.addTextBody("card_number", String.valueOf(card_number), ContentType.TEXT_PLAIN);
        builder.addTextBody("pos_in", String.valueOf(posin), ContentType.TEXT_PLAIN);
        builder.addTextBody("category", String.valueOf(vehicle), ContentType.TEXT_PLAIN);
        builder.addTextBody("plate_number", String.valueOf(nopol), ContentType.TEXT_PLAIN);
      
        
        // Untuk Intermark
//        if (posin.equals("PM LG")) {
//            imagePathOrigin = "Z://FotoPMLG/" + card_number + "-" + idTrx + ".jpg";
//            builder.addBinaryBody("plate_number_image", new File(imagePathOrigin), ContentType.IMAGE_PNG, imagePathOrigin);
//        } else if (posin.equals("PM LOADING")) {
//            imagePathOrigin = "Z://FotoPMLoading/" + card_number + "-" + idTrx + ".jpg";
//            builder.addBinaryBody("plate_number_image", new File(imagePathOrigin), ContentType.IMAGE_PNG, imagePathOrigin);
//        } else if (posin.equals("PM MOTOR")) {
//            imagePathOrigin = "Z://FotoPMMotor/" + card_number + "-" + idTrx + ".jpg";
//            builder.addBinaryBody("plate_number_image", new File(imagePathOrigin), ContentType.IMAGE_PNG, imagePathOrigin);
//        }

        // Untuk The Peak
        if (!filename_image.equals("")){
            builder.addTextBody("filename", String.valueOf(filename_image), ContentType.TEXT_PLAIN);
            if (posin.equals("PM MOBIL")) {
                imagePathOrigin = "\\\\192.168.111.12\\Otto-parking\\pm_mobil\\" + filename_image;
                logger.accept("Location File" + imagePathOrigin);
            } else if (posin.equals("PM MOTOR")) {
                imagePathOrigin = "\\\\192.168.111.12\\Otto-parking\\pm\\" + filename_image;
                logger.accept("Location File" + imagePathOrigin);
            } 
        } else {
            imagePathOrigin = null;
        }
        
        if (imagePathOrigin != null) {
        File imageFile = new File(imagePathOrigin);
        logger.accept("File Bisa Dibaca?" + imageFile.canRead());
            if (imageFile.exists()) {
                File fileToSend = imageFile;
                if (imageFile.length() > 500_000) {
                    logger.accept("File terlalu besar, mencoba kompresi: " + imageFile.length());
                    fileToSend = compressImage(imageFile, logger);
                }

                builder.addBinaryBody("plate_number_image", fileToSend, ContentType.IMAGE_JPEG, fileToSend.getName());
            } else {
                logger.accept("Gambar tidak ditemukan, tidak dikirim: " + imagePathOrigin);
            }
        }

    
        HttpEntity multipart = builder.build();
        httpPost.setEntity(multipart);
        httpPost.setHeader("Authorization", "Bearer " + token);
        httpPost.setHeader("Accept", "application/json");

        try (CloseableHttpClient client = HttpClients.createDefault();
             CloseableHttpResponse response = client.execute(httpPost)) {

            int statusCode = response.getCode();
            String responseBody = EntityUtils.toString(response.getEntity());

            logger.accept("Response (" + statusCode + "): " + responseBody);

            // Cek jika error 422 dengan pesan duplikat transaksi
            if (statusCode == 422 && responseBody.contains("The transaction id has already been taken")) {
                logger.accept("Transaksi sudah terkirim sebelumnya: " + locCode + idTrx);
            }

            return statusCode;
        }
    }
    
    public int sendToApiOut(String id_trx, long dateout, String vehicle, String cost, String paymentby,
                            String posout, Consumer<String> logger) throws Exception {
        String urlStr = "https://ottoparking.id/api/vendors/parkings/" + locCode + id_trx;
        HttpPut httpPut = new HttpPut(urlStr);
        logger.accept(urlStr);

        // Buat JSON payload
        JSONObject vehicleJson = new JSONObject();
        vehicleJson.put("category", vehicle);

        JSONObject payload = new JSONObject();
        payload.put("check_out", dateout);
        payload.put("status", "complete");
        payload.put("price", cost);
        payload.put("payment_method", paymentby);
//        payload.put("vehicle", vehicleJson);
        payload.put("pos_out", posout);

        // Logging JSON
         logger.accept("Data JSON yang dikirim: " + payload.toString(2));

        // Kirim sebagai application/json
        StringEntity entity = new StringEntity(payload.toString(), ContentType.APPLICATION_JSON);
        httpPut.setEntity(entity);
        httpPut.setHeader("Authorization", "Bearer " + token);
        httpPut.setHeader("Accept", "application/json");

        try (CloseableHttpClient client = HttpClients.createDefault();
             CloseableHttpResponse response = client.execute(httpPut)) {

            int statusCode = response.getCode();
            String responseBody = EntityUtils.toString(response.getEntity());
            logger.accept("Response (" + statusCode + "): " + response.getReasonPhrase());
            return statusCode;
        }
    }

    
}