package arackiralama.arayuz;

import arackiralama.dao.KullaniciDAO;
import arackiralama.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/** Müşterilerin kendi hesaplarını oluşturduğu kayıt penceresi */
public class KayitEkrani extends JDialog {

    private final JTextField adAlani = new JTextField(20);
    private final JTextField soyadAlani = new JTextField(20);
    private final JTextField epostaAlani = new JTextField(20);
    private final JPasswordField sifreAlani = new JPasswordField(20);
    private final JPasswordField sifreTekrarAlani = new JPasswordField(20);
    private final JTextField telefonAlani = new JTextField(20);
    private final JTextField ehliyetAlani = new JTextField(20);

    public KayitEkrani(Frame ebeveyn) {
        super(ebeveyn, "Müşteri Kaydı", true);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(14, 20, 14, 20));
        String[] etiketler = {"Ad *", "Soyad *", "E-posta *", "Şifre *", "Şifre (tekrar) *", "Telefon", "Ehliyet No *"};
        JComponent[] alanlar = {adAlani, soyadAlani, epostaAlani, sifreAlani, sifreTekrarAlani, telefonAlani, ehliyetAlani};
        GridBagConstraints k = new GridBagConstraints();
        k.insets = new Insets(5, 5, 5, 5);
        k.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < etiketler.length; i++) {
            k.gridy = i;
            k.gridx = 0; form.add(new JLabel(etiketler[i]), k);
            k.gridx = 1; form.add(alanlar[i], k);
        }
        JButton kaydetButonu = ArayuzYardimcisi.buton("Kayıt Ol", ArayuzYardimcisi.ANA_RENK);
        kaydetButonu.addActionListener(e -> kaydet());
        k.gridy = etiketler.length; k.gridx = 1; k.anchor = GridBagConstraints.EAST;
        form.add(kaydetButonu, k);
        add(form);
        pack();
        setLocationRelativeTo(ebeveyn);
    }

    private void kaydet() {
        String sifre = new String(sifreAlani.getPassword());
        if (adAlani.getText().isBlank() || soyadAlani.getText().isBlank() || epostaAlani.getText().isBlank()
                || ehliyetAlani.getText().isBlank()) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen zorunlu alanları doldurun.");
            return;
        }
        if (!epostaAlani.getText().trim().matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            ArayuzYardimcisi.hataGoster(this, "Geçerli bir e-posta adresi girin.");
            return;
        }
        if (sifre.length() < 6) {
            ArayuzYardimcisi.hataGoster(this, "Şifre en az 6 karakter olmalıdır.");
            return;
        }
        if (!sifre.equals(new String(sifreTekrarAlani.getPassword()))) {
            ArayuzYardimcisi.hataGoster(this, "Şifreler eşleşmiyor.");
            return;
        }
        Kullanici yeni = new Kullanici(0, adAlani.getText().trim(), soyadAlani.getText().trim(),
                epostaAlani.getText().trim(), telefonAlani.getText().trim(), ehliyetAlani.getText().trim(),
                Kullanici.Rol.MUSTERI);
        try {
            new KullaniciDAO().ekle(yeni, sifre);
            ArayuzYardimcisi.bilgiGoster(this, "Kayıt başarılı. Giriş yapabilirsiniz.");
            dispose();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {   // unique_violation
                ArayuzYardimcisi.hataGoster(this, "Bu e-posta adresi veya ehliyet numarası zaten kayıtlı.");
            } else {
                ArayuzYardimcisi.hataGoster(this, e);
            }
        }
    }
}
