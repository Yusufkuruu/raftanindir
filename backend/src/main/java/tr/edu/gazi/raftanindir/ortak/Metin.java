package tr.edu.gazi.raftanindir.ortak;

import java.util.Locale;

/** Türkçe karakterlerden ve büyük-küçük harften bağımsız arama için metin sadeleştirme. */
public final class Metin {
    private Metin() {
    }

    public static String sade(String s) {
        if (s == null) return "";
        String k = s.replace('İ', 'i').replace('I', 'i').replace('ı', 'i').toLowerCase(Locale.ROOT);
        return k.replace('ğ', 'g').replace('ü', 'u').replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
                .replace('â', 'a').replaceAll("\\s+", " ").trim();
    }

    /** "bmt 315", "BMT-315" ve "Bmt315" aynı koda dönüşür: BMT315 */
    public static String kod(String s) {
        return sade(s).replaceAll("[^a-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    public static String bosIseNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** ISBN'i yalnızca rakamlara indirir, ISBN-10'u ISBN-13'e çevirir; geçersizse null döner. */
    public static String isbn13(String s) {
        if (s == null) return null;
        String i = s.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (i.matches("\\d{9}[\\dX]")) {
            int t = 0;
            for (int k = 0; k < 10; k++) t += (10 - k) * (i.charAt(k) == 'X' ? 10 : i.charAt(k) - '0');
            if (t % 11 != 0) return null;
            String g = "978" + i.substring(0, 9);
            return g + kontrol(g);
        }
        if (!i.matches("97[89]\\d{10}")) return null;
        return kontrol(i.substring(0, 12)) == i.charAt(12) - '0' ? i : null;
    }

    private static int kontrol(String ilk12) {
        int t = 0;
        for (int k = 0; k < 12; k++) t += (ilk12.charAt(k) - '0') * (k % 2 == 0 ? 1 : 3);
        return (10 - t % 10) % 10;
    }
}
