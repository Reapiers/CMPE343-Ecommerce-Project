/**
 * Represents a standard Customer role in the e-commerce system.
 * <p>
 * Inherits from the abstract {@link User} class and provides all core customer operations
 * (browsing/searching/sorting products, managing the shopping cart, Cash on Delivery checkout,
 * managing/winning coupons, rating purchased products, viewing purchase history, modifying
 * account settings with undo, and applying to become a seller). Also serves as the parent
 * class for {@link Seller} and {@link Admin}.
 * </p>
 */
public class Customer extends User {

    /**
     * Constructs an empty {@code Customer} instance with default customer values.
     */
    public Customer() {
        super();
        setRole("CUSTOMER");
        setSellerStatus("NONE");
    }

    /**
     * Constructs a {@code Customer} instance with the specified user details.
     *
     * @param userId       Unique user identifier.
     * @param username     Username.
     * @param name         Customer's first name.
     * @param surname      Customer's surname.
     * @param email        Customer's email address.
     * @param sellerStatus Seller application status ({@code NONE}, {@code PENDING}, {@code APPROVED}, {@code REJECTED}).
     */
    public Customer(int userId, String username, String name, String surname,
                    String email, String sellerStatus) {
        super(userId, username, name, surname, email, "CUSTOMER", sellerStatus);
    }

    /**
     * Protected constructor for subclasses ({@link Seller}, {@link Admin}) to initialize
     * inherited customer state with their respective role.
     *
     * @param userId       Unique user identifier.
     * @param username     Username.
     * @param name         User's first name.
     * @param surname      User's surname.
     * @param email        User's email address.
     * @param role         Subclass role ({@code SELLER} or {@code ADMIN}).
     * @param sellerStatus Seller application status.
     */
    protected Customer(int userId, String username, String name, String surname,
                       String email, String role, String sellerStatus) {
        super(userId, username, name, surname, email, role, sellerStatus);
    }

    /**
     * Returns the display label of the Customer role for the menu header.
     *
     * @return The string {@code "Customer"}.
     */
    @Override
    public String getRoleDisplayName() {
        return "Customer";
    }

    /**
     * Returns the terminal ANSI color code associated with the Customer role.
     *
     * @return Cyan ANSI color escape sequence.
     */
    @Override
    protected String getRoleColor() {
        return ANSI_CYAN;
    }

    /**
     * Prints the shared core customer menu options (1-7) in color.
     * Reused by {@link Customer}, {@link Seller}, and {@link Admin}.
     */
    protected void printCustomerOptions() {
        System.out.println(ANSI_CYAN + ANSI_BOLD + "  --- Customer Operations ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  1. Browse / Search / Sort Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  2. Manage Shopping Cart" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  3. Checkout (Cash on Delivery) & Complete Order" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  4. My Coupons / Win a Coupon" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  5. Rate Purchased Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  6. View Purchase History" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  7. Modify Account Settings / Undo Last Change" + ANSI_RESET);
    }

    /**
     * Displays the Customer main menu including the user header and all customer options.
     * <p>
     * This skeleton method lists all available options; the interactive selection loop
     * and corresponding service handlers will be wired in during the integration stage.
     * </p>
     */
    @Override
    public void showMenu() {
        displayHeader();
        printCustomerOptions();
        System.out.println(ANSI_WHITE + "  8. Apply to Become a Seller" + ANSI_RESET);
        System.out.println(ANSI_RED + "  0. Logout" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
        // TODO: Input selection loop and corresponding service handlers will be connected in the next phase.
    }

        /**
     * Displays the Customer operations submenu (1-7) with a return option,
     * used when a {@link Seller} or {@link Admin} enters their Customer menu.
     */
    public void showCustomerSubmenu() {
        displayHeader();
        printCustomerOptions();
        System.out.println(ANSI_RED + "  0. Back to Main Role Menu" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
    }
}