package tr.edu.gazi.raftanindir.servis;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** UC16 Raporları Görüntüle. Raporlar toplu sayılardan oluşur, kişi bilgisi içermez. */
@Service
public class RaporServisi {
    private final JdbcTemplate db;

    public RaporServisi(JdbcTemplate db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> rapor() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ozet", db.queryForMap("""
                select (select count(*) from kullanici where durum = 'AKTIF' and rol = 'OGRENCI') as "ogrenci",
                       (select count(*) from ilan where durum = 'YAYINDA') as "yayindaIlan",
                       (select count(*) from islem where durum = 'TAMAMLANDI') as "tamamlananTeslim",
                       (select count(*) from talep where durum = 'ACIK') as "acikTalep",
                       (select count(*) from sikayet where durum = 'ACIK') as "acikSikayet",
                       (select count(*) from bildirim where eposta_durumu = 'BASARISIZ') as "basarisizEposta",
                       (select coalesce(sum(k.yeni_fiyat - s.tutar), 0) from islem s join ilan i using (ilan_id) join kitap k using (kitap_id)
                         where s.durum = 'TAMAMLANDI' and i.tur <> 'TAKAS') as "ogrenciTasarrufu"
                """));
        r.put("enCokTalep", db.queryForList("""
                select k.ad as "kitap", string_agg(distinct dk.ders_kodu, ', ') as "dersler", count(distinct t.talep_id) as "talep",
                       (select count(*) from ilan i where i.kitap_id = k.kitap_id and i.durum = 'YAYINDA') as "yayindaIlan"
                from talep t join kitap k using (kitap_id) left join ders_kitap dk using (kitap_id)
                group by k.kitap_id, k.ad order by count(distinct t.talep_id) desc, k.ad limit 10
                """));
        r.put("dersler", dersRaporu());
        r.put("oneriler", db.queryForList("""
                select d.ad as "donem", count(*) as "oneri", count(*) filter (where s.durum = 'ONAYLANDI') as "onaylanan",
                       count(*) filter (where s.durum = 'REDDEDILDI') as "reddedilen"
                from satis_onerisi s join donem d using (donem_id) group by d.donem_id, d.ad, d.baslangic order by d.baslangic desc
                """));
        return r;
    }

    private List<Map<String, Object>> dersRaporu() {
        return db.queryForList("""
                select d.ders_kodu as "dersKodu", d.ad as "ad",
                       count(i.ilan_id) filter (where i.durum <> 'TASLAK') as "ilan",
                       count(s.islem_id) as "teslim",
                       round(avg(s.tutar) filter (where i.tur = 'SATIS'), 2) as "ortalamaFiyat"
                from ders d join ilan i using (ders_kodu) left join islem s on s.ilan_id = i.ilan_id and s.durum = 'TAMAMLANDI'
                group by d.ders_kodu, d.ad order by count(s.islem_id) desc, d.ders_kodu
                """);
    }

    /** Excel'in Türkçe sürümünde doğrudan açılan noktalı virgüllü CSV. */
    @Transactional(readOnly = true)
    public String dersCsv() {
        var s = new StringBuilder("\uFEFFDers kodu;Ders;İlan;Teslim;Ortalama satış fiyatı\r\n");
        for (var d : dersRaporu()) {
            Object f = d.get("ortalamaFiyat");
            s.append(d.get("dersKodu")).append(';').append(hucre(d.get("ad"))).append(';').append(d.get("ilan")).append(';')
                    .append(d.get("teslim")).append(';').append(f == null ? "" : f.toString().replace('.', ',')).append("\r\n");
        }
        return s.toString();
    }

    private static String hucre(Object d) {
        String m = String.valueOf(d);
        if (m.matches("^[=+\\-@].*")) m = "'" + m; // Excel formül olarak çalıştırmasın
        return "\"" + m.replace("\"", "\"\"") + "\"";
    }
}
