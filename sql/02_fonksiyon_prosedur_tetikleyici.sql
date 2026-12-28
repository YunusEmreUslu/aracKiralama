-- =====================================================================
--  FONKSİYONLAR, SAKLI YORDAMLAR (STORED PROCEDURE), TETİKLEYİCİLER
-- =====================================================================

-- Dinamik fiyatlandırma sabitleri
--   Doluluk eşiği      : %75
--   Çarpan formülü     : 1.20 + (doluluk - 0.75) * 1.2  ->  %75 üstünde 1.20 .. 1.50
--                        (%75 ve altı: 1.00, yani taban ücret)
--   Bakım aralığı      : 10.000 km

-- ---------------------------------------------------------------------
-- FONKSİYON: Arama için metni normalleştirir (Türkçe büyük/küçük harf duyarsız)
--   'İSTANBUL', 'istanbul' ve 'Istanbul' aynı sonucu verir.
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_arama_metni(p_metin TEXT)
RETURNS TEXT
LANGUAGE sql IMMUTABLE AS $$
    SELECT LOWER(TRANSLATE(COALESCE(p_metin, ''), 'İIıŞÇĞÖÜ', 'iiişçğöü'));
$$;

-- ---------------------------------------------------------------------
-- FONKSİYON: Bir şubenin anlık doluluk oranı (kiradaki araç / toplam araç)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_sube_doluluk_orani(p_sube_id INT)
RETURNS NUMERIC
LANGUAGE plpgsql STABLE AS $$
DECLARE
    v_toplam  INT;
    v_kirada  INT;
BEGIN
    SELECT COUNT(*),
           COUNT(*) FILTER (WHERE durum = 'KIRADA')
      INTO v_toplam, v_kirada
      FROM araclar
     WHERE sube_id = p_sube_id;

    IF v_toplam = 0 THEN
        RETURN 0;
    END IF;
    RETURN ROUND(v_kirada::NUMERIC / v_toplam, 4);
END;
$$;

-- ---------------------------------------------------------------------
-- FONKSİYON: Doluluk oranına göre talep çarpanı
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_talep_carpani(p_doluluk NUMERIC)
RETURNS NUMERIC
LANGUAGE plpgsql IMMUTABLE AS $$
BEGIN
    IF p_doluluk > 0.75 THEN
        RETURN LEAST(1.50, ROUND(1.20 + (p_doluluk - 0.75) * 1.2, 2));
    END IF;
    RETURN 1.00;
END;
$$;

-- ---------------------------------------------------------------------
-- FONKSİYON: Arayüzde fiyat önizlemesi için aracın güncel günlük ücreti
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_guncel_gunluk_ucret(p_arac_id INT)
RETURNS NUMERIC
LANGUAGE plpgsql STABLE AS $$
DECLARE
    v_ucret   NUMERIC;
    v_sube_id INT;
BEGIN
    SELECT gunluk_ucret, sube_id INTO v_ucret, v_sube_id
      FROM araclar WHERE arac_id = p_arac_id;
    RETURN ROUND(v_ucret * fn_talep_carpani(fn_sube_doluluk_orani(v_sube_id)), 2);
END;
$$;

-- ---------------------------------------------------------------------
-- SAKLI YORDAM: Yeni kiralama oluşturur ve dinamik fiyatı uygular
--   Şubenin doluluk oranı %75'i aşıyorsa taban ücret talep çarpanı
--   ile çarpılarak kiralamaya yazılır (surge pricing).
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_kiralama_olustur(
    IN    p_kullanici_id      INT,
    IN    p_arac_id           INT,
    IN    p_baslangic_tarihi  DATE,
    IN    p_bitis_tarihi      DATE,
    INOUT p_kiralama_id       INT     DEFAULT NULL,
    INOUT p_talep_carpani     NUMERIC DEFAULT NULL,
    INOUT p_gunluk_ucret      NUMERIC DEFAULT NULL
)
LANGUAGE plpgsql AS $$
DECLARE
    v_arac      araclar%ROWTYPE;
    v_doluluk   NUMERIC;
