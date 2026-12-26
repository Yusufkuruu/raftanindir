package tr.edu.gazi.raftanindir.ortak;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class HataYakalayici {
    private static final Logger log = LoggerFactory.getLogger(HataYakalayici.class);

    public record Hata(String mesaj) {
    }

    private static ResponseEntity<Hata> yanit(HttpStatus durum, String mesaj) {
        return ResponseEntity.status(durum).body(new Hata(mesaj));
    }

    @ExceptionHandler
    ResponseEntity<Hata> isKurali(IsKuraliHatasi h) {
        return yanit(h.durum(), h.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<Hata> dogrulama(MethodArgumentNotValidException h) {
        var alan = h.getBindingResult().getFieldError();
        return yanit(HttpStatus.BAD_REQUEST, alan == null ? "Bilgileri kontrol et." : alan.getDefaultMessage());
    }

    @ExceptionHandler
    ResponseEntity<Hata> okunamadi(HttpMessageNotReadableException h) {
        return yanit(HttpStatus.BAD_REQUEST, "Gönderilen bilgiler okunamadı. Alanları kontrol et.");
    }

    @ExceptionHandler
    ResponseEntity<Hata> buyukDosya(MaxUploadSizeExceededException h) {
        return yanit(HttpStatus.PAYLOAD_TOO_LARGE, "Fotoğraf en fazla 5 MB olabilir.");
    }

    @ExceptionHandler
    ResponseEntity<Hata> butunluk(DataIntegrityViolationException h) {
        log.warn("Bütünlük kısıtı: {}", h.getMostSpecificCause().getMessage());
        return yanit(HttpStatus.CONFLICT, "Bu kayıt zaten var ya da bu arada değişti. Sayfayı yenileyip tekrar dene.");
    }

    @ExceptionHandler
    ResponseEntity<Hata> yok(NoResourceFoundException h) {
        return yanit(HttpStatus.NOT_FOUND, "Aradığın sayfa bulunamadı.");
    }

    /** Tarayıcı yanıtı beklemeden bağlantıyı kapattı; yazacak kimse yok. */
    @ExceptionHandler
    void baglantiKapandi(org.springframework.web.context.request.async.AsyncRequestNotUsableException h) {
        log.debug("Bağlantı kapandı: {}", h.getMessage());
    }

    @ExceptionHandler
    ResponseEntity<Hata> beklenmeyen(Exception h) throws Exception {
        // Spring'in kendi HTTP hataları (405, 415 vb.) kendi durum koduyla dönsün
        if (h instanceof org.springframework.web.ErrorResponse e) {
            return ResponseEntity.status(e.getStatusCode()).body(new Hata("İstek geçersiz."));
        }
        if (h instanceof org.springframework.beans.TypeMismatchException) {
            return yanit(HttpStatus.BAD_REQUEST, "İstek geçersiz.");
        }
        log.error("Beklenmeyen hata", h);
        return yanit(HttpStatus.INTERNAL_SERVER_ERROR, "Sunucuda bir hata oluştu. Biraz sonra tekrar dene.");
    }
}
