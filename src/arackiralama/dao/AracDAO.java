package arackiralama.dao;

import arackiralama.model.Arac;
import arackiralama.veritabani.VeritabaniBaglantisi;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AracDAO {

    private static final String SECIM =
            "SELECT a.*, s.sube_adi FROM araclar a JOIN subeler s ON s.sube_id = a.sube_id ";

    private Arac satirdanOlustur(ResultSet sonuc) throws SQLException {
        return new Arac(sonuc.getInt("arac_id"), sonuc.getInt("sube_id"), sonuc.getString("sube_adi"),
                sonuc.getString("plaka"), sonuc.getString("marka"), sonuc.getString("model"),
                sonuc.getInt("model_yili"), sonuc.getString("yakit_turu"), sonuc.getString("vites_turu"),
                sonuc.getBigDecimal("gunluk_ucret"), sonuc.getInt("kilometre"),
                sonuc.getInt("son_bakim_km"), sonuc.getString("durum"));
    }

    private static final String ARAMA_KOSULU = AramaYardimcisi.kosul(
            "a.plaka", "a.marka", "a.model", "a.model_yili", "s.sube_adi", "s.sehir",
            "a.yakit_turu", "a.vites_turu", "a.durum");

    private List<Arac> listele(String sql, String arama) throws SQLException {
        List<Arac> liste = new ArrayList<>();
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            if (!AramaYardimcisi.bosMu(arama)) AramaYardimcisi.parametreAyarla(komut, 1, arama);
            try (ResultSet sonuc = komut.executeQuery()) {
                while (sonuc.next()) {
                    liste.add(satirdanOlustur(sonuc));
                }
            }
        }
        return liste;
    }

    public List<Arac> tumunuGetir() throws SQLException {
        return ara(null);
    }

    /** Plaka, marka, model, yıl, şube, şehir, yakıt, vites veya durumda arama yapar. */
    public List<Arac> ara(String arama) throws SQLException {
        String kosul = AramaYardimcisi.bosMu(arama) ? "" : "WHERE " + ARAMA_KOSULU;
        return listele(SECIM + kosul + " ORDER BY a.arac_id", arama);
    }

    public List<Arac> musaitAraclariGetir() throws SQLException {
        return musaitAraclariAra(null);
    }

    /** Müşteri ekranı için yalnızca MUSAIT araçlarda arama */
    public List<Arac> musaitAraclariAra(String arama) throws SQLException {
        String kosul = AramaYardimcisi.bosMu(arama) ? "" : " AND " + ARAMA_KOSULU;
        return listele(SECIM + "WHERE a.durum = 'MUSAIT'" + kosul + " ORDER BY s.sube_adi, a.marka, a.model", arama);
    }

    /** fn_guncel_gunluk_ucret fonksiyonu ile dinamik fiyat önizlemesi */
    public BigDecimal guncelGunlukUcret(int aracId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement("SELECT fn_guncel_gunluk_ucret(?)")) {
            komut.setInt(1, aracId);
            try (ResultSet sonuc = komut.executeQuery()) {
                sonuc.next();
                return sonuc.getBigDecimal(1);
            }
        }
    }

    /** Tüm müsait araçların dinamik fiyatlarını tek sorguda getirir (arac_id -> güncel ücret) */
    public Map<Integer, BigDecimal> guncelUcretleriGetir() throws SQLException {
        Map<Integer, BigDecimal> ucretler = new HashMap<>();
        String sql = "SELECT arac_id, fn_guncel_gunluk_ucret(arac_id) AS ucret FROM araclar WHERE durum = 'MUSAIT'";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             Statement komut = baglanti.createStatement();
             ResultSet sonuc = komut.executeQuery(sql)) {
            while (sonuc.next()) {
                ucretler.put(sonuc.getInt("arac_id"), sonuc.getBigDecimal("ucret"));
            }
        }
        return ucretler;
    }

    public void ekle(Arac arac) throws SQLException {
        String sql = "INSERT INTO araclar (sube_id, plaka, marka, model, model_yili, yakit_turu, vites_turu, "
                   + "gunluk_ucret, kilometre, son_bakim_km) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            parametreleriDoldur(komut, arac);
            komut.executeUpdate();
        }
    }

    /**
     * Araç bilgilerini günceller. Kilometre değişirse veritabanındaki
     * trg_kilometre_bakim_kontrol tetikleyicisi otomatik çalışır.
     */
    public void guncelle(Arac arac) throws SQLException {
        String sql = "UPDATE araclar SET sube_id = ?, plaka = ?, marka = ?, model = ?, model_yili = ?, "
                   + "yakit_turu = ?, vites_turu = ?, gunluk_ucret = ?, kilometre = ?, son_bakim_km = ? "
                   + "WHERE arac_id = ?";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            parametreleriDoldur(komut, arac);
            komut.setInt(11, arac.aracId());
            komut.executeUpdate();
        }
    }

    public void sil(int aracId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement("DELETE FROM araclar WHERE arac_id = ?")) {
            komut.setInt(1, aracId);
            komut.executeUpdate();
        }
    }

    private void parametreleriDoldur(PreparedStatement komut, Arac arac) throws SQLException {
        komut.setInt(1, arac.subeId());
        komut.setString(2, arac.plaka());
        komut.setString(3, arac.marka());
        komut.setString(4, arac.model());
        komut.setInt(5, arac.modelYili());
        komut.setString(6, arac.yakitTuru());
        komut.setString(7, arac.vitesTuru());
        komut.setBigDecimal(8, arac.gunlukUcret());
        komut.setInt(9, arac.kilometre());
        komut.setInt(10, arac.sonBakimKm());
    }
}
