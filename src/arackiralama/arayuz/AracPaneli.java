package arackiralama.arayuz;

import arackiralama.dao.AracDAO;
import arackiralama.dao.SubeDAO;
import arackiralama.model.Arac;
import arackiralama.model.Sube;

import javax.swing.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class AracPaneli extends TemelCrudPaneli {

    private static final int DURUM_SUTUNU = 11;

    private final AracDAO aracDAO = new AracDAO();
    private final SubeDAO subeDAO = new SubeDAO();
    private List<Arac> araclar = List.of();

    private final JComboBox<Sube> subeKutusu = new JComboBox<>();
    private final JTextField plakaAlani = new JTextField();
    private final JTextField markaAlani = new JTextField();
    private final JTextField modelAlani = new JTextField();
    private final JTextField yilAlani = new JTextField();
    private final JComboBox<String> yakitKutusu = new JComboBox<>(new String[]{"BENZIN", "DIZEL", "HIBRIT", "ELEKTRIK"});
    private final JComboBox<String> vitesKutusu = new JComboBox<>(new String[]{"MANUEL", "OTOMATIK"});
    private final JTextField ucretAlani = new JTextField();
    private final JTextField kilometreAlani = new JTextField();
    private final JTextField sonBakimKmAlani = new JTextField();
    private final JLabel durumEtiketi = new JLabel("-");

    public AracPaneli() {
        super("Araç Bilgileri", new String[]{"ID", "Plaka", "Marka", "Model", "Yıl", "Şube", "Yakıt",
                "Vites", "Günlük Ücret", "Kilometre", "Bakımdan Beri", "Durum"});
        alanEkle("Şube *", subeKutusu);
        alanEkle("Plaka *", plakaAlani);
        alanEkle("Marka *", markaAlani);
        alanEkle("Model *", modelAlani);
        alanEkle("Model Yılı *", yilAlani);
        alanEkle("Yakıt Türü", yakitKutusu);
        alanEkle("Vites Türü", vitesKutusu);
        alanEkle("Günlük Ücret (₺) *", ucretAlani);
        alanEkle("Kilometre *", kilometreAlani);
        alanEkle("Son Bakım Km *", sonBakimKmAlani);
        alanEkle("Durum", durumEtiketi);
        alanEkle("", ArayuzYardimcisi.notEtiketi("Kilometre güncellendiğinde son bakımdan bu yana "
                + "10.000 km aşılmışsa tetikleyici aracı BAKIM_GEREKLI durumuna alır."));

        tablo.getColumnModel().getColumn(0).setMaxWidth(40);
        ArayuzYardimcisi.sutunGenislikleri(tablo, 40, 85, 85, 70, 45, 140, 70, 75, 85, 70, 90, 110);
        tablo.setDefaultRenderer(Object.class, new ArayuzYardimcisi.DurumRenklendirici(DURUM_SUTUNU));
        yenile();
    }

    @Override
    public void yenile() {
        try {
            Object seciliSube = subeKutusu.getSelectedItem();
            subeKutusu.removeAllItems();
            for (Sube s : subeDAO.tumunuGetir()) {
                subeKutusu.addItem(s);
            }
            if (seciliSube != null) subeKutusu.setSelectedItem(seciliSube);

            araclar = aracDAO.ara(aramaMetni());
            tabloModeli.setRowCount(0);
            for (Arac a : araclar) {
                tabloModeli.addRow(new Object[]{a.aracId(), a.plaka(), a.marka(), a.model(), a.modelYili(),
                        a.subeAdi(), a.yakitTuru(), a.vitesTuru(), ArayuzYardimcisi.para(a.gunlukUcret()),
                        a.kilometre(), a.bakimdanBuyanaKm(), a.durum()});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private Arac formdanOku(int aracId) {
        Sube sube = (Sube) subeKutusu.getSelectedItem();
        return new Arac(aracId, sube == null ? 0 : sube.subeId(), null, metin(plakaAlani).toUpperCase(),
                metin(markaAlani), metin(modelAlani), Integer.parseInt(metin(yilAlani)),
                (String) yakitKutusu.getSelectedItem(), (String) vitesKutusu.getSelectedItem(),
                new BigDecimal(metin(ucretAlani).replace(',', '.')),
                Integer.parseInt(metin(kilometreAlani)), Integer.parseInt(metin(sonBakimKmAlani)), null);
    }

    private boolean formGecerliMi() {
        if (bosAlanVarMi(plakaAlani, markaAlani, modelAlani, yilAlani, ucretAlani, kilometreAlani, sonBakimKmAlani)) {
            return false;
        }
        try {
            formdanOku(0);
            return true;
        } catch (NumberFormatException e) {
            ArayuzYardimcisi.hataGoster(this, "Yıl, ücret ve kilometre alanları sayısal olmalıdır.");
            return false;
        }
    }

    @Override
    protected void ekle() {
        if (!formGecerliMi()) return;
        try {
            aracDAO.ekle(formdanOku(0));
            yenile();
            formuTemizle();
            ArayuzYardimcisi.bilgiGoster(this, "Araç eklendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void guncelle() {
        if (!formGecerliMi()) return;
        int id = seciliId();
        try {
            aracDAO.guncelle(formdanOku(id));
            yenile();
            Arac guncel = araclar.stream().filter(a -> a.aracId() == id).findFirst().orElse(null);
            if (guncel != null && "BAKIM_GEREKLI".equals(guncel.durum())) {
                ArayuzYardimcisi.bilgiGoster(this, "Araç güncellendi.\n\n" + guncel.plaka()
                        + " son bakımdan bu yana " + guncel.bakimdanBuyanaKm()
                        + " km yol yaptığı için BAKIM GEREKLİ durumunda ve kiralamaya kapalı.");
            } else {
                ArayuzYardimcisi.bilgiGoster(this, "Araç güncellendi.");
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void sil() {
        try {
            aracDAO.sil(seciliId());
            yenile();
            formuTemizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, "Araç silinemedi. Aracın kiralama geçmişi olabilir.");
        }
    }

    @Override
    protected void formuDoldur(int satir) {
        Arac a = araclar.get(satir);
        for (int i = 0; i < subeKutusu.getItemCount(); i++) {
            if (subeKutusu.getItemAt(i).subeId() == a.subeId()) {
                subeKutusu.setSelectedIndex(i);
            }
        }
        plakaAlani.setText(a.plaka());
        markaAlani.setText(a.marka());
        modelAlani.setText(a.model());
        yilAlani.setText(String.valueOf(a.modelYili()));
        yakitKutusu.setSelectedItem(a.yakitTuru());
        vitesKutusu.setSelectedItem(a.vitesTuru());
        ucretAlani.setText(a.gunlukUcret().toPlainString());
        kilometreAlani.setText(String.valueOf(a.kilometre()));
        sonBakimKmAlani.setText(String.valueOf(a.sonBakimKm()));
        durumEtiketi.setText(a.durum());
    }

    @Override
    protected void formuTemizle() {
        for (JTextField alan : new JTextField[]{plakaAlani, markaAlani, modelAlani, yilAlani, ucretAlani}) {
            alan.setText("");
        }
        kilometreAlani.setText("0");
        sonBakimKmAlani.setText("0");
        durumEtiketi.setText("-");
    }
}
