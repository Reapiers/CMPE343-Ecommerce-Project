import java.util.Locale;

/**
 * Abstract base class representing all user roles in the e-commerce system.
 * <p>
 * Demonstrates core object-oriented programming principles: Encapsulation, Inheritance,
 * Abstraction, and Polymorphism. All subclasses ({@link Customer}, {@link Seller},
 * {@link Admin}) inherit common user attributes from this class and implement their own
 * role-specific menus and display headers.
 * </p>
 *
 * @author Berkay Kutlu
 */
public abstract class User {

    /** ANSI escape code to reset terminal text formatting. */
    protected static final String ANSI_RESET = "\u001B[0m";

    /** ANSI escape code for bold terminal text. */
    protected static final String ANSI_BOLD = "\u001B[1m";

    /** ANSI escape code for cyan terminal text. */
    protected static final String ANSI_CYAN = "\u001B[36m";

    /** ANSI escape code for yellow terminal text. */
    protected static final String ANSI_YELLOW = "\u001B[33m";

    /** ANSI escape code for purple terminal text. */
    protected static final String ANSI_PURPLE = "\u001B[35m";

    /** ANSI escape code for green terminal text. */
    protected static final String ANSI_GREEN = "\u001B[32m";

    /** ANSI escape code for blue terminal text. */
    protected static final String ANSI_BLUE = "\u001B[34m";

    /** ANSI escape code for red terminal text. */
    protected static final String ANSI_RED = "\u001B[31m";

    /** ANSI escape code for white terminal text. */
    protected static final String ANSI_WHITE = "\u001B[37m";

    /** Unique user identifier in the database. */
    private int userId;

    /** Unique username used to authenticate into the system. */
    private String username;

    /** User's first name (UTF-8 / Turkish characters supported). */
    private String name;

    /** User's surname (UTF-8 / Turkish characters supported). */
    private String surname;

    /** User's email address. */
    private String email;

    /** User's system role ({@code CUSTOMER}, {@code SELLER}, {@code ADMIN}). */
    private String role;

    /** Seller application status ({@code NONE}, {@code PENDING}, {@code APPROVED}, {@code REJECTED}). */
    private String sellerStatus;

    /** Loyalty experience points earned for each completed order. */
    public static final int XP_PER_ORDER = 343;

    /** Experience points required per loyalty level. */
    public static final int XP_PER_LEVEL = 1000;

    /** Accumulated loyalty XP derived from the user's completed orders. */
    private int loyaltyXp;

    /**
     * Initializes an empty {@code User} instance with safe default values.
     * Used by subclass no-argument constructors.
     * <p>Author: Berkay Kutlu</p>
     */
    protected User() {
        this.userId = 0;
        this.username = "";
        this.name = "";
        this.surname = "";
        this.email = "";
        this.role = "CUSTOMER";
        this.sellerStatus = "NONE";
        this.loyaltyXp = 0;
    }

    /**
     * Initializes a {@code User} instance with the specified user details.
     * All field assignments go through setters to enforce validation and encapsulation.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param userId       Unique user identifier.
     * @param username     Username.
     * @param name         User's first name.
     * @param surname      User's surname.
     * @param email        User's email address.
     * @param role         User's system role.
     * @param sellerStatus User's seller application status.
     */
    protected User(int userId, String username, String name, String surname,
                   String email, String role, String sellerStatus) {
        this();
        setUserId(userId);
        setUsername(username);
        setName(name);
        setSurname(surname);
        setEmail(email);
        setRole(role);
        setSellerStatus(sellerStatus);
    }

    /**
     * Returns the user's unique identifier.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The {@code user_id} value.
     */
    public int getUserId() {
        return userId;
    }

    /**
     * Sets the user's unique identifier.
     * Negative values are safely ignored.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param userId User ID to assign (0 or positive).
     */
    public void setUserId(int userId) {
        if (userId >= 0) {
            this.userId = userId;
        }
    }

    /**
     * Returns the user's username.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The username.
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the user's username.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param username Username to assign.
     */
    public void setUsername(String username) {
        this.username = (username == null) ? "" : username.trim();
    }

    /**
     * Returns the user's first name.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The user's first name.
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the user's first name.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param name First name to assign (UTF-8 / Turkish characters supported).
     */
    public void setName(String name) {
        this.name = (name == null) ? "" : name.trim();
    }

    /**
     * Returns the user's surname.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The user's surname.
     */
    public String getSurname() {
        return surname;
    }

    /**
     * Sets the user's surname.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param surname Surname to assign (UTF-8 / Turkish characters supported).
     */
    public void setSurname(String surname) {
        this.surname = (surname == null) ? "" : surname.trim();
    }

    /**
     * Returns the user's email address.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The user's email address.
     */
    public String getEmail() {
        return email;
    }

    /**
     * Sets the user's email address.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param email Email address to assign.
     */
    public void setEmail(String email) {
        this.email = (email == null) ? "" : email.trim();
    }

    /**
     * Returns the user's system role.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Role string ({@code CUSTOMER}, {@code SELLER}, or {@code ADMIN}).
     */
    public String getRole() {
        return role;
    }

    /**
     * Sets the user's system role.
     * Preserves the existing role if the given value is {@code null} or blank.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param role Role value to assign.
     */
    public void setRole(String role) {
        if (role != null && !role.trim().isEmpty()) {
            this.role = role.trim().toUpperCase(Locale.ROOT);
        }
    }

