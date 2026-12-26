package tr.edu.gazi.raftanindir.dto;

import jakarta.validation.constraints.*;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Arayüzden gelen istek gövdeleri ve alan doğrulamaları. */
public final class Istekler {
    private Istekler() {
    }

    private static final String PAROLA = "Parola 8-72 karakter olmalı, en az bir harf ve bir rakam içermeli.";

    public record Kayit(
            @NotBlank(message = "Ad soyad yaz.") @Size(max = 120, message = "Ad soyad en fazla 120 karakter olabilir.") String adSoyad,
            @NotBlank(message = "E-posta yaz.") @Email(message = "Geçerli bir e-posta yaz.") @Size(max = 160, message = "E-posta çok uzun.") String eposta,
            @NotNull(message = PAROLA) @Pattern(regexp = "(?=.*\\p{L})(?=.*\\d).{8,72}", message = PAROLA) String parola,
            @AssertTrue(message = "Devam etmek için aydınlatma metnini okuduğunu işaretle.") boolean aydinlatmaOkundu) {
    }

    public record Kod(@NotBlank(message = "E-posta yaz.") String eposta,
                      @NotNull(message = "6 haneli kodu yaz.") @Pattern(regexp = "\\d{6}", message = "Kod 6 haneli olmalı.") String kod) {
    }

    public record Eposta(@NotBlank(message = "E-posta yaz.") String eposta) {
    }

    public record Giris(@NotBlank(message = "E-posta yaz.") String eposta, @NotBlank(message = "Parolanı yaz.") String parola) {
    }

    public record ParolaSifirla(@NotBlank(message = "E-posta yaz.") String eposta,
                                @NotNull(message = "6 haneli kodu yaz.") @Pattern(regexp = "\\d{6}", message = "Kod 6 haneli olmalı.") String kod,
                                @NotNull(message = PAROLA) @Pattern(regexp = "(?=.*\\p{L})(?=.*\\d).{8,72}", message = PAROLA) String yeniParola) {
    }

    public record HesapSil(@NotBlank(message = "Parolanı yaz.") String parola) {
    }

    public record Derslerim(@NotNull(message = "Ders seç.") @Size(max = 20, message = "En fazla 20 ders seçebilirsin.") List<String> dersKodlari) {
    }

    public record Ilan(@NotNull(message = "Kitap seç.") Long kitapId,
                       @NotBlank(message = "Ders seç.") String dersKodu,
                       @NotNull(message = "İlan türünü seç.") tr.edu.gazi.raftanindir.varlik.Ilan.Tur tur,
                       KitapDurumu kitapDurumu,
                       @DecimalMin(value = "0", message = "Fiyat negatif olamaz.") @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal fiyat,
                       @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.") String aciklama) {
    }

    public record KitapBildir(@NotBlank(message = "Ders seç.") String dersKodu,
                              String isbn,
                              @NotBlank(message = "Kitap adını yaz.") @Size(max = 240, message = "Kitap adı çok uzun.") String ad,
                              @NotBlank(message = "Yazarı yaz.") @Size(max = 240, message = "Yazar alanı çok uzun.") String yazar,
                              @Min(value = 1, message = "Baskı en az 1 olmalı.") @Max(value = 200, message = "Baskıyı kontrol et.") Integer baski,
                              @NotNull(message = "Kitabın yeni fiyatını yaz.") @DecimalMin(value = "1", message = "Yeni fiyat en az 1 TL olmalı.")
                              @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal yeniFiyat,
                              DersKitap.KaynakTuru kaynakTuru) {
    }

    public record Talep(@NotNull(message = "Kitap seç.") Long kitapId,
                        @DecimalMin(value = "1", message = "Üst fiyat en az 1 TL olmalı.") @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal ustFiyat) {
    }

    public record Teklif(@NotNull(message = "İlan seç.") Long ilanId,
                         @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal fiyat,
                         @Size(max = 500, message = "Not en fazla 500 karakter olabilir.") String not,
                         Long takasIlaniId) {
    }

    public enum Yanit {KABUL, RET, KARSI_TEKLIF}

