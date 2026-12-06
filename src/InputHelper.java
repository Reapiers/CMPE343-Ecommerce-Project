import java.io.Console;
import java.io.FilterReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Crash-proof console input validation utility class for the terminal-based e-commerce application.
 * <p>
 * All input methods read full lines via {@link Scanner#nextLine()} and parse manually so leftover
 * newline characters never corrupt subsequent prompts. Supports UTF-8 Turkish characters
 * (e.g., {@code "Göktuğ Ateş"}, {@code "Çelik Çaydanlık"}), displays ANSI-colored error and
 * format hints, and re-prompts cleanly without crashing on invalid types, empty lines,
 * numeric overflows, {@code NaN}, or {@code Infinity}.
 * </p>
 *
 * @author Efe Deniz Işıkören
 * @author Berkay Kutlu
 */
public final class InputHelper {

    /** ANSI escape code to reset terminal text formatting. */
    private static final String ANSI_RESET = "\u001B[0m";

    /** ANSI escape code for red error messages. */
    private static final String ANSI_RED = "\u001B[31m";

    /** ANSI escape code for yellow warning messages. */
    private static final String ANSI_YELLOW = "\u001B[33m";

    /** ANSI escape code for cyan prompt highlights. */
    private static final String ANSI_CYAN = "\u001B[36m";

    /** ANSI escape code for bold terminal text. */
    private static final String ANSI_BOLD = "\u001B[1m";

    /** Standard email validation regular expression. */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** Strict decimal format pattern rejecting suffixes like {@code 12f}/{@code 12d}, {@code NaN}, or {@code Infinity}. */
    private static final Pattern DECIMAL_PATTERN =
            Pattern.compile("^[+-]?(\\d+(\\.\\d+)?|\\.\\d+)$");

    /** Maximum allowed email length matching the database schema. */
    private static final int MAX_EMAIL_LENGTH = 150;

    /**
     * Private constructor to prevent instantiation of this utility class.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private InputHelper() {
        throw new UnsupportedOperationException("InputHelper is a utility class and cannot be instantiated.");
    }

    /**
     * Creates and returns a {@link Scanner} configured with UTF-8 encoding
     * to properly read Turkish and other Unicode characters from {@link System#in}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @return A new UTF-8 {@link Scanner} wrapping {@link System#in}.
     */
    public static Scanner createUtf8Scanner() {
        Console console = System.console();
        if (console != null) {
            return new Scanner(new EnterWatchingReader(console.reader()));
        }

        String stdinEncoding = System.getProperty("stdin.encoding");
        if (stdinEncoding != null && !stdinEncoding.trim().isEmpty()) {
            try {
                return new Scanner(System.in, Charset.forName(stdinEncoding.trim()));
            } catch (Exception ignored) {
                // Fall back to UTF-8 if stdin.encoding is unavailable
            }
        }
        return new Scanner(System.in, StandardCharsets.UTF_8);
    }

    /**
     * Reads an integer from the console within the inclusive range {@code [min, max]}.
     * Displays a clear format and range error message if the input is empty, not a valid
     * integer, overflows {@code int}, or falls outside the allowed bounds.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     * @param prompt  The prompt message displayed before reading input.
     * @param min     Minimum accepted integer value (inclusive).
     * @param max     Maximum accepted integer value (inclusive).
     * @return A validated integer within {@code [min, max]}.
     * @throws EndOfInputException If the input stream ends (e.g., Ctrl+Z / Ctrl+D) before a valid value is entered.
     */
    public static int readInt(Scanner scanner, String prompt, int min, int max) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }
        int lower = Math.min(min, max);
        int upper = Math.max(min, max);

        while (true) {
            if (prompt != null && !prompt.isEmpty()) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
            }
            if (!scanner.hasNextLine()) {
                // Input stream closed (Ctrl+Z / Ctrl+D): throw exception so Main can exit cleanly
                // instead of returning a synthetic fallback value.
                throw new EndOfInputException();
            }

            String raw = scanner.nextLine().trim();
            if (raw.isEmpty()) {
                System.out.println(ANSI_YELLOW + "[WARNING] Input cannot be empty. Please enter a whole number between "
                        + lower + " and " + upper + "." + ANSI_RESET);
                continue;
            }

            try {
                int value = Integer.parseInt(raw);
                if (value < lower || value > upper) {
                    System.out.println(ANSI_RED + "[ERROR] Value out of range! Please enter a whole number between "
                            + lower + " and " + upper + " (inclusive)." + ANSI_RESET);
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println(ANSI_RED + "[ERROR] Invalid integer format (e.g., 1, 5, 10). "
                        + "Please enter a valid whole number between " + lower + " and " + upper + "." + ANSI_RESET);
            }
        }
    }

    /**
     * Reads a decimal number from the console within the inclusive range {@code [min, max]}.
     * Replaces commas ({@code ,}) with dots ({@code .}) before parsing, rejects {@code NaN},
     * {@code Infinity}, non-numeric inputs, and out-of-range or negative numbers when {@code min >= 0}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     * @param prompt  The prompt message displayed before reading input.
     * @param min     Minimum accepted decimal value (inclusive).
     * @param max     Maximum accepted decimal value (inclusive).
     * @return A validated finite {@code double} within {@code [min, max]}.
     * @throws EndOfInputException If the input stream ends (e.g., Ctrl+Z / Ctrl+D) before a valid value is entered.
     */
    public static double readDouble(Scanner scanner, String prompt, double min, double max) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }
        double lower = Math.min(min, max);
        double upper = Math.max(min, max);

        while (true) {
            if (prompt != null && !prompt.isEmpty()) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
            }
            if (!scanner.hasNextLine()) {
                // Same rule as readInt: throw exception on EOF so the application closes cleanly.
                throw new EndOfInputException();
            }

            String raw = scanner.nextLine().trim();
            if (raw.isEmpty()) {
                System.out.println(ANSI_YELLOW + "[WARNING] Input cannot be empty. Please enter a decimal number (e.g., 49.99 or 49,99)."
                        + ANSI_RESET);
                continue;
            }

            String normalized = raw.replace(',', '.');
            if (!DECIMAL_PATTERN.matcher(normalized).matches()) {
                System.out.println(ANSI_RED + "[ERROR] Invalid number format! Please enter a valid decimal number (e.g., 125.50 or 125,50)."
                        + ANSI_RESET);
                continue;
            }

            try {
                double value = Double.parseDouble(normalized);
                if (Double.isNaN(value) || Double.isInfinite(value)) {
                    System.out.println(ANSI_RED + "[ERROR] Number is too large or not finite. Please enter a realistic decimal value."
                            + ANSI_RESET);
                    continue;
                }
                if (lower >= 0.0 && value < 0.0) {
                    System.out.println(ANSI_RED + "[ERROR] Negative values are not allowed. Please enter a value of at least "
                            + formatBound(lower) + "." + ANSI_RESET);
                    continue;
                }
                if (value < lower || value > upper) {
                    if (upper >= Double.MAX_VALUE / 2.0) {
                        System.out.println(ANSI_RED + "[ERROR] Value must be at least "
                                + formatBound(lower) + "." + ANSI_RESET);
                    } else {
                        System.out.println(ANSI_RED + "[ERROR] Value out of range! Please enter a number between "
                                + formatBound(lower) + " and " + formatBound(upper) + "." + ANSI_RESET);
                    }
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println(ANSI_RED + "[ERROR] Invalid decimal number! Example format: 49.99 or 49,99."
                        + ANSI_RESET);
            }
        }
    }

    /**
     * Reads a trimmed, non-blank string from the console, preserving UTF-8 Turkish characters.
     * Re-prompts if the user enters an empty or whitespace-only line.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     * @param prompt  The prompt message displayed before reading input.
     * @return A non-empty, trimmed string.
     */
    public static String readNonEmptyString(Scanner scanner, String prompt) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }

        while (true) {
            if (prompt != null && !prompt.isEmpty()) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
            }
            if (!scanner.hasNextLine()) {
                return "";
            }

            String value = scanner.nextLine().trim();
            if (value.isEmpty()) {
                System.out.println(ANSI_YELLOW + "[WARNING] This field cannot be empty or whitespace-only. Please try again."
                        + ANSI_RESET);
                continue;
            }
            return value;
        }
    }

    /**
     * Reads and validates an email address against a standard email regular expression.
     * Displays an example format ({@code name@example.com}) if the entered email is invalid.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     * @param prompt  The prompt message displayed before reading input.
     * @return A validated, trimmed email address.
     */
    public static String readEmail(Scanner scanner, String prompt) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }

        while (true) {
            if (prompt != null && !prompt.isEmpty()) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
            }
            if (!scanner.hasNextLine()) {
                return "";
            }

            String email = scanner.nextLine().trim();
            if (email.isEmpty()) {
                System.out.println(ANSI_YELLOW + "[WARNING] Email cannot be empty. Valid format example: name@example.com"
                        + ANSI_RESET);
                continue;
            }
            if (email.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
                System.out.println(ANSI_RED + "[ERROR] Invalid email format! Please enter a valid email (e.g., name@example.com)."
                        + ANSI_RESET);
                continue;
            }
            return email;
        }
    }

    /**
     * Reads a non-blank password enforcing at least {@code minLength} characters.
     * Allows passing {@code minLength = 1} for login or higher minimums (e.g., {@code 6})
     * for registration and password changes. Masks typed characters with {@code *} on Windows
     * consoles and falls back to {@link Console#readPassword(String, Object...)} or standard
     * input when unavailable.
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     *
     * @param scanner   The shared {@link Scanner} instance (never closed by this method).
     * @param prompt    The prompt message displayed before reading input.
     * @param minLength Minimum required password length (clamped to at least {@code 1}).
     * @return A non-blank password meeting the minimum length requirement.
     */
    public static String readPassword(Scanner scanner, String prompt, int minLength) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }
        int effectiveMinLength = Math.max(1, minLength);

        Console console = ConsoleUI.isAnimatedTerminal() ? System.console() : null;

        while (true) {
            String safePrompt = (prompt == null) ? "" : prompt;
            String password;
            if (console != null) {
                String formattedPrompt = ConsoleUI.marginSpaces() + ANSI_CYAN + safePrompt + ANSI_RESET;
                String masked = readMaskedPasswordOnWindows(formattedPrompt);
                if (masked != null) {
                    password = masked;
                } else {
                    char[] typed = console.readPassword("%s", formattedPrompt);
                    CenteredOutputStream.startNewLine();
                    if (typed == null) {
                        return "";
                    }
                    password = new String(typed);
                }
            } else {
                if (!safePrompt.isEmpty()) {
                    System.out.print(ANSI_CYAN + safePrompt + ANSI_RESET);
                }
                if (!scanner.hasNextLine()) {
                    return "";
                }
                password = scanner.nextLine();
            }

            if (password.trim().isEmpty()) {
                System.out.println(ANSI_YELLOW + "[WARNING] Password cannot be empty or whitespace-only. Please try again."
                        + ANSI_RESET);
                continue;
            }
            if (password.length() < effectiveMinLength) {
                System.out.println(ANSI_RED + "[ERROR] Password must be at least "
                        + effectiveMinLength + " character(s) long." + ANSI_RESET);
                continue;
            }
            return password;
        }
    }

    /**
     * Reads a password character-by-character on Windows consoles, echoing {@code *} for each
     * typed character and supporting Backspace. Returns {@code null} on non-Windows systems
     * or if the console helper fails so the caller can fall back to {@link Console#readPassword}.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param formattedPrompt Fully formatted prompt (including margin and ANSI colors).
     * @return Entered password string, or {@code null} to fall back.
     */
    private static String readMaskedPasswordOnWindows(String formattedPrompt) {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            return null;
        }

        String script = "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; "
                + "[Console]::Error.Write($env:HASSMARKT_PROMPT); "
                + "$sb = New-Object System.Text.StringBuilder; "
                + "$bs = ([string][char]8) + ' ' + ([string][char]8); "
                + "while ($true) { "
                + "  $k = [Console]::ReadKey($true); "
                + "  if ($k.Key -eq 'Enter') { [Console]::Error.WriteLine(); break } "
                + "  elseif ($k.Key -eq 'Backspace') { "
                + "    if ($sb.Length -gt 0) { $sb.Length = $sb.Length - 1; [Console]::Error.Write($bs) } "
                + "  } elseif ($k.KeyChar -ne [char]0 -and -not [char]::IsControl($k.KeyChar)) { "
                + "    [void]$sb.Append($k.KeyChar); [Console]::Error.Write('*') "
                + "  } "
                + "}; "
                + "[Console]::Out.Write($sb.ToString())";

        ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-Command", script);
        pb.environment().put("HASSMARKT_PROMPT", formattedPrompt);
        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

        Process process = null;
        try {
            process = pb.start();
            byte[] output = process.getInputStream().readAllBytes();
            int exitCode = process.waitFor();
            CenteredOutputStream.startNewLine();
            if (exitCode != 0) {
                return null;
            }
            return new String(output, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            return null;
        }
    }

    /**
     * Prompts the user for a Yes/No confirmation, accepting {@code Y}/{@code Yes} or
     * {@code N}/{@code No} case-insensitively using {@link Locale#ROOT}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     * @param prompt  The confirmation prompt displayed to the user.
     * @return {@code true} if the user confirms ({@code Y}/{@code YES}); {@code false} for ({@code N}/{@code NO}).
     */
    public static boolean readYesNo(Scanner scanner, String prompt) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner cannot be null.");
        }

        while (true) {
            if (prompt != null && !prompt.isEmpty()) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
            }
            if (!scanner.hasNextLine()) {
                return false;
            }

            String answer = scanner.nextLine().trim().toUpperCase(Locale.ROOT);
            if ("Y".equals(answer) || "YES".equals(answer)) {
                return true;
            }
            if ("N".equals(answer) || "NO".equals(answer)) {
                return false;
            }
            System.out.println(ANSI_YELLOW + "[WARNING] Invalid choice! Please enter 'Y' (Yes) or 'N' (No)."
                    + ANSI_RESET);
        }
    }

    /**
     * Displays {@code "Press Enter to continue..."} and waits until the user presses Enter.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared {@link Scanner} instance (never closed by this method).
     */
    public static void pressEnterToContinue(Scanner scanner) {
        if (scanner == null) {
            return;
        }
        System.out.print(ANSI_BOLD + "Press Enter to continue..." + ANSI_RESET);
        if (scanner.hasNextLine()) {
            scanner.nextLine();
        }
    }

    /**
     * Formats a numeric bound cleanly for display in validation error messages.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param value The numeric bound to format.
     * @return A readable string representation without trailing {@code .0} for whole numbers.
     */
    private static String formatBound(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1_000_000_000d) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /**
     * Reader wrapper that notifies {@link CenteredOutputStream#startNewLine()} after
     * every console read so subsequent centered output lines start with the proper margin
     * once the user presses Enter.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    private static final class EnterWatchingReader extends FilterReader {

        /**
         * Wraps the given console reader.
         * <p>Author: Efe Deniz Işıkören</p>
         *
         * @param in Underlying console reader.
         */
        EnterWatchingReader(Reader in) {
            super(in);
        }

        /**
         * Reads characters into the buffer and marks the start of a new output line.
         * <p>Author: Efe Deniz Işıkören</p>
         *
         * @param buffer Destination character buffer.
         * @param offset Starting index in the buffer.
         * @param length Maximum number of characters to read.
         * @return Number of characters read, or {@code -1} on end of stream.
         * @throws IOException If reading fails.
         */
        @Override
        public int read(char[] buffer, int offset, int length) throws IOException {
            int count = super.read(buffer, offset, length);
            CenteredOutputStream.startNewLine();
            return count;
        }
    }
}
