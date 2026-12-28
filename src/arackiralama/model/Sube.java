package arackiralama.model;

public record Sube(int subeId, String subeAdi, String sehir, String adres, String telefon) {

    @Override
    public String toString() {
        return subeAdi + " (" + sehir + ")";
    }
}