BEGIN
    IF p_bitis_tarihi < p_baslangic_tarihi THEN
        RAISE EXCEPTION 'Bitiş tarihi başlangıç tarihinden önce olamaz.';
    END IF;

    -- Aracı kilitle (eşzamanlı iki kiralamayı engellemek için)
    SELECT * INTO v_arac FROM araclar WHERE arac_id = p_arac_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Araç bulunamadı (id=%).', p_arac_id;
    END IF;

    IF v_arac.durum = 'BAKIM_GEREKLI' THEN
        RAISE EXCEPTION 'Araç % bakım gerektiriyor; kiralamaya kapalıdır.', v_arac.plaka;
    ELSIF v_arac.durum <> 'MUSAIT' THEN
        RAISE EXCEPTION 'Araç % şu anda müsait değil (durum: %).', v_arac.plaka, v_arac.durum;
    END IF;

    -- Dinamik fiyatlandırma
    v_doluluk       := fn_sube_doluluk_orani(v_arac.sube_id);
    p_talep_carpani := fn_talep_carpani(v_doluluk);
    p_gunluk_ucret  := ROUND(v_arac.gunluk_ucret * p_talep_carpani, 2);

    INSERT INTO kiralamalar (kullanici_id, arac_id, baslangic_tarihi, bitis_tarihi,
                             baslangic_km, talep_carpani, uygulanan_gunluk_ucret)
    VALUES (p_kullanici_id, p_arac_id, p_baslangic_tarihi, p_bitis_tarihi,
            v_arac.kilometre, p_talep_carpani, p_gunluk_ucret)
    RETURNING kiralama_id INTO p_kiralama_id;

    UPDATE araclar SET durum = 'KIRADA' WHERE arac_id = p_arac_id;
END;
$$;

-- ---------------------------------------------------------------------
-- SAKLI YORDAM: Kiralamayı tamamlar (araç teslimi)
--   Aracın kilometresi güncellenir -> trg_kilometre_bakim_kontrol tetiklenir.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_kiralama_tamamla(
    IN p_kiralama_id INT,
    IN p_bitis_km    INT
)
LANGUAGE plpgsql AS $$
DECLARE
    v_kiralama kiralamalar%ROWTYPE;
BEGIN
    SELECT * INTO v_kiralama FROM kiralamalar
     WHERE kiralama_id = p_kiralama_id FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Kiralama bulunamadı (id=%).', p_kiralama_id;
    END IF;
    IF v_kiralama.durum <> 'AKTIF' THEN
        RAISE EXCEPTION 'Yalnızca AKTİF kiralamalar tamamlanabilir.';
    END IF;
    IF CURRENT_DATE < v_kiralama.baslangic_tarihi THEN
        RAISE EXCEPTION 'Kiralama henüz başlamadı (başlangıç: %). Teslim yerine iptal edin.',
                        TO_CHAR(v_kiralama.baslangic_tarihi, 'DD.MM.YYYY');
    END IF;
    IF p_bitis_km < (SELECT kilometre FROM araclar WHERE arac_id = v_kiralama.arac_id) THEN
        RAISE EXCEPTION 'Teslim kilometresi (%) aracın kayıtlı kilometresinden küçük olamaz.', p_bitis_km;
    END IF;
    IF p_bitis_km < v_kiralama.baslangic_km THEN
        RAISE EXCEPTION 'Teslim kilometresi (%) başlangıç kilometresinden (%) küçük olamaz.',
                        p_bitis_km, v_kiralama.baslangic_km;
    END IF;

    UPDATE kiralamalar
       SET bitis_km      = p_bitis_km,
           teslim_tarihi = CURRENT_DATE,
           durum         = 'TAMAMLANDI'
     WHERE kiralama_id = p_kiralama_id;

    -- Önce MUSAIT yapılır; eşik aşıldıysa tetikleyici BAKIM_GEREKLI'ye çevirir.
    UPDATE araclar
       SET kilometre = p_bitis_km,
           durum     = 'MUSAIT'
     WHERE arac_id = v_kiralama.arac_id;
END;
$$;

-- ---------------------------------------------------------------------
-- SAKLI YORDAM: Kiralamayı iptal eder
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_kiralama_iptal(IN p_kiralama_id INT)
LANGUAGE plpgsql AS $$
DECLARE
    v_arac_id INT;
BEGIN
    UPDATE kiralamalar SET durum = 'IPTAL'
     WHERE kiralama_id = p_kiralama_id AND durum = 'AKTIF'
    RETURNING arac_id INTO v_arac_id;

    IF v_arac_id IS NULL THEN
        RAISE EXCEPTION 'Yalnızca AKTİF kiralamalar iptal edilebilir.';
    END IF;

    UPDATE araclar SET durum = 'MUSAIT'
     WHERE arac_id = v_arac_id AND durum = 'KIRADA';
END;
$$;

-- ---------------------------------------------------------------------
-- SAKLI YORDAM: Bakımı tamamlar, aracı yeniden kiralamaya açar
--   Araç kirada iken (elle açılmış bir bakım kaydı) durum değiştirilmez;
--   yalnızca BAKIM_GEREKLI durumundaki araç MUSAIT yapılır.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_bakim_tamamla(
    IN p_bakim_id INT,
    IN p_maliyet  NUMERIC
)
LANGUAGE plpgsql AS $$
DECLARE
    v_arac_id INT;
BEGIN
    UPDATE bakim_kayitlari
       SET durum = 'TAMAMLANDI',
           tamamlanma_tarihi = CURRENT_TIMESTAMP,
           maliyet = p_maliyet
     WHERE bakim_id = p_bakim_id AND durum = 'BEKLIYOR'
    RETURNING arac_id INTO v_arac_id;

    IF v_arac_id IS NULL THEN
        RAISE EXCEPTION 'Bekleyen bakım kaydı bulunamadı (id=%).', p_bakim_id;
    END IF;

    UPDATE araclar
       SET son_bakim_km = kilometre,
           durum        = CASE WHEN durum = 'BAKIM_GEREKLI' THEN 'MUSAIT' ELSE durum END
     WHERE arac_id = v_arac_id;
