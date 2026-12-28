package arackiralama.dao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Şifreleri veritabanına düz metin yerine SHA-256 özeti olarak kaydetmek için */
public final class SifreYardimcisi {

    private SifreYardimcisi() {
    }

    public static String ozetle(String sifre) {
        try {
            MessageDigest ozetleyici = MessageDigest.getInstance("SHA-256");
            byte[] baytlar = ozetleyici.digest(sifre.getBytes(StandardCharsets.UTF_8));
            StringBuilder onaltilik = new StringBuilder();
            for (byte b : baytlar) {
                onaltilik.append(String.format("%02x", b));
            }
            return onaltilik.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 desteklenmiyor", e);
        }
    }
}
