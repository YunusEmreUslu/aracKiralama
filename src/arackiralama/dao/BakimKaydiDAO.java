package arackiralama.dao;

import arackiralama.model.BakimKaydi;
import arackiralama.veritabani.VeritabaniBaglantisi;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BakimKaydiDAO {

    public List<BakimKaydi> tumunuGetir() throws SQLException {
        return ara(null);
    }

    /** Plaka, açıklama veya durumda arama yapar. */
    public List<BakimKaydi> ara(String arama) throws SQLException {
        List<BakimKaydi> liste = new ArrayList<>();
        boolean filtreli = !AramaYardimcisi.bosMu(arama);
        String sql = "SELECT b.*, a.plaka FROM bakim_kayitlari b JOIN araclar a ON a.arac_id = b.arac_id "
                   + (filtreli ? "WHERE " + AramaYardimcisi.kosul("a.plaka", "b.aciklama", "b.durum") : "")
                   + " ORDER BY b.bakim_id DESC";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            if (filtreli) AramaYardimcisi.parametreAyarla(komut, 1, arama);
            try (ResultSet sonuc = komut.executeQuery()) {
            while (sonuc.next()) {
                Timestamp tamamlanma = sonuc.getTimestamp("tamamlanma_tarihi");
                liste.add(new BakimKaydi(sonuc.getInt("bakim_id"), sonuc.getInt("arac_id"),
                        sonuc.getString("plaka"), sonuc.getTimestamp("kayit_tarihi").toLocalDateTime(),
                        sonuc.getInt("kayit_km"), sonuc.getString("aciklama"), sonuc.getString("durum"),
                        tamamlanma == null ? null : tamamlanma.toLocalDateTime(),
                        sonuc.getBigDecimal("maliyet")));
            }
            }
        }
        return liste;
    }

    /** Elle bakım kaydı ekleme (aracın o anki kilometresi ile) */
    public void ekle(int aracId, String aciklama) throws SQLException {
        String sql = "INSERT INTO bakim_kayitlari (arac_id, kayit_km, aciklama) "
                   + "SELECT arac_id, kilometre, ? FROM araclar WHERE arac_id = ?";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setString(1, aciklama);
            komut.setInt(2, aracId);
            komut.executeUpdate();
        }
    }

    public void aciklamaGuncelle(int bakimId, String aciklama) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(
                     "UPDATE bakim_kayitlari SET aciklama = ? WHERE bakim_id = ?")) {
            komut.setString(1, aciklama);
            komut.setInt(2, bakimId);
            komut.executeUpdate();
        }
    }

    /** sp_bakim_tamamla: kaydı kapatır, aracın son bakım km'sini sıfırlar ve aracı MUSAIT yapar. */
    public void bakimTamamla(int bakimId, BigDecimal maliyet) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             CallableStatement komut = baglanti.prepareCall("CALL sp_bakim_tamamla(?, ?)")) {
            komut.setInt(1, bakimId);
            komut.setBigDecimal(2, maliyet);
            komut.execute();
        }
    }

    public void sil(int bakimId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement("DELETE FROM bakim_kayitlari WHERE bakim_id = ?")) {
            komut.setInt(1, bakimId);
            komut.executeUpdate();
        }
    }
}
