package arackiralama.model;

public record Kullanici(int kullaniciId, String ad, String soyad, String eposta,
                        String telefon, String ehliyetNo, Rol rol) {

    /** Kullanıcı rolleri ve arayüzde gösterilen adları */
    public enum Rol {
        YONETICI("Yönetici"), PERSONEL("Şube Personeli"), MUSTERI("Müşteri");

        private final String goruntuAdi;

        Rol(String goruntuAdi) {
            this.goruntuAdi = goruntuAdi;
        }

        public String goruntuAdi() {
            return goruntuAdi;
        }
    }

    public String adSoyad() {
        return ad + " " + soyad;
    }

    public boolean yoneticiMi() {
        return rol == Rol.YONETICI;
    }

    public boolean personelMi() {
        return rol == Rol.PERSONEL;
    }

    @Override
    public String toString() {
        return adSoyad() + " <" + eposta + ">";
    }
}
