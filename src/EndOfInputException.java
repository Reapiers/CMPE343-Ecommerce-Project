/**
 * Custom unchecked exception thrown when the user's terminal input stream closes.
 * <p>
 * When the user presses {@code Ctrl+Z} + Enter (Windows) or {@code Ctrl+D} (macOS/Linux)
 * in the terminal, no further input lines remain. {@link InputHelper} throws this exception
 * so {@link Main} can catch it and shut down cleanly without entering an infinite loop or
 * recording unintended fallback values (such as a 1-star rating).
 * </p>
 *
 * @author Efe Deniz Işıkören
 */
public class EndOfInputException extends RuntimeException {

    /** Serialization version identifier required for {@link RuntimeException} subclasses. */
    private static final long serialVersionUID = 1L;

    /**
     * Constructs a new exception with a default end-of-input message.
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public EndOfInputException() {
        super("Terminal input ended.");
    }
}
