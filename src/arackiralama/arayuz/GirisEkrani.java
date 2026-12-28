package arackiralama.arayuz;

import arackiralama.dao.KullaniciDAO;
import arackiralama.model.Kullanici;
import arackiralama.veritabani.VeritabaniBaglantisi;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

public class GirisEkrani extends JFrame {

    private final JTextField epostaAlani = new JTextField(22);
    private final JPasswordField sifreAlani = new JPasswordField(22);
    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    public GirisEkrani() {
        super("Araç Kiralama Otomasyonu - Giriş");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel baslik = new JPanel();
        baslik.setBackground(ArayuzYardimcisi.ANA_RENK);
        JLabel baslikEtiketi = new JLabel("ARAÇ KİRALAMA OTOMASYONU");
        baslikEtiketi.setForeground(Color.WHITE);
        baslikEtiketi.setFont(baslikEtiketi.getFont().deriveFont(Font.BOLD, 18f));
        baslik.setBorder(new EmptyBorder(18, 10, 18, 10));
        baslik.add(baslikEtiketi);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(20, 30, 10, 30));
        GridBagConstraints k = new GridBagConstraints();
        k.insets = new Insets(6, 6, 6, 6);
        k.anchor = GridBagConstraints.WEST;
        k.gridx = 0; k.gridy = 0; form.add(new JLabel("E-posta:"), k);
        k.gridx = 1; form.add(epostaAlani, k);
        k.gridx = 0; k.gridy = 1; form.add(new JLabel("Şifre:"), k);
        k.gridx = 1; form.add(sifreAlani, k);

        JButton girisButonu = ArayuzYardimcisi.buton("Giriş Yap", ArayuzYardimcisi.ANA_RENK);
        JButton kayitButonu = new JButton("Müşteri Kaydı Oluştur");
        JPanel butonlar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        butonlar.add(kayitButonu);
        butonlar.add(girisButonu);
        k.gridx = 0; k.gridy = 2; k.gridwidth = 2; k.anchor = GridBagConstraints.CENTER;
        k.insets = new Insets(16, 6, 6, 6);
        form.add(butonlar, k);

        girisButonu.addActionListener(e -> girisYap());
        sifreAlani.addActionListener(e -> girisYap());
        kayitButonu.addActionListener(e -> new KayitEkrani(this).setVisible(true));
        getRootPane().setDefaultButton(girisButonu);

        add(baslik, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void girisYap() {
        String eposta = epostaAlani.getText().trim();
        String sifre = new String(sifreAlani.getPassword());
        if (eposta.isEmpty() || sifre.isEmpty()) {
            ArayuzYardimcisi.hataGoster(this, "E-posta ve şifre giriniz.");
            return;
        }
        try {
            Kullanici kullanici = kullaniciDAO.girisYap(eposta, sifre);
            if (kullanici == null) {
                ArayuzYardimcisi.hataGoster(this, "E-posta veya şifre hatalı.");
                return;
            }
            // Rol kontrolü: yönetici ve personel yönetim penceresine, müşteri kendi paneline yönlendirilir
            JFrame anaPencere = (kullanici.yoneticiMi() || kullanici.personelMi())
                    ? new YoneticiEkrani(kullanici)
                    : new MusteriEkrani(kullanici);
            anaPencere.setVisible(true);
            dispose();
        } catch (SQLException e) {
            boolean baglantiHatasi = e.getSQLState() == null || e.getSQLState().startsWith("08");
            ArayuzYardimcisi.hataGoster(this, (baglantiHatasi
                    ? "Veritabanına bağlanılamadı. PostgreSQL çalışıyor mu ve veritabani.properties doğru mu?\n"
                    : "Veritabanı hatası (SQL betiklerinin çalıştırıldığından emin olun):\n")
                    + VeritabaniBaglantisi.hataMesaji(e));
        }
    }
}
