import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Service class responsible for user authentication, registration, default test-user
 * seeding, seller applications, and account settings management (including undo support).
 * <p>
 * Uses Java's built-in {@code PBKDF2WithHmacSHA256} algorithm with a random salt and
 * constant-time verification via {@link MessageDigest#isEqual(byte[], byte[])} with no
 * external library dependencies. All database queries use {@link PreparedStatement} to
 * prevent SQL injection, and UTF-8 Turkish characters (e.g., {@code "Göktuğ Ateş"})
 * are supported across user profile fields.
 * </p>
 *
 * @author Berkay Kutlu
 * @author İsmet Hancıoğlu
 */
public class AuthService {

    /** PBKDF2 password hashing algorithm identifier. */
    private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";

    /** Number of PBKDF2 iterations. */
    private static final int PBKDF2_ITERATIONS = 65536;

    /** Derived key length in bits. */
    private static final int KEY_LENGTH_BITS = 256;

    /** Random salt length in bytes. */
    private static final int SALT_LENGTH_BYTES = 16;

    /** Minimum required password length during registration and password updates. */
    private static final int MIN_PASSWORD_LENGTH = 6;

    /** Regular expression for validating email addresses. */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** Regular expression for validating usernames (3-50 characters: Unicode/Turkish letters, digits, ., _, -). */
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[\\p{L}0-9_.-]{3,50}$");

    /**
     * Regular expression for first names and surnames: letters only (Turkish letters included).
     * Words may be separated by a single space, hyphen or apostrophe (e.g. "Ali Can", "Ayşe-Nur").
     */
    private static final Pattern PERSON_NAME_PATTERN =
            Pattern.compile("^\\p{L}+(?:[ '-]\\p{L}+)*$");

    /** Regular expression for surnames: like first names, but spaces are not allowed (e.g. "Hancıoğlu", "Yılmaz-Kaya"). */
    private static final Pattern SURNAME_PATTERN =
            Pattern.compile("^\\p{L}+(?:['-]\\p{L}+)*$");

    /** Undo log action_type constant for first name updates. */
    private static final String ACTION_UPDATE_NAME = "ACCOUNT_UPDATE_NAME";

    /** Undo log action_type constant for surname updates. */
    private static final String ACTION_UPDATE_SURNAME = "ACCOUNT_UPDATE_SURNAME";

    /** Undo log action_type constant for email updates. */
    private static final String ACTION_UPDATE_EMAIL = "ACCOUNT_UPDATE_EMAIL";

    /** Undo log action_type constant for password updates. */
    private static final String ACTION_UPDATE_PASSWORD = "ACCOUNT_UPDATE_PASSWORD";

    /** Per-user in-memory undo stack for account setting changes. */
    private final Map<Integer, Deque<AccountChangeRecord>> accountUndoStacks = new HashMap<>();

    /**
     * Internal record holding a single account setting change for undo operations.
     *
     * <p>Author: Berkay Kutlu</p>
     */
    private static final class AccountChangeRecord {

        /** Corresponding {@code undo_logs.log_id} in the database (0 if unavailable). */
        private final int logId;

        /** Internal field name ({@code name}, {@code surname}, {@code email}, {@code password}). */
        private final String fieldName;

        /** Action type stored in {@code undo_logs.action_type}. */
        private final String actionType;

        /** Value prior to the change. */
        private final String oldValue;

        /** Value after the change. */
        private final String newValue;

        /**
         * Creates a new account change record.
         *
         * <p>Author: Berkay Kutlu</p>
         *
         * @param logId      The database log ID in {@code undo_logs}.
         * @param fieldName  The internal name of the updated field.
         * @param actionType The action type label stored in {@code undo_logs}.
         * @param oldValue   The value before the update.
         * @param newValue   The value after the update.
         */
        private AccountChangeRecord(int logId, String fieldName, String actionType,
                                    String oldValue, String newValue) {
            this.logId = logId;
            this.fieldName = fieldName;
            this.actionType = actionType;
            this.oldValue = oldValue;
            this.newValue = newValue;
        }
    }

    /**
     * Constructs a new {@code AuthService} instance.
     *
     * <p>Author: Berkay Kutlu</p>
     */
    public AuthService() {
        // Default constructor
    }

    /**
     * Validates whether the given email address matches a standard email format.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param email The email address to validate.
     * @return {@code true} if the email format and length are valid; {@code false} otherwise.
     */
    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim();
        return !trimmed.isEmpty() && trimmed.length() <= 150 && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Validates whether the given username matches the allowed format (3-50 characters).
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param username The username to validate.
     * @return {@code true} if valid; {@code false} otherwise.
     */
    public static boolean isValidUsername(String username) {
        if (username == null) {
            return false;
        }
        return USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    /**
     * Validates a first name or surname. Only letters (Turkish letters included) are allowed,
     * optionally separated by a single space, hyphen or apostrophe. Digits and other symbols
     * are rejected.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param personName The first name or surname to validate.
     * @return {@code true} if the value is a valid name of at most 100 characters; {@code false} otherwise.
     */
    public static boolean isValidPersonName(String personName) {
        if (personName == null) {
            return false;
        }
        String trimmed = personName.trim();
        return trimmed.length() <= 100 && PERSON_NAME_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Validates a surname. Only letters (Turkish letters included) are allowed, optionally
     * joined by a hyphen or apostrophe. Spaces, digits and other symbols are rejected.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param surname The surname to validate.
     * @return {@code true} if the value is a valid surname of at most 100 characters; {@code false} otherwise.
     */
    public static boolean isValidSurname(String surname) {
        if (surname == null) {
            return false;
        }
        String trimmed = surname.trim();
        return trimmed.length() <= 100 && SURNAME_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Hashes a plain-text password using {@code PBKDF2WithHmacSHA256} and a random
     * 16-byte salt, returning it in {@code Base64(salt):Base64(hash)} format.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param password The plain-text password to hash.
     * @return The {@code salt:hash} formatted string, or {@code null} if input is invalid
     *         or a cryptographic error occurs.
     */
    public static String hashPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            return null;
        }

        byte[] salt = new byte[SALT_LENGTH_BYTES];
        new SecureRandom().nextBytes(salt);

        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            String encodedSalt = Base64.getEncoder().encodeToString(salt);
            String encodedHash = Base64.getEncoder().encodeToString(hash);
            return encodedSalt + ":" + encodedHash;
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("[SECURITY ERROR] Failed to hash password: " + e.getMessage());
            return null;
        } finally {
            spec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }

    /**
     * Verifies a plain-text password against a stored {@code Base64(salt):Base64(hash)} string
     * using constant-time comparison ({@link MessageDigest#isEqual(byte[], byte[])}).
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param password   The plain-text password entered by the user.
     * @param storedHash The stored password hash in {@code salt:hash} format.
     * @return {@code true} if the password matches; {@code false} on mismatch or invalid format.
     */
    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null || password.isEmpty() || storedHash.isEmpty()) {
            return false;
        }

        String[] parts = storedHash.split(":", -1);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return false;
        }

        byte[] salt;
        byte[] expectedHash;
        try {
            salt = Base64.getDecoder().decode(parts[0]);
            expectedHash = Base64.getDecoder().decode(parts[1]);
        } catch (IllegalArgumentException e) {
            return false;
        }

        char[] passwordChars = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, expectedHash.length * 8);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(HASH_ALGORITHM);
            byte[] actualHash = factory.generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            System.err.println("[SECURITY ERROR] Failed to verify password: " + e.getMessage());
            return false;
        } finally {
            spec.clearPassword();
            Arrays.fill(passwordChars, '\0');
        }
    }

    /**
     * Checks whether the mandatory default test accounts ({@code cust}, {@code sell},
     * {@code admin}) exist in the {@code users} table and inserts any missing ones with
     * securely hashed passwords via {@link #hashPassword(String)}.
     *
     * <p>Author: Berkay Kutlu</p>
     */
    public void seedDefaultUsers() {
        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return;
            }
            seedUserIfMissing(conn, "cust", "cust", "Default", "Customer",
                    "cust@ecommerce.com", "CUSTOMER", "NONE");
            seedUserIfMissing(conn, "sell", "sell", "Default", "Seller",
                    "sell@ecommerce.com", "SELLER", "APPROVED");
            seedUserIfMissing(conn, "admin", "admin", "System", "Admin",
                    "admin@ecommerce.com", "ADMIN", "NONE");
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Failed to seed default users: " + e.getMessage());
        }
    }

    /**
     * Registers a new Customer account with the default {@code CUSTOMER} role and
     * {@code NONE} seller status.
     *
     * <p>Author: Berkay Kutlu | Updated by: İsmet Hancıoğlu</p>
     *
     * @param username Unique username (3-50 characters).
     * @param password Plain-text password (must not be blank and must be at least 6 characters).
     * @param name     User's first name (Turkish characters supported).
     * @param surname  User's surname (Turkish characters supported).
     * @param email    Unique email address.
     * @return {@code true} if registration succeeded; {@code false} on validation or database error.
     */
    public boolean register(String username, String password, String name, String surname, String email) {
        return register(username, password, name, surname, email, false);
    }

    /**
     * Registers a new user account with the {@code CUSTOMER} role. If {@code registerAsSeller}
     * is {@code true}, the account is created with a {@code PENDING} seller application so an
     * administrator can approve it; otherwise the seller status is {@code NONE}.
     * <p>
     * Validates non-blank inputs, username format, email regex format, minimum password
     * length, and uniqueness of both username and email. Supports UTF-8 Turkish characters
     * in name and surname fields.
     * </p>
     *
     * <p>Author: Berkay Kutlu | Updated by: İsmet Hancıoğlu</p>
     *
     * @param username Unique username (3-50 characters).
     * @param password Plain-text password (must not be blank and must be at least 6 characters).
     * @param name     User's first name (Turkish characters supported).
     * @param surname  User's surname (Turkish characters supported).
     * @param email    Unique email address.
     * @param registerAsSeller {@code true} to submit a seller application together with the account.
     * @return {@code true} if registration succeeded; {@code false} on validation or database error.
     */
    public boolean register(String username, String password, String name, String surname, String email,
                            boolean registerAsSeller) {
        String cleanUsername = (username == null) ? "" : username.trim();
        String cleanName = (name == null) ? "" : name.trim();
        String cleanSurname = (surname == null) ? "" : surname.trim();
        String cleanEmail = (email == null) ? "" : email.trim();

        if (!isValidUsername(cleanUsername)) {
            System.out.println("[ERROR] Username must be 3-50 characters and contain only letters (including Turkish letters), digits, '.', '_', or '-'.");
            return false;
        }
        if (password == null || password.trim().isEmpty() || password.length() < MIN_PASSWORD_LENGTH) {
            System.out.println("[ERROR] Password cannot be blank and must be at least "
                    + MIN_PASSWORD_LENGTH + " characters long.");
            return false;
        }
        if (cleanName.isEmpty() || cleanSurname.isEmpty()) {
            System.out.println("[ERROR] First name and surname cannot be blank.");
            return false;
        }
        if (cleanName.length() > 100 || cleanSurname.length() > 100) {
            System.out.println("[ERROR] First name and surname cannot exceed 100 characters.");
            return false;
        }
        if (!isValidPersonName(cleanName) || !isValidSurname(cleanSurname)) {
            System.out.println("[ERROR] First name and surname can only contain letters (no digits or symbols).");
            return false;
        }
        if (!isValidEmail(cleanEmail)) {
            System.out.println("[ERROR] Invalid email format! Example: user@example.com");
            return false;
        }

        String passwordHash = hashPassword(password);
        if (passwordHash == null) {
            System.out.println("[ERROR] Could not hash the password securely. Please try again.");
            return false;
        }

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }
            if (usernameExists(conn, cleanUsername)) {
                System.out.println("[ERROR] Username '" + cleanUsername + "' is already taken.");
                return false;
            }
            if (emailExists(conn, cleanEmail, -1)) {
                System.out.println("[ERROR] Email '" + cleanEmail + "' is already registered to another account.");
                return false;
            }

            String insertSql = "INSERT INTO users "
                    + "(username, password_hash, name, surname, email, role, seller_status) "
                    + "VALUES (?, ?, ?, ?, ?, 'CUSTOMER', ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, cleanUsername);
                ps.setString(2, passwordHash);
                ps.setString(3, cleanName);
                ps.setString(4, cleanSurname);
                ps.setString(5, cleanEmail);
                ps.setString(6, registerAsSeller ? "PENDING" : "NONE");

                int affected = ps.executeUpdate();
                if (affected > 0) {
                    System.out.println("[SUCCESS] Registration complete! Welcome, "
                            + cleanName + " " + cleanSurname + " (Role: Customer).");
                    if (registerAsSeller) {
                        System.out.println("[INFO] Your seller application has been submitted and is PENDING "
                                + "admin approval. After approval, log in again to access the Seller menu.");
                    }
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] An error occurred during registration: " + e.getMessage());
        }
        return false;
    }

    /**
     * Authenticates a user against the {@code users} table and returns a {@link Customer},
     * {@link Seller}, or {@link Admin} object polymorphically based on the stored role.
     * <p>
     * Registration password length restrictions are intentionally not enforced during login
     * so seeded test accounts (e.g., {@code cust}/{@code cust}, {@code sell}/{@code sell})
     * can authenticate cleanly.
     * </p>
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param username The username entered by the user.
     * @param password The plain-text password entered by the user.
     * @return A role-specific {@link User} instance if authentication succeeds; {@code null} otherwise.
     */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            System.out.println("[ERROR] Username and password cannot be empty.");
            return null;
        }

        String cleanUsername = username.trim();
        String sql = "SELECT u.user_id, u.username, u.password_hash, u.name, u.surname, "
                + "u.email, u.role, u.seller_status, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.customer_id = u.user_id) AS order_count "
                + "FROM users u WHERE u.username = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanUsername);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("[ERROR] Invalid username or password. Please try again.");
                        return null;
                    }

                    String storedHash = rs.getString("password_hash");
                    if (!verifyPassword(password, storedHash)) {
                        System.out.println("[ERROR] Invalid username or password. Please try again.");
                        return null;
                    }

                    int userId = rs.getInt("user_id");
                    String dbUsername = rs.getString("username");
                    String name = rs.getString("name");
                    String surname = rs.getString("surname");
                    String email = rs.getString("email");
                    String role = rs.getString("role");
                    String sellerStatus = rs.getString("seller_status");

                    int orderCount = rs.getInt("order_count");

                    String normalizedRole = (role == null) ? "CUSTOMER" : role.trim().toUpperCase(Locale.ROOT);
                    User loggedInUser;
                    switch (normalizedRole) {
                        case "ADMIN":
                            loggedInUser = new Admin(userId, dbUsername, name, surname, email, sellerStatus);
                            break;
                        case "SELLER":
                            loggedInUser = new Seller(userId, dbUsername, name, surname, email, sellerStatus);
                            break;
                        default:
                            loggedInUser = new Customer(userId, dbUsername, name, surname, email, sellerStatus);
                            break;
                    }
                    loggedInUser.setLoyaltyXp(orderCount * User.XP_PER_ORDER);
                    return loggedInUser;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] An error occurred during login: " + e.getMessage());
            return null;
        }
    }

    /**
     * Submits a seller application for the given {@link Customer} by setting
     * {@code seller_status} to {@code PENDING} in both the database and the in-memory object.
     * <p>
     * Blocks the request with a clear message if the user is an Admin, already a Seller,
     * or already has a {@code PENDING} or {@code APPROVED} seller status.
     * </p>
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param user The {@link Customer} applying to become a seller.
     * @return {@code true} if the status was updated to {@code PENDING}; {@code false} otherwise.
     */
    public boolean applyForSeller(Customer user) {
        if (user == null) {
            System.out.println("[ERROR] No active user session found.");
            return false;
        }
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            System.out.println("[WARNING] Administrator accounts cannot apply to become sellers.");
            return false;
        }
        if ("SELLER".equalsIgnoreCase(user.getRole())) {
            System.out.println("[WARNING] Your account already has Seller privileges.");
            return false;
        }

        String selectSql = "SELECT role, seller_status FROM users WHERE user_id = ?";
        String updateSql = "UPDATE users SET seller_status = 'PENDING' WHERE user_id = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement selectPs = conn.prepareStatement(selectSql)) {
                selectPs.setInt(1, user.getUserId());
                try (ResultSet rs = selectPs.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("[ERROR] User record was not found in the database.");
                        return false;
                    }
                    String dbRole = rs.getString("role");
                    String dbStatus = rs.getString("seller_status");
                    if ("SELLER".equalsIgnoreCase(dbRole) || "APPROVED".equalsIgnoreCase(dbStatus)) {
                        user.setSellerStatus("APPROVED");
                        System.out.println("[WARNING] Your seller application has already been approved.");
                        return false;
                    }
                    if ("PENDING".equalsIgnoreCase(dbStatus)) {
                        user.setSellerStatus("PENDING");
                        System.out.println("[WARNING] You already have a seller application pending admin review.");
                        return false;
                    }
                }
            }

            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setInt(1, user.getUserId());
                int updated = updatePs.executeUpdate();
                if (updated > 0) {
                    user.setSellerStatus("PENDING");
                    System.out.println("[SUCCESS] Seller application submitted! Status is now PENDING.");
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Failed to submit seller application: " + e.getMessage());
        }
        return false;
    }

    /**
     * Checks whether the given password matches the user's current password stored in the
     * database. Used to confirm the user's identity before the password is changed.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user     The logged-in {@link User}.
     * @param password The password the user typed as their current password.
     * @return {@code true} if the password is correct; {@code false} otherwise or on a database error.
     */
    public boolean isCurrentPassword(User user, String password) {
        if (user == null || password == null || password.isEmpty()) {
            return false;
        }

        String sql = "SELECT password_hash FROM users WHERE user_id = ?";
        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, user.getUserId());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && verifyPassword(password, rs.getString("password_hash"));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Could not verify your current password: " + e.getMessage());
            return false;
        }
    }

    /**
     * Updates a single account setting ({@code name}, {@code surname}, {@code email}, or
     * {@code password}) for the given user and records the change in both the per-user
     * in-memory {@link Deque} stack and the {@code undo_logs} table.
     *
     * <p>Author: Berkay Kutlu | Updated by: İsmet Hancıoğlu</p>
     *
     * @param user     The logged-in {@link User} whose settings are being updated.
     * @param field    The field to update ({@code "name"}, {@code "surname"}, {@code "email"}, or {@code "password"}).
     * @param newValue The new value to assign to the field.
     * @return {@code true} if the update succeeded; {@code false} on validation or database failure.
     */
    public boolean updateAccountSettings(User user, String field, String newValue) {
        if (user == null) {
            System.out.println("[ERROR] No active user session found.");
            return false;
        }
        if (field == null || field.trim().isEmpty()) {
            System.out.println("[ERROR] No account field specified for update.");
            return false;
        }

        String normalizedField = field.trim().toLowerCase(Locale.ROOT);
        String actionType;
        String storedNewValue;

        switch (normalizedField) {
            case "name":
                if (newValue == null || newValue.trim().isEmpty()) {
                    System.out.println("[ERROR] First name cannot be blank.");
                    return false;
                }
                storedNewValue = newValue.trim();
                if (storedNewValue.length() > 100) {
                    System.out.println("[ERROR] First name cannot exceed 100 characters.");
                    return false;
                }
                if (!isValidPersonName(storedNewValue)) {
                    System.out.println("[ERROR] First name can only contain letters (no digits or symbols).");
                    return false;
                }
                actionType = ACTION_UPDATE_NAME;
                break;

            case "surname":
                if (newValue == null || newValue.trim().isEmpty()) {
                    System.out.println("[ERROR] Surname cannot be blank.");
                    return false;
                }
                storedNewValue = newValue.trim();
                if (storedNewValue.length() > 100) {
                    System.out.println("[ERROR] Surname cannot exceed 100 characters.");
                    return false;
                }
                if (!isValidSurname(storedNewValue)) {
                    System.out.println("[ERROR] Surname can only contain letters (no spaces, digits or symbols).");
                    return false;
                }
                actionType = ACTION_UPDATE_SURNAME;
                break;

            case "email":
                if (!isValidEmail(newValue)) {
                    System.out.println("[ERROR] Invalid email format! Example: user@example.com");
                    return false;
                }
                storedNewValue = newValue.trim();
                actionType = ACTION_UPDATE_EMAIL;
                break;

            case "password":
                if (newValue == null || newValue.trim().isEmpty() || newValue.length() < MIN_PASSWORD_LENGTH) {
                    System.out.println("[ERROR] New password cannot be blank and must be at least "
                            + MIN_PASSWORD_LENGTH + " characters long.");
                    return false;
                }
                storedNewValue = hashPassword(newValue);
                if (storedNewValue == null) {
                    System.out.println("[ERROR] Could not hash the new password securely.");
                    return false;
                }
                actionType = ACTION_UPDATE_PASSWORD;
                break;

            default:
                System.out.println("[ERROR] Unsupported account field: " + field);
                return false;
        }

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }

            if ("email".equals(normalizedField) && emailExists(conn, storedNewValue, user.getUserId())) {
                System.out.println("[ERROR] Email '" + storedNewValue + "' is already used by another account.");
                return false;
            }

            String oldValue = getCurrentFieldValue(conn, user.getUserId(), normalizedField);
            if (oldValue == null) {
                System.out.println("[ERROR] Could not load current user information from the database.");
                return false;
            }

            if (!"password".equals(normalizedField) && oldValue.equals(storedNewValue)) {
                System.out.println("[INFO] New " + getFieldDisplayLabel(normalizedField)
                        + " matches the current value; no changes were made.");
                return false;
            }

            conn.setAutoCommit(false);
            try {
                String updateSql = getUpdateUserSql(normalizedField);
                try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                    updatePs.setString(1, storedNewValue);
                    updatePs.setInt(2, user.getUserId());
                    if (updatePs.executeUpdate() == 0) {
                        Database.rollbackQuietly(conn);
                        System.out.println("[ERROR] Account setting could not be updated.");
                        return false;
                    }
                }

                int generatedLogId = 0;
                String logSql = "INSERT INTO undo_logs (user_id, action_type, target_id, old_value, new_value) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement logPs = conn.prepareStatement(logSql, Statement.RETURN_GENERATED_KEYS)) {
                    logPs.setInt(1, user.getUserId());
                    logPs.setString(2, actionType);
                    logPs.setInt(3, user.getUserId());
                    logPs.setString(4, oldValue);
                    logPs.setString(5, storedNewValue);
                    logPs.executeUpdate();

                    try (ResultSet keys = logPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedLogId = keys.getInt(1);
                        }
                    }
                }

                conn.commit();

                syncUserField(user, normalizedField, storedNewValue);
                Deque<AccountChangeRecord> stack =
                        accountUndoStacks.computeIfAbsent(user.getUserId(), k -> new ArrayDeque<>());
                stack.push(new AccountChangeRecord(
                        generatedLogId, normalizedField, actionType, oldValue, storedNewValue));

                System.out.println("[SUCCESS] Your " + getFieldDisplayLabel(normalizedField)
                        + " has been updated successfully.");
                return true;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                System.err.println("[DATABASE ERROR] Failed to update account settings: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Database transaction error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Convenience overload allowing multiple account fields ({@code name}, {@code surname},
     * {@code email}, {@code password}) to be updated in a single call. Any parameter that is
     * {@code null} or blank is skipped.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param user        The logged-in {@link User} whose settings are being updated.
     * @param newName     New first name (or {@code null}/blank to leave unchanged).
     * @param newSurname  New surname (or {@code null}/blank to leave unchanged).
     * @param newEmail    New email address (or {@code null}/blank to leave unchanged).
     * @param newPassword New password (or {@code null}/blank to leave unchanged).
     * @return {@code true} if at least one field was attempted and all attempted updates succeeded;
     *         {@code false} otherwise.
     */
    public boolean updateAccountSettings(User user, String newName, String newSurname,
                                         String newEmail, String newPassword) {
        if (user == null) {
            System.out.println("[ERROR] No active user session found.");
            return false;
        }

        boolean anyAttempted = false;
        boolean allSucceeded = true;

        if (newName != null && !newName.trim().isEmpty()) {
            anyAttempted = true;
            allSucceeded &= updateAccountSettings(user, "name", newName);
        }
        if (newSurname != null && !newSurname.trim().isEmpty()) {
            anyAttempted = true;
            allSucceeded &= updateAccountSettings(user, "surname", newSurname);
        }
        if (newEmail != null && !newEmail.trim().isEmpty()) {
            anyAttempted = true;
            allSucceeded &= updateAccountSettings(user, "email", newEmail);
        }
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            anyAttempted = true;
            allSucceeded &= updateAccountSettings(user, "password", newPassword);
        }

        if (!anyAttempted) {
            System.out.println("[INFO] No fields were provided for update.");
            return false;
        }
        return allSucceeded;
    }

    /**
     * Reverts the user's most recent account setting change after displaying the old and
     * new values and requesting explicit confirmation.
     * <p>
     * Checks the per-user in-memory {@link Deque} stack first and falls back to the latest
     * {@code ACCOUNT_UPDATE_%} entry in {@code undo_logs} if the in-memory stack is empty.
     * Password hashes are masked as {@code ********} before displaying. Prompts the user via
     * the supplied {@link Scanner}; if confirmed, restores both the database and the
     * in-memory {@link User} instance, otherwise cancels cleanly.
     * </p>
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param user    The logged-in {@link User} whose last change will be reverted.
     * @param scanner The shared {@link Scanner} used to read user confirmation.
     * @return {@code true} if the change was confirmed and reverted; {@code false} otherwise.
     */
    public boolean undoLastAccountChange(User user, Scanner scanner) {
        if (user == null) {
            System.out.println("[ERROR] No active user session found.");
            return false;
        }
        if (scanner == null) {
            System.out.println("[ERROR] Input scanner is unavailable.");
            return false;
        }

        Deque<AccountChangeRecord> stack = accountUndoStacks.get(user.getUserId());
        AccountChangeRecord record = (stack != null && !stack.isEmpty()) ? stack.peek() : null;
        boolean fromMemoryStack = (record != null);

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }

            if (record == null) {
                record = fetchLatestUndoRecordFromDb(conn, user.getUserId());
            }

            if (record == null) {
                System.out.println("[INFO] No recent account setting changes found to undo.");
                return false;
            }

            boolean isPasswordChange = ACTION_UPDATE_PASSWORD.equals(record.actionType);
            String displayOld = isPasswordChange ? "********" : record.oldValue;
            String displayNew = isPasswordChange ? "********" : record.newValue;

            System.out.println();
            System.out.println("--- Undo Account Setting Change ---");
            System.out.println("  Field         : " + getFieldDisplayLabel(record.fieldName));
            System.out.println("  Old Value     : " + displayOld);
            System.out.println("  Current Value : " + displayNew);

            if (!askConfirmation(scanner, "Are you sure you want to revert this change? (Y/N): ")) {
                System.out.println("[CANCELLED] Undo operation cancelled.");
                return false;
            }

            if ("email".equals(record.fieldName)
                    && emailExists(conn, record.oldValue, user.getUserId())) {
                System.out.println("[ERROR] Cannot revert email because '" + record.oldValue
                        + "' is currently used by another account.");
                return false;
            }

            conn.setAutoCommit(false);
            try {
                String revertSql = getUpdateUserSql(record.fieldName);
                try (PreparedStatement revertPs = conn.prepareStatement(revertSql)) {
                    revertPs.setString(1, record.oldValue);
                    revertPs.setInt(2, user.getUserId());
                    if (revertPs.executeUpdate() == 0) {
                        Database.rollbackQuietly(conn);
                        System.out.println("[ERROR] Failed to revert the change in the database.");
                        return false;
                    }
                }

                if (record.logId > 0) {
                    String deleteLogSql = "DELETE FROM undo_logs WHERE log_id = ? AND user_id = ?";
                    try (PreparedStatement deletePs = conn.prepareStatement(deleteLogSql)) {
                        deletePs.setInt(1, record.logId);
                        deletePs.setInt(2, user.getUserId());
                        deletePs.executeUpdate();
                    }
                }

                conn.commit();

                if (fromMemoryStack && stack != null && !stack.isEmpty()) {
                    stack.pop();
                }
                syncUserField(user, record.fieldName, record.oldValue);

                System.out.println("[SUCCESS] Reverted " + getFieldDisplayLabel(record.fieldName)
                        + " change successfully.");
                return true;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                System.err.println("[DATABASE ERROR] Failed during undo operation: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            System.err.println("[DATABASE ERROR] Database transaction error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Inserts a default user into the {@code users} table if neither its username
     * nor its email already exists.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param conn         An open database connection.
     * @param username     The default account's username.
     * @param rawPassword  The plain-text default password (hashed before insertion).
     * @param name         The user's first name.
     * @param surname      The user's surname.
     * @param email        The user's email address.
     * @param role         The account role ({@code CUSTOMER}, {@code SELLER}, or {@code ADMIN}).
     * @param sellerStatus The account seller status ({@code NONE} or {@code APPROVED}).
     * @throws SQLException If a database query or insert fails.
     */
    private void seedUserIfMissing(Connection conn, String username, String rawPassword,
                                   String name, String surname, String email,
                                   String role, String sellerStatus) throws SQLException {
        if (usernameExists(conn, username) || emailExists(conn, email, -1)) {
            return;
        }

        String passwordHash = hashPassword(rawPassword);
        if (passwordHash == null) {
            System.err.println("[SECURITY ERROR] Failed to hash password for seeded user: " + username);
            return;
        }

        String sql = "INSERT INTO users "
                + "(username, password_hash, name, surname, email, role, seller_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, name);
            ps.setString(4, surname);
            ps.setString(5, email);
            ps.setString(6, role);
            ps.setString(7, sellerStatus);
            ps.executeUpdate();
        }
    }

    /**
     * Checks whether the given username already exists in the {@code users} table.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param conn     An open database connection.
     * @param username The username to check.
     * @return {@code true} if the username exists; {@code false} otherwise.
     * @throws SQLException If the database query fails.
     */
    private boolean usernameExists(Connection conn, String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Checks whether the given email address is already registered to a user other
     * than {@code excludeUserId}.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param conn          An open database connection.
     * @param email         The email address to check.
     * @param excludeUserId The user ID to exclude from the check ({@code -1} for new registrations).
     * @return {@code true} if another user has this email; {@code false} otherwise.
     * @throws SQLException If the database query fails.
     */
    private boolean emailExists(Connection conn, String email, int excludeUserId) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ? AND user_id <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Fetches the current stored value of the specified user field from the database.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param conn   An open database connection.
     * @param userId The target user ID.
     * @param field  The internal field name ({@code name}, {@code surname}, {@code email}, {@code password}).
     * @return The current field value, or {@code null} if the user or field is not found.
     * @throws SQLException If the database query fails.
     */
    private String getCurrentFieldValue(Connection conn, int userId, String field) throws SQLException {
        String sql;
        switch (field) {
            case "name":
                sql = "SELECT name AS field_val FROM users WHERE user_id = ?";
                break;
            case "surname":
                sql = "SELECT surname AS field_val FROM users WHERE user_id = ?";
                break;
            case "email":
                sql = "SELECT email AS field_val FROM users WHERE user_id = ?";
                break;
            case "password":
                sql = "SELECT password_hash AS field_val FROM users WHERE user_id = ?";
                break;
            default:
                return null;
        }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("field_val") : null;
            }
        }
    }

    /**
     * Retrieves the most recent account update entry for the user from {@code undo_logs}.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param conn   An open database connection.
     * @param userId The user's ID.
     * @return The latest {@link AccountChangeRecord}, or {@code null} if none exists.
     * @throws SQLException If the database query fails.
     */
    private AccountChangeRecord fetchLatestUndoRecordFromDb(Connection conn, int userId) throws SQLException {
        String sql = "SELECT log_id, action_type, old_value, new_value "
                + "FROM undo_logs "
                + "WHERE user_id = ? AND action_type LIKE 'ACCOUNT_UPDATE_%' "
                + "ORDER BY log_id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String actionType = rs.getString("action_type");
                    String fieldName = mapActionTypeToField(actionType);
                    if (fieldName == null) {
                        return null;
                    }
                    return new AccountChangeRecord(
                            rs.getInt("log_id"),
                            fieldName,
                            actionType,
                            rs.getString("old_value"),
                            rs.getString("new_value")
                    );
                }
            }
        }
        return null;
    }

    /**
     * Maps an {@code undo_logs.action_type} constant back to its internal field name.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param actionType The action type string from {@code undo_logs}.
     * @return The corresponding field name, or {@code null} if unrecognized.
     */
    private String mapActionTypeToField(String actionType) {
        if (ACTION_UPDATE_NAME.equals(actionType)) {
            return "name";
        }
        if (ACTION_UPDATE_SURNAME.equals(actionType)) {
            return "surname";
        }
        if (ACTION_UPDATE_EMAIL.equals(actionType)) {
            return "email";
        }
        if (ACTION_UPDATE_PASSWORD.equals(actionType)) {
            return "password";
        }
        return null;
    }

    /**
     * Converts an internal field identifier into a human-readable English display label.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param field The internal field name.
     * @return The display label for terminal output.
     */
    private String getFieldDisplayLabel(String field) {
        switch (field) {
            case "name":
                return "First Name";
            case "surname":
                return "Surname";
            case "email":
                return "Email";
            case "password":
                return "Password";
            default:
                return field;
        }
    }

    /**
     * Returns the fixed, parameterized {@code UPDATE} statement for the specified user field.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param field The internal field name.
     * @return A parameterized SQL {@code UPDATE} query string.
     */
    private String getUpdateUserSql(String field) {
        switch (field) {
            case "name":
                return "UPDATE users SET name = ? WHERE user_id = ?";
            case "surname":
                return "UPDATE users SET surname = ? WHERE user_id = ?";
            case "email":
                return "UPDATE users SET email = ? WHERE user_id = ?";
            case "password":
                return "UPDATE users SET password_hash = ? WHERE user_id = ?";
            default:
                throw new IllegalArgumentException("Invalid field: " + field);
        }
    }

    /**
     * Synchronizes the in-memory {@link User} object with the updated field value.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param user  The {@link User} instance to synchronize.
     * @param field The updated field name.
     * @param value The new value to store on the in-memory object.
     */
    private void syncUserField(User user, String field, String value) {
        switch (field) {
            case "name":
                user.setName(value);
                break;
            case "surname":
                user.setSurname(value);
                break;
            case "email":
                user.setEmail(value);
                break;
            default:
                // Password hashes are not stored in the User model, so no in-memory sync is needed
                break;
        }
    }

    /**
     * Reads a Yes/No ({@code Y/N}) confirmation from the provided {@link Scanner},
     * re-prompting cleanly on invalid input without throwing exceptions.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param scanner The shared {@link Scanner} instance.
     * @param prompt  The prompt message displayed to the user.
     * @return {@code true} if the user enters {@code Y} or {@code YES}; {@code false} otherwise.
     */
    private boolean askConfirmation(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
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
            System.out.println("[WARNING] Invalid input! Please enter 'Y' (Yes) or 'N' (No).");
        }
    }
}
