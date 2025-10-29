/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package senddatatoapi_fks;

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
            SELECT 
                tr.id as id,
                tr.trx_hash AS id_trx,
                tr.masuk as waktu_masuk,
                UNIX_TIMESTAMP(tr.masuk) as masuk,
                CONCAT(ops.lane_type, ' ', ops.vehicle, ' ', ops.lane_id) AS posin,
                ss_in AS filename_image,
                tr.vehicle_out AS vehicle,
                CASE 
                    WHEN tr.bayar IN ("FREE CARD", "FREE TICKET", "MEMBER") THEN NULL
                    ELSE tr.kartu 
                END AS card_number,
                UPPER(REGEXP_REPLACE(lpr.lpr, '[^a-zA-Z0-9]', '')) as nopol
            FROM 
                transaksi_api tr_api
            RIGHT JOIN 
                transaksi tr ON tr.id = tr_api.id_trx
            LEFT JOIN 
                master_ops ops ON tr.opsin_id = ops.id
            INNER JOIN
            	lpr ON lpr.id_trx = tr.id
            WHERE 
                tr_api.id IS NULL
                AND tr.keluar IS NOT NULL
                AND tr.id > 200000
            LIMIT 50;
        """;
        List<TransactionData> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String kendaraan = "";
                String vehicleCode = rs.getString("vehicle");

                if ("C".equals(vehicleCode)) {
                    kendaraan = "car";
                } else if ("M".equals(vehicleCode)) {
                    kendaraan = "motorcycle";
                } else if ("T".equals(vehicleCode) || "B".equals(vehicleCode)) {
                    kendaraan = "truck";
                }
                list.add(new TransactionData(
                    rs.getString("id"),
                    rs.getString("id_trx"),
                    rs.getLong("masuk"),
                    rs.getString("card_number"),
                    rs.getString("posin"),
                    rs.getString("filename_image"),
                    kendaraan,
                    rs.getString("nopol")
                ));
            }
        }
        return list;
    }
    
    public List<TransactionOut> getOutTransactions() throws SQLException {
        String query = """
            SELECT 
                transaksi_api.id as id,
                transaksi_api.id_trx,
                transaksi.trx_hash,
                transaksi.keluar AS waktu_keluar,
                UNIX_TIMESTAMP(transaksi.keluar) as dateout,
                CASE 
                    WHEN transaksi.bayar IN ('FREE CARD', 'FREE TICKET', 'MEMBER') THEN 0 
                    ELSE transaksi.biaya 
                END AS cost,
                transaksi.bayar AS paymentby,
                transaksi.vehicle_out AS vehicle,
                transaksi.kartu AS card_number,
                transaksi_api.send_in
            FROM 
                transaksi
            LEFT JOIN 
                transaksi_api ON transaksi_api.id_trx = transaksi.id
            LEFT JOIN 
                settle st ON st.trx_id = transaksi_api.id_trx
            WHERE 
                transaksi_api.send_in IS NOT NULL
            	AND transaksi_api.send_out IS NULL
                AND transaksi.bayar IS NOT NULL
                AND response <> ''
                AND transaksi.biaya IS NOT NULL
                AND transaksi.id > 300000
            LIMIT 20;
            """;

        List<TransactionOut> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String kendaraan = "";
                String posout = "";
                String vehicleCode = rs.getString("vehicle");

                if ("C".equals(vehicleCode)) {
                    kendaraan = "car";
                } else if ("M".equals(vehicleCode)) {
                    kendaraan = "motorcycle";
                } else if ("T".equals(vehicleCode) || "B".equals(vehicleCode)) {
                    kendaraan = "truck";
                }
                
                if ("motorcycle".equals(kendaraan)){
                    posout = "OUT MOTOR";
                } else { 
                    posout = "OUT MOBIL";
                }
                
                list.add(new TransactionOut(
                    rs.getString("id"),
                    rs.getString("trx_hash"),
                    rs.getLong("dateout"),
                    kendaraan,
                    rs.getString("card_number"),
                    rs.getString("cost"),
                    rs.getString("paymentby"),
                    posout
                ));
            }
        }
        return list;
    }
    
    public void updateTransactionsIN(String idTrx, int response_code) throws Exception {
        String query = "INSERT INTO transaksi_api (id_trx, send_in, response_code) VALUES (?, NOW(), ?)";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, idTrx);
            stmt.setInt(2, response_code);
            stmt.execute();
        } catch (Exception e) {
            LogHelper.log("Error saat update ke transaksi API " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public void updateTransactionsOUT(String idTrx, int response_code) throws Exception {
        String query = "UPDATE transaksi_api SET send_out = NOW(), response_code_out = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, response_code);
            stmt.setString(2, idTrx);
            stmt.executeUpdate();
            LogHelper.log("Berhasil update data out untuk id transaksi " + idTrx + " dengan response " + response_code);
        } catch (Exception e) {
            LogHelper.log("Error saat update ke transaksi API " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static class TransactionData {
        public String id;
        public String id_trx;
        public long masuk;
        public String card_number;
        public String posin;
        public String filename_image;
        public String vehicle;
        public String nopol;

        public TransactionData(String id, String id_trx, long masuk, String card_number, String posin, String filename_image, 
                String vehicle, String nopol) {
            this.id = id;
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
        public String id;
        public String id_trx;
        public Long dateout;
        public String vehicle;
        public String card_number;
        public String cost;
        public String paymentby;
        public String posout;

        public TransactionOut(String id, String id_trx, long dateout, String vehicle, String card_number, String cost, String paymentby, 
                String posout) {
            this.id = id;
            this.id_trx = id_trx;
            this.dateout = dateout;
            this.vehicle = vehicle;
            this.card_number = card_number;
            this.cost = cost;
            this.paymentby = paymentby;
            this.posout = posout;
        }
    }
}

