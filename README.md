# Raftanİndir

Ders koduna dayalı ikinci el ders kitabı platformu. Öğrenci ders kodunu yazar, o dersin kitaplarını ve kampüsteki ilanları görür; kitabı satın alır, takas eder ya da bağışlar.

Gazi Üniversitesi Teknoloji Fakültesi, Bilgisayar Mühendisliği, BMT-315 Yazılım Mühendisliği dönem projesi (2026-2027 Güz).

**Ekip:** Yusuf Kuru (arka yüz), Emirhan Fırtına (ön yüz), Çınar Genç (proje yönetimi ve analiz), Ahmed Abdelhady Eissa Elsayed (veritabanı ve test)

![Ders koduna göre arama](docs/ekranlar/arama.png)

## Çalıştırma

### Docker ile

```
docker compose up --build
```

- Uygulama: http://localhost:8080
- Gelen e-postalar (Mailpit): http://localhost:8025

Veriyi sıfırlamak için: `docker compose down -v`

### Docker olmadan

Gerekenler: Java 17 ya da üstü, Maven, Node.js 22, PostgreSQL 14 ya da üstü.

1. pgAdmin'de `postgres` veritabanına bağlanıp Query Tool'da şu iki komutu **ayrı ayrı** çalıştır:

   ```sql
   create role raftanindir login password 'raftanindir';
   create database raftanindir owner raftanindir;
   ```

2. Arka yüzü demo verisiyle başlat (Windows PowerShell):

   ```powershell
   cd backend
   $env:DEMO_VERISI="true"
   mvn spring-boot:run
   ```

   IntelliJ'de: `backend` klasörünü Maven projesi olarak aç, `RaftanIndirUygulamasi` çalıştırma ayarına `DEMO_VERISI=true` ortam değişkenini ekle.

3. Ön yüzü başlat, sonra http://localhost:5173 adresini aç:

   ```
   cd frontend
   npm install
   npm run dev
   ```

Bu kurulumda e-postalar arka yüzün konsoluna yazılır; kayıt kodu da oradadır.

## Demo hesapları

Parola hepsinde `Demo1234`.

| E-posta | Rol |
|---|---|
| elif@demo.test, mert@demo.test, zeynep@demo.test, can@demo.test | Öğrenci |
| yonetici@demo.test | Sistem yöneticisi |

Demo kişileri, ilanları ve fiyatları örnektir. Yeni kayıt yalnızca `gazi.edu.tr` adresiyle açılır (`KURUM_ALAN_ADLARI`).

## Demo senaryosu

İki kullanıcıyı aynı anda göstermek için birini gizli pencerede aç.

1. **Arama:** Elif `bmt 315` arar. Rafta dolu sırtlar ilanı olan, kesik çizgililer ilanı olmayan kitaplardır. İlanı olmayan kitap için talep bırakır.
2. **Teklif:** Elif, Mert'in *Introduction to Algorithms* ilanına 700 TL verir.
3. **Karşı teklif:** Mert 790 TL ister, Elif kabul eder. İlan "Ayrıldı" olur, öteki teklifler askıya alınır.
4. **Teslim:** Elif buluşma önerir, Mert onaylar. İki taraf teslimi onaylayınca ilan kapanır, Elif satıcıyı değerlendirir.
5. **Şikâyet:** Üç farklı öğrenci aynı ilanı şikâyet eder, ilan incelemeye düşer. Yönetici gerekçe yazıp karar verir.
6. **Dönemi bitir:** Yönetici önizlemeye bakıp dönemi bitirir. Elif'in ana sayfasında satış önerileri çıkar, birini onaylayıp ilana çevirir.

Süre dolumunu canlı göstermek için uygulamayı kısa süreyle başlat: `TEKLIF_SURESI=2m` (varsayılan 72 saat), `REZERVE_SURESI=5m` (varsayılan 7 gün).

## Mimari

```
frontend/   React + Vite
backend/    Spring Boot 4.1 (Java 17), Spring Data JPA, Spring Security, Flyway
  web/      REST denetleyicileri
  servis/   İş kuralları, durum geçişleri, zamanlanmış işler
  depo/     Veri erişimi
  varlik/   Analiz sınıf diyagramındaki varlıklar
  ayar/     Güvenlik, ayarlar, demo verisi
```

Veritabanı şeması: `backend/src/main/resources/db/migration/V1__sema.sql`

## Use-case karşılıkları

