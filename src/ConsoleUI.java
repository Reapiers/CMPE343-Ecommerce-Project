import java.io.Console;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;

/**
 * Uygulamanın bütün renkli yazılarını, başlıklarını ve animasyonlarını tek bir
 * yerde toplayan yardımcı (utility) sınıf.
 * <p>
 * Renk sabitlerini ({@link #RED}, {@link #GREEN} ...), durum mesajlarını
 * ({@code [SUCCESS]}, {@code [ERROR]} ...), HASSMARKT açılış/kapanış
 * animasyonlarını ve kupon oyununun dönen çarkıfeleğini içerir.
 * </p>
 * <p>
 * Animasyonlar iki modda çalışır. Program gerçek bir terminalde (ör. {@code run.bat}
 * ile açılan komut istemi) çalışıyorsa imleç yukarı taşınarak aynı satırlar yeniden
 * çizilir; logo renk değiştirir, çark döner. IntelliJ'nin konsolu imleç hareketini
 * desteklemediği için orada aynı ekranların sade (hareketsiz) hali gösterilir.
 * Hangi modun kullanılacağına {@link #isAnimatedTerminal()} karar verir.
 * </p>
 */
public final class ConsoleUI {

    /** Terminal yazı biçimini sıfırlayan ANSI kodu. */
    public static final String RESET = "\u001B[0m";

    /** Kalın yazı için ANSI kodu. */
    public static final String BOLD = "\u001B[1m";

    /** Kırmızı yazı için ANSI kodu. */
    public static final String RED = "\u001B[31m";

    /** Yeşil yazı için ANSI kodu. */
    public static final String GREEN = "\u001B[32m";

    /** Sarı yazı için ANSI kodu. */
    public static final String YELLOW = "\u001B[33m";

    /** Mavi yazı için ANSI kodu. */
    public static final String BLUE = "\u001B[34m";

    /** Mor yazı için ANSI kodu. */
    public static final String PURPLE = "\u001B[35m";

    /** Camgöbeği (cyan) yazı için ANSI kodu. */
    public static final String CYAN = "\u001B[36m";

    /** Beyaz yazı için ANSI kodu. */
    public static final String WHITE = "\u001B[37m";

    /** Mağazanın adı; menü başlıklarında ve animasyonlarda kullanılır. */
    public static final String BRAND_NAME = "HASSMARKT";

    /** Logonun altında görünen slogan. */
    private static final String TAGLINE = "Kadir Has University  |  CMPE 343 Terminal Marketplace";

    /** Standart yatay ayırıcı çizgi. */
    private static final String DIVIDER =
            "----------------------------------------------------------------";

    /** Bölüm başlıklarının üstündeki ve altındaki çift çizgi. */
    private static final String HEADER_BORDER =
            "================================================================";

    /** Ekranı temizleyip imleci sol üst köşeye götüren ANSI kodu. */
    private static final String CLEAR_SCREEN = "\u001B[H\u001B[2J";

    /** Animasyon sırasında yanıp sönen imleci gizleyen ANSI kodu. */
    private static final String HIDE_CURSOR = "\u001B[?25l";

    /** Gizlenen imleci geri getiren ANSI kodu. */
    private static final String SHOW_CURSOR = "\u001B[?25h";

    /** Terminalin yukarı kaydırma geçmişini de silen ANSI kodu (eski ekranlar geri kaydırılarak görülemesin). */
    private static final String CLEAR_SCROLLBACK = "\u001B[3J";

    /** İmlecin bulunduğu satırı tamamen silen ANSI kodu. */
    private static final String CLEAR_LINE = "\u001B[2K";

    /** Yükleme çubuğunun boş kısmı için koyu gri (256 renk paletinden). */
    private static final String FRAME_GRAY = "\u001B[38;5;240m";

    /**
     * Logonun renk dalgası için kullanılan gökkuşağı renkleri
     * (256 renk paletindeki kırmızıdan mora uzanan renk numaraları).
     */
    private static final int[] RAINBOW = {
        196, 202, 208, 214, 220, 226, 190, 154, 118, 82, 46, 48,
        50, 51, 45, 39, 33, 27, 63, 99, 135, 171, 207, 205, 199, 198
    };

