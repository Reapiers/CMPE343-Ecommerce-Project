import java.io.Console;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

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

    /** Logonun ana rengi: altın sarısı (256 renk paletinde 220). Harflerin dolu kısmı (█) bu renkle boyanır. */
    private static final int GOLD = 220;

    /** Logonun gölge rengi: koyu altın (256 renk paletinde 136). Harflerin kenar çizgileri (╗ ═ ║ ...) bu renktedir. */
    private static final int DARK_GOLD = 136;

    /** Slogan ve açıklama yazıları için açık gri (256 renk paletinde 250). */
    private static final int SOFT_GRAY = 250;

    /** Tarama ışığının ve parlama efektinin rengi: neredeyse beyaz açık sarı (256 renk paletinde 230). */
    private static final int LIGHT = 230;

    /** Şifre çözme efektinde harflerin yerinde titreşen "parazit" karakterleri. */
    private static final char[] NOISE_CHARS = {'░', '▒', '▓'};

    /** Parazitin renkleri: koyu gri ve soluk mor (256 renk paletinden). */
    private static final int[] NOISE_COLORS = {238, 60, 240};

    /** "HASSMARKT" yazısının büyük harfli ASCII logosu (6 satır, 76 karakter genişlik). */
    private static final String[] LOGO = {
        "██╗  ██╗ █████╗ ███████╗███████╗███╗   ███╗ █████╗ ██████╗ ██╗  ██╗████████╗",
        "██║  ██║██╔══██╗██╔════╝██╔════╝████╗ ████║██╔══██╗██╔══██╗██║ ██╔╝╚══██╔══╝",
        "███████║███████║███████╗███████╗██╔████╔██║███████║██████╔╝█████╔╝    ██║   ",
        "██╔══██║██╔══██║╚════██║╚════██║██║╚██╔╝██║██╔══██║██╔══██╗██╔═██╗    ██║   ",
        "██║  ██║██║  ██║███████║███████║██║ ╚═╝ ██║██║  ██║██║  ██║██║  ██╗   ██║   ",
        "╚═╝  ╚═╝╚═╝  ╚═╝╚══════╝╚══════╝╚═╝     ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝   ╚═╝   "
    };

    /**
     * HASSMARKT'ın amblemi: tabelalı, çizgili tenteli küçük bir market (10 satır, 33 karakter).
     * Kapının üzerindeki {@code %DOOR%} yerine "OPEN" ya da "CLOSED" tabelası yazılır.
     * Sadece Windows konsol yazı tiplerinde bulunan karakterler kullanılmıştır.
     */
    private static final String[] EMBLEM = {
        "   ╔═════════════════════════╗   ",
        "   ║  ♦ H A S S M A R K T ♦  ║   ",
        "   ╚══╤═══════════════════╤══╝   ",
        "█████████████████████████████████",
        "▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀▀█▀",
        " │ ┌──────┐ ┌───────┐ ┌──────┐ │ ",
        " │ │ ▪●▪● │ │%DOOR%│ │ ●▪●▪ │ │ ",
        " │ │──────│ │     • │ │──────│ │ ",
        " │ └──────┘ │       │ └──────┘ │ ",
        "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀"
    };

    /** Amblemde kapı tabelasının bulunduğu satır. */
    private static final int EMBLEM_DOOR_ROW = 6;

    /** Market açıkken kapıda yazan tabela (7 karakter). */
    private static final String DOOR_OPEN = " OPEN  ";

    /** Market kapalıyken kapıda yazan tabela (7 karakter). */
    private static final String DOOR_CLOSED = "CLOSED ";

    /**
     * Kapanışta logoyu toplayan alışveriş arabası (6 satır, logo ile aynı yükseklik).
     * {@code ░} sepetin boş gözleri, {@code +} dönen tekerleklerin göbeğidir.
     */
    private static final String[] CART = {
        "▄▄             ",
        " ▀█▄▄▄▄▄▄▄▄▄▄▄ ",
        "   █░░░░░░░░░█ ",
        "    █░░░░░░░█  ",
        "     █▄▄▄▄▄▄▀  ",
        "     (+)  (+)  "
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

    /** Ortalanan içeriğin (menüler, logo) yaklaşık genişliği. */
    private static final int CONTENT_WIDTH = 80;

    /** Ortalama için sol kenar boşluğu (karakter); 0 ise ortalama kapalıdır. */
    private static int leftMargin = 0;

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
     * Verilen başlığı oyun menüsü gibi mavi çift çizgili bir kutunun ortasına yazdırır.
     *
     * @param title Bölüm başlığı.
     */
        public static void printSectionHeader(String title) {
        String text = (title == null) ? "" : title.trim();
        int innerWidth = LOGO[0].length() - 2;
        System.out.println();
        System.out.println(INDENT + BLUE + BOLD + "╔" + "═".repeat(innerWidth) + "╗" + RESET);
        System.out.println(INDENT + BLUE + BOLD + "║" + RESET + CYAN + BOLD + center(text, innerWidth) + RESET
                + BLUE + BOLD + "║" + RESET);
        System.out.println(INDENT + BLUE + BOLD + "╚" + "═".repeat(innerWidth) + "╝" + RESET);
    }

    /**
     * Oyun menüsü görünümünde bir menü seçeneği yazdırır: numara altın renkli köşeli
     * parantez içinde, yanında seçeneğin adı. Örnek: {@code      [1]  Login}
     *
     * @param key   Seçeneğin numarası ya da harfi (ör. {@code "1"}, {@code "0"}).
     * @param label Seçeneğin adı.
     * @param color Seçenek adının rengi (ör. {@link #WHITE}; çıkış/geri için {@link #RED}).
     */
    public static void printMenuOption(String key, String label, String color) {
        System.out.println("      " + color256(GOLD) + BOLD + "[" + key + "]" + RESET
                + "  " + color + label + RESET);
    }

    /**
     * Mavi renkli tek bir yatay ayırıcı çizgi yazdırır.
     */
    public static void printDivider() {
        System.out.println(INDENT + BLUE + "-".repeat(LOGO[0].length()) + RESET);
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
            CenteredOutputStream.startNewLine();   // imleç sol üstte: sıradaki yazı kenar boşluğuyla başlasın
        } else {
            System.out.println();
        }
    }

    /**
     * Bütün uygulamayı terminal penceresinin ortasına kaydırır. {@code run.bat} pencerenin
     * genişliğini {@code -Dui.columns=...} ile bildirir; buna göre bir sol kenar boşluğu
     * hesaplanır ve {@code System.out} / {@code System.err} bu boşluğu her satırın başına
     * ekleyen {@link CenteredOutputStream} ile değiştirilir.
     * <p>
     * Logo ve menüler pencerenin tam ortasına gelir. Pencereye sığmayacak kadar geniş satırlar
     * (ör. ürün tabloları) {@link CenteredOutputStream} tarafından sığacak kadar sola çekilir.
     * Pencere darsa ya da program IntelliJ'de çalışıyorsa hiçbir şey değişmez.
     * </p>
     *
     * @param charset Konsolun kullandığı karakter kodlaması (Main'in seçtiği).
     */
    public static void enableCenteredLayout(Charset charset) {
        int columns = Integer.getInteger("ui.columns", 0);
        if (!isAnimatedTerminal() || columns <= 0) {
            return;
        }
        leftMargin = Math.max(0, (columns - CONTENT_WIDTH) / 2);
        if (leftMargin == 0) {
            return;
        }
        boolean utf8 = charset.name().equalsIgnoreCase("UTF-8");
        System.setOut(new PrintStream(new CenteredOutputStream(System.out, leftMargin, columns, utf8), true, charset));
        System.setErr(new PrintStream(new CenteredOutputStream(System.err, leftMargin, columns, utf8), true, charset));
    }

    /**
     * Sol kenar boşluğu kadar boşluk döndürür. {@code System.out} dışından ekrana yazan
     * yerler (ör. gizli şifre sorusu) kendi yazılarını bununla ortalar.
     *
     * @return Kenar boşluğu kadar boşluk (ortalama kapalıysa boş metin).
     */
    public static String marginSpaces() {
        return " ".repeat(leftMargin);
    }

    /**
     * Ekranın en üstüne hareketsiz, altın renkli HASSMARKT logosunu basar.
     * Ana menü her açıldığında başlık olarak kullanılır.
     */
    public static void printLogo() {
        System.out.println();
        printGoldLogo();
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
     * Terminalde: ekran temizlenir, önce market amblemi yukarıdan aşağı çizilir ve kapı
     * tabelası "CLOSED"dan "OPEN"a döner ({@link #buildEmblem()}). Sonra logonun yerinde
     * parazit belirir ve soldan sağa geçen tarama ışığıyla altın harflere dönüşür
     * ({@link #decodeLogo()}), üzerinden bir ışık yansıması geçer ({@link #shineLogo()}),
     * slogan daktilo gibi yazılıp altı çizilir ve bir yükleme çubuğu dolar (~5 saniye).
     * IntelliJ'de: amblem, altın renkli logo, slogan ve basit bir yükleme çubuğu gösterilir.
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
            buildEmblem();
            System.out.println();
            decodeLogo();
            shineLogo();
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
     * Terminalde amblem ve logo belirir; bir alışveriş arabası gelip logonun harflerini
     * toplar ({@link #cartEatsLogo()}), marketin kapı tabelası "CLOSED"a döner ve boşalan
     * alana teşekkür mesajı daktilo gibi yazılır.
     */
    public static void playShutdownAnimation() {
        System.out.println();
        if (!isAnimatedTerminal()) {
            printEmblem(false);
            System.out.println();
            printGoldLogo();
            System.out.println();
            System.out.println(color256(GOLD) + BOLD + INDENT
                    + center("Thank you for shopping at " + BRAND_NAME + "! See you soon.", LOGO[0].length())
                    + RESET);
            System.out.println();
            return;
        }

        clearScreen();
        System.out.println();
        System.out.print(HIDE_CURSOR);
        try {
            printEmblem(true);
            System.out.println();
            printGoldLogo();
            sleepSafely(400);
            cartEatsLogo();
            sleepSafely(200);
            // Market kapanır: kapı tabelası "CLOSED" olur (tabela, logonun üstündeki boş satırın da üstünde).
            redrawEmblemDoor(false, EMBLEM.length - EMBLEM_DOOR_ROW + 1 + LOGO.length);
            sleepSafely(350);
            // Boşalan logo alanının ortasına veda mesajı yazılır.
            System.out.print(cursorUp(LOGO.length / 2));
            typewrite(INDENT + center("Thank you for shopping at " + BRAND_NAME + "! See you soon.",
                    LOGO[0].length()), color256(GOLD) + BOLD, 18);
            System.out.print("\n".repeat(LOGO.length / 2));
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
        printEmblem(true);
        System.out.println();
        printGoldLogo();
        System.out.println();
        System.out.print(color256(SOFT_GRAY) + INDENT + "Initializing modules: [" + RESET);
        for (int i = 0; i < 20; i++) {
            System.out.print(color256(GOLD) + "#" + RESET);
            System.out.flush();
            sleepSafely(35);
        }
        System.out.println(color256(SOFT_GRAY) + "] " + color256(GOLD) + "100%" + RESET);
        System.out.println();
    }

    /**
     * "Şifre çözme" efekti: logonun yerinde önce titreşen bir parazit belirir. Sonra soldan
     * sağa beyaz bir tarama ışığı geçer; ışığın geçtiği yerde parazit altın harflere dönüşür.
     * Her karede 6 satır yeniden çizilir; son karede imleç logonun altında kalır.
     */
    private static void decodeLogo() {
        Random random = new Random();
        int width = LOGO[0].length();
        int noiseOnlyFrames = 8;                                  // tarama başlamadan önce sadece parazit
        int totalFrames = noiseOnlyFrames + (width + 6) / 2 + 1;  // ışık her karede 2 sütun ilerler

        for (int frame = 0; frame < totalFrames; frame++) {
            int scanColumn = (frame - noiseOnlyFrames) * 2;       // tarama ışığının bulunduğu sütun
            String text = "";
            for (int row = 0; row < LOGO.length; row++) {
                String line = INDENT;
                for (int col = 0; col < width; col++) {
                    char target = LOGO[row].charAt(col);
                    if (target == ' ') {
                        line += ' ';                                           // logonun boşlukları boş kalır
                    } else if (col < scanColumn - 2) {
                        line += color256(target == '█' ? GOLD : DARK_GOLD) + target;   // çözüldü: altın
                    } else if (col <= scanColumn) {
                        line += color256(LIGHT) + BOLD + target + RESET;               // tarama ışığı
                    } else {
                        int noise = random.nextInt(NOISE_CHARS.length);
                        line += color256(NOISE_COLORS[random.nextInt(NOISE_COLORS.length)])
                                + NOISE_CHARS[noise];                                  // henüz parazit
                    }
                }
                text += line + RESET + "\n";
            }
            if (frame < totalFrames - 1) {
                text += cursorUp(LOGO.length);
            }
            System.out.print(text);
            System.out.flush();
            sleepSafely(28);
        }
    }

    /**
     * Logonun üzerinden çapraz bir ışık yansıması geçirir (metal yüzeydeki parlama gibi).
     * Işık bandının içindeki dolu harf kısımları kısa bir süre açık renge döner.
     * Başlarken imleç logonun altındadır, bitince yine oraya döner.
     */
    private static void shineLogo() {
        int width = LOGO[0].length();
        int bandWidth = 5;
        System.out.print(cursorUp(LOGO.length));
        for (int position = -LOGO.length * 2; position <= width + bandWidth; position += 3) {
            String text = "";
            for (int row = 0; row < LOGO.length; row++) {
                String line = INDENT;
                for (int col = 0; col < width; col++) {
                    char target = LOGO[row].charAt(col);
                    int diagonal = col + row * 2;     // satır aşağı indikçe ışık biraz sağa kayar: çapraz görünür
                    boolean inBand = (diagonal >= position && diagonal < position + bandWidth);
                    if (target == ' ') {
                        line += ' ';
                    } else if (inBand && target == '█') {
                        line += color256(LIGHT) + BOLD + target + RESET;
                    } else {
                        line += color256(target == '█' ? GOLD : DARK_GOLD) + target;
                    }
                }
                text += line + RESET + "\n";
            }
            text += cursorUp(LOGO.length);
            System.out.print(text);
            System.out.flush();
            sleepSafely(22);
        }
        printGoldLogo();   // son hali: ışıksız altın logo; imleç logonun altında kalır
    }

    /**
     * Sloganın altına, ortadan iki yana doğru uzayan ince altın bir çizgi çizer.
     *
     * @param length Çizginin son uzunluğu (karakter).
     */
    private static void drawUnderline(int length) {
        int width = LOGO[0].length();
        for (int half = 1; half <= length / 2; half++) {
            int left = (width - half * 2) / 2;
            System.out.print("\r" + INDENT + " ".repeat(left) + color256(DARK_GOLD)
                    + "─".repeat(half * 2) + RESET);
            System.out.flush();
            sleepSafely(12);
        }
        System.out.println();
    }

    /**
     * Kapanış efekti: soldan bir alışveriş arabası gelir ve logonun harflerini sütun sütun
     * "toplar". Toplanan harfler sepeti alttan yukarı doldurur, tekerlekler dönerek ilerler
     * ve araba sağdan çıkıp gider. Başlarken imleç logonun altındadır; her karede logonun
     * 6 satırı yeniden çizilir ve sonunda imleç yine logonun altında, boş alanın altında kalır.
     */
    private static void cartEatsLogo() {
        int width = LOGO[0].length();
        int cartWidth = CART[0].length();
        int bottomCells = countChar(CART[3], '░');                   // sepet önce alttan dolar
        int totalCells = bottomCells + countChar(CART[2], '░');
        int frame = 0;

        for (int x = -cartWidth; x < width + 2; x += 2) {          // x: arabanın sol kenarı
            int eatenUpTo = Math.max(0, Math.min(width, x + cartWidth - 1));
            int filled = totalCells * eatenUpTo / width;
            String text = cursorUp(LOGO.length);
            for (int row = 0; row < LOGO.length; row++) {
                int rowFill = 0;
                if (row == 3) {
                    rowFill = Math.min(filled, bottomCells);
                } else if (row == 2) {
                    rowFill = Math.max(0, filled - bottomCells);
                }
                int meshSeen = 0;
                String line = INDENT;
                for (int col = 0; col < width; col++) {
                    int cartCol = col - x;
                    char cartChar = (cartCol >= 0 && cartCol < cartWidth) ? CART[row].charAt(cartCol) : ' ';
                    if (cartChar == '░') {
                        boolean full = meshSeen < rowFill;              // toplanan harfler sepette
                        meshSeen++;
                        line += full ? color256(GOLD) + '▓' : color256(238) + '░';
                    } else if (cartChar == '+') {
                        line += color256(244) + (frame % 2 == 0 ? '+' : 'x');   // dönen tekerlek
                    } else if (cartChar != ' ') {
                        line += color256(row == 0 ? GOLD : 250) + cartChar;     // araba gövdesi
                    } else if (col < eatenUpTo) {
                        line += ' ';                                            // toplanmış sütun
                    } else {
                        char target = LOGO[row].charAt(col);
                        line += (target == ' ') ? " " : color256(target == '█' ? GOLD : DARK_GOLD) + target;
                    }
                }
                text += line + RESET + "\n";
            }
            System.out.print(text);
            System.out.flush();
            sleepSafely(30);
            frame++;
        }
    }

    /**
     * Bir metinde verilen karakterin kaç kez geçtiğini sayar.
     *
     * @param text Aranacak metin.
     * @param ch   Sayılacak karakter.
     * @return Karakterin metindeki sayısı.
     */
    private static int countChar(String text, char ch) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ch) {
                count++;
            }
        }
        return count;
    }

    /**
     * Market amblemini satır satır, yukarıdan aşağı "inşa ederek" çizer. Kapı tabelası
     * önce sönük "CLOSED" yazar; sonra neon tabela gibi birkaç kez yanıp söner ve
     * "OPEN" olarak kalır. Bitince imleç amblemin altındadır.
     */
    private static void buildEmblem() {
        for (int row = 0; row < EMBLEM.length; row++) {
            System.out.println(emblemLine(row, false));
            System.out.flush();
            sleepSafely(45);
        }

        int rowsBelowDoor = EMBLEM.length - EMBLEM_DOOR_ROW;
        boolean[] flicker = {true, false, true, false, true};
        for (int i = 0; i < flicker.length; i++) {
            redrawEmblemDoor(flicker[i], rowsBelowDoor);
            sleepSafely(flicker[i] ? 130 : 70);
        }
    }

    /**
     * Amblemin sadece kapı tabelası satırını yeniden çizer ve imleci eski yerine döndürür.
     *
     * @param open          {@code true} ise "OPEN", {@code false} ise "CLOSED" yazılır.
     * @param rowsBelowDoor İmlecin, tabela satırının kaç satır altında olduğu.
     */
    private static void redrawEmblemDoor(boolean open, int rowsBelowDoor) {
        System.out.print(cursorUp(rowsBelowDoor) + emblemLine(EMBLEM_DOOR_ROW, open)
                + "\n" + "\n".repeat(rowsBelowDoor - 1));
        System.out.flush();
    }

    /**
     * Market amblemini hareketsiz olarak bir kez yazdırır.
     *
     * @param open Kapı tabelasında "OPEN" mı ({@code true}) "CLOSED" mı yazacağı.
     */
    private static void printEmblem(boolean open) {
        for (int row = 0; row < EMBLEM.length; row++) {
            System.out.println(emblemLine(row, open));
        }
    }

    /**
     * Amblemin bir satırını logonun ortasına hizalayıp renklendirir: tabela ve harfler
     * altın, tente altın-krem çizgili, dükkanın duvarları gri olur.
     *
     * @param row  Amblem satırı (0-9).
     * @param open Kapı tabelasında "OPEN" mı ({@code true}) "CLOSED" mı yazacağı.
     * @return Girintisi ve renk kodları eklenmiş satır.
     */
    private static String emblemLine(int row, boolean open) {
        String line = EMBLEM[row].replace("%DOOR%", open ? DOOR_OPEN : DOOR_CLOSED);
        String result = INDENT + " ".repeat((LOGO[0].length() - line.length()) / 2);
        String lastStyle = "";
        for (int col = 0; col < line.length(); col++) {
            char ch = line.charAt(col);
            String style;
            if (ch == ' ') {
                result += ch;
                continue;
            } else if (row == 3 || row == 4) {
                style = color256((col / 3) % 2 == 0 ? GOLD : LIGHT);           // çizgili tente
            } else if (row == EMBLEM.length - 1) {
                style = color256(239);                                         // kaldırım
            } else if (Character.isLetter(ch)) {
                boolean lit = (row < 3) || open;                               // kapalı tabela sönük
                style = lit ? color256(GOLD) + BOLD : color256(244);
            } else if (ch == '♦' || ch == '●') {
                style = color256(LIGHT);
            } else if (ch == '▪' || ch == '•') {
                style = color256(GOLD);
            } else if (row < 3) {
                style = color256(DARK_GOLD);                                   // tabela çerçevesi
            } else {
                style = color256(244);                                         // dükkanın duvarları
            }
            if (!style.equals(lastStyle)) {
                result += RESET + style;
                lastStyle = style;
            }
            result += ch;
        }
        return result + RESET;
    }

    /**
     * Logoyu hareketsiz, iki tonlu altın renkte bir kez yazdırır.
     */
    private static void printGoldLogo() {
        for (String line : LOGO) {
            System.out.println(INDENT + goldLine(line));
        }
    }

    /**
     * Bir logo satırını iki tonlu altın renge boyar: harflerin dolu kısmı ({@code █})
     * parlak altın, kenar/gölge çizgileri koyu altın olur. Böylece logo 3 boyutlu görünür.
     *
     * @param text Boyanacak logo satırı.
     * @return Renk kodları eklenmiş metin.
     */
    private static String goldLine(String text) {
        String result = "";
        int lastColor = -1;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int color = (ch == '█') ? GOLD : DARK_GOLD;
            if (ch != ' ' && color != lastColor) {
                result += color256(color);
                lastColor = color;
            }
            result += ch;
        }
        return result + RESET;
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
            String bar = color256(GOLD) + "█".repeat(i) + FRAME_GRAY + "░".repeat(barWidth - i) + RESET;
            System.out.print("\r" + CLEAR_LINE + INDENT + "  " + bar + "  "
                    + color256(GOLD) + BOLD + String.format(Locale.ROOT, "%3d%%", percent) + RESET
                    + color256(SOFT_GRAY) + "  " + step + "..." + RESET);
            System.out.flush();
            sleepSafely(32);
        }
        System.out.println();
    }

    // =====================================================================
    // Sipariş kutlaması (CartAndOrderService.checkout burayı çağırır)
    // =====================================================================

    /** Başarım kutusunun solundaki küçük kupa çizimi (4 satır). */
    private static final String[] TROPHY = {
        " .-===-. ",
        " |  ♦  | ",
        "  '. .'  ",
        "   _|_   "
    };

    /** Sipariş sonrası rastgele seçilen başarım adları ({@link #ACHIEVEMENT_LINES} ile aynı sırada). */
    private static final String[] ACHIEVEMENT_TITLES = {
        "Big Spender",
        "Cash Is King",
        "Retail Therapy",
        "Speedrunner",
        "Terminal Shopper",
        "Zero Exceptions",
        "Merge Conflict Free",
        "Professor Approved"
    };

    /** Her başarımın altına yazılan esprili cümle. */
    private static final String[] ACHIEVEMENT_LINES = {
        "Your wallet has left the chat.",
        "Cash on delivery: the money is still yours... for now.",
        "Feeling better? Your cart certainly does.",
        "Checkout completed faster than our code compiles.",
        "Who needs a mouse anyway?",
        "No exceptions were thrown during this purchase.",
        "Order committed. No merge conflicts this time.",
        "Professors watching? This is where the bonus points go."
    };

    /** Siparişi götüren kargo kamyonu (4 satır, sağa doğru gider). */
    private static final String[] TRUCK = {
        "┌───────────┐      ",
        "│ HASSMARKT ├───┐  ",
        "│  EXPRESS  │ ▪ └┐ ",
        "└(+)────(+)─┴─(+)┘ "
    };

    /**
     * Sipariş tamamlandığında oyunlardaki gibi bir kutlama gösterir: rastgele seçilen
     * esprili bir "ACHIEVEMENT UNLOCKED" kutusu açılır, altından HASSMARKT kargo kamyonu
     * geçer ve "Your order is on its way!" yazılır (~3 saniye).
     * IntelliJ'de aynı kutu ve kamyon hareketsiz olarak gösterilir.
     */
    public static void playOrderCelebration() {
        int pick = new Random().nextInt(ACHIEVEMENT_TITLES.length);
        String title = ACHIEVEMENT_TITLES[pick];
        String quote = "\"" + ACHIEVEMENT_LINES[pick] + "\"";
        int width = LOGO[0].length();
        String message = INDENT + center("Your order is on its way!", width);

        System.out.println();
        if (!isAnimatedTerminal()) {
            printLines(achievementBox(title, quote, title.length() + quote.length(), GOLD));
            printLines(truckFrame((width - TRUCK[0].length()) / 2, 0));
            System.out.println(color256(GOLD) + BOLD + message + RESET);
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int boxRows = 6;
            System.out.print("\n".repeat(boxRows));
            // Başarım adı ve cümlesi kutunun içinde daktilo gibi yazılır.
            int total = title.length() + quote.length();
            for (int shown = 0; shown <= total + 2; shown += 3) {
                System.out.print(cursorUp(boxRows));
                printLines(achievementBox(title, quote, shown, LIGHT));
                System.out.flush();
                sleepSafely(25);
            }
            // Çerçeve üç kez parlar.
            for (int flash = 0; flash < 6; flash++) {
                System.out.print(cursorUp(boxRows));
                printLines(achievementBox(title, quote, total, flash % 2 == 0 ? GOLD : LIGHT));
                System.out.flush();
                sleepSafely(90);
            }

            // Kargo kamyonu soldan sağa geçer.
            int truckRows = TRUCK.length + 1;
            System.out.print("\n".repeat(truckRows));
            int frame = 0;
            for (int x = -TRUCK[0].length(); x < width + 6; x += 2) {
                System.out.print(cursorUp(truckRows));
                printLines(truckFrame(x, frame));
                System.out.flush();
                sleepSafely(25);
                frame++;
            }
            typewrite(message, color256(GOLD) + BOLD, 15);
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Başarım kutusunun 6 satırını hazırlar.
     *
     * @param title       Başarımın adı.
     * @param quote       Tırnak içindeki esprili cümle.
     * @param shown       Başarım adı ve cümleden şimdiye kadar yazılmış harf sayısı.
     * @param borderColor Çerçevenin rengi (256 renk numarası).
     * @return Renklendirilmiş kutu satırları.
     */
    private static String[] achievementBox(String title, String quote, int shown, int borderColor) {
        int inner = LOGO[0].length() - 2;
        String border = color256(borderColor) + BOLD;
        String titlePart = title.substring(0, Math.min(shown, title.length()));
        String quotePart = quote.substring(0, Math.max(0, Math.min(shown - title.length(), quote.length())));
        String header = "ACHIEVEMENT UNLOCKED";
        String xp = "+343 XP";

        String[] lines = new String[6];
        lines[0] = INDENT + border + "╔" + "═".repeat(inner) + "╗" + RESET;
        lines[1] = boxRow(TROPHY[0], color256(GOLD) + BOLD + header + RESET
                + " ".repeat(inner - 13 - header.length() - xp.length() - 2)
                + color256(DARK_GOLD) + BOLD + xp + RESET, header.length()
                + (inner - 13 - header.length() - xp.length() - 2) + xp.length(), border);
        lines[2] = boxRow(TROPHY[1], color256(LIGHT) + BOLD + titlePart + RESET, titlePart.length(), border);
        lines[3] = boxRow(TROPHY[2], color256(SOFT_GRAY) + quotePart + RESET, quotePart.length(), border);
        lines[4] = boxRow(TROPHY[3], "", 0, border);
        lines[5] = INDENT + border + "╚" + "═".repeat(inner) + "╝" + RESET;
        return lines;
    }

    /**
     * Başarım kutusunun bir iç satırını çizer: solda kupanın bir parçası, sağında metin.
     *
     * @param trophyPart    Kupa çiziminin bu satıra düşen parçası.
     * @param text          Renk kodları eklenmiş metin.
     * @param visibleLength Metnin ekranda kapladığı karakter sayısı.
     * @param border        Çerçevenin renk kodu.
     * @return Çerçeveli satır.
     */
    private static String boxRow(String trophyPart, String text, int visibleLength, String border) {
        int inner = LOGO[0].length() - 2;
        int used = 2 + trophyPart.length() + 2 + visibleLength;
        return INDENT + border + "║" + RESET + "  " + color256(GOLD) + trophyPart + RESET + "  " + text
                + " ".repeat(Math.max(0, inner - used)) + border + "║" + RESET;
    }

    /**
     * Kamyon animasyonunun bir karesini hazırlar: kamyon, arkasındaki egzoz dumanı ve yol.
     *
     * @param x     Kamyonun sol kenarının bulunduğu sütun (ekran dışında da olabilir).
     * @param frame Kare numarası; tekerleklerin dönmesi için kullanılır.
     * @return Renklendirilmiş 5 satır (4 satır kamyon + 1 satır yol).
     */
    private static String[] truckFrame(int x, int frame) {
        int width = LOGO[0].length();
        String[] lines = new String[TRUCK.length + 1];
        for (int row = 0; row < TRUCK.length; row++) {
            String line = INDENT;
            for (int col = 0; col < width; col++) {
                int truckCol = col - x;
                char ch = (truckCol >= 0 && truckCol < TRUCK[row].length()) ? TRUCK[row].charAt(truckCol) : ' ';
                if (ch == '+') {
                    line += color256(244) + (frame % 2 == 0 ? '+' : 'x');      // dönen tekerlek
                } else if (Character.isLetter(ch)) {
                    line += color256(row == 1 ? GOLD : DARK_GOLD) + BOLD + ch + RESET;
                } else if (ch == '▪') {
                    line += color256(LIGHT) + ch;                                // kamyonun camı
                } else if (ch != ' ') {
                    line += color256(250) + ch;
                } else if (row == TRUCK.length - 1 && truckCol == -2) {
                    line += color256(244) + '°';                                 // egzoz dumanı
                } else if (row == TRUCK.length - 1 && truckCol == -5) {
                    line += color256(240) + '·';
                } else {
                    line += ' ';
                }
            }
            lines[row] = line + RESET;
        }
        lines[TRUCK.length] = INDENT + color256(238) + "▀".repeat(width) + RESET;   // yol
        return lines;
    }

    /**
     * Verilen satırları alt alta yazdırır.
     *
     * @param lines Yazdırılacak satırlar.
     */
    private static void printLines(String[] lines) {
        for (String line : lines) {
            System.out.println(line);
        }
    }

    // =====================================================================
    // Gizli jenerik (ana menüde 343 yazılınca Main burayı çağırır)
    // =====================================================================

    /**
     * Jenerik satırları. Baştaki harf satırın biçimini belirler: {@code T} büyük başlık,
     * {@code h} bölüm başlığı, {@code n} isim, {@code s} küçük gri yazı; boş satır boşluktur.
     */
    private static final String[] CREDITS = {
        "T:HASSMARKT",
        "s:a CMPE 343 production",
        "s:Kadir Has University  -  Fall 2026",
        "",
        "h:DATABASE & AUTHENTICATION",
        "n:Berkay Kutlu",
        "",
        "h:PRODUCTS, SELLERS & CATALOG",
        "n:Emir Gündoğdu",
        "",
        "h:CART, ORDERS & COUPON WHEEL",
        "n:İsmet Hancıoğlu",
        "",
        "h:INTERFACE, ADMIN PANEL & ANIMATIONS",
        "n:Efe Deniz Işıkören",
        "",
        "h:SPECIAL THANKS",
        "s:Our professor and teaching assistants",
        "s:Every merge conflict that taught us patience",
        "s:Java, MySQL and a lot of coffee",
        "",
        "s:No products were harmed in the making of this marketplace.",
        "",
        "T:THE END"
    };

    /** Jeneriğin kaydığı pencerenin yüksekliği (satır). */
    private static final int CREDITS_WINDOW = 14;

    /**
     * Film sonlarındaki gibi kayan bir "Credits" ekranı gösterir: üstte market amblemi
     * durur, altında ekip üyeleri ve görevleri aşağıdan yukarı kayar. Pencerenin üst ve
     * alt kenarına yaklaşan satırlar soluklaşır. IntelliJ'de liste hareketsiz yazdırılır.
     */
    public static void playCredits() {
        clearScreen();
        System.out.println();
        printEmblem(true);
        System.out.println();
        if (!isAnimatedTerminal()) {
            for (int i = 0; i < CREDITS.length; i++) {
                System.out.println(creditLine(CREDITS[i], 0));
            }
            System.out.println();
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            System.out.print("\n".repeat(CREDITS_WINDOW));
            // Son satır ("THE END") pencerenin ortasına gelince kayma durur.
            int lastOffset = CREDITS.length - 1 + CREDITS_WINDOW / 2;
            for (int offset = 1; offset <= lastOffset; offset++) {
                String text = cursorUp(CREDITS_WINDOW);
                for (int row = 0; row < CREDITS_WINDOW; row++) {
                    int index = offset - CREDITS_WINDOW + row;
                    int distanceToEdge = Math.min(row, CREDITS_WINDOW - 1 - row);
                    int fade = Math.max(0, 2 - distanceToEdge);     // kenardaki 2 satır soluk
                    String entry = (index >= 0 && index < CREDITS.length) ? CREDITS[index] : "";
                    text += CLEAR_LINE + creditLine(entry, fade) + "\n";
                }
                System.out.print(text);
                System.out.flush();
                sleepSafely(150);
            }
            System.out.println();
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Bir jenerik satırını biçimine göre renklendirip logonun ortasına hizalar.
     *
     * @param entry Biçim harfi ve metinden oluşan jenerik satırı (ör. {@code "n:Berkay Kutlu"}).
     * @param fade  0 ise normal renk, 1 ise biraz soluk, 2 ise çok soluk.
     * @return Girintisi ve renk kodları eklenmiş satır.
     */
    private static String creditLine(String entry, int fade) {
        if (entry.isEmpty()) {
            return "";
        }
        char kind = entry.charAt(0);
        String text = entry.substring(2);
        String style;
        switch (kind) {
            case 'T':
                text = text.replace("", " ").trim();       // harflerin arasına boşluk: "T H E   E N D"
                style = color256(GOLD) + BOLD;
                break;
            case 'h':
                style = color256(DARK_GOLD) + BOLD;
                break;
            case 'n':
                style = color256(LIGHT) + BOLD;
                break;
            default:
                style = color256(SOFT_GRAY);
                break;
        }
        if (fade == 1) {
            style = color256(244);
        } else if (fade >= 2) {
            style = color256(238);
        }
        return INDENT + style + center(text, LOGO[0].length()) + RESET;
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
    // Admin approval / rejection / undo stamp (called by AdminService)
    // =====================================================================

    /**
     * Displays an animated colored stamp box when an admin approves, rejects,
     * or reverts a seller application (~0.7 seconds).
     *
     * @param title     Stamp heading (e.g., {@code "APPROVED"}, {@code "REJECTED"}, {@code "ACTION REVERTED"}).
     * @param subtitle  Short descriptive line displayed beneath the title.
     * @param colorCode 256-color ANSI code (green: 46, red: 196, gold: 220).
     */
    public static void playAdminStamp(String title, String subtitle, int colorCode) {
        String safeTitle = (title == null) ? "" : title.trim().toUpperCase(Locale.ROOT);
        String spacedTitle = safeTitle.replace("", " ").trim();
        int boxWidth = 56;
        int inner = boxWidth - 2;
        if (spacedTitle.length() > inner - 6) {
            spacedTitle = safeTitle;
        }
        String safeSubtitle = (subtitle == null) ? "" : subtitle.trim();
        if (safeSubtitle.length() > inner - 4) {
            safeSubtitle = safeSubtitle.substring(0, inner - 7) + "...";
        }
        String pad = INDENT + " ".repeat(Math.max(0, (LOGO[0].length() - boxWidth) / 2));

        System.out.println();
        if (!isAnimatedTerminal()) {
            printStampBox(pad, inner, spacedTitle, safeSubtitle, colorCode, colorCode);
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int rows = 5;
            System.out.print("\n".repeat(rows));

            // 1) Expand the frame outward from the center (stamp impact)
            for (int step = 1; step <= 5; step++) {
                int curInner = Math.max(8, inner * step / 5);
                String curPad = INDENT + " ".repeat(Math.max(0, (LOGO[0].length() - (curInner + 2)) / 2));
                String border = color256(LIGHT) + BOLD;
                System.out.print(cursorUp(rows));
                System.out.println(CLEAR_LINE + curPad + border + "╔" + "═".repeat(curInner) + "╗" + RESET);
                System.out.println(CLEAR_LINE + curPad + border + "║" + " ".repeat(curInner) + "║" + RESET);
                System.out.println(CLEAR_LINE + curPad + border + "║" + " ".repeat(curInner) + "║" + RESET);
                System.out.println(CLEAR_LINE + curPad + border + "║" + " ".repeat(curInner) + "║" + RESET);
                System.out.println(CLEAR_LINE + curPad + border + "╚" + "═".repeat(curInner) + "╝" + RESET);
                System.out.flush();
                sleepSafely(28);
            }

            // 2) Flash the stamp three times and settle on its target color
            for (int flash = 0; flash < 6; flash++) {
                boolean bright = (flash % 2 == 0);
                int c = bright ? LIGHT : colorCode;
                System.out.print(cursorUp(rows));
                printStampBox(pad, inner, spacedTitle, safeSubtitle, c, bright ? LIGHT : colorCode);
                System.out.flush();
                sleepSafely(85);
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Renders the five lines of the admin stamp box.
     *
     * @param pad         Left padding spaces for horizontal alignment.
     * @param inner       Inner box width in characters.
     * @param spacedTitle Formatted stamp title.
     * @param subtitle    Descriptive subtitle text.
     * @param borderColor 256-color ANSI code for the border.
     * @param titleColor  256-color ANSI code for the title.
     */
    private static void printStampBox(String pad, int inner, String spacedTitle,
                                      String subtitle, int borderColor, int titleColor) {
        String border = color256(borderColor) + BOLD;
        String lineStart = isAnimatedTerminal() ? CLEAR_LINE : "";
        System.out.println(lineStart + pad + border + "╔" + "═".repeat(inner) + "╗" + RESET);
        System.out.println(lineStart + pad + border + "║" + " ".repeat(inner) + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(titleColor) + BOLD + center("♦  " + spacedTitle + "  ♦", inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(SOFT_GRAY) + center(subtitle, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "╚" + "═".repeat(inner) + "╝" + RESET);
    }

        // =====================================================================
    // Product star rating animation (called by CartAndOrderService)
    // =====================================================================

    /**
     * Displays an animated 5-star rating card where stars light up one by one
     * up to the customer's chosen score, followed by the updated average rating (~0.7 seconds).
     *
     * @param productName Rated product's display name.
     * @param score       Customer's rating from 1 to 5.
     * @param newAvg      Updated product average rating after saving.
     */
    public static void playStarRating(String productName, int score, double newAvg) {
        int clampedScore = Math.max(0, Math.min(5, score));
        int boxWidth = 56;
        int inner = boxWidth - 2;
        String safeName = (productName == null) ? "" : productName.trim();
        if (safeName.length() > inner - 4) {
            safeName = safeName.substring(0, inner - 7) + "...";
        }
        String stats = String.format(Locale.ROOT,
                "Your Rating: %d / 5   |   New Avg: %.2f / 5.00", clampedScore, newAvg);
        String pad = INDENT + " ".repeat(Math.max(0, (LOGO[0].length() - boxWidth) / 2));

        System.out.println();
        if (!isAnimatedTerminal()) {
            printStarRatingBox(pad, inner, safeName, clampedScore, -1, stats, GOLD);
            playRatingReaction(clampedScore);
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int rows = 6;
            System.out.print("\n".repeat(rows));

            // 1) Start with all 5 slots empty
            System.out.print(cursorUp(rows));
            printStarRatingBox(pad, inner, safeName, 0, -1, stats, DARK_GOLD);
            System.out.flush();
            sleepSafely(80);

            // 2) Light up each earned star one by one with a bright flash
            for (int filled = 1; filled <= clampedScore; filled++) {
                System.out.print(cursorUp(rows));
                printStarRatingBox(pad, inner, safeName, filled, filled, stats, DARK_GOLD);
                System.out.flush();
                sleepSafely(65);

                System.out.print(cursorUp(rows));
                printStarRatingBox(pad, inner, safeName, filled, -1, stats, GOLD);
                System.out.flush();
                sleepSafely(55);
            }

            // 3) Brief border celebration flash
            for (int flash = 0; flash < 2; flash++) {
                System.out.print(cursorUp(rows));
                printStarRatingBox(pad, inner, safeName, clampedScore, -1, stats, flash == 0 ? LIGHT : GOLD);
                System.out.flush();
                sleepSafely(85);
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
        playRatingReaction(clampedScore);
    }

    /**
     * Renders the six lines of the star rating card.
     *
     * @param pad         Left padding spaces for horizontal alignment.
     * @param inner       Inner box width in characters.
     * @param productName Product name displayed in the card.
     * @param filledCount Number of filled stars (0-5).
     * @param flashIndex  1-based star index currently flashing bright, or {@code -1} for none.
     * @param statsLine   Footer line showing the user's score and updated average.
     * @param borderColor 256-color ANSI code for the border.
     */
    private static void printStarRatingBox(String pad, int inner, String productName,
                                           int filledCount, int flashIndex,
                                           String statsLine, int borderColor) {
        String border = color256(borderColor) + BOLD;
        String lineStart = isAnimatedTerminal() ? CLEAR_LINE : "";

        // 5 slots of 5 chars + 4 gaps of 2 spaces = 33 visible characters
        StringBuilder stars = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            if (i > 1) {
                stars.append("  ");
            }
            if (i == flashIndex) {
                stars.append(color256(LIGHT)).append(BOLD).append("[ * ]").append(RESET);
            } else if (i <= filledCount) {
                stars.append(color256(GOLD)).append(BOLD).append("[ * ]").append(RESET);
            } else {
                stars.append(color256(240)).append("[ · ]").append(RESET);
            }
        }
        int starLeft = (inner - 33) / 2;
        int starRight = inner - 33 - starLeft;

        System.out.println(lineStart + pad + border + "╔" + "═".repeat(inner) + "╗" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(GOLD) + BOLD + center("♦  P R O D U C T   R A T E D  ♦", inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(LIGHT) + BOLD + center(productName, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + " ".repeat(starLeft) + stars + " ".repeat(starRight)
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(SOFT_GRAY) + center(statsLine, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "╚" + "═".repeat(inner) + "╝" + RESET);
    }

        /**
     * Plays a score-specific animated ASCII facial reaction (1 = crying, 2 = sad,
     * 3 = neutral, 4 = happy, 5 = ecstatic celebration) right below the rating card (~0.8 seconds).
     *
     * @param score Customer rating from 1 to 5.
     */
    private static void playRatingReaction(int score) {
        int width = LOGO[0].length();
        int colorCode;
        String caption;
        String[][] frames;

        switch (score) {
            case 1:
                colorCode = 196;
                caption = "\"Ouch! We will work much harder next time...\"";
                frames = new String[][]{
                    {"   .---.   ", "  ( ;_; )  ", "   '---'   ", "   ,   ,   "},
                    {"   .---.   ", "  ( T_T )  ", "   '---'   ", "   .   .   "}
                };
                break;
            case 2:
                colorCode = 208;
                caption = "\"Sorry it did not quite meet your expectations.\"";
                frames = new String[][]{
                    {"  .---.    ", " ( ._. )   ", "  '---'    ", "           "},
                    {"    .---.  ", "   ( -_- ) ", "    '---'  ", "           "}
                };
                break;
            case 3:
                colorCode = GOLD;
                caption = "\"Fair enough! Thanks for the honest feedback.\"";
                frames = new String[][]{
                    {"   .---.   ", "  ( o_o )  ", "   '---'   ", "           "},
                    {"   .---.   ", "  ( -_- )  ", "   '---'   ", "           "}
                };
                break;
            case 4:
                colorCode = 46;
                caption = "\"Awesome! So glad you enjoyed this product!\"";
                frames = new String[][]{
                    {" * .---. * ", "  ( ^_^ )  ", "   '---'   ", "           "},
                    {"   .---.   ", "+ ( ^_^ ) +", "   '---'   ", "  *     *  "}
                };
                break;
            default:
                colorCode = GOLD;
                caption = "\"WOW! 5 STARS! You just made the seller's day!\"";
                frames = new String[][]{
                    {" * .---. * ", "\\ ( ^o^ ) /", "   '---'   ", " +   *   + "},
                    {" + .---. + ", "v ( ^O^ ) v", " * '---' * ", "   *   *   "}
                };
                break;
        }

        if (!isAnimatedTerminal()) {
            for (String line : frames[0]) {
                System.out.println(INDENT + color256(colorCode) + BOLD + center(line, width) + RESET);
            }
            System.out.println(INDENT + color256(SOFT_GRAY) + center(caption, width) + RESET);
            return;
        }

        int rows = 5;
        System.out.print(HIDE_CURSOR);
        try {
            System.out.print("\n".repeat(rows));
            for (int step = 0; step < 6; step++) {
                String[] art = frames[step % frames.length];
                int c = (score == 5 && step % 2 == 1) ? LIGHT : colorCode;
                System.out.print(cursorUp(rows));
                for (String line : art) {
                    System.out.println(CLEAR_LINE + INDENT + color256(c) + BOLD
                            + center(line, width) + RESET);
                }
                System.out.println(CLEAR_LINE + INDENT + color256(SOFT_GRAY)
                        + center(caption, width) + RESET);
                System.out.flush();
                sleepSafely(130);
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

        // =====================================================================
    // Coupon discount counter & free shipping bar (called by CartAndOrderService)
    // =====================================================================

    /**
     * Displays an animated rolling price-drop card when a coupon is applied at checkout,
     * smoothly counting down from the original total to the discounted total (~0.7 seconds).
     *
     * @param couponCode    Applied coupon code.
     * @param originalTotal Order total before coupon discount.
     * @param finalTotal    Order total after coupon discount.
     * @param savedAmount   Total discount amount saved by the coupon.
     */
    public static void playCouponDiscount(String couponCode, double originalTotal,
                                          double finalTotal, double savedAmount) {
        int boxWidth = 56;
        int inner = boxWidth - 2;
        String safeCode = (couponCode == null || couponCode.trim().isEmpty()) ? "COUPON" : couponCode.trim();
        String codeLine = "Code: " + safeCode;
        if (codeLine.length() > inner - 4) {
            codeLine = codeLine.substring(0, inner - 7) + "...";
        }
        String savedLine = String.format(Locale.ROOT, "YOU SAVED $%.2f!", savedAmount);
        String pad = INDENT + " ".repeat(Math.max(0, (LOGO[0].length() - boxWidth) / 2));

        System.out.println();
        if (!isAnimatedTerminal()) {
            printCouponDiscountBox(pad, inner, codeLine, originalTotal, finalTotal, savedLine, 46, 46);
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int rows = 6;
            int frames = 16;
            System.out.print("\n".repeat(rows));

            // 1) Smooth ease-out price countdown from originalTotal to finalTotal
            for (int frame = 0; frame <= frames; frame++) {
                double t = (double) frame / frames;
                double eased = 1.0 - Math.pow(1.0 - t, 3);
                double currentTotal = originalTotal - (originalTotal - finalTotal) * eased;
                System.out.print(cursorUp(rows));
                printCouponDiscountBox(pad, inner, codeLine, originalTotal, currentTotal,
                        savedLine, GOLD, LIGHT);
                System.out.flush();
                sleepSafely(26);
            }

            // 2) Green savings confirmation flash
            for (int flash = 0; flash < 4; flash++) {
                boolean bright = (flash % 2 == 0);
                System.out.print(cursorUp(rows));
                printCouponDiscountBox(pad, inner, codeLine, originalTotal, finalTotal,
                        savedLine, bright ? LIGHT : 46, bright ? LIGHT : 46);
                System.out.flush();
                sleepSafely(80);
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Renders the six lines of the coupon discount card.
     *
     * @param pad           Left padding spaces for horizontal alignment.
     * @param inner         Inner box width in characters.
     * @param codeLine      Formatted coupon code text.
     * @param originalTotal Original total before discount.
     * @param displayTotal  Current animated total to display.
     * @param savedLine     Formatted savings highlight text.
     * @param borderColor   256-color ANSI code for the border.
     * @param accentColor   256-color ANSI code for the discounted price and savings.
     */
    private static void printCouponDiscountBox(String pad, int inner, String codeLine,
                                               double originalTotal, double displayTotal,
                                               String savedLine, int borderColor, int accentColor) {
        String border = color256(borderColor) + BOLD;
        String lineStart = isAnimatedTerminal() ? CLEAR_LINE : "";
        String priceText = String.format(Locale.ROOT, "$%.2f   -->   $%.2f", originalTotal, displayTotal);

        System.out.println(lineStart + pad + border + "╔" + "═".repeat(inner) + "╗" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(GOLD) + BOLD + center("♦  C O U P O N   A P P L I E D  ♦", inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(SOFT_GRAY) + center(codeLine, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(accentColor) + BOLD + center(priceText, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "║" + RESET
                + color256(46) + BOLD + center(savedLine, inner) + RESET
                + border + "║" + RESET);
        System.out.println(lineStart + pad + border + "╚" + "═".repeat(inner) + "╝" + RESET);
    }

    /**
     * Displays a single-line progress bar showing how close the cart subtotal is
     * to unlocking free shipping (~0.4 seconds).
     *
     * @param currentSubtotal Current VAT-inclusive cart subtotal.
     * @param threshold       Minimum subtotal required for free shipping.
     */
    public static void playFreeShippingBar(double currentSubtotal, double threshold) {
        double safeThreshold = (threshold <= 0.0) ? 1.0 : threshold;
        double ratio = Math.max(0.0, Math.min(1.0, currentSubtotal / safeThreshold));
        int barWidth = 20;
        int targetFilled = (int) Math.round(ratio * barWidth);
        boolean unlocked = currentSubtotal >= safeThreshold;
        double remaining = Math.max(0.0, safeThreshold - currentSubtotal);

        if (!isAnimatedTerminal()) {
            System.out.println(buildFreeShippingBarLine(barWidth, targetFilled,
                    (int) Math.round(ratio * 100.0), unlocked, remaining));
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int steps = Math.max(1, targetFilled);
            for (int filled = 0; filled <= targetFilled; filled++) {
                int pct = (int) Math.round((filled * 100.0) / barWidth);
                if (filled == targetFilled) {
                    pct = (int) Math.round(ratio * 100.0);
                }
                System.out.print("\r" + CLEAR_LINE
                        + buildFreeShippingBarLine(barWidth, filled, pct, unlocked && filled == targetFilled, remaining));
                System.out.flush();
                sleepSafely(Math.max(12, 320 / steps));
            }
            System.out.println();
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Builds the formatted single-line free-shipping progress bar string.
     *
     * @param barWidth  Total bar width in block characters.
     * @param filled    Number of filled blocks.
     * @param percent   Percentage to display (0-100).
     * @param unlocked  {@code true} if free shipping threshold has been reached.
     * @param remaining Dollar amount remaining to unlock free shipping.
     * @return Formatted ANSI string ready to print.
     */
    private static String buildFreeShippingBarLine(int barWidth, int filled, int percent,
                                                   boolean unlocked, double remaining) {
        int barColor = unlocked ? 46 : GOLD;
        String bar = color256(barColor) + "█".repeat(filled) + FRAME_GRAY + "░".repeat(barWidth - filled) + RESET;
        String status = unlocked
                ? (color256(46) + BOLD + "UNLOCKED - FREE SHIPPING!" + RESET)
                : String.format(Locale.ROOT, "%s($%.2f more for FREE)%s", color256(SOFT_GRAY), remaining, RESET);
        return String.format(Locale.ROOT, "  %-34s : [%s] %s%3d%%%s  %s",
                "Free Shipping Progress", bar, color256(barColor) + BOLD, percent, RESET, status);
    }

        // =====================================================================
    // Animated horizontal bar chart (called by AdminService & SellerService)
    // =====================================================================

    /**
     * Renders an animated multi-row horizontal ASCII bar chart where all bars grow
     * smoothly from left to right together (~0.45 seconds).
     *
     * @param title       Section heading displayed above the bars.
     * @param labels      Row labels (up to 20 characters each).
     * @param ratios      Fill ratio for each row in {@code [0.0, 1.0]}.
     * @param valueLabels Descriptive value text shown next to each percentage.
     * @param colorCodes  256-color ANSI code for each bar.
     */
    public static void playBarChart(String title, String[] labels, double[] ratios,
                                    String[] valueLabels, int[] colorCodes) {
        if (labels == null || ratios == null || valueLabels == null || colorCodes == null) {
            return;
        }
        int count = Math.min(Math.min(labels.length, ratios.length),
                Math.min(valueLabels.length, colorCodes.length));
        if (count == 0) {
            return;
        }

        int barWidth = 24;
        System.out.println();
        System.out.println("  " + color256(GOLD) + BOLD + title + RESET);

        if (!isAnimatedTerminal()) {
            for (int i = 0; i < count; i++) {
                System.out.println(buildChartBarLine(labels[i], ratios[i], valueLabels[i], colorCodes[i], barWidth));
            }
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            int frames = 16;
            System.out.print("\n".repeat(count));
            for (int frame = 1; frame <= frames; frame++) {
                double t = (double) frame / frames;
                double eased = 1.0 - Math.pow(1.0 - t, 2);
                System.out.print(cursorUp(count));
                for (int i = 0; i < count; i++) {
                    double safeRatio = Math.max(0.0, Math.min(1.0, ratios[i]));
                    System.out.println(CLEAR_LINE
                            + buildChartBarLine(labels[i], safeRatio * eased, valueLabels[i], colorCodes[i], barWidth));
                }
                System.out.flush();
                sleepSafely(25);
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Formats a single horizontal bar chart row.
     *
     * @param label      Row label.
     * @param ratio      Current fill ratio in {@code [0.0, 1.0]}.
     * @param valueLabel Descriptive suffix shown in parentheses.
     * @param colorCode  256-color ANSI code for the filled blocks.
     * @param barWidth   Total bar width in characters.
     * @return Formatted ANSI chart row string.
     */
    private static String buildChartBarLine(String label, double ratio, String valueLabel,
                                            int colorCode, int barWidth) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        int filled = (int) Math.round(clamped * barWidth);
        int pct = (int) Math.round(clamped * 100.0);
        String safeLabel = (label == null) ? "" : label.trim();
        if (safeLabel.length() > 20) {
            safeLabel = safeLabel.substring(0, 17) + "...";
        }
        String bar = color256(colorCode) + "█".repeat(filled) + FRAME_GRAY + "░".repeat(barWidth - filled) + RESET;
        return String.format(Locale.ROOT, "    %-20s [%s] %s%3d%%%s  %s(%s)%s",
                safeLabel, bar, color256(colorCode) + BOLD, pct, RESET,
                color256(SOFT_GRAY), valueLabel, RESET);
    }

    // =====================================================================
    // Loyalty XP progress & level-up animation (called by CartAndOrderService)
    // =====================================================================

    /**
     * Displays an animated XP progress bar after a completed order, filling from the
     * previous XP total to the new total and flashing a celebration banner on level-up.
     *
     * @param previousXp User's accumulated XP before the order.
     * @param newXp      User's accumulated XP after the order.
     */
    public static void playXpProgress(int previousXp, int newXp) {
        int safePrev = Math.max(0, previousXp);
        int safeNew = Math.max(safePrev, newXp);
        int oldLevel = User.calculateLevel(safePrev);
        int newLevel = User.calculateLevel(safeNew);
        boolean leveledUp = newLevel > oldLevel;
        int xpPerLevel = User.XP_PER_LEVEL;
        int oldInLevel = safePrev % xpPerLevel;
        int newInLevel = safeNew % xpPerLevel;
        int barWidth = 22;

        System.out.println();
        if (!isAnimatedTerminal()) {
            if (leveledUp) {
                System.out.println(INDENT + color256(GOLD) + BOLD
                        + "  ♦  LEVEL UP! You reached Level " + newLevel
                        + " (" + User.rankForLevel(newLevel) + ")!  ♦" + RESET);
            }
            System.out.println(buildXpBarLine(newLevel, newInLevel, xpPerLevel, safeNew, barWidth, GOLD));
            return;
        }

        System.out.print(HIDE_CURSOR);
        try {
            if (leveledUp) {
                // 1) Fill the previous level's bar to 100%
                int fillFrames = 10;
                for (int f = 0; f <= fillFrames; f++) {
                    int val = oldInLevel + (xpPerLevel - oldInLevel) * f / fillFrames;
                    System.out.print("\r" + CLEAR_LINE
                            + buildXpBarLine(oldLevel, val, xpPerLevel, safeNew, barWidth, GOLD));
                    System.out.flush();
                    sleepSafely(22);
                }
                System.out.println();

                // 2) Flash the LEVEL UP! banner
                String banner = "♦  L E V E L   U P !   Lv." + newLevel
                        + " - " + User.rankForLevel(newLevel) + "  ♦";
                for (int flash = 0; flash < 6; flash++) {
                    int c = (flash % 2 == 0) ? LIGHT : 46;
                    System.out.print("\r" + CLEAR_LINE + INDENT + color256(c) + BOLD
                            + center(banner, LOGO[0].length()) + RESET);
                    System.out.flush();
                    sleepSafely(85);
                }
                System.out.println();

                // 3) Fill the new level's starting XP bar
                int nextFrames = 10;
                for (int f = 0; f <= nextFrames; f++) {
                    int val = newInLevel * f / nextFrames;
                    System.out.print("\r" + CLEAR_LINE
                            + buildXpBarLine(newLevel, val, xpPerLevel, safeNew, barWidth, 46));
                    System.out.flush();
                    sleepSafely(22);
                }
                System.out.println();
            } else {
                // Smoothly advance the current level's bar from oldInLevel to newInLevel
                int frames = 14;
                for (int f = 0; f <= frames; f++) {
                    int val = oldInLevel + (newInLevel - oldInLevel) * f / frames;
                    int shownTotal = safePrev + (safeNew - safePrev) * f / frames;
                    System.out.print("\r" + CLEAR_LINE
                            + buildXpBarLine(newLevel, val, xpPerLevel, shownTotal, barWidth, GOLD));
                    System.out.flush();
                    sleepSafely(24);
                }
                System.out.println();
            }
        } finally {
            System.out.print(SHOW_CURSOR + RESET);
            System.out.flush();
        }
    }

    /**
     * Builds the formatted single-line loyalty XP progress bar string.
     *
     * @param level      Current loyalty level.
     * @param inLevelXp  XP progress within the current level.
     * @param xpPerLevel XP needed to complete one level.
     * @param totalXp    User's total accumulated XP.
     * @param barWidth   Bar width in block characters.
     * @param colorCode  256-color ANSI code for the filled blocks.
     * @return Formatted ANSI XP bar line.
     */
    private static String buildXpBarLine(int level, int inLevelXp, int xpPerLevel,
                                         int totalXp, int barWidth, int colorCode) {
        double ratio = Math.max(0.0, Math.min(1.0, (double) inLevelXp / xpPerLevel));
        int filled = (int) Math.round(ratio * barWidth);
        String bar = color256(colorCode) + "█".repeat(filled) + FRAME_GRAY + "░".repeat(barWidth - filled) + RESET;
        return String.format(Locale.ROOT,
                "  %sLv.%d (%s)%s [%s] %s%d/%d XP%s  %s(Total: %,d XP)%s",
                color256(GOLD) + BOLD, level, User.rankForLevel(level), RESET,
                bar, color256(colorCode) + BOLD, inLevelXp, xpPerLevel, RESET,
                color256(SOFT_GRAY), totalXp, RESET);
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
