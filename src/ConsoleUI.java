import java.io.Console;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

/**
 * Utility class centralizing all ANSI-colored text, headers, progress bars,
 * and terminal animations across the application.
 * <p>
 * Provides color constants ({@link #RED}, {@link #GREEN}, etc.), status banners
 * ({@code [SUCCESS]}, {@code [ERROR]}, etc.), the HASSMARKT startup/shutdown
 * animations, order celebration, score-based rating reactions, loyalty XP progress,
 * animated statistics bar charts, and the spinning Wheel of Fortune coupon game.
 * </p>
 * <p>
 * Animations operate in two modes. When running in an interactive terminal
 * (e.g., via {@code run.bat}), ANSI cursor positioning redraws frames in place
 * so the logo shines and the prize wheel spins. In IDE consoles without cursor
 * support, {@link #isAnimatedTerminal()} falls back to static rendering.
 * </p>
 *
 * @author Efe Deniz Işıkören
 * @author Berkay Kutlu
 */
public final class ConsoleUI {

    /** ANSI escape code to reset terminal text formatting. */
    public static final String RESET = "\u001B[0m";

    /** ANSI escape code for bold terminal text. */
    public static final String BOLD = "\u001B[1m";

    /** ANSI escape code for red terminal text. */
    public static final String RED = "\u001B[31m";

    /** ANSI escape code for green terminal text. */
    public static final String GREEN = "\u001B[32m";

    /** ANSI escape code for yellow terminal text. */
    public static final String YELLOW = "\u001B[33m";

    /** ANSI escape code for blue terminal text. */
    public static final String BLUE = "\u001B[34m";

    /** ANSI escape code for purple terminal text. */
    public static final String PURPLE = "\u001B[35m";

    /** ANSI escape code for cyan terminal text. */
    public static final String CYAN = "\u001B[36m";

    /** ANSI escape code for white terminal text. */
    public static final String WHITE = "\u001B[37m";

    /** Storefront brand name used in menu titles and animations. */
    public static final String BRAND_NAME = "HASSMARKT";


    /** Standard horizontal divider line. */
    private static final String DIVIDER =
            "----------------------------------------------------------------";

    /** Double-line border used for section header boxes. */
    private static final String HEADER_BORDER =
            "================================================================";

    /** ANSI sequence that clears the screen and moves the cursor to the top-left corner. */
    private static final String CLEAR_SCREEN = "\u001B[H\u001B[2J";

    /** ANSI sequence that hides the blinking cursor during animations. */
    private static final String HIDE_CURSOR = "\u001B[?25l";

    /** ANSI sequence that restores cursor visibility. */
    private static final String SHOW_CURSOR = "\u001B[?25h";

    /** ANSI sequence that clears terminal scrollback history so previous screens stay hidden. */
    private static final String CLEAR_SCROLLBACK = "\u001B[3J";

    /** ANSI sequence that erases the entire current terminal line. */
    private static final String CLEAR_LINE = "\u001B[2K";

    /** Dark gray 256-color ANSI code for the unfilled portion of progress bars. */
    private static final String FRAME_GRAY = "\u001B[38;5;240m";

    /** Primary logo fill color: bright gold (256-color index 220) for solid block characters. */
    private static final int GOLD = 220;

    /** Secondary logo shadow color: dark gold (256-color index 136) for box-drawing borders. */
    private static final int DARK_GOLD = 136;

    /** Soft gray 256-color index (250) used for captions and secondary labels. */
    private static final int SOFT_GRAY = 250;

    /** Bright warm white 256-color index (230) used for scan beams and flash highlights. */
    private static final int LIGHT = 230;

    /** Flickering noise characters displayed before the logo decodes. */
    private static final char[] NOISE_CHARS = {'░', '▒', '▓'};

    /** 256-color indices (dark gray and muted purple) used for decode noise. */
    private static final int[] NOISE_COLORS = {238, 60, 240};

