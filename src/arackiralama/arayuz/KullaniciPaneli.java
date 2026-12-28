package arackiralama.arayuz;

import arackiralama.dao.KullaniciDAO;
import arackiralama.model.Kullanici;

import javax.swing.*;
import java.sql.SQLException;
import java.util.List;

public class KullaniciPaneli extends TemelCrudPaneli {

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();
    /** Oturum açmış yönetici: kendi hesabını silmesi veya yetkisini düşürmesi engellenir */
    private final Kullanici oturumKullanicisi;
    private List<Kullanici> kullanicilar = List.of();

    private final JTextField adAlani = new JTextField();
    private final JTextField soyadAlani = new JTextField();
    private final JTextField epostaAlani = new JTextField();
    private final JPasswordField sifreAlani = new JPasswordField();
    private final JTextField telefonAlani = new JTextField();
    private final JTextField ehliyetAlani = new JTextField();
    private final JComboBox<Kullanici.Rol> rolKutusu = new JComboBox<>(Kullanici.Rol.values());

    public KullaniciPaneli(Kullanici oturumKullanicisi) {
        super("Kullanıcı Bilgileri",
                new String[]{"ID", "Ad", "Soyad", "E-posta", "Telefon", "Ehliyet No", "Rol"});
        this.oturumKullanicisi = oturumKullanicisi;
        alanEkle("Ad *", adAlani);
        alanEkle("Soyad *", soyadAlani);
        alanEkle("E-posta *", epostaAlani);
        alanEkle("Şifre", sifreAlani);
        alanEkle("Telefon", telefonAlani);
        alanEkle("Ehliyet No", ehliyetAlani);
        alanEkle("Rol", rolKutusu);
        alanEkle("", ArayuzYardimcisi.notEtiketi("Güncellemede şifre boş bırakılırsa değişmez."));
        tablo.getColumnModel().getColumn(0).setMaxWidth(50);
        yenile();
    }

    @Override
    public void yenile() {
        try {
            kullanicilar = kullaniciDAO.ara(aramaMetni());
            tabloModeli.setRowCount(0);
            for (Kullanici k : kullanicilar) {
                tabloModeli.addRow(new Object[]{k.kullaniciId(), k.ad(), k.soyad(), k.eposta(),
                        k.telefon(), k.ehliyetNo(), k.rol()});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private Kullanici formdanOku(int id) {
        return new Kullanici(id, metin(adAlani), metin(soyadAlani), metin(epostaAlani),
                metin(telefonAlani), metin(ehliyetAlani), (Kullanici.Rol) rolKutusu.getSelectedItem());
    }

    @Override
    protected void ekle() {
        if (bosAlanVarMi(adAlani, soyadAlani, epostaAlani)) return;
        String sifre = new String(sifreAlani.getPassword());
        if (sifre.length() < 6) {
            ArayuzYardimcisi.hataGoster(this, "Şifre en az 6 karakter olmalıdır.");
            return;
        }
        try {
            kullaniciDAO.ekle(formdanOku(0), sifre);
            yenile();
            formuTemizle();
            ArayuzYardimcisi.bilgiGoster(this, "Kullanıcı eklendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void guncelle() {
        if (bosAlanVarMi(adAlani, soyadAlani, epostaAlani)) return;
        if (seciliId() == oturumKullanicisi.kullaniciId() && rolKutusu.getSelectedItem() != Kullanici.Rol.YONETICI) {
            ArayuzYardimcisi.hataGoster(this, "Kendi hesabınızın yönetici yetkisini kaldıramazsınız.");
            return;
        }
        String sifre = new String(sifreAlani.getPassword());
        if (!sifre.isEmpty() && sifre.length() < 6) {
            ArayuzYardimcisi.hataGoster(this, "Şifre en az 6 karakter olmalıdır.");
            return;
        }
        try {
            kullaniciDAO.guncelle(formdanOku(seciliId()), sifre);
            yenile();
            ArayuzYardimcisi.bilgiGoster(this, "Kullanıcı güncellendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void sil() {
        if (seciliId() == oturumKullanicisi.kullaniciId()) {
            ArayuzYardimcisi.hataGoster(this, "Oturum açtığınız hesabı silemezsiniz.");
            return;
        }
        try {
            kullaniciDAO.sil(seciliId());
            yenile();
            formuTemizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, "Kullanıcı silinemedi. Kullanıcının kiralama geçmişi olabilir.");
        }
    }

    @Override
    protected void formuDoldur(int satir) {
        Kullanici k = kullanicilar.get(satir);
        adAlani.setText(k.ad());
        soyadAlani.setText(k.soyad());
        epostaAlani.setText(k.eposta());
        sifreAlani.setText("");
        telefonAlani.setText(k.telefon());
        ehliyetAlani.setText(k.ehliyetNo());
        rolKutusu.setSelectedItem(k.rol());
    }

    @Override
    protected void formuTemizle() {
        for (JTextField alan : new JTextField[]{adAlani, soyadAlani, epostaAlani, sifreAlani, telefonAlani, ehliyetAlani}) {
            alan.setText("");
        }
        rolKutusu.setSelectedItem(Kullanici.Rol.MUSTERI);
    }
}
