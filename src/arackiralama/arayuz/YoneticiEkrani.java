package arackiralama.arayuz;

import arackiralama.model.Kullanici;

import javax.swing.*;
import java.awt.*;

/**
 * Yönetici ve şube personelinin ortak ana penceresi.
 * Sekmeler ve butonlar kullanıcının rolüne göre açılır:
 *   YONETICI : tüm tablolarda ekleme, listeleme, güncelleme, silme, arama
 *   PERSONEL : şube ve kullanıcı yönetimi yok; araç ekleyemez/silemez,
 *              kiralama ve bakım kayıtlarını silemez
 */
public class YoneticiEkrani extends JFrame {

    public YoneticiEkrani(Kullanici yonetici) {
        super("Araç Kiralama Otomasyonu - " + (yonetici.yoneticiMi() ? "Yönetici Paneli" : "Personel Paneli"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1366, 740);
        setLocationRelativeTo(null);

        JTabbedPane sekmeler = new JTabbedPane();
        boolean tamYetki = yonetici.yoneticiMi();

        sekmeler.addTab("Gösterge", new GostergePaneli());
        if (tamYetki) {
            sekmeler.addTab("Şubeler", new SubePaneli());
        }
        AracPaneli aracPaneli = new AracPaneli();
        aracPaneli.yetkileriAyarla(tamYetki, true, tamYetki);
        sekmeler.addTab("Araçlar", aracPaneli);
        if (tamYetki) {
            sekmeler.addTab("Kullanıcılar", new KullaniciPaneli(yonetici));
        }
        KiralamaPaneli kiralamaPaneli = new KiralamaPaneli();
        kiralamaPaneli.yetkileriAyarla(true, true, tamYetki);
        sekmeler.addTab("Kiralamalar", kiralamaPaneli);
        BakimPaneli bakimPaneli = new BakimPaneli();
        bakimPaneli.yetkileriAyarla(true, true, tamYetki);
        sekmeler.addTab("Bakım Kayıtları", bakimPaneli);

        // Sekme değiştirildiğinde veriler tazelenir (diğer sekmedeki değişiklikler yansısın)
        sekmeler.addChangeListener(e -> {
            Component secili = sekmeler.getSelectedComponent();
            if (secili instanceof TemelCrudPaneli panel) panel.yenile();
            else if (secili instanceof GostergePaneli g) g.yenile();
        });

        add(new UstBilgiCubugu(this, yonetici, tamYetki ? "Yönetici Paneli" : "Personel Paneli"), BorderLayout.NORTH);
        add(sekmeler, BorderLayout.CENTER);
    }
}
