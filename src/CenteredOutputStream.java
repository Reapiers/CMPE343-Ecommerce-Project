import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Output stream wrapper that prepends left padding spaces to each printed line
 * so the entire application appears centered inside the terminal window.
 * <p>
 * {@link ConsoleUI#enableCenteredLayout(java.nio.charset.Charset)} replaces
 * {@code System.out} and {@code System.err} with this stream so every class
 * (menus, controllers, and services) renders centered automatically without
 * modifying individual print statements.
 * </p>
 * <p>
 * Each line is buffered until a newline ({@code \n}) or carriage return ({@code \r})
 * arrives, then prefixed with the computed left margin. Wide lines (such as product
 * catalog tables) automatically shrink their margin so they fit cleanly within the
 * window width. When the user presses Enter, {@link InputHelper} calls
 * {@link #startNewLine()} so the next output line resumes with padding.
 * </p>
 *
 * @author Efe Deniz Işıkören
 */
public class CenteredOutputStream extends FilterOutputStream {

    /**
     * Tracks whether the next written character begins a new line.
     * Shared across {@code System.out} and {@code System.err} since both target the same terminal.
     */
    private static boolean lineStart = true;

    /** Default number of leading spaces prepended to standard lines. */
    private final int marginWidth;

    /** Terminal window width in columns ({@code 0} disables dynamic shrinking for wide lines). */
    private final int columns;

    /** {@code true} when UTF-8 encoding is active so multi-byte characters count as one column. */
    private final boolean utf8;

    /** Buffer accumulating bytes for the current line until line completion or flush. */
    private final ByteArrayOutputStream pending = new ByteArrayOutputStream();

    /**
     * Creates a centering stream with a fixed left margin and unknown terminal width.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param out         Underlying output stream (e.g., {@code System.out}).
     * @param marginWidth Left margin width in characters.
     */
    public CenteredOutputStream(OutputStream out, int marginWidth) {
        this(out, marginWidth, 0, true);
    }

    /**
     * Creates a centering stream aware of the terminal width so wide lines are shifted
     * left as needed to fit without wrapping.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param out         Underlying output stream (e.g., {@code System.out}).
     * @param marginWidth Default left margin width in characters for normal lines.
     * @param columns     Terminal window width in columns ({@code 0} if unknown).
     * @param utf8        {@code true} if the output stream uses UTF-8 encoding.
     */
    public CenteredOutputStream(OutputStream out, int marginWidth, int columns, boolean utf8) {
        super(out);
        this.marginWidth = Math.max(0, marginWidth);
        this.columns = columns;
        this.utf8 = utf8;
    }

    /**
     * Writes a single byte, buffering characters at the start of a line until the
     * line length is known and flushing with left padding once the line ends.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param b The byte to write.
     * @throws IOException If an I/O error occurs in the underlying stream.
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
            out.write(b);   // Line already started (e.g., continuation after a prompt): write directly
        }
    }

    /**
     * Writes a slice of a byte array by delegating each byte to {@link #write(int)}.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param b   Source byte array.
     * @param off Start offset in the array.
     * @param len Number of bytes to write.
     * @throws IOException If an I/O error occurs in the underlying stream.
     */
    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        for (int i = off; i < off + len; i++) {
            write(b[i]);
        }
    }

    /**
     * Flushes any buffered partial line (such as an interactive input prompt) with the
     * standard left margin so the user sees it immediately.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @throws IOException If an I/O error occurs in the underlying stream.
     */
    @Override
    public void flush() throws IOException {
        writePending(false);
        out.flush();
    }

    /**
     * Writes the buffered line preceded by the calculated left padding spaces.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param lineComplete {@code true} if the line has ended and margin shrinking may apply.
     * @throws IOException If an I/O error occurs in the underlying stream.
     */
    private void writePending(boolean lineComplete) throws IOException {
        if (pending.size() == 0) {
            return;
        }
        byte[] line = pending.toByteArray();
        pending.reset();

        int margin = marginWidth;
        if (lineComplete && columns > 0) {
            // Shrink the left margin if the line plus margin exceeds the terminal width
            margin = Math.max(0, Math.min(marginWidth, columns - visibleLength(line)));
        }
        out.write(" ".repeat(margin).getBytes());
        out.write(line);
        lineStart = false;
    }

    /**
     * Counts visible display columns in a byte buffer, ignoring ANSI escape sequences
     * ({@code ESC[...m}) and UTF-8 continuation bytes.
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param line Raw bytes of the line.
     * @return Visible character width on screen.
     */
    private int visibleLength(byte[] line) {
        int count = 0;
        int i = 0;
        while (i < line.length) {
            int b = line[i] & 0xFF;
            if (b == 0x1B && i + 1 < line.length && line[i + 1] == '[') {
                i += 2;
                while (i < line.length && ((line[i] & 0xFF) < 0x40 || (line[i] & 0xFF) > 0x7E)) {
                    i++;            // ANSI sequence parameter bytes
                }
                i++;                // ANSI sequence final command character (e.g., 'm')
                continue;
            }
            if (!utf8 || (b & 0xC0) != 0x80) {
                count++;            // Do not double-count UTF-8 continuation bytes
            }
            i++;
        }
        return count;
    }

    /**
     * Marks that subsequent output begins on a fresh line. Called after user Enter input
     * or terminal screen clears so the next line receives left padding.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public static void startNewLine() {
        lineStart = true;
    }
}
