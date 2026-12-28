package arackiralama.dao;

import arackiralama.model.Kiralama;
import arackiralama.model.KiralamaSonucu;
import arackiralama.veritabani.VeritabaniBaglantisi;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class KiralamaDAO {

    private Kiralama satirdanOlustur(ResultSet sonuc) throws SQLException {
        Date teslim = sonuc.getDate("teslim_tarihi");
        int bitisKm = sonuc.getInt("bitis_km");
        Integer bitisKmDegeri = sonuc.wasNull() ? null : bitisKm;
        return new Kiralama(sonuc.getInt("kiralama_id"), sonuc.getInt("kullanici_id"),
                sonuc.getString("musteri"), sonuc.getInt("arac_id"), sonuc.getString("plaka"),
                sonuc.getString("arac"), sonuc.getString("sube_adi"),
                sonuc.getDate("baslangic_tarihi").toLocalDate(), sonuc.getDate("bitis_tarihi").toLocalDate(),
                teslim == null ? null : teslim.toLocalDate(), sonuc.getInt("baslangic_km"), bitisKmDegeri,
                sonuc.getBigDecimal("talep_carpani"), sonuc.getBigDecimal("uygulanan_gunluk_ucret"),
                sonuc.getInt("gun_sayisi"), sonuc.getBigDecimal("toplam_ucret"), sonuc.getString("durum"));
    }

    private static final String ARAMA_KOSULU = AramaYardimcisi.kosul(
            "kiralama_id", "musteri", "plaka", "arac", "sube_adi", "durum");

    public List<Kiralama> tumunuGetir() throws SQLException {
        return ara(null);
    }

    /** Kiralama no, müşteri, plaka, araç, şube veya durumda arama yapar. */
    public List<Kiralama> ara(String arama) throws SQLException {
        boolean filtreli = !AramaYardimcisi.bosMu(arama);
        String sql = "SELECT * FROM v_kiralama_detay " + (filtreli ? "WHERE " + ARAMA_KOSULU : "")
                   + " ORDER BY kiralama_id DESC";
        return listele(sql, null, filtreli ? arama : null);
    }

    public List<Kiralama> kullaniciKiralamalariniGetir(int kullaniciId) throws SQLException {
        return listele("SELECT * FROM v_kiralama_detay WHERE kullanici_id = ? ORDER BY kiralama_id DESC",
                kullaniciId, null);
    }

    private List<Kiralama> listele(String sql, Integer kullaniciId, String arama) throws SQLException {
        List<Kiralama> liste = new ArrayList<>();
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            if (kullaniciId != null) {
                komut.setInt(1, kullaniciId);
            }
            if (arama != null) {
                AramaYardimcisi.parametreAyarla(komut, 1, arama);
            }
            try (ResultSet sonuc = komut.executeQuery()) {
                while (sonuc.next()) {
                    liste.add(satirdanOlustur(sonuc));
                }
            }
        }
        return liste;
    }

    /** sp_kiralama_olustur saklı yordamını çağırır; dinamik fiyat veritabanında hesaplanır. */
    public KiralamaSonucu kiralamaOlustur(int kullaniciId, int aracId, LocalDate baslangic, LocalDate bitis)
            throws SQLException {
        String sql = "CALL sp_kiralama_olustur(?, ?, ?, ?, ?, ?, ?)";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             CallableStatement komut = baglanti.prepareCall(sql)) {
            komut.setInt(1, kullaniciId);
            komut.setInt(2, aracId);
            komut.setDate(3, Date.valueOf(baslangic));
            komut.setDate(4, Date.valueOf(bitis));
            komut.setNull(5, Types.INTEGER);
            komut.setNull(6, Types.NUMERIC);
            komut.setNull(7, Types.NUMERIC);
            komut.registerOutParameter(5, Types.INTEGER);
            komut.registerOutParameter(6, Types.NUMERIC);
            komut.registerOutParameter(7, Types.NUMERIC);
            komut.execute();
            return new KiralamaSonucu(komut.getInt(5), komut.getBigDecimal(6), komut.getBigDecimal(7));
        }
    }

    /** sp_kiralama_tamamla: aracın kilometresini günceller, bakım tetikleyicisi çalışır. */
    public void kiralamaTamamla(int kiralamaId, int teslimKm) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             CallableStatement komut = baglanti.prepareCall("CALL sp_kiralama_tamamla(?, ?)")) {
            komut.setInt(1, kiralamaId);
            komut.setInt(2, teslimKm);
            komut.execute();
        }
    }

    public void kiralamaIptal(int kiralamaId) throws SQLException {
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             CallableStatement komut = baglanti.prepareCall("CALL sp_kiralama_iptal(?)")) {
            komut.setInt(1, kiralamaId);
            komut.execute();
        }
    }

    /**
     * Yalnızca AKTİF kiralamanın tarihleri güncellenebilir (fiyat ve km saklı yordamlarla yönetilir).
     * Tamamlanmış kiralamanın tarihleri değişirse faturalanan toplam tutar da değişeceği için engellenir.
     */
    public void tarihleriGuncelle(int kiralamaId, LocalDate baslangic, LocalDate bitis) throws SQLException {
        String sql = "UPDATE kiralamalar SET baslangic_tarihi = ?, bitis_tarihi = ? "
                   + "WHERE kiralama_id = ? AND durum = 'AKTIF'";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setDate(1, Date.valueOf(baslangic));
            komut.setDate(2, Date.valueOf(bitis));
            komut.setInt(3, kiralamaId);
            if (komut.executeUpdate() == 0) {
                throw new SQLException("Yalnızca AKTİF kiralamaların tarihleri değiştirilebilir.");
            }
        }
    }

    /** AKTİF olmayan (tamamlanmış/iptal) kiralama kayıtları silinebilir. */
    public void sil(int kiralamaId) throws SQLException {
        String sql = "DELETE FROM kiralamalar WHERE kiralama_id = ? AND durum <> 'AKTIF'";
        try (Connection baglanti = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement komut = baglanti.prepareStatement(sql)) {
            komut.setInt(1, kiralamaId);
            if (komut.executeUpdate() == 0) {
                throw new SQLException("Aktif kiralama silinemez; önce iptal edin veya tamamlayın.");
            }
        }
    }
}
