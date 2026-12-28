package arackiralama.model;

import java.math.BigDecimal;

public record Arac(int aracId, int subeId, String subeAdi, String plaka, String marka, String model,
                   int modelYili, String yakitTuru, String vitesTuru, BigDecimal gunlukUcret,
                   int kilometre, int sonBakimKm, String durum) {

    /** Son bakımdan bu yana yapılan kilometre */
    public int bakimdanBuyanaKm() {
        return kilometre - sonBakimKm;
    }

    @Override
    public String toString() {
        return plaka + " - " + marka + " " + model;
    }
}
