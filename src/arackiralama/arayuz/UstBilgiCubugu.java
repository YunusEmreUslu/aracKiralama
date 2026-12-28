package arackiralama.arayuz;

import arackiralama.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Ana pencerelerin üstündeki başlık ve çıkış butonu */
public class UstBilgiCubugu extends JPanel {

    public UstBilgiCubugu(JFrame pencere, Kullanici kullanici, String baslik) {
        super(new BorderLayout());
        setBackground(ArayuzYardimcisi.ANA_RENK);
        setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel baslikEtiketi = new JLabel(baslik);
        baslikEtiketi.setForeground(Color.WHITE);
        baslikEtiketi.setFont(baslikEtiketi.getFont().deriveFont(Font.BOLD, 16f));

        JLabel kullaniciEtiketi = new JLabel(kullanici.adSoyad() + " (" + kullanici.rol().goruntuAdi() + ")   ");
        kullaniciEtiketi.setForeground(Color.WHITE);
        JButton cikisButonu = new JButton("Çıkış");
        cikisButonu.addActionListener(e -> {
            pencere.dispose();
            new GirisEkrani().setVisible(true);
        });

        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        sag.setOpaque(false);
        sag.add(kullaniciEtiketi);
        sag.add(cikisButonu);

        add(baslikEtiketi, BorderLayout.WEST);
        add(sag, BorderLayout.EAST);
    }
}
