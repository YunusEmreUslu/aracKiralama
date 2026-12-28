package arackiralama.dao;

import arackiralama.model.Sube;
import arackiralama.model.SubeDoluluk;
import arackiralama.veritabani.VeritabaniBaglantisi;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SubeDAO {

    public List<Sube> tumunuGetir() throws SQLException {
        return ara(null);
    }

    /** Şube adı, şehir, adres veya telefonda arama yapar; arama boşsa tümünü getirir. */
    public List<Sube> ara(String arama) throws SQLException {
        List<Sube> subeler = new ArrayList<>();
        boolean filtreli = !AramaYardimcisi.bosMu(arama);
        String sql = "SELECT sube_id, sube_adi, sehir, adres, telefon FROM subeler "
                   + (filtreli ? "WHERE " + AramaYardimcisi.kosul("sube_adi", "sehir", "adres", "telefon") : "")
                   + " ORDER BY sube_id";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            if (filtreli) AramaYardimcisi.parametreAyarla(komut, 1, arama);
            try (ResultSet sonuc = komut.executeQuery()) {
                while (sonuc.next()) {
                    subeler.add(new Sube(sonuc.getInt("sube_id"), sonuc.getString("sube_adi"),
                            sonuc.getString("sehir"), sonuc.getString("adres"), sonuc.getString("telefon")));
                }
            }
        }
        return subeler;
    }

    public void ekle(Sube sube) throws SQLException {
        String sql = "INSERT INTO subeler (sube_adi, sehir, adres, telefon) VALUES (?, ?, ?, ?)";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setString(1, sube.subeAdi());
            komut.setString(2, sube.sehir());
            komut.setString(3, sube.adres());
            komut.setString(4, sube.telefon());
            komut.executeUpdate();
        }
    }

    public void guncelle(Sube sube) throws SQLException {
        String sql = "UPDATE subeler SET sube_adi = ?, sehir = ?, adres = ?, telefon = ? WHERE sube_id = ?";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setString(1, sube.subeAdi());
            komut.setString(2, sube.sehir());
            komut.setString(3, sube.adres());
            komut.setString(4, sube.telefon());
            komut.setInt(5, sube.subeId());
            komut.executeUpdate();
        }
    }

    public void sil(int subeId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement("DELETE FROM subeler WHERE sube_id = ?")) {
            komut.setInt(1, subeId);
            komut.executeUpdate();
        }
    }

    public List<SubeDoluluk> dolulukDurumlariniGetir() throws SQLException {
        List<SubeDoluluk> liste = new ArrayList<>();
        String sql = "SELECT * FROM v_sube_doluluk ORDER BY sube_id";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             Statement komut = baglanti.createStatement();
             ResultSet sonuc = komut.executeQuery(sql)) {
            while (sonuc.next()) {
                liste.add(new SubeDoluluk(sonuc.getInt("sube_id"), sonuc.getString("sube_adi"),
                        sonuc.getString("sehir"), sonuc.getInt("toplam_arac"), sonuc.getInt("kiradaki_arac"),
                        sonuc.getBigDecimal("doluluk_orani"), sonuc.getBigDecimal("talep_carpani")));
            }
        }
        return liste;
    }
}
