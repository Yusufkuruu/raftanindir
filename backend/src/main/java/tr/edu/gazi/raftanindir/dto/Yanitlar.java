package tr.edu.gazi.raftanindir.dto;

import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Arayüze dönen veriler. Parola özeti ve başka kullanıcının e-postası hiçbir yanıtta yer almaz. */
public final class Yanitlar {
    private Yanitlar() {
    }

    public record Ben(Long kullaniciId, String adSoyad, String eposta, Kullanici.Rol rol,
                      long okunmamisBildirim, long okunmamisMesaj, DonemOzeti donem) {
    }

    public record DonemOzeti(Long donemId, String ad, LocalDate baslangic, LocalDate bitis, Donem.Durum durum) {
        public static DonemOzeti of(Donem d) {
            return new DonemOzeti(d.getDonemId(), d.getAd(), d.getBaslangic(), d.getBitis(), d.getDurum());
        }
    }

    public record DersOzeti(String dersKodu, String ad, String bolum, boolean aktif) {
        public static DersOzeti of(Ders d) {
            return new DersOzeti(d.getDersKodu(), d.getAd(), d.getBolum(), d.isAktif());
        }
    }

    public record AlinanDers(DersOzeti ders, DonemOzeti donem, KullaniciDers.Durum durum) {
    }

    public record KitapOzeti(Long kitapId, String isbn, String ad, String yazar, Integer baski, BigDecimal yeniFiyat) {
        public static KitapOzeti of(Kitap k) {
            return new KitapOzeti(k.getKitapId(), k.getIsbn(), k.getAd(), k.getYazar(), k.getBaski(), k.getYeniFiyat());
        }
    }

    public record DersBagi(String dersKodu, DersKitap.KaynakTuru kaynakTuru) {
    }

    public record KutuphaneBilgisi(int kopyaSayisi, String yerNo, Instant guncellenme) {
    }

    public record KitapSonucu(KitapOzeti kitap, List<DersBagi> dersler, KutuphaneBilgisi kutuphane,
                              int ilanSayisi, BigDecimal enDusukFiyat, boolean talepVar) {
    }

    public record Arama(List<DersOzeti> dersler, List<KitapSonucu> kitaplar, List<IlanOzeti> ilanlar) {
    }

    public record SaticiOzeti(Long kullaniciId, String adSoyad, Double guvenSkoru, long degerlendirmeSayisi) {
    }

    public record IlanOzeti(Long ilanId, KitapOzeti kitap, String dersKodu, Ilan.Tur tur, KitapDurumu kitapDurumu,
                            BigDecimal fiyat, Ilan.Durum durum, Instant olusturma, Long kapakFotografi, SaticiOzeti satici) {
    }

    public record Yorum(int puan, String yorum, Instant zaman) {
    }

    public record IlanDetayi(IlanOzeti ozet, String dersAdi, String aciklama, BigDecimal onerilenFiyat, List<Long> fotograflar,
                             List<Yorum> yorumlar, boolean benim, boolean sikayetEttim, TeklifSatiri acikTeklifim) {
    }

    public record FiyatOnerisi(BigDecimal fiyat, String gerekce) {
    }

    public record KitapBilgisi(String isbn, String ad, String yazar, Long katalogdakiKitapId, String kaynak) {
    }

    public record TalepSatiri(Long talepId, KitapOzeti kitap, BigDecimal ustFiyat, Talep.Durum durum, Instant olusturma, long yayindakiIlan) {
    }

    public record TeklifSatiri(Long teklifId, Long ilanId, String kitapAd, Ilan.Tur tur, BigDecimal ilanFiyati, Long aliciId, String alici,
                               Long saticiId, String satici, BigDecimal fiyat, String not, Teklif.Durum durum, Instant olusturma,
                               Instant sonGecerlilik, BigDecimal karsiFiyat, boolean karsiTeklifVerildi, Long takasIlaniId, String takasKitabi) {
        public static TeklifSatiri of(Teklif t) {
            Ilan i = t.getIlan();
            Ilan k = t.getTakasIlani();
            return new TeklifSatiri(t.getTeklifId(), i.getIlanId(), i.getKitap().getAd(), i.getTur(), i.getFiyat(),
                    t.getAlici().getKullaniciId(), t.getAlici().getAdSoyad(), i.getSatici().getKullaniciId(), i.getSatici().getAdSoyad(),
                    t.getFiyat(), t.getNotu(), t.getDurum(), t.getOlusturma(), t.getSonGecerlilik(), t.getKarsiFiyat(), t.isKarsiTeklifVerildi(),
                    k == null ? null : k.getIlanId(), k == null ? null : k.getKitap().getAd());
        }
    }

    public record BulusmaBilgisi(String yer, Instant zamani, Bulusma.Durum durum, boolean benOnerdim) {
    }

    public record IslemSatiri(Long islemId, Long ilanId, String kitapAd, Ilan.Tur tur, BigDecimal tutar, Islem.Durum durum, boolean benSatici,
                              Long karsiTarafId, String karsiTaraf, boolean benimOnayim, boolean karsiOnay, Instant rezerveBitis,
                              Instant tamamlanma, BulusmaBilgisi bulusma, Integer verilenPuan, String takasKitabi) {
    }

    public record Gorusme(Long ilanId, String kitapAd, Long karsiTarafId, String karsiTaraf, String sonMesaj, Instant zaman, long okunmamis) {
    }

    public record MesajSatiri(Long mesajId, boolean benim, String metin, Instant zaman, boolean okundu) {
    }

    public record GorusmeDetayi(Long ilanId, String kitapAd, Long karsiTarafId, String karsiTaraf, List<MesajSatiri> mesajlar) {
    }

    public record BildirimSatiri(Long bildirimId, Bildirim.Tur tur, String icerik, String baglanti, boolean okundu, Instant zaman) {
    }

    public record OneriSatiri(Long oneriId, KitapOzeti kitap, String dersKodu, String dersAdi, String donem, BigDecimal onerilenFiyat) {
    }

    public record SikayetSatiri(Long sikayetId, Long ilanId, String kitapAd, String satici, Ilan.Durum ilanDurumu, String sikayetEden,
                                Sikayet.Sebep sebep, String aciklama, Sikayet.Durum durum, String karar, Instant olusturma, Instant kararZamani) {
    }

    public record KatalogKitabi(KitapOzeti kitap, List<DersBagi> dersler, KutuphaneBilgisi kutuphane) {
    }

    public record CsvSonucu(int eklenenDers, int eklenenKitap, int eklenenBag, List<String> hatalar) {
    }

    public record DonemOnizleme(DonemOzeti donem, long ogrenciSayisi, long oneriSayisi, long acikTalepSayisi) {
    }

    public record DonemSonucu(String bitenDonem, String yeniDonem, int ogrenciSayisi, int oneriSayisi, int kapananTalep,
                              int gonderilenEposta, int basarisizEposta) {
    }

    public record DenetimSatiri(String kullanici, String islem, String hedef, Instant zaman) {
    }
}
