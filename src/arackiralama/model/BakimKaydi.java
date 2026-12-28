package arackiralama.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BakimKaydi(int bakimId, int aracId, String plaka, LocalDateTime kayitTarihi,
                         int kayitKm, String aciklama, String durum,
                         LocalDateTime tamamlanmaTarihi, BigDecimal maliyet) {
}
