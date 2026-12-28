package arackiralama.model;

import java.math.BigDecimal;

/** v_sube_doluluk görünümünden okunan şube doluluk bilgisi */
public record SubeDoluluk(int subeId, String subeAdi, String sehir, int toplamArac,
                          int kiradakiArac, BigDecimal dolulukOrani, BigDecimal talepCarpani) {
}