END;
$$;

-- ---------------------------------------------------------------------
-- TETİKLEYİCİ FONKSİYONU: Kilometre güncellendiğinde bakım kontrolü
--   Son bakımdan bu yana 10.000 km aşıldıysa:
--     * araç durumu  -> 'BAKIM_GEREKLI' (yeni kiralamalara kilitlenir)
--     * bakim_kayitlari tablosuna otomatik kayıt eklenir
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_kilometre_bakim_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql AS $$
DECLARE
    v_bakim_araligi CONSTANT INT := 10000;
    v_fark INT;
BEGIN
    v_fark := NEW.kilometre - NEW.son_bakim_km;

    IF v_fark > v_bakim_araligi AND NEW.durum <> 'KIRADA' THEN
        NEW.durum := 'BAKIM_GEREKLI';

        -- Aynı araç için bekleyen bir kayıt yoksa yeni kayıt aç
        IF NOT EXISTS (SELECT 1 FROM bakim_kayitlari
                        WHERE arac_id = NEW.arac_id AND durum = 'BEKLIYOR') THEN
            INSERT INTO bakim_kayitlari (arac_id, kayit_km, aciklama)
            VALUES (NEW.arac_id, NEW.kilometre,
                    FORMAT('Otomatik kayıt: son bakımdan bu yana %s km yol yapıldı (sınır %s km).',
                           v_fark, v_bakim_araligi));
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_kilometre_bakim_kontrol ON araclar;
CREATE TRIGGER trg_kilometre_bakim_kontrol
    BEFORE UPDATE OF kilometre ON araclar
    FOR EACH ROW
    WHEN (NEW.kilometre IS DISTINCT FROM OLD.kilometre)
    EXECUTE FUNCTION trg_fn_kilometre_bakim_kontrol();

-- ---------------------------------------------------------------------
-- TETİKLEYİCİ: Bakım gerektiren araca doğrudan kiralama eklenmesini engeller
--   (Saklı yordam dışından yapılan INSERT'lere karşı ikinci güvenlik katmanı)
-- ---------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_fn_kiralama_kilit_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM araclar
                WHERE arac_id = NEW.arac_id AND durum = 'BAKIM_GEREKLI') THEN
        RAISE EXCEPTION 'Bakım gerektiren araç kiralanamaz (arac_id=%).', NEW.arac_id;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_kiralama_kilit_kontrol ON kiralamalar;
CREATE TRIGGER trg_kiralama_kilit_kontrol
    BEFORE INSERT ON kiralamalar
    FOR EACH ROW
    EXECUTE FUNCTION trg_fn_kiralama_kilit_kontrol();

-- ---------------------------------------------------------------------
-- GÖRÜNÜMLER (VIEW)
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_sube_doluluk AS
SELECT s.sube_id,
       s.sube_adi,
       s.sehir,
       COUNT(a.arac_id)                                   AS toplam_arac,
       COUNT(a.arac_id) FILTER (WHERE a.durum = 'KIRADA') AS kiradaki_arac,
       fn_sube_doluluk_orani(s.sube_id)                   AS doluluk_orani,
       fn_talep_carpani(fn_sube_doluluk_orani(s.sube_id)) AS talep_carpani
  FROM subeler s
  LEFT JOIN araclar a ON a.sube_id = s.sube_id
 GROUP BY s.sube_id, s.sube_adi, s.sehir;

CREATE OR REPLACE VIEW v_kiralama_detay AS
SELECT k.kiralama_id,
       k.kullanici_id,
       u.ad || ' ' || u.soyad                          AS musteri,
       k.arac_id,
       a.plaka,
       a.marka || ' ' || a.model                       AS arac,
       s.sube_adi,
       k.baslangic_tarihi,
       k.bitis_tarihi,
       k.teslim_tarihi,
       k.baslangic_km,
       k.bitis_km,
       k.talep_carpani,
       k.uygulanan_gunluk_ucret,
       GREATEST(1, (COALESCE(k.teslim_tarihi, k.bitis_tarihi) - k.baslangic_tarihi)) AS gun_sayisi,
       GREATEST(1, (COALESCE(k.teslim_tarihi, k.bitis_tarihi) - k.baslangic_tarihi))
           * k.uygulanan_gunluk_ucret                  AS toplam_ucret,
       k.durum
  FROM kiralamalar k
  JOIN kullanicilar u ON u.kullanici_id = k.kullanici_id
  JOIN araclar      a ON a.arac_id      = k.arac_id
  JOIN subeler      s ON s.sube_id      = a.sube_id;
