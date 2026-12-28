package arackiralama.arayuz;

import arackiralama.dao.AracDAO;
import arackiralama.dao.KiralamaDAO;
import arackiralama.dao.KullaniciDAO;
import arackiralama.model.Arac;
import arackiralama.model.Kiralama;
import arackiralama.model.KiralamaSonucu;
import arackiralama.model.Kullanici;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Yönetici için kiralama yönetimi (oluşturma saklı yordam üzerinden yapılır) */
public class KiralamaPaneli extends TemelCrudPaneli {

    private static final int DURUM_SUTUNU = 11;

    private final KiralamaDAO kiralamaDAO = new KiralamaDAO();
    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();
    private final AracDAO aracDAO = new AracDAO();
    private List<Kiralama> kiralamalar = List.of();

    private final JComboBox<Kullanici> musteriKutusu = new JComboBox<>();
    private final JComboBox<Arac> aracKutusu = new JComboBox<>();
    private final JSpinner baslangicSecici = ArayuzYardimcisi.tarihSecici(LocalDate.now());
    private final JSpinner bitisSecici = ArayuzYardimcisi.tarihSecici(LocalDate.now().plusDays(3));
    private final JLabel fiyatEtiketi = new JLabel("-");

    private final JButton teslimAlButonu = ArayuzYardimcisi.buton("Teslim Al", new Color(0x6A1B9A));
    private final JButton iptalButonu = ArayuzYardimcisi.buton("İptal Et", new Color(0xEF6C00));

    public KiralamaPaneli() {
        super("Yeni Kiralama / Tarih Düzenleme", new String[]{"ID", "Müşteri", "Plaka", "Araç", "Şube",
                "Başlangıç", "Bitiş", "Teslim", "Çarpan", "Günlük Ücret", "Toplam", "Durum"});
        alanEkle("Müşteri", musteriKutusu);
        alanEkle("Araç (müsait)", aracKutusu);
        alanEkle("Başlangıç", baslangicSecici);
        alanEkle("Bitiş", bitisSecici);
        alanEkle("Güncel Günlük Ücret", fiyatEtiketi);
        alanEkle("", ArayuzYardimcisi.notEtiketi("Ücret sp_kiralama_olustur saklı yordamında hesaplanır. "
                + "Şube doluluğu %75'i aşarsa dinamik fiyat uygulanır."));

        fiyatEtiketi.setFont(fiyatEtiketi.getFont().deriveFont(Font.BOLD));
        butonPaneli.add(iptalButonu, 0);
        butonPaneli.add(teslimAlButonu, 0);
        teslimAlButonu.addActionListener(e -> teslimAl());
        iptalButonu.addActionListener(e -> iptalEt());
        aracKutusu.addActionListener(e -> fiyatOnizle());

        tablo.getColumnModel().getColumn(0).setMaxWidth(40);
        ArayuzYardimcisi.sutunGenislikleri(tablo, 40, 110, 85, 120, 140, 80, 80, 80, 55, 90, 95, 90);
        tablo.setDefaultRenderer(Object.class, new ArayuzYardimcisi.DurumRenklendirici(DURUM_SUTUNU));
        yenile();
    }

    private void fiyatOnizle() {
        Arac arac = (Arac) aracKutusu.getSelectedItem();
        if (arac == null) {
            fiyatEtiketi.setText("-");
            return;
        }
        try {
            BigDecimal guncel = aracDAO.guncelGunlukUcret(arac.aracId());
            String metin = ArayuzYardimcisi.para(guncel);
            if (guncel.compareTo(arac.gunlukUcret()) > 0) {
                metin = "<html><font color='#C62828'>" + metin + "</font> (taban "
                        + ArayuzYardimcisi.para(arac.gunlukUcret()) + ")</html>";
            }
            fiyatEtiketi.setText(metin);
        } catch (SQLException e) {
            fiyatEtiketi.setText("?");
        }
    }