    /** "HASSMARKT" yazısının büyük harfli ASCII logosu (6 satır, 76 karakter genişlik). */
    private static final String[] LOGO = {
        "██╗  ██╗ █████╗ ███████╗███████╗███╗   ███╗ █████╗ ██████╗ ██╗  ██╗████████╗",
        "██║  ██║██╔══██╗██╔════╝██╔════╝████╗ ████║██╔══██╗██╔══██╗██║ ██╔╝╚══██╔══╝",
        "███████║███████║███████╗███████╗██╔████╔██║███████║██████╔╝█████╔╝    ██║   ",
        "██╔══██║██╔══██║╚════██║╚════██║██║╚██╔╝██║██╔══██║██╔══██╗██╔═██╗    ██║   ",
        "██║  ██║██║  ██║███████║███████║██║ ╚═╝ ██║██║  ██║██║  ██║██║  ██╗   ██║   ",
        "╚═╝  ╚═╝╚═╝  ╚═╝╚══════╝╚══════╝╚═╝     ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝   ╚═╝   "
    };

    /** Logonun ve çarkın sola uzaklığı (girinti). */
    private static final String INDENT = "  ";

    /** Çarkın yarıçapı (satır sayısı olarak); çark 2 x 10 + 1 = 21 satır, 41 karakter genişliğindedir. */
    private static final int WHEEL_RADIUS = 10;

    /** Çark durmadan önce kaç tam tur atacak. */
    private static final int WHEEL_FULL_TURNS = 4;

    /** Dönüş animasyonunun kare sayısı (her kare ~33 ms, toplam ~3 saniye). */
    private static final int WHEEL_FRAMES = 95;

    /** Dilimlerin zemin renkleri (256 renk paletinden): kırmızı, turuncu, sarı, yeşil, turkuaz, mavi, mor, pembe. */
    private static final int[] SLICE_COLORS = {160, 208, 220, 34, 37, 27, 91, 162};

    /** Her dilimin üzerindeki yazının rengi: açık zeminlerde siyah (16), koyularda beyaz (231). */
    private static final int[] SLICE_TEXT_COLORS = {231, 16, 16, 231, 231, 231, 231, 231};

    /** Terminal kontrolünün sonucu; ilk kontrolden sonra burada saklanır. */
    private static Boolean animatedTerminal;

    /** Program kapanırken imleci geri getiren kancanın (hook) bir kez eklendiğini gösterir. */
    private static boolean cursorHookInstalled;

    /**
     * Yardımcı sınıf olduğu için nesne oluşturulmasını engeller.
     */
    private ConsoleUI() {
        throw new UnsupportedOperationException("ConsoleUI is a utility class and cannot be instantiated.");
    }

    // =====================================================================
    // Durum mesajları ve başlıklar (diğer bütün sınıflar bunları kullanır)
    // =====================================================================

