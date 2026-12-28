package arackiralama.veritabani;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PostgreSQL bağlantı bilgilerini "veritabani.properties" dosyasından okur
 * ve JDBC bağlantısı üretir.
 */
public final class VeritabaniBaglantisi {

    private static final String AYAR_DOSYASI = "veritabani.properties";

    private static String url = "jdbc:postgresql://localhost:5432/arac_kiralama";
    private static String kullaniciAdi = "arackiralama";
    private static String sifre = "arac123";

    static {
        Properties ayarlar = new Properties();
        try (InputStream girdi = new FileInputStream(AYAR_DOSYASI)) {
            ayarlar.load(girdi);
            url = ayarlar.getProperty("db.url", url);
            kullaniciAdi = ayarlar.getProperty("db.kullanici", kullaniciAdi);
            sifre = ayarlar.getProperty("db.sifre", sifre);
        } catch (IOException e) {
            System.err.println("Uyarı: " + AYAR_DOSYASI + " bulunamadı, varsayılan ayarlar kullanılıyor.");
        }
    }

    private VeritabaniBaglantisi() {
    }

    public static Connection baglantiAl() throws SQLException {
        return DriverManager.getConnection(url, kullaniciAdi, sifre);
    }

    /** Kısıt adı -> kullanıcıya gösterilecek Türkçe açıklama */
    private static final Map<String, String> KISIT_MESAJLARI = Map.ofEntries(
            Map.entry("subeler_sube_adi_key", "Bu şube adı zaten kayıtlı."),
            Map.entry("kullanicilar_eposta_key", "Bu e-posta adresi zaten kayıtlı."),
            Map.entry("kullanicilar_ehliyet_no_key", "Bu ehliyet numarası zaten kayıtlı."),
            Map.entry("araclar_plaka_key", "Bu plaka zaten kayıtlı."),
            Map.entry("araclar_check", "Son bakım kilometresi aracın kilometresinden büyük olamaz."),
            Map.entry("araclar_model_yili_check", "Model yılı 1990 ile 2100 arasında olmalıdır."),
            Map.entry("araclar_gunluk_ucret_check", "Günlük ücret 0'dan büyük olmalıdır."),
            Map.entry("araclar_kilometre_check", "Kilometre negatif olamaz."),
            Map.entry("araclar_son_bakim_km_check", "Son bakım kilometresi negatif olamaz."),
            Map.entry("bakim_kayitlari_maliyet_check", "Maliyet negatif olamaz."),
            Map.entry("kiralamalar_check", "Bitiş tarihi başlangıç tarihinden önce olamaz."),
            Map.entry("uq_arac_tek_aktif_kiralama", "Bu aracın zaten aktif bir kiralaması var."),
            Map.entry("araclar_sube_id_fkey", "Bu şubeye kayıtlı araçlar olduğu için işlem yapılamaz."),
            Map.entry("kiralamalar_kullanici_id_fkey", "Bu kullanıcının kiralama geçmişi olduğu için silinemez."),
            Map.entry("kiralamalar_arac_id_fkey", "Bu aracın kiralama geçmişi olduğu için silinemez."));

    private static final Pattern KISIT_DESENI = Pattern.compile("constraint \"([^\"]+)\"");

    /**
     * Kullanıcıya gösterilecek hata mesajını üretir:
     * kısıt ihlallerini (UNIQUE, CHECK, FOREIGN KEY) Türkçe açıklamaya çevirir,
     * saklı yordamlardan gelen mesajlardan "ERROR:" ve CONTEXT kısımlarını temizler.
     */
    public static String hataMesaji(SQLException e) {
        String durum = e.getSQLState();
        if (durum != null && durum.startsWith("23") && e.getMessage() != null) {   // bütünlük kısıtı ihlali
            Matcher eslesme = KISIT_DESENI.matcher(e.getMessage());
            if (eslesme.find() && KISIT_MESAJLARI.containsKey(eslesme.group(1))) {
                return KISIT_MESAJLARI.get(eslesme.group(1));
            }
            switch (durum) {
                case "23505": return "Bu kayıt zaten mevcut (tekrar eden değer).";
                case "23503": return "Bu kayda bağlı başka kayıtlar olduğu için işlem yapılamaz.";
                case "23514": return "Girilen değerlerden biri geçerli aralıkta değil.";
                case "23502": return "Zorunlu bir alan boş bırakılamaz.";
                default: break;
            }
        }
        String mesaj = e.getMessage();
        if (mesaj == null) {
            return "Bilinmeyen veritabanı hatası";
        }
        int baglamIndeksi = mesaj.indexOf("\n");
        if (baglamIndeksi > 0) {
            mesaj = mesaj.substring(0, baglamIndeksi);
        }
        return mesaj.replaceFirst("^(ERROR|HATA):\\s*", "").trim();
    }
}
