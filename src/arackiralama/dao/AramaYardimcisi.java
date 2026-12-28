package arackiralama.dao;

import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Arama sorguları için ortak yardımcı.
 * Verilen sütunlar tek metinde birleştirilir ve veritabanındaki fn_arama_metni
 * fonksiyonu ile Türkçe büyük/küçük harf duyarsız LIKE araması yapılır.
 */
final class AramaYardimcisi {

    private AramaYardimcisi() {
    }

    /** Örn. kosul("a.plaka", "a.marka") -> fn_arama_metni(CONCAT_WS(' ', a.plaka, a.marka)) LIKE ... */
    static String kosul(String... sutunlar) {
        return "fn_arama_metni(CONCAT_WS(' ', " + String.join(", ", sutunlar) + ")) "
             + "LIKE '%' || fn_arama_metni(?) || '%'";
    }

    static boolean bosMu(String arama) {
        return arama == null || arama.isBlank();
    }

    static void parametreAyarla(PreparedStatement komut, int sira, String arama) throws SQLException {
        komut.setString(sira, arama.trim());
    }
}