    public record TeklifYaniti(@NotNull(message = "Yanıtını seç.") Yanit yanit,
                               @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal karsiFiyat) {
    }

    public record Bulusma(@NotBlank(message = "Buluşma yerini yaz.") @Size(max = 160, message = "Yer en fazla 160 karakter olabilir.") String yer,
                          @NotNull(message = "Tarih ve saat seç.") @Future(message = "Buluşma zamanı ileri bir tarih olmalı.") Instant zamani) {
    }

    public record Onay(boolean onay) {
    }

    public record Degerlendirme(@Min(value = 1, message = "1 ile 5 arasında puan ver.") @Max(value = 5, message = "1 ile 5 arasında puan ver.") int puan,
                                @Size(max = 500, message = "Yorum en fazla 500 karakter olabilir.") String yorum) {
    }

    public record Mesaj(@NotBlank(message = "Mesajını yaz.") @Size(max = 1000, message = "Mesaj en fazla 1000 karakter olabilir.") String metin) {
    }

    public record Sikayet(@NotNull(message = "Şikâyet sebebini seç.") tr.edu.gazi.raftanindir.varlik.Sikayet.Sebep sebep,
                          @Size(max = 500, message = "Açıklama en fazla 500 karakter olabilir.") String aciklama) {
    }

    public record OneriOnayi(@NotNull(message = "Kitabın durumunu seç.") KitapDurumu kitapDurumu,
                             @NotNull(message = "Fiyat yaz.") @DecimalMin(value = "1", message = "Fiyat en az 1 TL olmalı.")
                             @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal fiyat,
                             @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.") String aciklama) {
    }

    public record Ders(@NotBlank(message = "Ders kodunu yaz.") @Pattern(regexp = "\\p{L}{2,5}[- ]?\\d{3,4}", message = "Ders kodu BMT-315 biçiminde olmalı.") String dersKodu,
                       @NotBlank(message = "Ders adını yaz.") @Size(max = 160, message = "Ders adı çok uzun.") String ad,
                       @NotBlank(message = "Bölümü yaz.") @Size(max = 120, message = "Bölüm adı çok uzun.") String bolum,
                       boolean aktif) {
    }

    public record KitapDuzelt(@NotBlank(message = "Kitap adını yaz.") @Size(max = 240, message = "Kitap adı çok uzun.") String ad,
                              @NotBlank(message = "Yazarı yaz.") @Size(max = 240, message = "Yazar alanı çok uzun.") String yazar,
                              String isbn,
                              @Min(value = 1, message = "Baskı en az 1 olmalı.") Integer baski,
                              @NotNull(message = "Yeni fiyatı yaz.") @DecimalMin(value = "1", message = "Yeni fiyat en az 1 TL olmalı.")
                              @Digits(integer = 6, fraction = 2, message = "Fiyatı kontrol et.") BigDecimal yeniFiyat) {
    }

    public record DersKitapBagi(@NotBlank(message = "Ders seç.") String dersKodu, @NotNull(message = "Kitap seç.") Long kitapId,
                                @NotNull(message = "Kaynak türünü seç.") DersKitap.KaynakTuru kaynakTuru) {
    }

    public record Kutuphane(@Min(value = 0, message = "Kopya sayısı negatif olamaz.") int kopyaSayisi,
                            @Size(max = 60, message = "Yer numarası çok uzun.") String yerNo) {
    }

    public record SikayetKarari(boolean kaldir, @NotBlank(message = "Kararın gerekçesini yaz.") @Size(max = 500, message = "Gerekçe en fazla 500 karakter olabilir.") String karar) {
    }

    public record DonemBitir(@NotNull(message = "Dönem bulunamadı.") Long donemId,
                             @NotBlank(message = "Yeni dönemin adını yaz.") @Size(max = 60, message = "Dönem adı çok uzun.") String yeniAd,
                             @NotNull(message = "Başlangıç tarihini seç.") LocalDate baslangic,
                             @NotNull(message = "Bitiş tarihini seç.") LocalDate bitis) {
    }
}
