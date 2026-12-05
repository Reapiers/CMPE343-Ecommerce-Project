import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Ekrana yazılan her satırın başına sabit sayıda boşluk ekleyerek bütün uygulamayı
 * terminal penceresinin ortasına kaydıran çıktı akışı (output stream).
 * <p>
 * {@link ConsoleUI#enableCenteredLayout(java.nio.charset.Charset)} bu sınıfı
 * {@code System.out} ve {@code System.err} yerine geçirir. Böylece hangi sınıf ekrana
 * yazarsa yazsın (Main, servisler, menüler) çıktısı ortalanmış görünür; diğer
 * dosyalarda hiçbir değişiklik gerekmez.
 * </p>
 * <p>
 * Çalışma mantığı: bir satır sonu ({@code \n} veya {@code \r}) yazıldıktan sonra gelen
 * ilk karakterden önce kenar boşluğu basılır. Kullanıcı Enter'a bastığında da yeni satıra
 * geçildiği için {@link InputHelper} {@link #startNewLine()} metodunu çağırır.
 * </p>
 */
public class CenteredOutputStream extends FilterOutputStream {

    /**
     * Bir sonraki karakterin yeni bir satırın başına yazılıp yazılmayacağı.
     * {@code System.out} ve {@code System.err} aynı ekrana yazdığı için ortak (static) tutulur.
     */
    private static boolean lineStart = true;

    /** Her satırın başına eklenecek boşluklar (bayt olarak). */
    private final byte[] margin;

    /**
     * Verilen akışın önüne, satır başlarına {@code marginWidth} boşluk ekleyen bir katman koyar.
     *
     * @param out         Asıl çıktı akışı (ör. {@code System.out}).
     * @param marginWidth Sol kenar boşluğu (karakter sayısı).
     */
    public CenteredOutputStream(OutputStream out, int marginWidth) {
        super(out);
        this.margin = " ".repeat(Math.max(0, marginWidth)).getBytes();
    }

    /**
     * Tek bir bayt yazar; satırın ilk karakteriyse önce kenar boşluğunu basar.
     *
     * @param b Yazılacak bayt.
     * @throws IOException Alttaki akış yazamazsa.
     */
    @Override
    public void write(int b) throws IOException {
        boolean newline = (b == '\n' || b == '\r');
        if (lineStart && !newline) {
            out.write(margin);
            lineStart = false;
        }
        out.write(b);
        if (newline) {
            lineStart = true;
        }
    }

    /**
     * Bir bayt dizisinin bir bölümünü, her baytı {@link #write(int)} ile tek tek yazar.
     *
     * @param b   Bayt dizisi.
     * @param off Başlangıç konumu.
     * @param len Yazılacak bayt sayısı.
     * @throws IOException Alttaki akış yazamazsa.
     */
    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        for (int i = off; i < off + len; i++) {
            write(b[i]);
        }
    }

    /**
     * Bir sonraki karakterin yeni satırın başında olduğunu bildirir. Kullanıcı Enter'a
     * bastığında (terminal kendisi alt satıra geçer) ve ekran temizlendiğinde çağrılır.
     */
    public static void startNewLine() {
        lineStart = true;
    }
}