    /** Large ASCII block-letter logo for "HASSMARKT" (6 rows, 76 columns wide). */
    private static final String[] LOGO = {
        "██╗  ██╗ █████╗ ███████╗███████╗███╗   ███╗ █████╗ ██████╗ ██╗  ██╗████████╗",
        "██║  ██║██╔══██╗██╔════╝██╔════╝████╗ ████║██╔══██╗██╔══██╗██║ ██╔╝╚══██╔══╝",
        "███████║███████║███████╗███████╗██╔████╔██║███████║██████╔╝█████╔╝    ██║   ",
        "██╔══██║██╔══██║╚════██║╚════██║██║╚██╔╝██║██╔══██║██╔══██╗██╔═██╗    ██║   ",
        "██║  ██║██║  ██║███████║███████║██║ ╚═╝ ██║██║  ██║██║  ██║██║  ██╗   ██║   ",
        "╚═╝  ╚═╝╚═╝  ╚═╝╚══════╝╚══════╝╚═╝     ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝╚═╝  ╚═╝   ╚═╝   "
    };

    /**
     * Storefront emblem: a small shop with a marquee, striped awning, and door sign (10 rows, 33 columns).
     * The {@code %DOOR%} placeholder is replaced with {@code "OPEN"} or {@code "CLOSED"}.
     * Uses only characters supported by standard Windows console fonts.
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

    /** Row index of the door sign inside {@link #EMBLEM}. */
    private static final int EMBLEM_DOOR_ROW = 6;

    /** Door sign text when the store is open (7 characters). */
    private static final String DOOR_OPEN = " OPEN  ";

    /** Door sign text when the store is closed (7 characters). */
    private static final String DOOR_CLOSED = "CLOSED ";

    /**
     * Shopping cart graphic that collects the logo during shutdown (6 rows, matching {@link #LOGO}).
     * {@code ░} marks empty basket slots and {@code +} marks spinning wheel hubs.
     */
    private static final String[] CART = {
        "▄▄             ",
        " ▀█▄▄▄▄▄▄▄▄▄▄▄ ",
        "   █░░░░░░░░░█ ",
        "    █░░░░░░░█  ",
        "     █▄▄▄▄▄▄▀  ",
        "     (+)  (+)  "
    };

    /** Left indentation prepended to banners, logos, and the prize wheel. */
    private static final String INDENT = "  ";

    /** Radius of the Wheel of Fortune in terminal rows (21 rows tall, 41 columns wide). */
    private static final int WHEEL_RADIUS = 10;

    /** Number of full revolutions before the prize wheel comes to rest. */
    private static final int WHEEL_FULL_TURNS = 4;

    /** Total animation frames for the spinning wheel (~33 ms per frame, ~3 seconds total). */
    private static final int WHEEL_FRAMES = 95;

    /** Background 256-color indices for the 8 wheel slices. */
    private static final int[] SLICE_COLORS = {160, 208, 220, 34, 37, 27, 91, 162};

    /** Foreground text 256-color indices for each slice (black on light slices, white on dark). */
    private static final int[] SLICE_TEXT_COLORS = {231, 16, 16, 231, 231, 231, 231, 231};

    /** Nominal width of centered content (menus and logo). */
    private static final int CONTENT_WIDTH = 80;

    /** Computed left margin in characters for centered layout ({@code 0} when disabled). */
    private static int leftMargin = 0;

    /** Cached result of checking whether the console supports animated ANSI cursor control. */
    private static Boolean animatedTerminal;

    /** Tracks whether the JVM shutdown hook that restores the cursor has been registered. */
    private static boolean cursorHookInstalled;

