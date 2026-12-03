/**
 * Represents a Seller role in the e-commerce system.
 * <p>
 * Inherits from {@link Customer}, retaining all customer privileges (shopping,
 * cart management, orders, coupons, product ratings, account settings) while
 * adding seller-specific capabilities to add, update, and delete own products,
 * view own product sales history, and inspect seller statistics.
 * </p>
 */
public class Seller extends Customer {

    /**
     * Constructs an empty {@code Seller} instance with default seller values.
     */
    public Seller() {
        super();
        setRole("SELLER");
        setSellerStatus("APPROVED");
    }

    /**
     * Constructs a {@code Seller} instance with an approved seller status ({@code APPROVED}).
     *
     * @param userId   Unique user identifier.
     * @param username Username.
     * @param name     Seller's first name.
     * @param surname  Seller's surname.
     * @param email    Seller's email address.
     */
    public Seller(int userId, String username, String name, String surname, String email) {
        super(userId, username, name, surname, email, "SELLER", "APPROVED");
    }

    /**
     * Constructs a {@code Seller} instance with the seller status loaded from the database.
     *
     * @param userId       Unique user identifier.
     * @param username     Username.
     * @param name         Seller's first name.
     * @param surname      Seller's surname.
     * @param email        Seller's email address.
     * @param sellerStatus Current seller approval status.
     */
    public Seller(int userId, String username, String name, String surname,
                  String email, String sellerStatus) {
        super(userId, username, name, surname, email, "SELLER", sellerStatus);
    }

    /**
     * Returns the display label of the Seller role for the menu header.
     *
     * @return The string {@code "Seller"}.
     */
    @Override
    public String getRoleDisplayName() {
        return "Seller";
    }

    /**
     * Returns the terminal ANSI color code associated with the Seller role.
     *
     * @return Yellow ANSI color escape sequence.
     */
    @Override
    protected String getRoleColor() {
        return ANSI_YELLOW;
    }

    /**
     * Prints seller-specific product and sales management options (8-11) in color.
     */
    protected void printSellerOptions() {
        System.out.println(ANSI_YELLOW + ANSI_BOLD + "  --- Seller Operations ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  8. Add New Product" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  9. Update / Delete Own Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  10. View Own Product Sales History" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  11. View Seller Statistics" + ANSI_RESET);
    }

    /**
     * Displays the Seller main menu including the header, inherited customer options,
     * and seller-specific operations.
     * <p>
     * This skeleton method lists all available options; the interactive selection loop
     * and corresponding service handlers will be wired in during the integration stage.
     * </p>
     */
    @Override
    public void showMenu() {
        displayHeader();
        printCustomerOptions();
        printSellerOptions();
        System.out.println(ANSI_RED + "  0. Logout" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
        // TODO: Input selection loop and seller/customer service handlers will be connected in the next phase.
    }
}