    /**
     * Yeşil renkli, {@code [SUCCESS]} etiketli bir başarı mesajı yazdırır.
     *
     * @param msg Gösterilecek mesaj.
     */
    public static void printSuccess(String msg) {
        System.out.println(GREEN + "[SUCCESS] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Kırmızı renkli, {@code [ERROR]} etiketli bir hata mesajı yazdırır.
     *
     * @param msg Gösterilecek hata mesajı.
     */
    public static void printError(String msg) {
        System.out.println(RED + "[ERROR] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Sarı renkli, {@code [WARNING]} etiketli bir uyarı mesajı yazdırır.
     *
     * @param msg Gösterilecek uyarı mesajı.
     */
    public static void printWarning(String msg) {
        System.out.println(YELLOW + "[WARNING] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Camgöbeği renkli, {@code [INFO]} etiketli bir bilgi mesajı yazdırır.
     *
     * @param msg Gösterilecek bilgi mesajı.
     */
    public static void printInfo(String msg) {
        System.out.println(CYAN + "[INFO] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Verilen başlığı iki mavi çift çizgi arasına kalın harflerle yazdırır.
     *
     * @param title Bölüm başlığı.
     */
    public static void printSectionHeader(String title) {
        System.out.println();
        System.out.println(BLUE + BOLD + HEADER_BORDER + RESET);
        System.out.println(CYAN + BOLD + "  " + (title == null ? "" : title) + RESET);
        System.out.println(BLUE + BOLD + HEADER_BORDER + RESET);
    }

    /**
     * Mavi renkli tek bir yatay ayırıcı çizgi yazdırır.
     */
    public static void printDivider() {
        System.out.println(BLUE + DIVIDER + RESET);
    }

    /**
     * Ekranı temizleyip imleci sol üst köşeye götürür. Böylece bir önceki menü ya da form
     * (ör. girilen kullanıcı adı ve şifre) yeni ekranda görünmez; her ekran ayrı bir sekme gibi açılır.
     * <p>
     * Sadece gerçek terminalde (ör. {@code run.bat}) çalışır. IntelliJ konsolu ekran temizleme
     * kodunu desteklemediği için orada yalnızca boş bir satır basılır.
     * </p>
     */
    public static void clearScreen() {
        if (isAnimatedTerminal()) {
            System.out.print(CLEAR_SCREEN + CLEAR_SCROLLBACK);
            System.out.flush();
        } else {
            System.out.println();
        }
    }

    /**
     * Ekranın en üstüne hareketsiz, renkli HASSMARKT logosunu basar.
     * Ana menü her açıldığında başlık olarak kullanılır.
     */
    public static void printLogo() {
        System.out.println();
        printGradientLogo(0);
    }

    // =====================================================================
    // Terminal kontrolü
    // =====================================================================

    /**
     * Programın imleç hareketini destekleyen gerçek bir terminalde çalışıp
     * çalışmadığını söyler.
     * <p>
     * Karar şu sırayla verilir:
     * </p>
     * <ol>
     *   <li>{@code -Dui.animations=true} veya {@code false} verilmişse ona uyulur
     *       ({@code run.bat} bunu {@code true} olarak verir).</li>
     *   <li>{@link System#console()} {@code null} ise (IntelliJ, Java 21 ve öncesi)
     *       terminal yok demektir.</li>
     *   <li>Java 22 ve sonrasında {@code System.console()} IntelliJ'de bile nesne
     *       döndürebildiği için {@code Console.isTerminal()} metoduna da bakılır.
     *       Bu metot Java 17'de olmadığı için reflection (yansıma) ile çağrılır.</li>
     * </ol>
     *
     * @return Animasyonlu ekranlar gösterilebiliyorsa {@code true}.
     */
    public static boolean isAnimatedTerminal() {
        if (animatedTerminal == null) {
            String forced = System.getProperty("ui.animations");
            if (forced != null) {
                animatedTerminal = Boolean.parseBoolean(forced.trim());
            } else {
                animatedTerminal = detectInteractiveTerminal();
            }
        }
        return animatedTerminal;
    }

    /**
     * {@link System#console()} ve (varsa) {@code Console.isTerminal()} ile gerçek
     * bir terminale bağlı olunup olunmadığını kontrol eder.
     *
     * @return Gerçek bir terminale bağlıysa {@code true}.
     */
    private static boolean detectInteractiveTerminal() {
        Console console = System.console();
        if (console == null) {
            return false;
        }
        try {
            Method isTerminal = Console.class.getMethod("isTerminal");
            return (Boolean) isTerminal.invoke(console);
        } catch (ReflectiveOperationException e) {
            // Java 17-21: isTerminal() yok; orada console != null zaten gerçek terminal demektir.
            return true;
        }
    }

    // =====================================================================
    // Açılış ve kapanış animasyonları
    // =====================================================================

    /**
     * Uygulama açılırken HASSMARKT logosunu gösterir.
     * <p>
     * Terminalde: ekran temizlenir, logo soldan sağa açılır, üzerinde renk dalgası
     * gezinir, slogan daktilo gibi yazılır ve bir yükleme çubuğu dolar (~4 saniye).
     * IntelliJ'de: renkli logo, slogan ve basit bir yükleme çubuğu gösterilir.
     * </p>
     */
    public static void playStartupAnimation() {
        if (!isAnimatedTerminal()) {
            playSimpleStartup();
            return;
        }

        installCursorRestoreHook();
        System.out.print(CLEAR_SCREEN + HIDE_CURSOR);
        try {
            System.out.println();
            revealLogo();
            playLogoWave(32);
            System.out.println();
            typewrite(INDENT + center(TAGLINE, LOGO[0].length()), YELLOW + BOLD, 12);
            System.out.println();
            playLoadingBar();
            System.out.println();
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Uygulama kapanırken veda ekranını gösterir.
     * Terminalde logo son bir kez renk değiştirir ve teşekkür mesajı daktilo gibi yazılır.
     */
    public static void playShutdownAnimation() {
        System.out.println();
        if (!isAnimatedTerminal()) {
            printGradientLogo(0);
            System.out.println();
            System.out.println(YELLOW + BOLD + INDENT
                    + center("Thank you for shopping at " + BRAND_NAME + "! See you soon.", LOGO[0].length())
                    + RESET);
            System.out.println();
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            printGradientLogo(0);
            playLogoWave(16);
            System.out.println();
            typewrite(INDENT + center("Thank you for shopping at " + BRAND_NAME + "! See you soon.",
                    LOGO[0].length()), YELLOW + BOLD, 18);
            System.out.println();
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * IntelliJ gibi imleç hareketi olmayan konsollar için sade açılış ekranı.
     */
    private static void playSimpleStartup() {
        System.out.println();
        printGradientLogo(0);
        System.out.println();
        System.out.println(YELLOW + BOLD + INDENT + center(TAGLINE, LOGO[0].length()) + RESET);
        System.out.println();
        System.out.print(YELLOW + INDENT + "Initializing modules: [" + RESET);
        for (int i = 0; i < 20; i++) {
            System.out.print(GREEN + "#" + RESET);
            System.out.flush();
            sleepSafely(35);
        }
        System.out.println(YELLOW + "] " + GREEN + "100%" + RESET);
        System.out.println();
    }

    /**
     * Logoyu soldan sağa doğru, perde açılır gibi ekrana getirir.
     * Her karede 6 satır yeniden çizilir, sonra imleç 6 satır yukarı taşınır.
     */
    private static void revealLogo() {
        int width = LOGO[0].length();
        for (int visible = 3; visible < width; visible += 3) {
            StringBuilder frame = new StringBuilder();
            for (String line : LOGO) {
                frame.append(INDENT).append(colorize(line.substring(0, visible), 0)).append('\n');
            }
            frame.append(cursorUp(LOGO.length));
            System.out.print(frame);
            System.out.flush();
            sleepSafely(18);
        }
    }

    /**
     * Logonun üzerinde gökkuşağı renklerinin kayarak ilerlediği "dans eden logo" efekti.
     * Son kare ekranda kalır (imleç logonun altında biter).
     *
     * @param frames Kaç kare çizileceği (her kare ~45 ms).
     */
    private static void playLogoWave(int frames) {
        for (int f = 0; f < frames; f++) {
            StringBuilder frame = new StringBuilder();
            for (String line : LOGO) {
                frame.append(INDENT).append(colorize(line, f)).append('\n');
            }
            if (f < frames - 1) {
                frame.append(cursorUp(LOGO.length));
            }
            System.out.print(frame);
            System.out.flush();
            sleepSafely(45);
        }
    }

    /**
     * Logoyu hareketsiz, renk geçişli olarak bir kez yazdırır.
     *
     * @param shift Renk dalgasının başlangıç kayması.
     */
    private static void printGradientLogo(int shift) {
        for (String line : LOGO) {
            System.out.println(INDENT + colorize(line, shift));
        }
    }

    /**
     * Bir logo satırını sütun sütun gökkuşağı renklerine boyar.
     * Her 3 sütunda bir renk değişir; {@code shift} arttıkça renkler sola kayar.
     *
     * @param text  Boyanacak metin.
     * @param shift Renk kayması (animasyon karesi numarası).
     * @return Renk kodları eklenmiş metin.
     */
    private static String colorize(String text, int shift) {
        StringBuilder sb = new StringBuilder();
        int lastColor = -1;
        for (int i = 0; i < text.length(); i++) {
            int color = RAINBOW[(i / 3 + shift) % RAINBOW.length];
            if (color != lastColor) {
                sb.append(color256(color));
                lastColor = color;
            }
            sb.append(text.charAt(i));
        }
        return sb.append(RESET).toString();
    }

    /**
     * Tek satırlık, yüzdeli bir yükleme çubuğunu doldurur. Satır başına dönülerek
     * ({@code \r}) aynı satır tekrar tekrar çizilir.
     */
    private static void playLoadingBar() {
        String[] steps = {"Loading interface", "Preparing catalog", "Oiling the prize wheel", "Opening the market"};
        int barWidth = 30;
        for (int i = 0; i <= barWidth; i++) {
            int percent = i * 100 / barWidth;
            String step = steps[Math.min(steps.length - 1, i * steps.length / (barWidth + 1))];
            String bar = GREEN + "█".repeat(i) + FRAME_GRAY + "░".repeat(barWidth - i) + RESET;
            System.out.print("\r" + CLEAR_LINE + INDENT + YELLOW + "[" + RESET + bar + YELLOW + "] " + RESET
                    + BOLD + String.format(Locale.ROOT, "%3d%%", percent) + RESET
                    + CYAN + "  " + step + "..." + RESET);
            System.out.flush();
            sleepSafely(32);
        }
        System.out.println();
    }

    // =====================================================================
    // Kupon çarkı (CartAndOrderService.spinWheelOfFortune burayı çağırır)
    // =====================================================================

    /**
     * Kupon oyununun çarkıfeleğini gösterir: renkli dilimlere bölünmüş yuvarlak bir
     * çark çizilir, hızla döner, yavaşlar ve kazanılan dilim tepedeki okun (▼)
     * altında durup yanıp söner.
     * <p>
     * Bu metot sadece görseldir: hangi ödülün kazanılacağına çağıran sınıf
     * ({@link CartAndOrderService}) önceden karar verir ve kuponu veritabanına
     * kaydeder. Animasyon, çarkı tam o dilim okun altına gelecek açıda durdurur.
     * </p>
     *
     * @param labels       Saat yönündeki sırayla ödül yazıları (ör. {@code "10% OFF"});
     *                     çarkın üzerine sondaki {@code " OFF"} atılarak kısaltılıp yazılır.
     * @param winningIndex Kazanılan ödülün {@code labels} dizisindeki sırası.
     */
    public static void playPrizeWheel(String[] labels, int winningIndex) {
        if (labels == null || labels.length < 2 || winningIndex < 0 || winningIndex >= labels.length) {
            return;
        }

        String[] shortLabels = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            shortLabels[i] = labels[i].replace(" OFF", "").trim();
        }

        // Çarkın duracağı açı: kazanılan dilimin ortası tepedeki oka gelmeli.
        // Dilimin tam ortasında değil de biraz sağında/solunda durması daha gerçekçi görünür.
        double slice = 2 * Math.PI / labels.length;
        double jitter = (Math.random() - 0.5) * slice * 0.6;
        double finalAngle = normalizeAngle(-(winningIndex + 0.5) * slice + jitter);
        double totalRotation = WHEEL_FULL_TURNS * 2 * Math.PI + finalAngle;
        String wonText = YELLOW + BOLD + "YOU WON:  " + labels[winningIndex] + RESET;

        System.out.println();
        System.out.println(PURPLE + BOLD + INDENT + "* * *  " + BRAND_NAME + " WHEEL OF FORTUNE  * * *" + RESET);

        if (!isAnimatedTerminal()) {
            // IntelliJ: çark durmuş haliyle bir kez çizilir.
            System.out.println(CYAN + INDENT + "Spinning the wheel..." + RESET);
            sleepSafely(700);
            System.out.print(renderWheel(shortLabels, totalRotation, winningIndex, 0, wonText));
            return;
        }

        int lineCount = 2 * WHEEL_RADIUS + 4;
        System.out.print(HIDE_CURSOR);
        try {
            // Dönüş: her karede açı "ease-out" eğrisiyle artar; başta hızlı, sonda yavaş.
            for (int frame = 0; frame <= WHEEL_FRAMES; frame++) {
                double t = (double) frame / WHEEL_FRAMES;
                double angle = totalRotation * (1 - Math.pow(1 - t, 3));
                System.out.print(renderWheel(shortLabels, angle, -1, frame, CYAN + BOLD + "SPINNING..." + RESET));
                System.out.print(cursorUp(lineCount));
                System.out.flush();
                sleepSafely(33);
            }

            // Kazanılan dilim yanıp söner.
            for (int blink = 0; blink < 6; blink++) {
                int highlight = (blink % 2 == 0) ? winningIndex : -1;
                System.out.print(renderWheel(shortLabels, totalRotation, highlight, blink, wonText));
                System.out.print(cursorUp(lineCount));
                System.out.flush();
                sleepSafely(220);
            }
            System.out.print(renderWheel(shortLabels, totalRotation, winningIndex, 0, wonText));
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Çarkın tek bir karesini hazırlar: ok satırı, yuvarlak çark ve altındaki durum satırı.
     * <p>
     * Terminalde bir karakter yaklaşık 2 kat uzun olduğu için yatay mesafeler 2'ye
     * bölünerek hesaplanır; böylece çark ekranda yumurta değil daire gibi görünür.
     * Her karakter için merkeze uzaklık ve açı bulunur, açıdan hangi dilime düştüğü çıkarılır.
     * </p>
     *
     * @param labels    Çarkın üzerine yazılacak kısa ödül yazıları.
     * @param rotation  Çarkın şu anki dönüş açısı (radyan, saat yönünde).
     * @param highlight Beyaz yanacak dilim (-1: hiçbiri).
     * @param frame     Kare numarası (kenardaki ampullerin yanıp sönmesi için).
     * @param status    Çarkın altında yazacak metin (renk kodlarıyla).
     * @return Ekrana basılmaya hazır, satır sonlarıyla birleştirilmiş metin.
     */
    private static String renderWheel(String[] labels, double rotation, int highlight, int frame, String status) {
        int radius = WHEEL_RADIUS;
        int width = 4 * radius + 1;
        int height = 2 * radius + 1;
        double slice = 2 * Math.PI / labels.length;

        // 1) Dilim yazılarını (etiketleri) hangi hücrelere yazılacaklarına yerleştir.
        char[][] textChars = new char[height][width];
        int[][] textSlice = new int[height][width];
        for (int[] row : textSlice) {
            Arrays.fill(row, -1);
        }
        for (int s = 0; s < labels.length; s++) {
            double middle = rotation + (s + 0.5) * slice;
            int row = radius + (int) Math.round(-0.62 * radius * Math.cos(middle));
            int col = 2 * radius + (int) Math.round(2 * 0.62 * radius * Math.sin(middle));
            int start = col - labels[s].length() / 2;
            for (int i = 0; i < labels[s].length(); i++) {
                int c = start + i;
                if (row >= 0 && row < height && c >= 0 && c < width) {
                    textChars[row][c] = labels[s].charAt(i);
                    textSlice[row][c] = s;
                }
            }
        }

        String lineStart = isAnimatedTerminal() ? CLEAR_LINE : "";
        StringBuilder sb = new StringBuilder();
        sb.append(lineStart).append(INDENT).append(" ".repeat(2 * radius))
          .append(YELLOW).append(BOLD).append('▼').append(RESET).append('\n');

        // 2) Çarkı satır satır, karakter karakter boya.
        for (int y = 0; y < height; y++) {
            sb.append(lineStart).append(INDENT);
            String lastStyle = "";
            for (int x = 0; x < width; x++) {
                double dx = (x - 2 * radius) / 2.0;
                double dy = y - radius;
                double distance = Math.sqrt(dx * dx + dy * dy);
                double angle = normalizeAngle(Math.atan2(dx, -dy));

                String style;
                char ch;
                if (distance > radius + 0.5) {
                    style = RESET;
                    ch = ' ';
                } else if (distance > radius - 0.5) {
                    // Kenar: sırayla yanıp sönen ampuller.
                    boolean lit = ((int) (angle / (Math.PI / 12)) + frame) % 2 == 0;
                    style = background(236) + color256(lit ? 226 : 255) + BOLD;
                    ch = '•';
                } else if (distance < 1.3) {
                    // Göbek.
                    style = background(255) + color256(16);
                    ch = (x == 2 * radius && y == radius) ? '●' : ' ';
                } else {
                    int s = textSlice[y][x] >= 0 ? textSlice[y][x] : sliceAt(angle, rotation, slice, labels.length);
                    boolean lit = (s == highlight);
                    int bg = lit ? 231 : SLICE_COLORS[s % SLICE_COLORS.length];
                    int fg = lit ? 16 : SLICE_TEXT_COLORS[s % SLICE_TEXT_COLORS.length];
                    style = background(bg) + color256(fg) + BOLD;
                    ch = textChars[y][x] != 0 ? textChars[y][x] : ' ';
                }

                if (!style.equals(lastStyle)) {
                    sb.append(RESET).append(style);
                    lastStyle = style;
                }
                sb.append(ch);
            }
            sb.append(RESET).append('\n');
        }

        sb.append(lineStart).append('\n');
        sb.append(lineStart).append(INDENT).append(" ".repeat(Math.max(0, 2 * radius - 8)))
          .append(status).append(RESET).append('\n');
        return sb.toString();
    }

    /**
     * Verilen açıdaki noktanın, çark {@code rotation} kadar dönmüşken hangi dilime düştüğünü bulur.
     *
     * @param angle    Noktanın açısı (tepeden saat yönünde, radyan).
     * @param rotation Çarkın dönüş açısı.
     * @param slice    Bir dilimin açısı.
     * @param count    Dilim sayısı.
     * @return Dilim numarası (0 ile {@code count - 1} arası).
     */
    private static int sliceAt(double angle, double rotation, double slice, int count) {
        int s = (int) (normalizeAngle(angle - rotation) / slice);
        return Math.min(s, count - 1);
    }

    /**
     * Açıyı 0 ile 2π arasına getirir (ör. -0.5 → 5.78, 7.0 → 0.72).
     *
     * @param angle Herhangi bir açı (radyan).
     * @return Aynı yönü gösteren, 0 ile 2π arasındaki açı.
     */
    private static double normalizeAngle(double angle) {
        double full = 2 * Math.PI;
        double result = angle % full;
        return (result < 0) ? result + full : result;
    }

    // =====================================================================
    // Küçük yardımcılar
    // =====================================================================

    /**
     * Metni harf harf, daktilo gibi yazdırır ve satırı bitirir.
     *
     * @param text        Yazılacak metin.
     * @param color       Metnin rengi (ANSI kodu).
     * @param millisDelay Her harften sonra beklenecek süre.
     */
    private static void typewrite(String text, String color, long millisDelay) {
        System.out.print(color);
        for (int i = 0; i < text.length(); i++) {
            System.out.print(text.charAt(i));
            System.out.flush();
            if (text.charAt(i) != ' ') {
                sleepSafely(millisDelay);
            }
        }
        System.out.println(RESET);
    }

    /**
     * Metni verilen genişliğin ortasına yerleştirir (iki yanı boşlukla doldurulur).
     *
     * @param text  Ortalanacak metin (renk kodu içermemeli).
     * @param width Toplam genişlik.
     * @return Ortalanmış metin.
     */
    private static String center(String text, int width) {
        if (text.length() >= width) {
            return text;
        }
        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;
        return " ".repeat(left) + text + " ".repeat(right);
    }

    /**
     * 256 renk paletinden bir yazı rengi kodu üretir.
     *
     * @param colorNumber 0-255 arası renk numarası.
     * @return ANSI renk kodu.
     */
    private static String color256(int colorNumber) {
        return "\u001B[38;5;" + colorNumber + "m";
    }

    /**
     * 256 renk paletinden bir zemin (arka plan) rengi kodu üretir.
     *
     * @param colorNumber 0-255 arası renk numarası.
     * @return ANSI zemin rengi kodu.
     */
    private static String background(int colorNumber) {
        return "\u001B[48;5;" + colorNumber + "m";
    }

    /**
     * İmleci verilen satır sayısı kadar yukarı taşıyan ANSI kodunu üretir.
     *
     * @param lines Kaç satır yukarı çıkılacağı.
     * @return ANSI kodu.
     */
    private static String cursorUp(int lines) {
        return "\u001B[" + lines + "A";
    }

    /**
     * Kullanıcı animasyon sırasında Ctrl+C ile çıkarsa imlecin gizli kalmaması için
     * program kapanırken imleci geri getiren bir kanca ekler (yalnızca bir kez).
     */
    private static void installCursorRestoreHook() {
        if (cursorHookInstalled) {
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }));
        cursorHookInstalled = true;
    }

    /**
     * Animasyonlar için kısa bir süre bekler; bekleme kesilirse kesinti bilgisini korur.
     *
     * @param millis Bekleme süresi (milisaniye).
     */
    public static void sleepSafely(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
