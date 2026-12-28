package arackiralama.model;

import java.math.BigDecimal;

/** sp_kiralama_olustur saklı yordamının INOUT parametrelerinden dönen sonuç */
public record KiralamaSonucu(int kiralamaId, BigDecimal talepCarpani, BigDecimal gunlukUcret) {

    public boolean dinamikFiyatUygulandi() {
        return talepCarpani.compareTo(BigDecimal.ONE) > 0;
    }
}
