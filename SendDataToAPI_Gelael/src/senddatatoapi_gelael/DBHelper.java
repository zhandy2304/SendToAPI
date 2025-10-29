/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package senddatatoapi_gelael;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DBHelper {
    private Connection conn;

    public DBHelper(String host, String db, String user, String pass, Consumer<String> logger) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String url = "jdbc:mysql://" + host + ":3306/" + db + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";
        logger.accept("Koneksi :" + url);
	conn = DriverManager.getConnection(url, user, pass);
    }

    public List<TransactionData> getPendingTransactions() throws SQLException {
        String query = """
            SELECT tr.tiketno AS nomor_kartu, tr.transactionid AS id_trx,
                   UNIX_TIMESTAMP(tr.datetransact) AS masuk,
                   tr.tiketno as card_number,
                   tr.image_plate_in as gambar_masuk,
                   tr.vehicleid AS kendaraan,
                   UPPER(REGEXP_REPLACE(tr.nopolisi, '[^a-zA-Z0-9]', '')) as nopol,
                   CASE
                       WHEN tr.vehicleid = "Truck" THEN "truck"
                       WHEN tr.vehicleid = "Mobil" THEN "car"
                       ELSE "car"
                    END as vehicle,
                   CASE 
                       WHEN tr.posinid = 1 THEN "PM 1 MOBIL"
                       WHEN tr.posinid = 2 THEN "PM 2 MOBIL"
                       ELSE "x"
                    END as posin
            FROM transaction_to_api tr_api
            RIGHT JOIN transactions tr ON tr_api.id_trx = tr.transactionid
            WHERE tr_api.id IS NULL
              AND statusparking = "Casual"
              AND datetransact >= "2025-1-1 00:00:00"
            LIMIT 10
        """;

        List<TransactionData> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new TransactionData(
                    rs.getString("id_trx"),
                    rs.getLong("masuk"),
                    rs.getString("card_number"),
                    rs.getString("posin"),
                    rs.getString("gambar_masuk"),
                    rs.getString("vehicle"),
                    rs.getString("nopol")
                ));
            }
        }
        return list;
    }
    
    public List<TransactionOut> getOutTransactions() throws SQLException {
        String query = """
            SELECT tr.transactionid as id_trx, UNIX_TIMESTAMP(tr.dateout) as dateout,
                    tr.cost as cost, tr.paymentby as paymentby, tr.vehicleid as vehicle,
                    tr.tiketno as card_number,
                    CASE 
                       WHEN tr.posoutid = 22 THEN "PK 1 MOBIL"
                       WHEN tr.posoutid = 21 THEN "PK 2 MOBIL"
                       ELSE "x"
                    END as posout
                FROM transactions tr 
                LEFT JOIN transaction_to_api tr_api ON tr.transactionid = tr_api.id_trx  
                WHERE tr.alreadyout = "x" 
                       AND tr_api.id_trx IS NOT NULL 
                       AND tr.cost IS NOT NULL  
                       AND tr.statusparking = "Casual" 
                       AND tr_api.send_out IS NULL 
                       AND datetransact >= "2025-1-1 00:00:00" 
                LIMIT 10
            """;

        List<TransactionOut> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new TransactionOut(
                    rs.getString("id_trx"),
                    rs.getLong("dateout"),
                    rs.getString("vehicle"),
                    rs.getString("card_number"),
                    rs.getString("cost"),
                    rs.getString("paymentby"),
                    rs.getString("posout")
                ));
            }
        }
        return list;
    }
    
    public void updateTransactionsIN(String idTrx, int response_code) throws Exception {
        String query = "INSERT INTO transaction_to_api (id_trx, send_in, response_code) VALUES (?, NOW(), ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, idTrx);
            stmt.setInt(2, response_code);
            stmt.executeUpdate();
        }
    }
    
    public void updateTransactionsOUT(String idTrx, int response_code) throws Exception {
        String query = "UPDATE transaction_to_api SET send_out = NOW(), response_code_out = ? WHERE id_trx = ?";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, response_code);
            stmt.setString(2, idTrx);
            stmt.executeUpdate();
        }
    }

    public static class TransactionData {
        public String id_trx;
        public long masuk;
        public String card_number;
        public String posin;
        public String filename_image;
        public String vehicle;
        public String nopol;

        public TransactionData(String id_trx, long masuk, String card_number, String posin, String filename_image, 
                String vehicle, String nopol) {
            this.id_trx = id_trx;
            this.masuk = masuk;
            this.card_number = card_number;
            this.posin = posin;
            this.filename_image = filename_image;
            this.vehicle = vehicle;
            this.nopol = nopol;
        }
    }

    public static class TransactionOut {
        public String id_trx;
        public Long dateout;
        public String vehicle;
        public String card_number;
        public String cost;
        public String paymentby;
        public String posout;

        public TransactionOut(String id_trx, long dateout, String vehicle, String card_number, String cost, String paymentby, 
                String posout) {
            this.id_trx = id_trx;
            this.dateout = dateout;
            this.vehicle = vehicle;
            this.card_number = card_number;
            this.cost = cost;
            this.paymentby = paymentby;
            this.posout = posout;
        }
    }
    
    public void closeConnection() {
    try {
        if (conn != null && !conn.isClosed()) {
            conn.close();
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
}

}

