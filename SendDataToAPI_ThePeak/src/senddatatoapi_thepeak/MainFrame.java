/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package senddatatoapi_thepeak;

import java.awt.Color;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
/**
 *
 * @author ACER
 */
public class MainFrame extends javax.swing.JFrame {

    /**
     * Creates new form MainFrame
     */
    
    private int jumlah_kirim = 0;
    private Timer prosesTimer;
    private Timer lampuTimer;
    private boolean prosesBerjalan = false;
    private boolean lampuNyala = false;
    
    private DBHelper db;
    private API api;

    
    public MainFrame() {
        initComponents();
        mulaiProses();
    }
    
    public void log(String text) {
        jTextArea1.append(text + "\n");
        LogHelper.log(text); 
    }
    
    public void mulaiProses() {
        if (prosesBerjalan) return;

        prosesBerjalan = true;
        start.setEnabled(false);
        stop.setEnabled(true);
        mulaiIndikator(); // mulai lampu berkedip

        ConfigLoader config;
        try {
            config = new ConfigLoader("config.properties");
            db = new DBHelper(
                    config.get("Database.HostName"),
                    config.get("Database.Database"),
                    config.get("Database.user"),
                    config.get("Database.password"),
                    text -> log((String) text)
            );
            api = new API(
                    config.get("API.uid"),
                    config.get("API.token"),
                    config.get("LOC.loc_code")
            );

            int interval = Integer.parseInt(config.get("Interval.timer"));

            prosesTimer = new java.util.Timer();
            prosesTimer.schedule(new java.util.TimerTask() {
                @Override
                public void run() {
                    try {
                        List<DBHelper.TransactionData> list = db.getPendingTransactions();
                        for (DBHelper.TransactionData t : list) {
//                            String image = "C:/Users/ACER/OneDrive/Pictures/Relay.jpg";
                            int resp = api.sendToApiIn(t.id_trx, t.masuk, t.card_number, t.posin, t.filename_image, t.vehicle, t.nopol,
                                    text -> log((String) text));
                            log("Kirim ID: " + t.id_trx + " | Respons: " + resp);
                            
                            if (resp == 200 || resp == 422) {
                                db.updateTransactionsIN(t.id_trx, resp);
                            }
                        }
                        
                        List<DBHelper.TransactionOut> listout = db.getOutTransactions();
                        for (DBHelper.TransactionOut o : listout) {
//                            String image = "C:/Users/ACER/OneDrive/Pictures/Relay.jpg";
                            int resp = api.sendToApiOut(o.id_trx, o.dateout, o.vehicle, o.cost, o.paymentby, o.posout, text -> log((String) text));
                            log("Kirim ID: " + o.id_trx + " | Respons: " + resp);
                            
//                            if (resp == 200 || resp == 404) {
                                db.updateTransactionsOUT(o.id_trx, resp);
//                            }
                        }
             
                        jumlah_kirim ++;
                        if (jumlah_kirim == 10) {
                            jTextArea1.setText("Menhapus log data sebelumnya");
                            log("Meghapus log data di display aplikasi");
                            jumlah_kirim = 0;
                        }
                    } catch (Exception ex) {
                        log("Gagal kirim: " + ex.getMessage());
                        hentikanProses();
                        mulaiProses();
                    }
                }
            }, 0, interval);

        } catch (Exception e) {
            log("Gagal inisialisasi: " + e.getMessage());
            hentikanProses();
            try {
                Thread.sleep(5000);
            } catch (InterruptedException err) {
                log("Gagal sleep 5 detik: " + err.getMessage());
            }
            mulaiProses();
        }
    }

    public void hentikanProses() {
        if (!prosesBerjalan) return;

        prosesBerjalan = false;
        start.setEnabled(true);
        stop.setEnabled(false);

        if (prosesTimer != null) {
            prosesTimer.cancel();
            prosesTimer = null;
        }

        // tutup koneksi DB
        if (db != null) {
            db.closeConnection();
            db = null;
        }

        hentikanIndikator(); // lampu merah
        log("Proses dihentikan & koneksi database ditutup.");
    }


    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jMenuBar1 = new javax.swing.JMenuBar();
        jMenu1 = new javax.swing.JMenu();
        jMenu2 = new javax.swing.JMenu();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTextArea1 = new javax.swing.JTextArea();
        indikator = new javax.swing.JPanel();
        start = new java.awt.Button();
        stop = new java.awt.Button();
        jLabel1 = new javax.swing.JLabel();

        jMenu1.setText("File");
        jMenuBar1.add(jMenu1);

        jMenu2.setText("Edit");
        jMenuBar1.add(jMenu2);

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);

        jTextArea1.setColumns(20);
        jTextArea1.setRows(5);
        jScrollPane1.setViewportView(jTextArea1);

        indikator.setName("indikator"); // NOI18N
        indikator.setPreferredSize(new java.awt.Dimension(20, 20));

        javax.swing.GroupLayout indikatorLayout = new javax.swing.GroupLayout(indikator);
        indikator.setLayout(indikatorLayout);
        indikatorLayout.setHorizontalGroup(
            indikatorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 20, Short.MAX_VALUE)
        );
        indikatorLayout.setVerticalGroup(
            indikatorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 20, Short.MAX_VALUE)
        );

        start.setActionCommand("Start");
        start.setBackground(new java.awt.Color(255, 153, 51));
        start.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        start.setLabel("Start");
        start.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                startActionPerformed(evt);
            }
        });

        stop.setActionCommand("stop");
        stop.setBackground(new java.awt.Color(255, 51, 51));
        stop.setCursor(new java.awt.Cursor(java.awt.Cursor.DEFAULT_CURSOR));
        stop.setLabel("Stop");
        stop.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                stopActionPerformed(evt);
            }
        });

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel1.setText("The Peak at Sudirman");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(31, 31, 31)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 410, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(indikator, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(24, 24, 24)
                        .addComponent(start, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(stop, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(25, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(jLabel1)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(indikator, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(start, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(stop, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 187, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(21, Short.MAX_VALUE))
        );

        indikator.getAccessibleContext().setAccessibleName("indikator");
        indikator.getAccessibleContext().setAccessibleDescription("indikator");
        stop.getAccessibleContext().setAccessibleName("stop");

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void startActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_startActionPerformed
        // TODO add your handling code here:
        mulaiProses();
    }//GEN-LAST:event_startActionPerformed

    private void stopActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_stopActionPerformed
        // TODO add your handling code here:
        hentikanProses();
    }//GEN-LAST:event_stopActionPerformed
    
    public void mulaiIndikator() {
        if (lampuTimer != null) lampuTimer.cancel();

        lampuTimer = new Timer();
        lampuTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                lampuNyala = !lampuNyala;
                indikator.setBackground(lampuNyala ? Color.GREEN : Color.GRAY);
            }
        }, 0, 500);
    }

    public void hentikanIndikator() {
        if (lampuTimer != null) lampuTimer.cancel();
        indikator.setBackground(Color.RED);
    }
    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(MainFrame.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(MainFrame.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(MainFrame.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(MainFrame.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new MainFrame().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel indikator;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JMenu jMenu1;
    private javax.swing.JMenu jMenu2;
    private javax.swing.JMenuBar jMenuBar1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextArea jTextArea1;
    private java.awt.Button start;
    private java.awt.Button stop;
    // End of variables declaration//GEN-END:variables
}