| Use-case | Ekran | Kod |
|---|---|---|
| UC01 Aldığı Dersleri Seç | Derslerim | `KatalogServisi.dersleriSec` |
| UC02 Ders Koduna Göre Kitap Ara | Kitap ara | `KatalogServisi.ara` |
| UC03 Kitap Talep Et | Arama, Taleplerim | `TalepServisi` |
| UC04 Teklif Gönder | İlan ayrıntısı | `TeklifServisi.teklifGonder` |
| UC05 Mesajlaş | Mesajlar | `MesajServisi` |
| UC06 Teslim Buluşması Planla | Teslimler | `IslemServisi.bulusmaOner` |
| UC07 Satıcı Değerlendir | Teslimler | `IslemServisi.degerlendir` |
| UC08 İlanı Şikâyet Et | İlan ayrıntısı | `SikayetServisi.sikayetEt` |
| UC09 Kitap İlanı Ver | İlan ver | `IlanServisi.olustur` |
| UC10 Teklife Yanıt Ver | Teklifler | `TeklifServisi.yanitla`, `karsiTeklifeYanitVer` |
| UC11 Satış Önerisini Onayla | Satış önerileri | `OneriServisi.onayla` |
| UC12 Kataloğu Yönet | Katalog | `KatalogServisi` |
| UC13 Kütüphane Kopyası Bilgisi Gir | Katalog | `KatalogServisi.kutuphaneKaydet` |
| UC14 Şikâyeti İncele | Şikâyetler | `SikayetServisi.kararVer` |
| UC15 Dönemi Bitir | Dönem | `DonemIslemi.bitir` |
| UC16 Raporları Görüntüle | Raporlar | `RaporServisi` |
| UC17 Kayıt Ol | Kayıt | `HesapServisi.kayit`, `dogrula` |
| UC18 Giriş Yap | Giriş | `HesapServisi.giris`, `parolaSifirla` |
| UC19 Hesabımı Sil | Hesap | `HesapServisi.hesapSil` |
| UC20 İlanlarını Yönet | İlanlarım | `IlanServisi` |

Öğrenci Bilgi Sistemi entegrasyonu use-case diyagramında da belirtildiği gibi pilot dışıdır.

## Modellerden alınan kurallar

- Teklif 72 saat geçerlidir. Kabul edilince kitap 7 gün ayrılır; süre dolarsa ilan yayına döner.
- Kabul, ayırma ve diğer teklifleri askıya alma tek veritabanı işlemidir (FR-49). İlan satırı kilitlenir, çift kabulü ayrıca benzersiz dizin engeller.
- Askıdaki teklifin süresi durur, ilan yayına dönünce kaldığı yerden devam eder.
- Karşı teklif yalnızca satış ilanında ve bir kez verilir.
- 3 farklı kullanıcının şikâyeti ilanı incelemeye alır.
- Kapanan ilan 1 yıl sonra arşivlenir, fotoğraf ve mesajları silinir.
- Fiyat önerisi (İK-1) = yeni fiyat x durum katsayısı (0,70 / 0,50 / 0,35 / 0,20) x talep çarpanı (0,80 - 1,20).

## Ekip kararı gereken varsayımlar

Diyagramlarda ve öneri dosyasında ayrıntısı olmayan noktalarda şunlar seçildi:

| Konu | Seçim | Yeri |
|---|---|---|
| Talep çarpanı | Açık talep ile yayındaki ilan farkının her biri için %5 | `FiyatOnerici` |
| Satış önerisi (İK-5) | Alınan dersin zorunlu kitabı; öğrencinin satışta ilanı ya da bekleyen önerisi yoksa. Fiyat "iyi" duruma göre | `DonemIslemi.adaylar` |
| Güven skoru | Puanların ortalaması | `GuvenSkoruHesaplayici` |
| Teklif tutarı | İlan fiyatını aşamaz | `TeklifServisi.teklifiDogrula` |
| Karşı fiyat | Teklif ile ilan fiyatı arasında olmalı | `TeklifServisi.karsiTeklifVer` |
| İlan türleri | Satış, takas, bağış | `Ilan.Tur` |
| Satıcının mesajı | Yalnızca kendisine yazan ya da teklif veren kişiye | `MesajServisi` |
| Hesap silme | Süren teslim varken yapılamaz; kişisel veriler silinir, satış kaydı isimsiz kalır | `HesapServisi.hesapSil` |
| Kilitleme | 5 hatalı girişte 15 dakika | `HesapServisi` |

## Testler

29 test, gerçek bir PostgreSQL üzerinde çalışır. Önce boş bir veritabanı aç:

```sql
create database raftanindir_test owner raftanindir;
```

```
cd backend
mvn test
```

Testler durum diyagramlarındaki geçişleri, aynı anda gelen iki kabulü, dönem bitirmenin yarıda kalınca geri alınmasını, yetkileri ve kayıt kurallarını denetler. GitHub'a her gönderimde de otomatik çalışır.

## Ayarlar

| Ortam değişkeni | Varsayılan |
|---|---|
| `DB_URL`, `DB_KULLANICI`, `DB_PAROLA` | yerel `raftanindir` veritabanı |
| `DEMO_VERISI` | `false` |
| `EPOSTA_MODU` | `konsol` (`smtp` ile gerçekten gönderir) |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_KULLANICI`, `SMTP_PAROLA`, `SMTP_AUTH`, `SMTP_TLS` | `localhost:1025` |
| `YONETICI_EPOSTA`, `YONETICI_PAROLA` | boş; doluysa ilk açılışta yönetici oluşturur |
| `COOKIE_SECURE` | `false`; HTTPS'te `true` yap |
