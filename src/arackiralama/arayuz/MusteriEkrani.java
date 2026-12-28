package arackiralama.arayuz;

import arackiralama.dao.AracDAO;
import arackiralama.dao.KiralamaDAO;
import arackiralama.dao.SubeDAO;
import arackiralama.model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Müşteri ana penceresi: araç kiralama ve kendi kiralamalarını yönetme */
public class MusteriEkrani extends JFrame {

    private final Kullanici musteri;
    private final AracDAO aracDAO = new AracDAO();
    private final KiralamaDAO kiralamaDAO = new KiralamaDAO();
    private final SubeDAO subeDAO = new SubeDAO();

    // --- Araç Kirala sekmesi
    private final JComboBox<Object> subeFiltresi = new JComboBox<>();
    private final JTextField aramaAlani = new JTextField(18);
    private final javax.swing.Timer aramaZamanlayicisi = new javax.swing.Timer(300, e -> araclariYenile());
    private final DefaultTableModel aracModeli = saltOkunurModel(new String[]{"ID", "Plaka", "Marka", "Model",
            "Yıl", "Şube", "Yakıt", "Vites", "Taban Ücret", "Güncel Günlük Ücret"});
    private final JTable aracTablosu = new JTable(aracModeli);
    private final JSpinner baslangicSecici = ArayuzYardimcisi.tarihSecici(LocalDate.now());
    private final JSpinner bitisSecici = ArayuzYardimcisi.tarihSecici(LocalDate.now().plusDays(3));
    private final JLabel tahminiTutarEtiketi = new JLabel("Araç seçin");
    private List<Arac> gosterilenAraclar = new ArrayList<>();
    private Map<Integer, BigDecimal> guncelUcretler = Map.of();

    // --- Kiralamalarım sekmesi
    private final DefaultTableModel kiralamaModeli = saltOkunurModel(new String[]{"No", "Araç", "Plaka",
            "Şube", "Başlangıç", "Bitiş", "Teslim", "Çarpan", "Günlük Ücret", "Toplam", "Durum"});
    private final JTable kiralamaTablosu = new JTable(kiralamaModeli);
    private List<Kiralama> kiralamalarim = new ArrayList<>();

    public MusteriEkrani(Kullanici musteri) {
        super("Araç Kiralama Otomasyonu - Müşteri Paneli");
        this.musteri = musteri;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 640);
        setLocationRelativeTo(null);

        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.addTab("Araç Kirala", aracKiralaSekmesi());
        sekmeler.addTab("Kiralamalarım", kiralamalarimSekmesi());
        sekmeler.addChangeListener(e -> tumunuYenile());