    @Override
    public void yenile() {
        try {
            musteriKutusu.removeAllItems();
            for (Kullanici k : kullaniciDAO.musterileriGetir()) musteriKutusu.addItem(k);
            aracKutusu.removeAllItems();
            for (Arac a : aracDAO.musaitAraclariGetir()) aracKutusu.addItem(a);

            kiralamalar = kiralamaDAO.ara(aramaMetni());
            tabloModeli.setRowCount(0);
            for (Kiralama k : kiralamalar) {
                tabloModeli.addRow(new Object[]{k.kiralamaId(), k.musteri(), k.plaka(), k.arac(), k.subeAdi(),
                        ArayuzYardimcisi.tarih(k.baslangicTarihi()), ArayuzYardimcisi.tarih(k.bitisTarihi()),
                        ArayuzYardimcisi.tarih(k.teslimTarihi()), "x" + k.talepCarpani(),
                        ArayuzYardimcisi.para(k.uygulananGunlukUcret()), ArayuzYardimcisi.para(k.toplamUcret()),
                        k.durum()});
            }
            fiyatOnizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void ekle() {
        Kullanici musteri = (Kullanici) musteriKutusu.getSelectedItem();
        Arac arac = (Arac) aracKutusu.getSelectedItem();
        if (musteri == null || arac == null) {
            ArayuzYardimcisi.hataGoster(this, "Müşteri ve müsait bir araç seçin.");
            return;
        }
        try {
            KiralamaSonucu sonuc = kiralamaDAO.kiralamaOlustur(musteri.kullaniciId(), arac.aracId(),
                    ArayuzYardimcisi.seciliTarih(baslangicSecici), ArayuzYardimcisi.seciliTarih(bitisSecici));
            yenile();
            String mesaj = "Kiralama oluşturuldu (No: " + sonuc.kiralamaId() + ").\nGünlük ücret: "
                    + ArayuzYardimcisi.para(sonuc.gunlukUcret());
            if (sonuc.dinamikFiyatUygulandi()) {
                mesaj += "\n\nŞube doluluğu %75'in üzerinde olduğu için x"
                        + sonuc.talepCarpani() + " talep çarpanı uygulandı.";
            }
            ArayuzYardimcisi.bilgiGoster(this, mesaj);
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void guncelle() {
        try {
            kiralamaDAO.tarihleriGuncelle(seciliId(), ArayuzYardimcisi.seciliTarih(baslangicSecici),
                    ArayuzYardimcisi.seciliTarih(bitisSecici));
            yenile();
            ArayuzYardimcisi.bilgiGoster(this, "Kiralama tarihleri güncellendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void sil() {
        try {
            kiralamaDAO.sil(seciliId());
            yenile();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private void teslimAl() {
        int satir = seciliSatir();
        if (satir < 0) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen teslim alınacak kiralamayı seçin.");
            return;
        }
        Kiralama k = kiralamalar.get(satir);
        String girdi = JOptionPane.showInputDialog(this,
                k.plaka() + " için teslim kilometresini girin\n(başlangıç: " + k.baslangicKm() + " km):",
                "Araç Teslimi", JOptionPane.QUESTION_MESSAGE);
        if (girdi == null || girdi.isBlank()) return;
        try {
            int teslimKm = Integer.parseInt(girdi.trim());
            kiralamaDAO.kiralamaTamamla(k.kiralamaId(), teslimKm);
            yenile();
            Arac arac = aracDAO.tumunuGetir().stream().filter(a -> a.aracId() == k.aracId()).findFirst().orElseThrow();
            String mesaj = "Araç teslim alındı.";
            if ("BAKIM_GEREKLI".equals(arac.durum())) {
                mesaj += "\n\nUYARI: " + arac.plaka() + " son bakımdan bu yana " + arac.bakimdanBuyanaKm()
                        + " km yaptı.\nTetikleyici aracı BAKIM GEREKLİ durumuna aldı ve bakım kaydı oluşturdu.";
            }
            ArayuzYardimcisi.bilgiGoster(this, mesaj);
        } catch (NumberFormatException e) {
            ArayuzYardimcisi.hataGoster(this, "Kilometre sayısal olmalıdır.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private void iptalEt() {
        if (seciliSatir() < 0) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen iptal edilecek kiralamayı seçin.");
            return;
        }
        if (!ArayuzYardimcisi.onayAl(this, "Seçili kiralama iptal edilsin mi?")) return;
        try {
            kiralamaDAO.kiralamaIptal(seciliId());
            yenile();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void formuDoldur(int satir) {
        Kiralama k = kiralamalar.get(satir);
        ArayuzYardimcisi.tarihAyarla(baslangicSecici, k.baslangicTarihi());
        ArayuzYardimcisi.tarihAyarla(bitisSecici, k.bitisTarihi());
    }

    @Override
    protected void formuTemizle() {
        ArayuzYardimcisi.tarihAyarla(baslangicSecici, LocalDate.now());
        ArayuzYardimcisi.tarihAyarla(bitisSecici, LocalDate.now().plusDays(3));
    }
}
