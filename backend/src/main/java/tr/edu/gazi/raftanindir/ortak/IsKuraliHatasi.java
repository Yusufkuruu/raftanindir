package tr.edu.gazi.raftanindir.ortak;

import org.springframework.http.HttpStatus;

/** Kullanıcıya gösterilecek açıklaması olan beklenen hata. */
public class IsKuraliHatasi extends RuntimeException {
    private final HttpStatus durum;

    public IsKuraliHatasi(HttpStatus durum, String mesaj) {
        super(mesaj);
        this.durum = durum;
    }

    public HttpStatus durum() {
        return durum;
    }

    public static IsKuraliHatasi gecersiz(String mesaj) {
        return new IsKuraliHatasi(HttpStatus.BAD_REQUEST, mesaj);
    }

    public static IsKuraliHatasi yetkisiz(String mesaj) {
        return new IsKuraliHatasi(HttpStatus.FORBIDDEN, mesaj);
    }

    public static IsKuraliHatasi bulunamadi(String mesaj) {
        return new IsKuraliHatasi(HttpStatus.NOT_FOUND, mesaj);
    }

    public static IsKuraliHatasi cakisma(String mesaj) {
        return new IsKuraliHatasi(HttpStatus.CONFLICT, mesaj);
    }
}
