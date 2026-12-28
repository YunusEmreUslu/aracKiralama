package arackiralama;

import arackiralama.arayuz.GirisEkrani;

import javax.swing.*;

/** Uygulamanın giriş noktası */
public class Main {

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo tema : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(tema.getName())) {
                    UIManager.setLookAndFeel(tema.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // Varsayılan görünüm kullanılır
        }
        SwingUtilities.invokeLater(() -> new GirisEkrani().setVisible(true));
    }
}