    /**
     * Private constructor to prevent instantiation of this utility class.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private ConsoleUI() {
        throw new UnsupportedOperationException("ConsoleUI is a utility class and cannot be instantiated.");
    }

    // =====================================================================
    // Status messages and headers (shared across all application classes)
    // =====================================================================

    /**
     * Prints a green success message prefixed with {@code [SUCCESS]}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param msg Message text to display.
     */
    public static void printSuccess(String msg) {
        System.out.println(GREEN + "[SUCCESS] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a red error message prefixed with {@code [ERROR]}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param msg Error message text to display.
     */
    public static void printError(String msg) {
        System.out.println(RED + "[ERROR] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a yellow warning message prefixed with {@code [WARNING]}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param msg Warning message text to display.
     */
    public static void printWarning(String msg) {
        System.out.println(YELLOW + "[WARNING] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a cyan informational message prefixed with {@code [INFO]}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param msg Informational message text to display.
     */
    public static void printInfo(String msg) {
        System.out.println(CYAN + "[INFO] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Renders the given title centered inside a blue double-line box matching the logo width.
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     *
     * @param title Section heading text.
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
     * Prints a styled menu option with a gold bracketed key followed by the colored label,
     * e.g., {@code      [1]  Login}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param key   Option key or number (e.g., {@code "1"}, {@code "0"}).
     * @param label Option display label.
     * @param color ANSI color code for the label (e.g., {@link #WHITE}; {@link #RED} for exit/back).
     */
    public static void printMenuOption(String key, String label, String color) {
        System.out.println("      " + color256(GOLD) + BOLD + "[" + key + "]" + RESET
                + "  " + color + label + RESET);
    }

    /**
     * Prints a single blue horizontal divider line matching the logo width.
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     */
    public static void printDivider() {
        System.out.println(INDENT + BLUE + "-".repeat(LOGO[0].length()) + RESET);
    }

    /**
     * Clears the terminal screen and scrollback buffer and moves the cursor to the top-left corner,
     * preventing previous forms (such as typed credentials) from remaining visible.
     * <p>
     * Active in real terminals (e.g., {@code run.bat}); falls back to a blank line in IDE consoles
     * that do not support ANSI clear sequences.
     * </p>
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public static void clearScreen() {
        if (isAnimatedTerminal()) {
            System.out.print(CLEAR_SCREEN + CLEAR_SCROLLBACK);
            System.out.flush();
            CenteredOutputStream.startNewLine();   // Cursor is at top-left: next line needs left margin
        } else {
            System.out.println();
        }
    }

    /**
     * Centers the entire application output horizontally within the terminal window by wrapping
     * {@code System.out} and {@code System.err} in {@link CenteredOutputStream} using the
     * {@code -Dui.columns=...} property passed by {@code run.bat}.
     * <p>
     * Wide lines (such as product tables) automatically reduce their margin so they fit without
     * wrapping. Has no effect in narrow windows or non-interactive IDE consoles.
     * </p>
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param charset Active console output charset selected by {@link Main}.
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
     * Returns spaces equal to the active left margin so prompts written outside {@code System.out}
     * (such as masked password prompts) stay aligned with centered menus.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @return Leading margin spaces, or an empty string if centered layout is disabled.
     */
    public static String marginSpaces() {
        return " ".repeat(leftMargin);
    }

    /**
     * Prints the static two-tone gold HASSMARKT logo at the top of the screen.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public static void printLogo() {
        System.out.println();
        printGoldLogo();
    }

    // =====================================================================
    // Terminal capability detection
    // =====================================================================

    /**
     * Determines whether the program is running in an interactive terminal that supports
     * ANSI cursor movement.
     * <p>
     * Checked in the following order:
     * </p>
     * <ol>
     *   <li>If {@code -Dui.animations=true} or {@code false} is set (e.g., by {@code run.bat}),
     *       that explicit setting is used.</li>
     *   <li>If {@link System#console()} is {@code null} (IDE consoles on JDK 21 and earlier),
     *       animations are disabled.</li>
     *   <li>On JDK 22+, where {@code System.console()} may be non-null in IDEs, {@code Console.isTerminal()}
     *       is invoked reflectively to preserve Java 17 compatibility.</li>
     * </ol>
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @return {@code true} if interactive ANSI animations are supported.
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
     * Checks via {@link System#console()} and (when available) {@code Console.isTerminal()}
     * whether standard I/O is attached to a real interactive terminal.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @return {@code true} if connected to an interactive terminal.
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
            // JDK 17-21 lacks Console.isTerminal(); non-null console implies a real terminal
            return true;
        }
    }

    // =====================================================================
    // Startup and shutdown animations
    // =====================================================================

    /**
     * Plays the HASSMARKT startup animation.
     * <p>
     * In an interactive terminal: clears the screen, builds the storefront emblem and flickers
     * its door sign from {@code "CLOSED"} to {@code "OPEN"} ({@link #buildEmblem()}), decodes the
     * logo with a left-to-right scan beam ({@link #decodeLogo()}), sweeps a diagonal metallic shine
     * across it ({@link #shineLogo()}), and fills a loading progress bar. In IDE consoles, prints
     * a static startup banner and simple progress bar via {@link #playSimpleStartup()}.
     * </p>
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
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
     * Plays the HASSMARKT shutdown farewell animation.
     * In an interactive terminal, displays the emblem and gold logo, drives a shopping cart
     * across the logo to collect its letters ({@link #cartEatsLogo()}), flips the door sign to
     * {@code "CLOSED"}, and types out a thank-you message in the cleared space.
     * <p>Author: Efe Deniz Işıkören</p>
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
            // Store closes: switch the door sign to "CLOSED" above the logo spacer row
            redrawEmblemDoor(false, EMBLEM.length - EMBLEM_DOOR_ROW + 1 + LOGO.length);
            sleepSafely(350);
            // Type the farewell message in the center of the cleared logo area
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
     * Static fallback startup screen for IDE consoles without ANSI cursor movement.
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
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
     * Renders a decryption-style logo reveal: flickering noise fills the logo bounds and a
     * white scan beam sweeps left to right, revealing the two-tone gold letters behind it.
     * Redraws all 6 rows per frame and leaves the cursor beneath the logo on completion.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private static void decodeLogo() {
        Random random = new Random();
        int width = LOGO[0].length();
        int noiseOnlyFrames = 8;                                  // Brief noise-only intro before scanning starts
        int totalFrames = noiseOnlyFrames + (width + 6) / 2 + 1;  // Scan beam advances 2 columns per frame

        for (int frame = 0; frame < totalFrames; frame++) {
            int scanColumn = (frame - noiseOnlyFrames) * 2;       // Current horizontal scan beam column
            String text = "";
            for (int row = 0; row < LOGO.length; row++) {
                String line = INDENT;
                for (int col = 0; col < width; col++) {
                    char target = LOGO[row].charAt(col);
                    if (target == ' ') {
                        line += ' ';                                           // Preserve blank spaces in the logo
                    } else if (col < scanColumn - 2) {
                        line += color256(target == '█' ? GOLD : DARK_GOLD) + target;   // Decoded: gold
                    } else if (col <= scanColumn) {
                        line += color256(LIGHT) + BOLD + target + RESET;               // Active scan beam
                    } else {
                        int noise = random.nextInt(NOISE_CHARS.length);
                        line += color256(NOISE_COLORS[random.nextInt(NOISE_COLORS.length)])
                                + NOISE_CHARS[noise];                                  // Undecoded noise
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
     * Sweeps a diagonal highlight shimmer across the gold logo, briefly brightening solid
     * block characters inside the diagonal band. Expects and leaves the cursor directly
     * beneath the logo.
     * <p>Author: Efe Deniz Işıkören</p>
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
                    int diagonal = col + row * 2;     // Offset per row to create a diagonal light band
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
        printGoldLogo();   // Final resting state: solid gold logo with cursor underneath
    }

    /**
     * Draws a thin dark-gold horizontal underline expanding outward from the center.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param length Target underline width in characters.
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
     * Plays the shutdown cart sweep: a shopping cart enters from the left, collects the logo
     * column by column while filling its basket from bottom to top with spinning wheels, and
     * exits to the right. Expects and leaves the cursor directly beneath the logo area.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private static void cartEatsLogo() {
        int width = LOGO[0].length();
        int cartWidth = CART[0].length();
        int bottomCells = countChar(CART[3], '░');                   // Basket fills bottom row first
        int totalCells = bottomCells + countChar(CART[2], '░');
        int frame = 0;

        for (int x = -cartWidth; x < width + 2; x += 2) {          // x: left edge column of the cart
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
                        boolean full = meshSeen < rowFill;              // Collected letters fill the basket
                        meshSeen++;
                        line += full ? color256(GOLD) + '▓' : color256(238) + '░';
                    } else if (cartChar == '+') {
                        line += color256(244) + (frame % 2 == 0 ? '+' : 'x');   // Spinning wheel hub
                    } else if (cartChar != ' ') {
                        line += color256(row == 0 ? GOLD : 250) + cartChar;     // Cart frame/handle
                    } else if (col < eatenUpTo) {
                        line += ' ';                                            // Already collected column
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
     * Counts how many times a given character appears in a string.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param text Input text to scan.
     * @param ch   Character to count.
     * @return Number of occurrences in {@code text}.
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
     * Builds the storefront emblem top-to-bottom line by line, starting with a dim
     * {@code "CLOSED"} door sign and flickering it like a neon sign until it settles on
     * {@code "OPEN"}. Leaves the cursor directly beneath the emblem.
     * <p>Author: Efe Deniz Işıkören</p>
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
     * Redraws only the door sign row of {@link #EMBLEM} and restores the cursor position.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param open          {@code true} to display {@code "OPEN"}, {@code false} for {@code "CLOSED"}.
     * @param rowsBelowDoor Number of terminal rows between the door row and the current cursor position.
     */
    private static void redrawEmblemDoor(boolean open, int rowsBelowDoor) {
        System.out.print(cursorUp(rowsBelowDoor) + emblemLine(EMBLEM_DOOR_ROW, open)
                + "\n" + "\n".repeat(rowsBelowDoor - 1));
        System.out.flush();
    }

    /**
     * Prints the storefront emblem statically without animation.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param open {@code true} to show {@code "OPEN"} on the door sign, {@code false} for {@code "CLOSED"}.
     */
    private static void printEmblem(boolean open) {
        for (int row = 0; row < EMBLEM.length; row++) {
            System.out.println(emblemLine(row, open));
        }
    }

    /**
     * Formats and colors one row of the storefront emblem centered above the logo:
     * gold marquee and sign letters, gold-and-cream striped awning, and gray shop walls.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param row  Emblem row index (0-9).
     * @param open {@code true} to light up the {@code "OPEN"} sign, {@code false} for {@code "CLOSED"}.
     * @return Centered, ANSI-colored emblem row string.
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
                style = color256((col / 3) % 2 == 0 ? GOLD : LIGHT);           // Striped awning
            } else if (row == EMBLEM.length - 1) {
                style = color256(239);                                         // Sidewalk base
            } else if (Character.isLetter(ch)) {
                boolean lit = (row < 3) || open;                               // Closed door sign stays unlit
                style = lit ? color256(GOLD) + BOLD : color256(244);
            } else if (ch == '♦' || ch == '●') {
                style = color256(LIGHT);
            } else if (ch == '▪' || ch == '•') {
                style = color256(GOLD);
            } else if (row < 3) {
                style = color256(DARK_GOLD);                                   // Marquee frame
            } else {
                style = color256(244);                                         // Storefront walls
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
     * Prints the static two-tone gold logo once.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private static void printGoldLogo() {
        for (String line : LOGO) {
            System.out.println(INDENT + goldLine(line));
        }
    }

    /**
     * Colors a single logo row in two-tone gold: solid block fills ({@code █}) appear bright
     * gold while box-drawing edges/shadows appear dark gold for a 3D effect.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param text Raw logo row text.
     * @return ANSI-colored logo row.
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
     * Animates a single-line startup loading bar with percentage and module labels by
     * overwriting the line with carriage returns ({@code \r}).
     * <p>Author: Efe Deniz Işıkören</p>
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
    // Order celebration (called by CartAndOrderService.checkout)
    // =====================================================================

    /** Small trophy ASCII art displayed on the left side of the achievement box (4 rows). */
    private static final String[] TROPHY = {
        " .-===-. ",
        " |  ♦  | ",
        "  '. .'  ",
        "   _|_   "
    };

    /** Randomly selected achievement titles after checkout (aligned by index with {@link #ACHIEVEMENT_LINES}). */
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

    /** Humorous subtitle displayed beneath each achievement title. */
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

    /** Express delivery truck graphic that drives across the screen (4 rows, moving right). */
    private static final String[] TRUCK = {
        "┌───────────┐      ",
        "│ HASSMARKT ├───┐  ",
        "│  EXPRESS  │ ▪ └┐ ",
        "└(+)────(+)─┴─(+)┘ "
    };

    /**
     * Plays a game-style celebration when an order is completed: opens a randomly
     * selected {@code "ACHIEVEMENT UNLOCKED"} box, drives the HASSMARKT delivery truck
     * underneath, and types {@code "Your order is on its way!"} (~3 seconds).
     * Renders statically in IDE consoles without cursor movement.
     * <p>Author: Efe Deniz Işıkören</p>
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
            // Typewrite the achievement title and quote inside the box
            int total = title.length() + quote.length();
            for (int shown = 0; shown <= total + 2; shown += 3) {
                System.out.print(cursorUp(boxRows));
                printLines(achievementBox(title, quote, shown, LIGHT));
                System.out.flush();
                sleepSafely(25);
            }
            // Flash the box border three times
            for (int flash = 0; flash < 6; flash++) {
                System.out.print(cursorUp(boxRows));
                printLines(achievementBox(title, quote, total, flash % 2 == 0 ? GOLD : LIGHT));
                System.out.flush();
                sleepSafely(90);
            }

            // Drive the delivery truck from left to right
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
     * Builds the 6 lines of the order achievement card.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param title       Achievement title.
     * @param quote       Quoted humorous subtitle.
     * @param shown       Combined character count of title and quote revealed so far.
     * @param borderColor 256-color ANSI index for the box border.
     * @return Array of 6 formatted ANSI lines.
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
     * Renders one interior row of the achievement box with a trophy slice on the left
     * and text on the right.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param trophyPart    Trophy row snippet for this line.
     * @param text          Formatted ANSI text content.
     * @param visibleLength Visible character count of {@code text}.
     * @param border        ANSI border color prefix.
     * @return Formatted box row string.
     */
    private static String boxRow(String trophyPart, String text, int visibleLength, String border) {
        int inner = LOGO[0].length() - 2;
        int used = 2 + trophyPart.length() + 2 + visibleLength;
        return INDENT + border + "║" + RESET + "  " + color256(GOLD) + trophyPart + RESET + "  " + text
                + " ".repeat(Math.max(0, inner - used)) + border + "║" + RESET;
    }

    /**
     * Builds one animation frame of the delivery truck, its exhaust puffs, and the road.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param x     Left-edge column of the truck (may be off-screen).
     * @param frame Frame counter used to animate spinning wheels.
     * @return 5 formatted lines (4 truck rows plus 1 road row).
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
                    line += color256(244) + (frame % 2 == 0 ? '+' : 'x');      // Spinning wheel
                } else if (Character.isLetter(ch)) {
                    line += color256(row == 1 ? GOLD : DARK_GOLD) + BOLD + ch + RESET;
                } else if (ch == '▪') {
                    line += color256(LIGHT) + ch;                                // Cab windshield
                } else if (ch != ' ') {
                    line += color256(250) + ch;
                } else if (row == TRUCK.length - 1 && truckCol == -2) {
                    line += color256(244) + '°';                                 // Exhaust puff
                } else if (row == TRUCK.length - 1 && truckCol == -5) {
                    line += color256(240) + '·';
                } else {
                    line += ' ';
                }
            }
            lines[row] = line + RESET;
        }
        lines[TRUCK.length] = INDENT + color256(238) + "▀".repeat(width) + RESET;   // Road surface
        return lines;
    }

    /**
     * Prints each line of the given string array to standard output.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param lines Lines to print.
     */
    private static void printLines(String[] lines) {
        for (String line : lines) {
            System.out.println(line);
        }
    }

    // =====================================================================
    // Hidden credits roll (invoked by Main when 343 is entered at the main menu)
    // =====================================================================

    /**
     * Credits script entries. Leading tag sets style: {@code T} title,
     * {@code h} section header, {@code n} team member name, {@code s} soft gray note,
     * and empty string for vertical spacing.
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

    /** Visible height in rows of the scrolling credits viewport. */
    private static final int CREDITS_WINDOW = 14;

    /**
     * Displays a movie-style scrolling credits screen beneath the storefront emblem,
     * fading lines near the top and bottom edges of the viewport. Prints statically in
     * IDE consoles without cursor movement.
     * <p>Author: Efe Deniz Işıkören</p>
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
            // Stop scrolling when the final entry ("THE END") reaches the vertical center
            int lastOffset = CREDITS.length - 1 + CREDITS_WINDOW / 2;
            for (int offset = 1; offset <= lastOffset; offset++) {
                String text = cursorUp(CREDITS_WINDOW);
                for (int row = 0; row < CREDITS_WINDOW; row++) {
                    int index = offset - CREDITS_WINDOW + row;
                    int distanceToEdge = Math.min(row, CREDITS_WINDOW - 1 - row);
                    int fade = Math.max(0, 2 - distanceToEdge);     // Fade out the outer 2 rows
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
     * Formats, colors, and centers a single credit entry according to its type prefix
     * and edge-fade distance.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param entry Prefixed credit line (e.g., {@code "n:Berkay Kutlu"}).
     * @param fade  Fade level: {@code 0} normal, {@code 1} dimmed, {@code 2} very dim.
     * @return Indented and ANSI-colored line.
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
                text = text.replace("", " ").trim();       // Spaced letters: "T H E   E N D"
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
    // Prize wheel (called by CartAndOrderService.spinWheelOfFortune)
    // =====================================================================

    /**
     * Animates the Wheel of Fortune coupon mini-game: renders a circular multi-colored
     * wheel, spins rapidly with ease-out deceleration, and stops with the pre-selected
     * winning slice blinking beneath the top pointer ({@code ▼}).
     * <p>
     * Visual presentation only: {@link CartAndOrderService} chooses and persists the
     * reward before calling this method, and the final angle aligns that slice with
     * the top pointer.
     * </p>
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param labels       Reward labels in clockwise order (e.g., {@code "10% OFF"});
     *                     trailing {@code " OFF"} is stripped to fit inside each slice.
     * @param winningIndex Zero-based index of the winning slice in {@code labels}.
     */
    public static void playPrizeWheel(String[] labels, int winningIndex) {
        if (labels == null || labels.length < 2 || winningIndex < 0 || winningIndex >= labels.length) {
            return;
        }

        String[] shortLabels = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            shortLabels[i] = labels[i].replace(" OFF", "").trim();
        }

        // Compute final rotation so the winning slice lands under the top pointer with slight realistic jitter
        double slice = 2 * Math.PI / labels.length;
        double jitter = (Math.random() - 0.5) * slice * 0.6;
        double finalAngle = normalizeAngle(-(winningIndex + 0.5) * slice + jitter);
        double totalRotation = WHEEL_FULL_TURNS * 2 * Math.PI + finalAngle;
        String wonText = YELLOW + BOLD + "YOU WON:  " + labels[winningIndex] + RESET;

        System.out.println();
        System.out.println(PURPLE + BOLD + INDENT + "* * *  " + BRAND_NAME + " WHEEL OF FORTUNE  * * *" + RESET);

        if (!isAnimatedTerminal()) {
            // Static fallback for IDE consoles: draw the wheel in its resting position
            System.out.println(CYAN + INDENT + "Spinning the wheel..." + RESET);
            sleepSafely(700);
            System.out.print(renderWheel(shortLabels, totalRotation, winningIndex, 0, wonText));
            return;
        }

        int lineCount = 2 * WHEEL_RADIUS + 4;
        System.out.print(HIDE_CURSOR);
        try {
            // Spin using a cubic ease-out curve (fast start, smooth deceleration)
            for (int frame = 0; frame <= WHEEL_FRAMES; frame++) {
                double t = (double) frame / WHEEL_FRAMES;
                double angle = totalRotation * (1 - Math.pow(1 - t, 3));
                System.out.print(renderWheel(shortLabels, angle, -1, frame, CYAN + BOLD + "SPINNING..." + RESET));
                System.out.print(cursorUp(lineCount));
                System.out.flush();
                sleepSafely(33);
            }

            // Flash the winning slice to highlight the prize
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
     * Renders a single frame of the Wheel of Fortune including the top pointer, circular
     * colored wheel with marquee bulbs, and status footer.
     * <p>
     * Because terminal characters are roughly twice as tall as they are wide, horizontal
     * coordinates are scaled by 2 so the wheel renders as a true circle rather than an oval.
     * </p>
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param labels    Short reward labels drawn inside each slice.
     * @param rotation  Current clockwise wheel angle in radians.
     * @param highlight Index of the slice to highlight in white ({@code -1} for none).
     * @param frame     Frame counter used to alternate perimeter marquee bulbs.
     * @param status    Formatted status line shown beneath the wheel.
     * @return Complete ANSI-colored wheel frame string.
     */
    private static String renderWheel(String[] labels, double rotation, int highlight, int frame, String status) {
        int radius = WHEEL_RADIUS;
        int width = 4 * radius + 1;
        int height = 2 * radius + 1;
        double slice = 2 * Math.PI / labels.length;

        // 1) Pre-compute grid coordinates for slice label text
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

        // 2) Shade each terminal cell by polar distance and angle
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
                    // Rim: alternating flashing marquee bulbs
                    boolean lit = ((int) (angle / (Math.PI / 12)) + frame) % 2 == 0;
                    style = background(236) + color256(lit ? 226 : 255) + BOLD;
                    ch = '•';
                } else if (distance < 1.3) {
                    // Center hub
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
     * Determines which wheel slice contains a point at the given angle and rotation.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param angle    Clockwise angle from top in radians.
     * @param rotation Current wheel rotation in radians.
     * @param slice    Angular width of one slice in radians.
     * @param count    Total number of slices.
     * @return Zero-based slice index in {@code [0, count - 1]}.
     */
    private static int sliceAt(double angle, double rotation, double slice, int count) {
        int s = (int) (normalizeAngle(angle - rotation) / slice);
        return Math.min(s, count - 1);
    }

    /**
     * Normalizes an angle in radians into the half-open interval {@code [0, 2π)}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param angle Raw angle in radians.
     * @return Equivalent normalized angle in {@code [0, 2π)}.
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
    // Small helpers
    // =====================================================================

    /**
     * Prints text character by character in a typewriter style and finishes the line.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param text        Text to print.
     * @param color       Text color (ANSI code).
     * @param millisDelay Delay in milliseconds after each non-space character.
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
     * Centers text within the given width (padded with spaces on both sides).
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param text  Text to center (must not contain ANSI color codes).
     * @param width Total width.
     * @return Centered text.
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
     * Generates a 256-color ANSI foreground color escape sequence.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param colorNumber Color number in range 0-255.
     * @return ANSI foreground color code.
     */
    private static String color256(int colorNumber) {
        return "\u001B[38;5;" + colorNumber + "m";
    }

    /**
     * Generates a 256-color ANSI background color escape sequence.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param colorNumber Color number in range 0-255.
     * @return ANSI background color code.
     */
    private static String background(int colorNumber) {
        return "\u001B[48;5;" + colorNumber + "m";
    }

    /**
     * Generates an ANSI escape sequence to move the cursor up by the specified line count.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param lines Number of lines to move up.
     * @return ANSI cursor-up code.
     */
    private static String cursorUp(int lines) {
        return "\u001B[" + lines + "A";
    }

    /**
     * Registers a JVM shutdown hook (once only) that restores the terminal cursor if
     * the user exits via Ctrl+C during an animation.
     *
     * <p>Author: Efe Deniz Işıkören</p>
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
     * Sleeps briefly for animations, preserving interrupt status if interrupted.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param millis Sleep duration in milliseconds.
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
