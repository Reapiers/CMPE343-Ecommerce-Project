/**
 * Kullanıcının girdi akışı kapandığında fırlatılan özel istisna (exception) sınıfı.
 * <p>
 * Komut isteminde {@code Ctrl+Z} + Enter (Windows) veya {@code Ctrl+D} (Mac/Linux)
 * basıldığında artık okunacak satır kalmaz. {@link InputHelper} bu durumda bu
 * istisnayı fırlatır, {@link Main} de yakalayıp uygulamayı düzgün şekilde kapatır.
 * Böylece program sonsuz döngüye girmez ve kullanıcı yerine yanlış bir değer
 * (örneğin 1 yıldızlı puan) kaydedilmez.
 * </p>
 */
public class EndOfInputException extends RuntimeException {

    /** Serileştirme sürüm numarası (RuntimeException alt sınıfları için standart alan). */
    private static final long serialVersionUID = 1L;

    /**
     * Varsayılan açıklama mesajıyla yeni bir istisna oluşturur.
     */
    public EndOfInputException() {
        super("Terminal input ended.");
    }
}
