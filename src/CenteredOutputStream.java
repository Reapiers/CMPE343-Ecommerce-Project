import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Ekrana yazılan her satırın başına boşluk ekleyerek bütün uygulamayı terminal
 * penceresinin ortasına kaydıran çıktı akışı (output stream).
 * <p>
 * {@link ConsoleUI#enableCenteredLayout(java.nio.charset.Charset)} bu sınıfı
 * {@code System.out} ve {@code System.err} yerine geçirir. Böylece hangi sınıf ekrana
 * yazarsa yazsın (Main, servisler, menüler) çıktısı ortalanmış görünür; diğer
 * dosyalarda hiçbir değişiklik gerekmez.
 * </p>
 * <p>
 * Çalışma mantığı: her satır, satır sonu ({@code \n} veya {@code \r}) gelene kadar
 * biriktirilir. Satır tamamlanınca önüne kenar boşluğu konur. Satır pencereye
 * sığmayacak kadar genişse (ör. 129 karakterlik ürün tablosu) kenar boşluğu o satır
 * için küçültülür; böylece menüler tam ortada dururken geniş tablolar taşmaz.
 * Kullanıcı Enter'a bastığında da yeni satıra geçildiği için {@link InputHelper}
 * {@link #startNewLine()} metodunu çağırır.
 * </p>
 */
public class CenteredOutputStream extends FilterOutputStream {

    /**
     * Bir sonraki karakterin yeni bir satırın başına yazılıp yazılmayacağı.
     * {@code System.out} ve {@code System.err} aynı ekrana yazdığı için ortak (static) tutulur.
     */
    private static boolean lineStart = true;

    /** Normal satırların başına eklenecek boşluk sayısı. */
    private final int marginWidth;

    /** Pencerenin genişliği (karakter); 0 ise bilinmiyor demektir ve geniş satırlar kaydırılmaz. */
    private final int columns;

    /** Çıktı UTF-8 ise {@code true}: genişlik sayılırken Türkçe harfler gibi çok baytlı karakterler bir sayılır. */
    private final boolean utf8;

    /** Henüz ekrana yazılmamış, tamamlanmayı bekleyen satır. */
    private final ByteArrayOutputStream pending = new ByteArrayOutputStream();

    /**
     * Pencere genişliğini bilmeden, her satıra aynı kenar boşluğunu ekleyen bir katman oluşturur.
     *
     * @param out         Asıl çıktı akışı (ör. {@code System.out}).
     * @param marginWidth Sol kenar boşluğu (karakter sayısı).
     */
    public CenteredOutputStream(OutputStream out, int marginWidth) {
        this(out, marginWidth, 0, true);
    }

    /**
     * Pencere genişliğini bilen bir katman oluşturur; geniş satırlar pencereye sığacak
     * kadar sola çekilir.
     *
     * @param out         Asıl çıktı akışı (ör. {@code System.out}).
     * @param marginWidth Normal satırlar için sol kenar boşluğu (karakter sayısı).
     * @param columns     Pencerenin genişliği (karakter); 0 = bilinmiyor.
     * @param utf8        Çıktının karakter kodlaması UTF-8 ise {@code true}.
     */
    public CenteredOutputStream(OutputStream out, int marginWidth, int columns, boolean utf8) {
        super(out);
        this.marginWidth = Math.max(0, marginWidth);
        this.columns = columns;
        this.utf8 = utf8;
    }

    /**
     * Tek bir bayt yazar. Satır başındaki karakterler, satırın genişliği belli olana kadar
     * biriktirilir; satır sonu gelince kenar boşluğuyla birlikte ekrana yazılır.
     *
     * @param b Yazılacak bayt.
     * @throws IOException Alttaki akış yazamazsa.
     */
    @Override
    public void write(int b) throws IOException {
        if (b == '\n' || b == '\r') {
            writePending(true);
            out.write(b);
            lineStart = true;
        } else if (lineStart) {
            pending.write(b);
        } else {
            out.write(b);   // satır zaten başlamış (ör. bir sorunun devamı): doğrudan yaz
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
     * Biriken yarım satırı (ör. "Select an option:" sorusu) normal kenar boşluğuyla
     * hemen ekrana yazar; kullanıcı soruyu beklemeden görebilsin.
     *
     * @throws IOException Alttaki akış yazamazsa.
     */
    @Override
    public void flush() throws IOException {
        writePending(false);
        out.flush();
    }

    /**
     * Biriken satırı kenar boşluğuyla birlikte ekrana yazar.
     *
     * @param lineComplete Satır tamamlandıysa {@code true}; o zaman satır genişliğine
     *                     bakılarak gerekirse kenar boşluğu küçültülür.
     * @throws IOException Alttaki akış yazamazsa.
     */
    private void writePending(boolean lineComplete) throws IOException {
        if (pending.size() == 0) {
            return;
        }
        byte[] line = pending.toByteArray();
        pending.reset();

        int margin = marginWidth;
        if (lineComplete && columns > 0) {
            // Satır + kenar boşluğu pencereye sığmıyorsa, boşluğu sığacak kadar küçült.
            margin = Math.max(0, Math.min(marginWidth, columns - visibleLength(line)));
        }
        out.write(" ".repeat(margin).getBytes());
        out.write(line);
        lineStart = false;
    }

    /**
     * Bir satırın ekranda kaç karakter yer kaplayacağını sayar. Renk kodları
     * ({@code ESC[...m} gibi) ekranda görünmediği için sayılmaz.
     *
     * @param line Satırın baytları.
     * @return Görünen karakter sayısı.
     */
    private int visibleLength(byte[] line) {
        int count = 0;
        int i = 0;
        while (i < line.length) {
            int b = line[i] & 0xFF;
            if (b == 0x1B && i + 1 < line.length && line[i + 1] == '[') {
                i += 2;
                while (i < line.length && ((line[i] & 0xFF) < 0x40 || (line[i] & 0xFF) > 0x7E)) {
                    i++;            // renk kodunun parametreleri
                }
                i++;                // renk kodunun son harfi (ör. 'm')
                continue;
            }
            if (!utf8 || (b & 0xC0) != 0x80) {
                count++;            // UTF-8'de bir karakterin devam baytları sayılmaz
            }
            i++;
        }
        return count;
    }

    /**
     * Bir sonraki karakterin yeni satırın başında olduğunu bildirir. Kullanıcı Enter'a
     * bastığında (terminal kendisi alt satıra geçer) ve ekran temizlendiğinde çağrılır.
     */
    public static void startNewLine() {
        lineStart = true;
    }
}
