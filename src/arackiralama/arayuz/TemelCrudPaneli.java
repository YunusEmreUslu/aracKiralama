package arackiralama.arayuz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Tüm CRUD ekranları için ortak iskelet:
 * üstte arama çubuğu, solda veri tablosu, sağda form,
 * altta Ekle / Güncelle / Sil / Temizle / Yenile butonları.
 */
public abstract class TemelCrudPaneli extends JPanel {

    protected final DefaultTableModel tabloModeli;
    protected final JTable tablo;
    protected final JPanel formPaneli = new JPanel(new GridBagLayout());
    protected final JPanel butonPaneli = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));

    protected final JButton ekleButonu = ArayuzYardimcisi.buton("Ekle", new Color(0x2E7D32));
    protected final JButton guncelleButonu = ArayuzYardimcisi.buton("Güncelle", new Color(0x1565C0));
    protected final JButton silButonu = ArayuzYardimcisi.buton("Sil", new Color(0xC62828));
    protected final JButton temizleButonu = new JButton("Temizle");
    protected final JButton yenileButonu = new JButton("Yenile");

    /** Arama kutusu: yazıldıkça (300 ms gecikmeyle) veritabanında arama yapılır */
    protected final JTextField aramaAlani = new JTextField(28);
    private final JLabel kayitSayisiEtiketi = new JLabel();
    private final Timer aramaZamanlayicisi = new Timer(300, e -> yenile());

    private int formSatiri = 0;

    protected TemelCrudPaneli(String formBasligi, String[] sutunlar) {
        super(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(8, 8, 8, 8));

        tabloModeli = new DefaultTableModel(sutunlar, 0) {
            @Override
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
        tablo = new JTable(tabloModeli);
        tablo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablo.setRowHeight(24);
        tablo.setAutoCreateRowSorter(true);
        tablo.getTableHeader().setReorderingAllowed(false);
        tablo.getSelectionModel().addListSelectionListener(olay -> {
            if (!olay.getValueIsAdjusting() && tablo.getSelectedRow() >= 0) {
                formuDoldur(tablo.convertRowIndexToModel(tablo.getSelectedRow()));
            }
        });

        formPaneli.setBorder(new TitledBorder(formBasligi));
        JPanel sagPanel = new JPanel(new BorderLayout());
        sagPanel.add(formPaneli, BorderLayout.NORTH);
        sagPanel.setPreferredSize(new Dimension(330, 10));

        // --- Arama çubuğu
        JPanel aramaPaneli = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton aramaTemizleButonu = new JButton("✕");
        aramaTemizleButonu.setToolTipText("Aramayı temizle");
        aramaTemizleButonu.setMargin(new Insets(1, 6, 1, 6));
        aramaPaneli.add(new JLabel("Ara:"));
        aramaPaneli.add(aramaAlani);
        aramaPaneli.add(aramaTemizleButonu);
        aramaPaneli.add(Box.createHorizontalStrut(12));
        aramaPaneli.add(kayitSayisiEtiketi);
        aramaZamanlayicisi.setRepeats(false);
        aramaAlani.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
        });
        aramaTemizleButonu.addActionListener(e -> aramaAlani.setText(""));
        tabloModeli.addTableModelListener(e -> kayitSayisiEtiketi.setText(tabloModeli.getRowCount() + " kayıt"));

        JPanel solPanel = new JPanel(new BorderLayout(0, 6));
        solPanel.add(aramaPaneli, BorderLayout.NORTH);
        solPanel.add(new JScrollPane(tablo), BorderLayout.CENTER);

        add(solPanel, BorderLayout.CENTER);
        add(sagPanel, BorderLayout.EAST);
        add(butonPaneli, BorderLayout.SOUTH);

        butonPaneli.add(yenileButonu);
        butonPaneli.add(temizleButonu);
        butonPaneli.add(silButonu);
        butonPaneli.add(guncelleButonu);
        butonPaneli.add(ekleButonu);

        ekleButonu.addActionListener(e -> ekle());
        guncelleButonu.addActionListener(e -> {
            if (seciliSatir() >= 0) guncelle();
            else ArayuzYardimcisi.hataGoster(this, "Lütfen güncellenecek kaydı seçin.");
        });
        silButonu.addActionListener(e -> {
            if (seciliSatir() >= 0) {
                if (ArayuzYardimcisi.onayAl(this, "Seçili kayıt silinsin mi?")) sil();
            } else {
                ArayuzYardimcisi.hataGoster(this, "Lütfen silinecek kaydı seçin.");
            }
        });
        temizleButonu.addActionListener(e -> {
            tablo.clearSelection();
            formuTemizle();
        });
        yenileButonu.addActionListener(e -> yenile());
    }

    /** Aramada kullanılacak metin (boş olabilir) */
    protected String aramaMetni() {
        return aramaAlani.getText().trim();
    }

    /** Kullanıcının rolüne göre Ekle / Güncelle / Sil butonlarını gösterir veya gizler */
    public void yetkileriAyarla(boolean ekleyebilir, boolean guncelleyebilir, boolean silebilir) {
        ekleButonu.setVisible(ekleyebilir);
        guncelleButonu.setVisible(guncelleyebilir);
        silButonu.setVisible(silebilir);
    }

    /** Forma etiketli bir alan ekler */
    protected void alanEkle(String etiket, JComponent bilesen) {
        GridBagConstraints kisit = new GridBagConstraints();
        kisit.insets = new Insets(4, 4, 4, 4);
        kisit.gridy = formSatiri++;
        kisit.gridx = 0;
        kisit.anchor = GridBagConstraints.WEST;
        formPaneli.add(new JLabel(etiket), kisit);
        kisit.gridx = 1;
        kisit.weightx = 1;
        kisit.fill = GridBagConstraints.HORIZONTAL;
        formPaneli.add(bilesen, kisit);
    }

    /** Seçili satırın model indeksini döndürür; seçim yoksa -1 */
    protected int seciliSatir() {
        int gorunumSatiri = tablo.getSelectedRow();
        return gorunumSatiri < 0 ? -1 : tablo.convertRowIndexToModel(gorunumSatiri);
    }

    /** Seçili satırın ilk sütunundaki (ID) değeri döndürür */
    protected int seciliId() {
        return (Integer) tabloModeli.getValueAt(seciliSatir(), 0);
    }

    protected static String metin(JTextField alan) {
        return alan.getText().trim();
    }

    protected boolean bosAlanVarMi(JTextField... alanlar) {
        for (JTextField alan : alanlar) {
            if (alan.getText().isBlank()) {
                ArayuzYardimcisi.hataGoster(this, "Lütfen zorunlu alanları doldurun.");
                alan.requestFocus();
                return true;
            }
        }
        return false;
    }

    public abstract void yenile();

    protected abstract void ekle();

    protected abstract void guncelle();

    protected abstract void sil();

    protected abstract void formuDoldur(int modelSatiri);

    protected abstract void formuTemizle();
}
