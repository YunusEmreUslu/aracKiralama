package arackiralama.arayuz;

import arackiralama.dao.SubeDAO;
import arackiralama.model.SubeDoluluk;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;

/** Şubelerin anlık doluluk oranlarını ve uygulanan talep çarpanlarını gösterir */
public class GostergePaneli extends JPanel {

    private final SubeDAO subeDAO = new SubeDAO();
    private final DefaultTableModel tabloModeli = new DefaultTableModel(
            new String[]{"Şube", "Şehir", "Toplam Araç", "Kiradaki Araç", "Doluluk", "Talep Çarpanı"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tablo = new JTable(tabloModeli);

    public GostergePaneli() {
        super(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel aciklama = new JLabel("<html><b>Dinamik Fiyatlandırma:</b> Bir şubenin doluluk oranı "
                + "<b>%75</b>'i aştığında yeni kiralamalara 1,20 ile 1,50 arasında talep çarpanı uygulanır "
                + "(sp_kiralama_olustur).<br>Kırmızı satırlar şu anda dinamik fiyat uygulanan şubelerdir.</html>");
        add(aciklama, BorderLayout.NORTH);

        tablo.setRowHeight(28);
        tablo.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component bilesen = super.getTableCellRendererComponent(t, v, s, f, r, c);
                String carpan = String.valueOf(t.getValueAt(r, 5));
                bilesen.setBackground(!carpan.equals("x1.00") ? ArayuzYardimcisi.BAKIM_RENK : ArayuzYardimcisi.MUSAIT_RENK);
                return bilesen;
            }
        });
        JScrollPane kaydirma = new JScrollPane(tablo);
        kaydirma.setBorder(new TitledBorder("Şube Doluluk Durumu"));
        add(kaydirma, BorderLayout.CENTER);

        JButton yenileButonu = new JButton("Yenile");
        yenileButonu.addActionListener(e -> yenile());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        alt.add(yenileButonu);
        add(alt, BorderLayout.SOUTH);
        yenile();
    }

    public void yenile() {
        try {
            tabloModeli.setRowCount(0);
            for (SubeDoluluk d : subeDAO.dolulukDurumlariniGetir()) {
                String yuzde = "%" + d.dolulukOrani().multiply(BigDecimal.valueOf(100)).setScale(1, java.math.RoundingMode.HALF_UP);
                tabloModeli.addRow(new Object[]{d.subeAdi(), d.sehir(), d.toplamArac(), d.kiradakiArac(),
                        yuzde, "x" + d.talepCarpani().setScale(2)});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }
}
