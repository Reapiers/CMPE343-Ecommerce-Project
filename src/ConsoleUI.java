/**
 * Centralized terminal styling, formatting, and ASCII animation utility class
 * for the CMPE 343 Java + MySQL Terminal-Based E-Commerce Application.
 * <p>
 * Provides reusable ANSI color constants, consistent status message helpers
 * (success, error, warning, info, section headers, dividers), and animated
 * startup and shutdown ASCII banners.
 * </p>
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

    /** Standard horizontal divider line width. */
    private static final String DIVIDER =
            "----------------------------------------------------------------";

    /** Standard double-line header border. */
    private static final String HEADER_BORDER =
            "================================================================";

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private ConsoleUI() {
        throw new UnsupportedOperationException("ConsoleUI is a utility class and cannot be instantiated.");
    }

    /**
     * Prints a green success message prefixed with {@code [SUCCESS]}.
     *
     * @param msg The message text to display.
     */
    public static void printSuccess(String msg) {
        System.out.println(GREEN + "[SUCCESS] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a red error message prefixed with {@code [ERROR]}.
     *
     * @param msg The error text to display.
     */
    public static void printError(String msg) {
        System.out.println(RED + "[ERROR] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a yellow warning message prefixed with {@code [WARNING]}.
     *
     * @param msg The warning text to display.
     */
    public static void printWarning(String msg) {
        System.out.println(YELLOW + "[WARNING] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a cyan informational message prefixed with {@code [INFO]}.
     *
     * @param msg The informational text to display.
     */
    public static void printInfo(String msg) {
        System.out.println(CYAN + "[INFO] " + (msg == null ? "" : msg) + RESET);
    }

    /**
     * Prints a bold, blue-bordered section header banner around the specified title.
     *
     * @param title Section title text.
     */
    public static void printSectionHeader(String title) {
        System.out.println();
        System.out.println(BLUE + BOLD + HEADER_BORDER + RESET);
        System.out.println(CYAN + BOLD + "  " + (title == null ? "" : title) + RESET);
        System.out.println(BLUE + BOLD + HEADER_BORDER + RESET);
    }

    /**
     * Prints a standard blue horizontal divider line.
     */
    public static void printDivider() {
        System.out.println(BLUE + DIVIDER + RESET);
    }

    /**
     * Displays a colorful animated ASCII art welcome banner and loading bar
     * at application startup.
     */
    public static void playStartupAnimation() {
        String[] bannerLines = {
            CYAN + BOLD + "  " + HEADER_BORDER + RESET,
            PURPLE + BOLD + "    ____  __  __ ____  _____   _____ _  _  _____ " + RESET,
            PURPLE + BOLD + "   / ___||  \\/  |  _ \\| ____| |___ /| || ||___ / " + RESET,
            CYAN + BOLD + "  | |    | |\\/| | |_) |  _|     |_ \\| || |_ |_ \\ " + RESET,
            CYAN + BOLD + "  | |___ | |  | |  __/| |___   ___) |__   _|__) |" + RESET,
            BLUE + BOLD + "   \\____||_|  |_|_|   |_____| |____/   |_||____/ " + RESET,
            GREEN + BOLD + "        TERMINAL E-COMMERCE PLATFORM (JAVA + MYSQL)" + RESET,
            CYAN + BOLD + "  " + HEADER_BORDER + RESET
        };

        System.out.println();
        for (String line : bannerLines) {
            System.out.println(line);
            sleepSafely(55);
        }

        System.out.print(YELLOW + "  Initializing modules: [" + RESET);
        for (int i = 0; i < 12; i++) {
            System.out.print(GREEN + "#" + RESET);
            sleepSafely(45);
        }
        System.out.println(YELLOW + "] " + GREEN + "100%" + RESET);
        System.out.println();
    }

    /**
     * Displays a colorful animated ASCII art goodbye screen on application exit.
     */
    public static void playShutdownAnimation() {
        String[] goodbyeLines = {
            "",
            BLUE + BOLD + "  " + HEADER_BORDER + RESET,
            PURPLE + BOLD + "    ____                 _ _                 _ " + RESET,
            PURPLE + BOLD + "   / ___| ___   ___   __| | |__  _   _  ___ | |" + RESET,
            CYAN + BOLD + "  | |  _ / _ \\ / _ \\ / _` | '_ \\| | | |/ _ \\| |" + RESET,
            CYAN + BOLD + "  | |_| | (_) | (_) | (_| | |_) | |_| |  __/|_|" + RESET,
            GREEN + BOLD + "   \\____|\\___/ \\___/ \\__,_|_.__/ \\__, |\\___|(_)" + RESET,
            GREEN + BOLD + "                                 |___/         " + RESET,
            YELLOW + "     Thank you for shopping with CMPE 343 E-Commerce! See you soon." + RESET,
            BLUE + BOLD + "  " + HEADER_BORDER + RESET
        };

        for (String line : goodbyeLines) {
            System.out.println(line);
            sleepSafely(55);
        }
    }

    /**
     * Pauses execution briefly for terminal animations while cleanly preserving
     * thread interruption state.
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