    /**
     * Returns the user's seller application status.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Seller status ({@code NONE}, {@code PENDING}, {@code APPROVED}, or {@code REJECTED}).
     */
    public String getSellerStatus() {
        return sellerStatus;
    }

    /**
     * Sets the user's seller application status.
     * Preserves the existing status if the given value is {@code null} or blank.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param sellerStatus Seller application status to assign.
     */
    public void setSellerStatus(String sellerStatus) {
        if (sellerStatus != null && !sellerStatus.trim().isEmpty()) {
            this.sellerStatus = sellerStatus.trim().toUpperCase(Locale.ROOT);
        }
    }

    /**
     * Returns the user's accumulated loyalty XP.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Total loyalty XP (0 or positive).
     */
    public int getLoyaltyXp() {
        return loyaltyXp;
    }

    /**
     * Sets the user's accumulated loyalty XP. Negative values are clamped to 0.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param loyaltyXp Total XP value to assign.
     */
    public void setLoyaltyXp(int loyaltyXp) {
        this.loyaltyXp = Math.max(0, loyaltyXp);
    }

    /**
     * Awards {@link #XP_PER_ORDER} loyalty XP after a completed order.
     * <p>Author: Berkay Kutlu</p>
     */
    public void addOrderXp() {
        this.loyaltyXp += XP_PER_ORDER;
    }

    /**
     * Calculates the loyalty level for the given XP value (1-based).
     * <p>Author: Berkay Kutlu</p>
     *
     * @param xp Total accumulated XP.
     * @return Loyalty level starting from 1.
     */
    public static int calculateLevel(int xp) {
        return (Math.max(0, xp) / XP_PER_LEVEL) + 1;
    }

    /**
     * Returns the loyalty rank title for the given level.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param level Loyalty level (1+).
     * @return Human-readable rank title.
     */
    public static String rankForLevel(int level) {
        if (level >= 5) {
            return "Diamond VIP";
        }
        switch (level) {
            case 4:
                return "Platinum Shopper";
            case 3:
                return "Gold Shopper";
            case 2:
                return "Silver Shopper";
            default:
                return "Bronze Shopper";
        }
    }

    /**
     * Returns this user's current loyalty level.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Current loyalty level (1+).
     */
    public int getLoyaltyLevel() {
        return calculateLevel(loyaltyXp);
    }

    /**
     * Returns this user's current loyalty rank title.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Current rank title.
     */
    public String getLoyaltyRank() {
        return rankForLevel(getLoyaltyLevel());
    }

    /**
     * Returns the user's formatted full name combining first name and surname.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Full name string (e.g., {@code "Göktuğ Ateş"}).
     */
    public String getFullName() {
        String combined = (name + " " + surname).trim();
        return combined.isEmpty() ? username : combined;
    }

    /**
     * Returns the display label of the user's role for the menu header.
     * Each subclass implements this method polymorphically for its own role.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Role display name shown in the terminal UI.
     */
    public abstract String getRoleDisplayName();

    /**
     * Returns the terminal ANSI color code associated with the user's role.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return ANSI color escape sequence for the role.
     */
    protected abstract String getRoleColor();

    /**
     * Displays a colorful banner at the top of the menu showing the user's
     * full name (supporting UTF-8 / Turkish characters), username, role, and loyalty rank.
     * <p>Author: Berkay Kutlu</p>
     */
    public void displayHeader() {
        String roleColor = getRoleColor();
        String roleLabel = getRoleDisplayName();
        String fullName = getFullName();

        System.out.println();
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
        System.out.println(ANSI_BOLD + ANSI_WHITE + "  Welcome, "
                + ANSI_GREEN + fullName + ANSI_RESET
                + ANSI_WHITE + " (@" + username + ")"
                + "   |   Role: " + roleColor + ANSI_BOLD + "[" + roleLabel + "]" + ANSI_RESET);
        System.out.printf(Locale.ROOT,
                ANSI_WHITE + "  Rank: " + ANSI_YELLOW + ANSI_BOLD + "[%s]" + ANSI_RESET
                + ANSI_WHITE + "   |   Level %d   |   %,d XP%n" + ANSI_RESET,
                getLoyaltyRank(), getLoyaltyLevel(), loyaltyXp);

        if ("PENDING".equalsIgnoreCase(sellerStatus)) {
            System.out.println(ANSI_YELLOW
                    + "  Info: Your seller application is currently pending admin approval." + ANSI_RESET);
        } else if ("REJECTED".equalsIgnoreCase(sellerStatus)) {
            System.out.println(ANSI_RED
                    + "  Info: Your previous seller application was rejected." + ANSI_RESET);
        }

        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
    }

    /**
     * Displays the terminal menu corresponding to the user's role.
     * Subclasses must override this method to present their permitted operations.
     * <p>Author: Berkay Kutlu</p>
     */
    public abstract void showMenu();

    /**
     * Returns a concise string representation of the user instance.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return A summary containing user ID, username, full name, email, and role details.
     */
    @Override
    public String toString() {
        return "User{"
                + "userId=" + userId
                + ", username='" + username + '\''
                + ", fullName='" + getFullName() + '\''
                + ", email='" + email + '\''
                + ", role='" + role + '\''
                + ", sellerStatus='" + sellerStatus + '\''
                + '}';
    }
}
