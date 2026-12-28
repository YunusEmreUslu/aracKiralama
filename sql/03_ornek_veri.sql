-- =====================================================================
--  ÖRNEK VERİLER
--  Giriş bilgileri:
--     Yönetici : admin@arackiralama.com   / admin123
--     Personel : personel@arackiralama.com / personel123
--     Müşteri  : ayse.yilmaz@mail.com     / musteri123
--     Müşteri  : mehmet.kaya@mail.com     / musteri123
-- =====================================================================

INSERT INTO subeler (sube_adi, sehir, adres, telefon) VALUES
 ('İstanbul Havalimanı', 'İstanbul', 'Tayakadın Mah. Terminal Cad. No:1 Arnavutköy', '0212 555 10 10'),
 ('Ankara Kızılay',      'Ankara',   'Atatürk Bulvarı No:120 Çankaya',               '0312 555 20 20'),
 ('İzmir Alsancak',      'İzmir',    'Kıbrıs Şehitleri Cad. No:45 Konak',            '0232 555 30 30');

INSERT INTO kullanicilar (ad, soyad, eposta, sifre_ozeti, telefon, ehliyet_no, rol) VALUES
 ('Sistem', 'Yöneticisi', 'admin@arackiralama.com', encode(sha256('admin123'::bytea),   'hex'), '0500 000 00 00', NULL,        'YONETICI'),
 ('Ayşe',   'Yılmaz',     'ayse.yilmaz@mail.com',   encode(sha256('musteri123'::bytea), 'hex'), '0532 111 22 33', 'EHL-100001', 'MUSTERI'),
 ('Mehmet', 'Kaya',       'mehmet.kaya@mail.com',   encode(sha256('musteri123'::bytea), 'hex'), '0533 444 55 66', 'EHL-100002', 'MUSTERI'),
 ('Zeynep', 'Demir',      'zeynep.demir@mail.com',  encode(sha256('musteri123'::bytea), 'hex'), '0534 777 88 99', 'EHL-100003', 'MUSTERI'),
 ('Can',    'Öztürk',     'can.ozturk@mail.com',    encode(sha256('musteri123'::bytea), 'hex'), '0535 222 33 44', 'EHL-100004', 'MUSTERI'),
 ('Elif',   'Arslan',     'personel@arackiralama.com', encode(sha256('personel123'::bytea), 'hex'), '0501 111 11 11', NULL, 'PERSONEL');

-- İstanbul şubesi: 5 araç
INSERT INTO araclar (sube_id, plaka, marka, model, model_yili, yakit_turu, vites_turu, gunluk_ucret, kilometre, son_bakim_km) VALUES
 (1, '34 ABC 101', 'Renault',    'Clio',     2023, 'BENZIN',   'MANUEL',   1200.00, 18500, 12000),
 (1, '34 ABC 102', 'Fiat',       'Egea',     2022, 'DIZEL',    'MANUEL',   1100.00, 42300, 40000),
 (1, '34 ABC 103', 'Toyota',     'Corolla',  2024, 'HIBRIT',   'OTOMATIK', 1800.00,  9200,     0),
 (1, '34 ABC 104', 'Volkswagen', 'Passat',   2023, 'DIZEL',    'OTOMATIK', 2500.00, 31000, 30000),
 (1, '34 ABC 105', 'Hyundai',    'i20',      2023, 'BENZIN',   'OTOMATIK', 1300.00,  9800,     0),
-- Ankara şubesi
 (2, '06 DEF 201', 'Renault',    'Megane',   2022, 'DIZEL',    'OTOMATIK', 1600.00, 55000, 50000),
 (2, '06 DEF 202', 'Peugeot',    '208',      2024, 'BENZIN',   'MANUEL',   1250.00,  4000,     0),
 (2, '06 DEF 203', 'Ford',       'Focus',    2021, 'DIZEL',    'MANUEL',   1350.00, 78000, 70000),
 (2, '06 DEF 204', 'Tesla',      'Model 3',  2024, 'ELEKTRIK', 'OTOMATIK', 3500.00, 12000, 10000),
-- İzmir şubesi
 (3, '35 GHI 301', 'Dacia',      'Duster',   2023, 'DIZEL',    'MANUEL',   1400.00, 26000, 20000),
 (3, '35 GHI 302', 'Honda',      'Civic',    2023, 'BENZIN',   'OTOMATIK', 1900.00, 15000, 10000),
 (3, '35 GHI 303', 'BMW',        '320i',     2024, 'BENZIN',   'OTOMATIK', 4000.00,  7000,     0);

-- Geçmiş (tamamlanmış) kiralamalar
INSERT INTO kiralamalar (kullanici_id, arac_id, baslangic_tarihi, bitis_tarihi, teslim_tarihi,
                         baslangic_km, bitis_km, talep_carpani, uygulanan_gunluk_ucret, durum) VALUES
 (2, 6,  CURRENT_DATE - 40, CURRENT_DATE - 35, CURRENT_DATE - 35, 54200, 55000, 1.00, 1600.00, 'TAMAMLANDI'),
 (3, 10, CURRENT_DATE - 30, CURRENT_DATE - 27, CURRENT_DATE - 27, 25400, 26000, 1.00, 1400.00, 'TAMAMLANDI'),
 (4, 11, CURRENT_DATE - 20, CURRENT_DATE - 15, CURRENT_DATE - 15, 14100, 15000, 1.00, 1900.00, 'TAMAMLANDI');

-- Aktif kiralamalar saklı yordam üzerinden oluşturulur.
-- Sonuç: İstanbul şubesinde 5 araçtan 4'ü kirada -> doluluk %80 (> %75),
--        bu şubedeki son müsait araç talep çarpanı ile fiyatlanır.
CALL sp_kiralama_olustur(2, 3, CURRENT_DATE - 2, CURRENT_DATE + 3);
CALL sp_kiralama_olustur(3, 1, CURRENT_DATE - 1, CURRENT_DATE + 4);
CALL sp_kiralama_olustur(4, 2, CURRENT_DATE - 1, CURRENT_DATE + 2);
CALL sp_kiralama_olustur(5, 4, CURRENT_DATE,     CURRENT_DATE + 2);

-- =====================================================================
--  VERİTABANI YETKİLERİ
--  Betikler pgAdmin'de 'postgres' kullanıcısıyla çalıştırılırsa tablolar
--  postgres'e ait olur; uygulamanın bağlandığı 'arackiralama' kullanıcısına
--  erişim izni verilir. (arackiralama ile çalıştırılırsa zararsızdır.)
-- =====================================================================
GRANT USAGE ON SCHEMA public TO arackiralama;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO arackiralama;
GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA public TO arackiralama;
GRANT EXECUTE ON ALL ROUTINES IN SCHEMA public TO arackiralama;
