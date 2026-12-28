package arackiralama.dao;

import arackiralama.model.Kullanici;
import arackiralama.veritabani.VeritabaniBaglantisi;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KullaniciDAO {

    private static final String SECIM =
            "SELECT kullanici_id, ad, soyad, eposta, telefon, ehliyet_no, rol FROM kullanicilar ";

    private Kullanici satirdanOlustur(ResultSet sonuc) throws SQLException {
        return new Kullanici(sonuc.getInt("kullanici_id"), sonuc.getString("ad"), sonuc.getString("soyad"),
                sonuc.getString("eposta"), sonuc.getString("telefon"), sonuc.getString("ehliyet_no"),
                Kullanici.Rol.valueOf(sonuc.getString("rol")));
    }

    /** E-posta ve şifre doğruysa kullanıcıyı döndürür, değilse null. */
    public Kullanici girisYap(String eposta, String sifre) throws SQLException {
        String sql = SECIM + "WHERE LOWER(eposta) = LOWER(?) AND sifre_ozeti = ?";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setString(1, eposta.trim());
            komut.setString(2, SifreYardimcisi.ozetle(sifre));
            try (ResultSet sonuc = komut.executeQuery()) {
                return sonuc.next() ? satirdanOlustur(sonuc) : null;
            }
        }
    }

    public List<Kullanici> tumunuGetir() throws SQLException {
        return ara(null);
    }

    /** Ad, soyad, e-posta, telefon, ehliyet no veya rolde arama yapar. */
    public List<Kullanici> ara(String arama) throws SQLException {
        List<Kullanici> liste = new ArrayList<>();
        boolean filtreli = !AramaYardimcisi.bosMu(arama);
        String sql = SECIM
                + (filtreli ? "WHERE " + AramaYardimcisi.kosul("ad", "soyad", "eposta", "telefon", "ehliyet_no", "rol") : "")
                + " ORDER BY kullanici_id";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            if (filtreli) AramaYardimcisi.parametreAyarla(komut, 1, arama);
            try (ResultSet sonuc = komut.executeQuery()) {
                while (sonuc.next()) {
                    liste.add(satirdanOlustur(sonuc));
                }
            }
        }
        return liste;
    }

    public List<Kullanici> musterileriGetir() throws SQLException {
        List<Kullanici> liste = new ArrayList<>();
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             Statement komut = baglanti.createStatement();
             ResultSet sonuc = komut.executeQuery(SECIM + "WHERE rol = 'MUSTERI' ORDER BY ad, soyad")) {
            while (sonuc.next()) {
                liste.add(satirdanOlustur(sonuc));
            }
        }
        return liste;
    }

    public void ekle(Kullanici kullanici, String sifre) throws SQLException {
        String sql = "INSERT INTO kullanicilar (ad, soyad, eposta, sifre_ozeti, telefon, ehliyet_no, rol) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setString(1, kullanici.ad());
            komut.setString(2, kullanici.soyad());
            komut.setString(3, kullanici.eposta());
            komut.setString(4, SifreYardimcisi.ozetle(sifre));
            komut.setString(5, kullanici.telefon());
            komut.setString(6, bosIseNull(kullanici.ehliyetNo()));
            komut.setString(7, kullanici.rol().name());
            komut.executeUpdate();
        }
    }

    /** Şifre boş bırakılırsa mevcut şifre korunur. */
    public void guncelle(Kullanici kullanici, String yeniSifre) throws SQLException {
        boolean sifreDegisecek = yeniSifre != null && !yeniSifre.isBlank();
        String sql = "UPDATE kullanicilar SET ad = ?, soyad = ?, eposta = ?, telefon = ?, ehliyet_no = ?, rol = ?"
                   + (sifreDegisecek ? ", sifre_ozeti = ?" : "") + " WHERE kullanici_id = ?";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            int i = 1;
            komut.setString(i++, kullanici.ad());
            komut.setString(i++, kullanici.soyad());
            komut.setString(i++, kullanici.eposta());
            komut.setString(i++, kullanici.telefon());
            komut.setString(i++, bosIseNull(kullanici.ehliyetNo()));
            komut.setString(i++, kullanici.rol().name());
            if (sifreDegisecek) {
                komut.setString(i++, SifreYardimcisi.ozetle(yeniSifre));
            }
            komut.setInt(i, kullanici.kullaniciId());
            komut.executeUpdate();
        }
    }

    public void sil(int kullaniciId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement("DELETE FROM kullanicilar WHERE kullanici_id = ?")) {
            komut.setInt(1, kullaniciId);
            komut.executeUpdate();
        }
    }

    private static String bosIseNull(String deger) {
        return (deger == null || deger.isBlank()) ? null : deger.trim();
    }
}