        add(new UstBilgiCubugu(this, musteri, "Hoş geldiniz, " + musteri.ad()), BorderLayout.NORTH);
        add(sekmeler, BorderLayout.CENTER);
        tumunuYenile();
    }

    private static DefaultTableModel saltOkunurModel(String[] sutunlar) {
        return new DefaultTableModel(sutunlar, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    private JPanel aracKiralaSekmesi() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel ust = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ust.add(new JLabel("Şube:"));
        ust.add(subeFiltresi);
        subeFiltresi.addActionListener(e -> araclariYenile());
        ust.add(Box.createHorizontalStrut(12));
        ust.add(new JLabel("Ara (marka, model, plaka...):"));
        ust.add(aramaAlani);
        aramaZamanlayicisi.setRepeats(false);
        aramaAlani.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { aramaZamanlayicisi.restart(); }
        });

        aracTablosu.setRowHeight(24);
        aracTablosu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        aracTablosu.getColumnModel().getColumn(0).setMaxWidth(40);
        aracTablosu.getColumnModel().getColumn(9).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component bilesen = super.getTableCellRendererComponent(t, v, s, f, r, c);
                boolean dinamik = !String.valueOf(v).equals(String.valueOf(t.getValueAt(r, 8)));
                bilesen.setForeground(s ? t.getSelectionForeground() : (dinamik ? new Color(0xC62828) : Color.BLACK));
                bilesen.setFont(bilesen.getFont().deriveFont(dinamik ? Font.BOLD : Font.PLAIN));
                return bilesen;
            }
        });
        aracTablosu.getSelectionModel().addListSelectionListener(e -> tutarHesapla());
        baslangicSecici.addChangeListener(e -> tutarHesapla());
        bitisSecici.addChangeListener(e -> tutarHesapla());

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        alt.setBorder(new TitledBorder("Kiralama Bilgileri  (kırmızı fiyat: şube doluluğu %75'i aştığı için dinamik fiyat)"));
        alt.add(new JLabel("Alış tarihi:"));
        alt.add(baslangicSecici);
        alt.add(new JLabel("İade tarihi:"));
        alt.add(bitisSecici);
        tahminiTutarEtiketi.setFont(tahminiTutarEtiketi.getFont().deriveFont(Font.BOLD, 13f));
        alt.add(Box.createHorizontalStrut(20));
        alt.add(tahminiTutarEtiketi);
        JButton kiralaButonu = ArayuzYardimcisi.buton("Kirala", new Color(0x2E7D32));
        kiralaButonu.addActionListener(e -> kirala());
        alt.add(Box.createHorizontalStrut(20));
        alt.add(kiralaButonu);

        panel.add(ust, BorderLayout.NORTH);
        panel.add(new JScrollPane(aracTablosu), BorderLayout.CENTER);
        panel.add(alt, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel kiralamalarimSekmesi() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));
        kiralamaTablosu.setRowHeight(24);
        kiralamaTablosu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        kiralamaTablosu.getColumnModel().getColumn(0).setMaxWidth(40);
        kiralamaTablosu.setDefaultRenderer(Object.class, new ArayuzYardimcisi.DurumRenklendirici(10));

        JButton teslimButonu = ArayuzYardimcisi.buton("Aracı Teslim Et", new Color(0x6A1B9A));
        JButton iptalButonu = ArayuzYardimcisi.buton("Kiralamayı İptal Et", new Color(0xEF6C00));
        JButton yenileButonu = new JButton("Yenile");
        teslimButonu.addActionListener(e -> teslimEt());
        iptalButonu.addActionListener(e -> iptalEt());
        yenileButonu.addActionListener(e -> kiralamalariYenile());

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        alt.add(yenileButonu);
        alt.add(iptalButonu);
        alt.add(teslimButonu);

        panel.add(new JScrollPane(kiralamaTablosu), BorderLayout.CENTER);
        panel.add(alt, BorderLayout.SOUTH);
        return panel;
    }

    private void tumunuYenile() {
        try {
            Object secili = subeFiltresi.getSelectedItem();
            subeFiltresi.removeAllItems();
            subeFiltresi.addItem("Tüm Şubeler");
            for (Sube s : subeDAO.tumunuGetir()) subeFiltresi.addItem(s);
            if (secili != null) subeFiltresi.setSelectedItem(secili);
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
        araclariYenile();
        kiralamalariYenile();
    }

    private void araclariYenile() {
        try {
            Object filtre = subeFiltresi.getSelectedItem();
            guncelUcretler = aracDAO.guncelUcretleriGetir();
            gosterilenAraclar = new ArrayList<>();
            aracModeli.setRowCount(0);
            for (Arac a : aracDAO.musaitAraclariAra(aramaAlani.getText())) {
                if (filtre instanceof Sube s && s.subeId() != a.subeId()) continue;
                gosterilenAraclar.add(a);
                aracModeli.addRow(new Object[]{a.aracId(), a.plaka(), a.marka(), a.model(), a.modelYili(),
                        a.subeAdi(), a.yakitTuru(), a.vitesTuru(), ArayuzYardimcisi.para(a.gunlukUcret()),
                        ArayuzYardimcisi.para(guncelUcretler.getOrDefault(a.aracId(), a.gunlukUcret()))});
            }
            tutarHesapla();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private Arac seciliArac() {
        int satir = aracTablosu.getSelectedRow();
        return satir < 0 ? null : gosterilenAraclar.get(aracTablosu.convertRowIndexToModel(satir));
    }

    private void tutarHesapla() {
        Arac arac = seciliArac();
        if (arac == null) {
            tahminiTutarEtiketi.setText("Araç seçin");
            return;
        }
        long gun = Math.max(1, ChronoUnit.DAYS.between(ArayuzYardimcisi.seciliTarih(baslangicSecici),
                ArayuzYardimcisi.seciliTarih(bitisSecici)));
        BigDecimal gunluk = guncelUcretler.getOrDefault(arac.aracId(), arac.gunlukUcret());
        tahminiTutarEtiketi.setText(gun + " gün × " + ArayuzYardimcisi.para(gunluk) + " = "
                + ArayuzYardimcisi.para(gunluk.multiply(BigDecimal.valueOf(gun))));
    }

    private void kirala() {
        Arac arac = seciliArac();
        if (arac == null) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen kiralamak istediğiniz aracı seçin.");
            return;
        }
        LocalDate baslangic = ArayuzYardimcisi.seciliTarih(baslangicSecici);
        if (baslangic.isBefore(LocalDate.now())) {
            ArayuzYardimcisi.hataGoster(this, "Alış tarihi bugünden önce olamaz.");
            return;
        }
        try {
            KiralamaSonucu sonuc = kiralamaDAO.kiralamaOlustur(musteri.kullaniciId(), arac.aracId(),
                    baslangic, ArayuzYardimcisi.seciliTarih(bitisSecici));
            String mesaj = arac.marka() + " " + arac.model() + " (" + arac.plaka() + ") kiralandı.\n"
                    + "Kiralama No: " + sonuc.kiralamaId() + "\nGünlük ücret: " + ArayuzYardimcisi.para(sonuc.gunlukUcret());
            if (sonuc.dinamikFiyatUygulandi()) {
                mesaj += "\n\nBilgi: Şube doluluk oranı %75'in üzerinde olduğu için x"
                        + sonuc.talepCarpani() + " talep çarpanı uygulanmıştır.";
            }
            ArayuzYardimcisi.bilgiGoster(this, mesaj);
            tumunuYenile();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
            araclariYenile();
        }
    }

    private void kiralamalariYenile() {
        try {
            kiralamalarim = kiralamaDAO.kullaniciKiralamalariniGetir(musteri.kullaniciId());
            kiralamaModeli.setRowCount(0);
            for (Kiralama k : kiralamalarim) {
                kiralamaModeli.addRow(new Object[]{k.kiralamaId(), k.arac(), k.plaka(), k.subeAdi(),
                        ArayuzYardimcisi.tarih(k.baslangicTarihi()), ArayuzYardimcisi.tarih(k.bitisTarihi()),
                        ArayuzYardimcisi.tarih(k.teslimTarihi()), "x" + k.talepCarpani(),
                        ArayuzYardimcisi.para(k.uygulananGunlukUcret()), ArayuzYardimcisi.para(k.toplamUcret()),
                        k.durum()});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private Kiralama seciliKiralama() {
        int satir = kiralamaTablosu.getSelectedRow();
        return satir < 0 ? null : kiralamalarim.get(kiralamaTablosu.convertRowIndexToModel(satir));
    }

    private void teslimEt() {
        Kiralama k = seciliKiralama();
        if (k == null || !"AKTIF".equals(k.durum())) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen AKTİF bir kiralama seçin.");
            return;
        }
        String girdi = JOptionPane.showInputDialog(this,
                "Aracın güncel kilometresini girin\n(alışta: " + k.baslangicKm() + " km):",
                "Araç Teslimi", JOptionPane.QUESTION_MESSAGE);
        if (girdi == null || girdi.isBlank()) return;
        try {
            kiralamaDAO.kiralamaTamamla(k.kiralamaId(), Integer.parseInt(girdi.trim()));
            ArayuzYardimcisi.bilgiGoster(this, "Teşekkürler! Aracınız teslim alındı.");
            tumunuYenile();
        } catch (NumberFormatException e) {
            ArayuzYardimcisi.hataGoster(this, "Kilometre sayısal olmalıdır.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private void iptalEt() {
        Kiralama k = seciliKiralama();
        if (k == null || !"AKTIF".equals(k.durum())) {
            ArayuzYardimcisi.hataGoster(this, "Lütfen AKTİF bir kiralama seçin.");
            return;
        }
        if (!ArayuzYardimcisi.onayAl(this, k.kiralamaId() + " numaralı kiralama iptal edilsin mi?")) return;
        try {
            kiralamaDAO.kiralamaIptal(k.kiralamaId());
            tumunuYenile();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }
}
