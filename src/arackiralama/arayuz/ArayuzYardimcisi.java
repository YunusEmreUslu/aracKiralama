package arackiralama.arayuz;

import arackiralama.veritabani.VeritabaniBaglantisi;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;

/** Arayüz sınıflarının ortak kullandığı yardımcı metotlar ve sabitler */
public final class ArayuzYardimcisi {

    public static final Locale TURKCE = Locale.forLanguageTag("tr-TR");
    public static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter TARIH_SAAT_BICIMI = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static final Color ANA_RENK = new Color(0x1F4E79);
    public static final Color MUSAIT_RENK = new Color(0xE2F0D9);
    public static final Color KIRADA_RENK = new Color(0xDDEBF7);
    public static final Color BAKIM_RENK = new Color(0xF8CBAD);

    private ArayuzYardimcisi() {
    }

    public static void hataGoster(Component ebeveyn, String mesaj) {
        JOptionPane.showMessageDialog(ebeveyn, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }

    public static void hataGoster(Component ebeveyn, SQLException e) {
        hataGoster(ebeveyn, VeritabaniBaglantisi.hataMesaji(e));
    }

    public static void bilgiGoster(Component ebeveyn, String mesaj) {
        JOptionPane.showMessageDialog(ebeveyn, mesaj, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean onayAl(Component ebeveyn, String mesaj) {
        return JOptionPane.showConfirmDialog(ebeveyn, mesaj, "Onay",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static String para(BigDecimal tutar) {
        if (tutar == null) {
            return "";
        }
        NumberFormat bicim = NumberFormat.getNumberInstance(TURKCE);
        bicim.setMinimumFractionDigits(2);
        bicim.setMaximumFractionDigits(2);
        return bicim.format(tutar) + " ₺";
    }

    public static String tarih(LocalDate tarih) {
        return tarih == null ? "" : tarih.format(TARIH_BICIMI);
    }

    /** Tarih seçimi için JSpinner oluşturur */
    public static JSpinner tarihSecici(LocalDate baslangicDegeri) {
        Date deger = Date.from(baslangicDegeri.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner secici = new JSpinner(new SpinnerDateModel(deger, null, null, java.util.Calendar.DAY_OF_MONTH));
        secici.setEditor(new JSpinner.DateEditor(secici, "dd.MM.yyyy"));
        return secici;
    }

    public static LocalDate seciliTarih(JSpinner secici) {
        Date deger = (Date) secici.getValue();
        return deger.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void tarihAyarla(JSpinner secici, LocalDate tarih) {
        secici.setValue(Date.from(tarih.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    /** Form içindeki açıklama notları için sarmalanan italik etiket */
    public static JLabel notEtiketi(String metin) {
        return new JLabel("<html><div style='width:165px'><i>" + metin + "</i></div></html>");
    }

    /** Tablo sütunlarının tercih edilen genişliklerini ayarlar */
    public static void sutunGenislikleri(JTable tablo, int... genislikler) {
        for (int i = 0; i < genislikler.length && i < tablo.getColumnCount(); i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
    }

    public static JButton buton(String metin, Color renk) {
        JButton buton = new JButton(metin);
        buton.setFocusPainted(false);
        if (renk != null) {
            buton.setBackground(renk);
            buton.setForeground(Color.WHITE);
        }
        return buton;
    }

    /** Durum sütununa göre satırları renklendiren hücre çizici */
    public static class DurumRenklendirici extends DefaultTableCellRenderer {
        private final int durumSutunu;

        public DurumRenklendirici(int durumSutunu) {
            this.durumSutunu = durumSutunu;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili,
                                                       boolean odakli, int satir, int sutun) {
            Component bilesen = super.getTableCellRendererComponent(tablo, deger, secili, odakli, satir, sutun);
            if (!secili) {
                Object durum = tablo.getValueAt(satir, durumSutunu);
                String d = durum == null ? "" : durum.toString();
                switch (d) {
                    case "MUSAIT", "TAMAMLANDI" -> bilesen.setBackground(MUSAIT_RENK);
                    case "KIRADA", "AKTIF" -> bilesen.setBackground(KIRADA_RENK);
                    case "BAKIM_GEREKLI", "BEKLIYOR" -> bilesen.setBackground(BAKIM_RENK);
                    default -> bilesen.setBackground(Color.WHITE);
                }
            }
            return bilesen;
        }
    }
}
