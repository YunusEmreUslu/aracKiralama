package arackiralama.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** v_kiralama_detay görünümünden okunan kiralama bilgisi */
public record Kiralama(int kiralamaId, int kullaniciId, String musteri, int aracId, String plaka,
                       String arac, String subeAdi, LocalDate baslangicTarihi, LocalDate bitisTarihi,
                       LocalDate teslimTarihi, int baslangicKm, Integer bitisKm,
                       BigDecimal talepCarpani, BigDecimal uygulananGunlukUcret,
                       int gunSayisi, BigDecimal toplamUcret, String durum) {
}
