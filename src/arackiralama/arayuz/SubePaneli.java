package arackiralama.arayuz;

import arackiralama.dao.SubeDAO;
import arackiralama.model.Sube;

import javax.swing.*;
import java.sql.SQLException;
import java.util.List;

public class SubePaneli extends TemelCrudPaneli {

    private final SubeDAO subeDAO = new SubeDAO();
    private List<Sube> subeler = List.of();

    private final JTextField subeAdiAlani = new JTextField();
    private final JTextField sehirAlani = new JTextField();
    private final JTextField adresAlani = new JTextField();
    private final JTextField telefonAlani = new JTextField();

    public SubePaneli() {
        super("Şube Bilgileri", new String[]{"ID", "Şube Adı", "Şehir", "Adres", "Telefon"});
        alanEkle("Şube Adı *", subeAdiAlani);
        alanEkle("Şehir *", sehirAlani);
        alanEkle("Adres *", adresAlani);
        alanEkle("Telefon", telefonAlani);
        tablo.getColumnModel().getColumn(0).setMaxWidth(50);
        yenile();
    }

    @Override
    public void yenile() {
        try {
            subeler = subeDAO.ara(aramaMetni());
            tabloModeli.setRowCount(0);
            for (Sube s : subeler) {
                tabloModeli.addRow(new Object[]{s.subeId(), s.subeAdi(), s.sehir(), s.adres(), s.telefon()});
            }
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    private Sube formdanOku(int subeId) {
        return new Sube(subeId, metin(subeAdiAlani), metin(sehirAlani), metin(adresAlani), metin(telefonAlani));
    }

    @Override
    protected void ekle() {
        if (bosAlanVarMi(subeAdiAlani, sehirAlani, adresAlani)) return;
        try {
            subeDAO.ekle(formdanOku(0));
            yenile();
            formuTemizle();
            ArayuzYardimcisi.bilgiGoster(this, "Şube eklendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void guncelle() {
        if (bosAlanVarMi(subeAdiAlani, sehirAlani, adresAlani)) return;
        try {
            subeDAO.guncelle(formdanOku(seciliId()));
            yenile();
            ArayuzYardimcisi.bilgiGoster(this, "Şube güncellendi.");
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this, e);
        }
    }

    @Override
    protected void sil() {
        try {
            subeDAO.sil(seciliId());
            yenile();
            formuTemizle();
        } catch (SQLException e) {
            ArayuzYardimcisi.hataGoster(this,
                    "Şube silinemedi. Bu şubeye kayıtlı araçlar olabilir.\n" + e.getMessage().split("\n")[0]);
        }
    }

    @Override
    protected void formuDoldur(int satir) {
        Sube s = subeler.get(satir);
        subeAdiAlani.setText(s.subeAdi());
        sehirAlani.setText(s.sehir());
        adresAlani.setText(s.adres());
        telefonAlani.setText(s.telefon());
    }

    @Override
    protected void formuTemizle() {
        subeAdiAlani.setText("");
        sehirAlani.setText("");
        adresAlani.setText("");
        telefonAlani.setText("");
    }
}
