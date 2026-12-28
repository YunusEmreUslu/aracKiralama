package arackiralama.arayuz;

import arackiralama.dao.AracDAO;
import arackiralama.dao.BakimKaydiDAO;
import arackiralama.model.Arac;
import arackiralama.model.BakimKaydi;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class BakimPaneli extends TemelCrudPaneli {

    private static final int DURUM_SUTUNU = 5;

    private final BakimKaydiDAO bakimDAO = new BakimKaydiDAO();
    private final AracDAO aracDAO = new AracDAO();
    private List<BakimKaydi> kayitlar = List.of();

    private final JComboBox<Arac> aracKutusu = new JComboBox<>();
    private final JTextArea aciklamaAlani = new JTextArea(4, 20);
    private final JTextField maliyetAlani = new JTextField();
    private final JButton tamamlaButonu = ArayuzYardimcisi.buton("Bakımı Tamamla", new Color(0x00695C));

    public BakimPaneli() {
        super("Bakım Kaydı", new String[]{"ID", "Plaka", "Kayıt Tarihi", "Kayıt Km", "Açıklama",
                "Durum", "Tamamlanma", "Maliyet"});
        aciklamaAlani.setLineWrap(true);
        aciklamaAlani.setWrapStyleWord(true);
        alanEkle("Araç", aracKutusu);
        JScrollPane aciklamaKaydirma = new JScrollPane(aciklamaAlani);
        aciklamaKaydirma.setPreferredSize(new java.awt.Dimension(200, 80));
        aciklamaKaydirma.setMinimumSize(new java.awt.Dimension(150, 80));
        alanEkle("Açıklama", aciklamaKaydirma);
        alanEkle("Maliyet (₺)", maliyetAlani);
        alanEkle("", ArayuzYardimcisi.notEtiketi("Kayıtlar araç teslim edildiğinde tetikleyici tarafından "
                + "otomatik açılır. Bakım tamamlanınca araç yeniden kiralamaya açılır."));

        butonPaneli.add(tamamlaButonu, 0);
        tamamlaButonu.addActionListener(e -> bakimiTamamla());
        tablo.getColumnModel().getColumn(0).setMaxWidth(40);
        ArayuzYardimcisi.sutunGenislikleri(tablo, 40, 85, 120, 70, 420, 90, 120, 80);
        tablo.setDefaultRenderer(Object.class, new ArayuzYardimcisi.DurumRenklendirici(DURUM_SUTUNU));
        yenile();
    }

    @Override
    public void yenile() {
        try {
            aracKutusu.removeAllItems();
            for (Arac a : aracDAO.tumunuGetir()) aracKutusu.addItem(a);

            kayitlar = bakimDAO.ara(aramaMetni());
            tabloModeli.setRowCount(0);
            for (BakimKaydi b : kayitlar) {
                tabloModeli.addRow(new Object[]{b.bakimId(), b.plaka(),
                        b.kayitTarihi().format(ArayuzYardimcisi.TARIH_SAAT_BICIMI), b.kayitKm(), b.aciklama(),
                        b.durum(),
                        b.tamamlanmaTarihi() == null ? "" : b.tamamlanmaTarihi().format(ArayuzYardimcisi.TARIH_SAAT_BICIMI),
                        ArayuzYardimcisi.para(b.maliyet())});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void ekle() {
        Arac arac = (Arac) aracKutusu.getSelectedItem();
        if (arac == null || aciklamaAlani.getText().isBlank()) {
            ArayuzYardimcisi.hataGoster(this, "Araç ve açıklama zorunludur.");
            return;
        }
        try {
            bakimDAO.ekle(arac.aracId(), aciklamaAlani.getText().trim());
            yenile();
            formuTemizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void guncelle() {
        try {
            bakimDAO.aciklamaGuncelle(seciliId(), aciklamaAlani.getText().trim());
            yenile();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void sil() {
        try {
            bakimDAO.sil(seciliId());
            yenile();
            formuTemizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private void bakimiTamamla() {
        if (seciliSatir() < 0) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen bir bakım kaydı seçin.");
            return;
        }
        try {
            BigDecimal maliyet = maliyetAlani.getText().isBlank() ? BigDecimal.ZERO
                    : new BigDecimal(maliyetAlani.getText().trim().replace(',', '.'));
            bakimDAO.bakimTamamla(seciliId(), maliyet);
            yenile();
            ArayuzYardimcisi.bilgiGoster(this, "Bakım tamamlandı. Araç yeniden kiralamaya açıldı.");
        } catch (NumberFormatException e) {
            ArayuzYardimcisi.hataGoster(this, "Maliyet sayısal olmalıdır.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void formuDoldur(int satir) {
        BakimKaydi b = kayitlar.get(satir);
        for (int i = 0; i < aracKutusu.getItemCount(); i++) {
            if (aracKutusu.getItemAt(i).aracId() == b.aracId()) aracKutusu.setSelectedIndex(i);
        }
        aciklamaAlani.setText(b.aciklama());
        aciklamaAlani.setCaretPosition(0);
        maliyetAlani.setText(b.maliyet() == null ? "" : b.maliyet().toPlainString());
    }

    @Override
    protected void formuTemizle() {
        aciklamaAlani.setText("");
        maliyetAlani.setText("");
    }
}
