-- =====================================================================
--  ARAÇ KİRALAMA OTOMASYONU - VERİTABANI ŞEMASI (PostgreSQL)
--  Tablolar 3NF kurallarına göre tasarlanmıştır.
-- =====================================================================

DROP VIEW  IF EXISTS v_kiralama_detay CASCADE;
DROP VIEW  IF EXISTS v_sube_doluluk   CASCADE;
DROP TABLE IF EXISTS bakim_kayitlari  CASCADE;
DROP TABLE IF EXISTS kiralamalar      CASCADE;
DROP TABLE IF EXISTS araclar          CASCADE;
DROP TABLE IF EXISTS kullanicilar     CASCADE;
DROP TABLE IF EXISTS subeler          CASCADE;

-- ---------------------------------------------------------------------
-- 1) ŞUBELER
-- ---------------------------------------------------------------------
CREATE TABLE subeler (
    sube_id     SERIAL       PRIMARY KEY,
    sube_adi    VARCHAR(100) NOT NULL UNIQUE,
    sehir       VARCHAR(50)  NOT NULL,
    adres       VARCHAR(255) NOT NULL,
    telefon     VARCHAR(20)
);

-- ---------------------------------------------------------------------
-- 2) KULLANICILAR
--    rol: YONETICI = tam yetkili yönetici (Admin)
--         PERSONEL = şube personeli (kiralama, araç ve bakım işlemleri)
--         MUSTERI  = müşteri (araç kiralama, kendi kiralamaları)
-- ---------------------------------------------------------------------
CREATE TABLE kullanicilar (
    kullanici_id  SERIAL       PRIMARY KEY,
    ad            VARCHAR(50)  NOT NULL,
    soyad         VARCHAR(50)  NOT NULL,
    eposta        VARCHAR(100) NOT NULL UNIQUE,
    sifre_ozeti   CHAR(64)     NOT NULL,              -- SHA-256 (hex)
    telefon       VARCHAR(20),
    ehliyet_no    VARCHAR(30)  UNIQUE,                -- yalnızca müşteriler için
    rol           VARCHAR(10)  NOT NULL DEFAULT 'MUSTERI'
                  CHECK (rol IN ('YONETICI', 'PERSONEL', 'MUSTERI')),
    kayit_tarihi  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- 3) ARAÇLAR
-- ---------------------------------------------------------------------
CREATE TABLE araclar (
    arac_id        SERIAL        PRIMARY KEY,
    sube_id        INT           NOT NULL REFERENCES subeler(sube_id)
                                 ON UPDATE CASCADE ON DELETE RESTRICT,
    plaka          VARCHAR(15)   NOT NULL UNIQUE,
    marka          VARCHAR(50)   NOT NULL,
    model          VARCHAR(50)   NOT NULL,
    model_yili     SMALLINT      NOT NULL CHECK (model_yili BETWEEN 1990 AND 2100),
    yakit_turu     VARCHAR(10)   NOT NULL
                   CHECK (yakit_turu IN ('BENZIN', 'DIZEL', 'HIBRIT', 'ELEKTRIK')),
    vites_turu     VARCHAR(10)   NOT NULL CHECK (vites_turu IN ('MANUEL', 'OTOMATIK')),
    gunluk_ucret   NUMERIC(10,2) NOT NULL CHECK (gunluk_ucret > 0),   -- taban ücret
    kilometre      INT           NOT NULL DEFAULT 0 CHECK (kilometre >= 0),
    son_bakim_km   INT           NOT NULL DEFAULT 0 CHECK (son_bakim_km >= 0),
    durum          VARCHAR(15)   NOT NULL DEFAULT 'MUSAIT'
                   CHECK (durum IN ('MUSAIT', 'KIRADA', 'BAKIM_GEREKLI')),
    CHECK (son_bakim_km <= kilometre)
);

-- ---------------------------------------------------------------------
-- 4) KİRALAMALAR
--    uygulanan_gunluk_ucret ve talep_carpani, kiralama anındaki fiyatın
--    tarihsel kaydıdır (aracın taban ücreti sonradan değişebilir).
--    Toplam ücret türetilmiş bir değer olduğu için saklanmaz;
--    v_kiralama_detay görünümünde hesaplanır (3NF).
-- ---------------------------------------------------------------------
CREATE TABLE kiralamalar (
    kiralama_id             SERIAL        PRIMARY KEY,
    kullanici_id            INT           NOT NULL REFERENCES kullanicilar(kullanici_id)
                                          ON DELETE RESTRICT,
    arac_id                 INT           NOT NULL REFERENCES araclar(arac_id)
                                          ON DELETE RESTRICT,
    baslangic_tarihi        DATE          NOT NULL,
    bitis_tarihi            DATE          NOT NULL,
    teslim_tarihi           DATE,
    baslangic_km            INT           NOT NULL CHECK (baslangic_km >= 0),
    bitis_km                INT,
    talep_carpani           NUMERIC(4,2)  NOT NULL DEFAULT 1.00 CHECK (talep_carpani >= 1),
    uygulanan_gunluk_ucret  NUMERIC(10,2) NOT NULL CHECK (uygulanan_gunluk_ucret > 0),
    durum                   VARCHAR(12)   NOT NULL DEFAULT 'AKTIF'
                            CHECK (durum IN ('AKTIF', 'TAMAMLANDI', 'IPTAL')),
    olusturma_tarihi        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (bitis_tarihi >= baslangic_tarihi),
    CHECK (bitis_km IS NULL OR bitis_km >= baslangic_km)
);

-- ---------------------------------------------------------------------
-- 5) BAKIM KAYITLARI
-- ---------------------------------------------------------------------
CREATE TABLE bakim_kayitlari (
    bakim_id            SERIAL        PRIMARY KEY,
    arac_id             INT           NOT NULL REFERENCES araclar(arac_id)
                                      ON DELETE CASCADE,
    kayit_tarihi        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    kayit_km            INT           NOT NULL,
    aciklama            VARCHAR(255)  NOT NULL,
    durum               VARCHAR(12)   NOT NULL DEFAULT 'BEKLIYOR'
                        CHECK (durum IN ('BEKLIYOR', 'TAMAMLANDI')),
    tamamlanma_tarihi   TIMESTAMP,
    maliyet             NUMERIC(10,2) CHECK (maliyet IS NULL OR maliyet >= 0)
);

CREATE INDEX idx_araclar_sube       ON araclar(sube_id);
CREATE INDEX idx_araclar_durum      ON araclar(durum);
CREATE INDEX idx_kiralamalar_arac   ON kiralamalar(arac_id);
CREATE INDEX idx_kiralamalar_kull   ON kiralamalar(kullanici_id);
CREATE INDEX idx_bakim_arac         ON bakim_kayitlari(arac_id);

-- Aynı araç için aynı anda yalnızca bir AKTİF kiralama olabilir
CREATE UNIQUE INDEX uq_arac_tek_aktif_kiralama
    ON kiralamalar(arac_id) WHERE durum = 'AKTIF';
