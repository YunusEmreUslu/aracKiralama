# Araç Kiralama Otomasyonu

Java Swing + JDBC ve PostgreSQL ile geliştirilmiş masaüstü araç kiralama otomasyonu.

## Gereksinimler
- JDK 17 veya üzeri (record ve switch ifadeleri kullanıldığı için)
- PostgreSQL 12 veya üzeri (`sha256()` fonksiyonu ve `CREATE PROCEDURE` için)
- `lib/postgresql-42.7.2.jar` (JDBC sürücüsü, projeyle birlikte gelir)

## Kurulum

### 1. Veritabanı
psql veya pgAdmin ile:

```sql
CREATE USER arackiralama WITH PASSWORD 'arac123';
CREATE DATABASE arac_kiralama OWNER arackiralama ENCODING 'UTF8';
```

Ardından `sql` klasöründeki dosyaları **sırayla** çalıştırın (pgAdmin'de `arac_kiralama` veritabanında Query Tool ile de olur; betikleri her zaman aynı kullanıcıyla çalıştırın):

```bash
psql -U arackiralama -d arac_kiralama -f sql/01_sema.sql
psql -U arackiralama -d arac_kiralama -f sql/02_fonksiyon_prosedur_tetikleyici.sql
psql -U arackiralama -d arac_kiralama -f sql/03_ornek_veri.sql
```

Farklı kullanıcı adı/şifre kullanıyorsanız `veritabani.properties` dosyasını düzenleyin.

### 2. Uygulamayı çalıştırma
Hazır derlenmiş JAR ile:

```bash
java -jar AracKiralama.jar
```

Kaynak koddan derleyip çalıştırmak için `calistir.bat` (Windows) veya `calistir.sh` (Linux/macOS).

**IntelliJ IDEA:** proje klasörünü açın (*File → Open*). JDBC sürücüsü ve **Main** çalıştırma
yapılandırması hazırdır; IntelliJ SDK sorarsa JDK 17 veya üzerini seçin, sonra ▶ Main.

Eclipse / NetBeans: `src` klasörünü kaynak klasörü, `lib/postgresql-42.7.2.jar` dosyasını kütüphane
olarak ekleyin; ana sınıf `arackiralama.Main`, çalışma dizini proje kökü olmalıdır
(`veritabani.properties` orada).

## Giriş Bilgileri (örnek veri)
| Rol      | E-posta                  | Şifre      |
|----------|--------------------------|------------|
| Yönetici | admin@arackiralama.com   | admin123   |
| Personel | personel@arackiralama.com | personel123 |
| Müşteri  | ayse.yilmaz@mail.com     | musteri123 |
| Müşteri  | mehmet.kaya@mail.com     | musteri123 |

## Roller
- **Yönetici:** tüm tablolarda ekleme, silme, listeleme, güncelleme, arama
- **Şube Personeli:** araç güncelleme, kiralama ve bakım işlemleri (şube/kullanıcı yönetimi ve silme yok)
- **Müşteri:** araç arama/kiralama, kendi kiralamalarını teslim/iptal

Her ekranın üstündeki **Ara** kutusu yazıldıkça veritabanında arama yapar.

## Demo Senaryosu
1. **Dinamik fiyat:** Örnek veride İstanbul şubesindeki 5 aracın 4'ü kiradadır (%80).
   Müşteri olarak girin; 34 ABC 105 plakalı aracın güncel ücreti kırmızı ve yüksek görünür (x1.26).
2. **Bakım tetikleyicisi:** Ayşe Yılmaz ile giriş yapın, *Kiralamalarım* sekmesinde Toyota Corolla
   (34 ABC 103) kiralamasını seçip *Aracı Teslim Et* deyin ve **10500** km girin.
   Araç BAKIM_GEREKLI durumuna geçer, *Bakım Kayıtları*'nda otomatik kayıt oluşur ve araç kiralanamaz.
3. **Bakımı tamamlama:** Yönetici olarak *Bakım Kayıtları* sekmesinden kaydı seçip *Bakımı Tamamla* deyin;
   araç yeniden MUSAIT olur.

Veritabanını başlangıç durumuna döndürmek için üç SQL dosyasını yeniden çalıştırmanız yeterlidir.

## Proje Yapısı
```
sql/                         Şema, fonksiyon/yordam/tetikleyici, örnek veri
src/arackiralama/
  Ana.java                   Giriş noktası
  veritabani/                JDBC bağlantısı
  model/                     Veri sınıfları (record)
  dao/                       Veri erişim katmanı (SQL burada)
  arayuz/                    Swing ekranları
docs/                        ER diyagramı ve ekran görüntüleri
```
