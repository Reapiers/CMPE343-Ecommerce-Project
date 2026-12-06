/**
 * Represents a Seller role in the e-commerce system.
 * <p>
 * Inherits from {@link Customer}, retaining all customer privileges (shopping,
 * cart management, orders, coupons, product ratings, account settings) while
 * adding seller-specific capabilities to add, update, and delete own products,
 * view own product sales history, and inspect seller statistics.
 * </p>
 *
 * @author Berkay Kutlu
 */
public class Seller extends Customer {

    /**
     * Constructs an empty {@code Seller} instance with default seller values.
     * <p>Author: Berkay Kutlu</p>
     */
    public Seller() {
        super();
        setRole("SELLER");
        setSellerStatus("APPROVED");
    }

    /**
     * Constructs a {@code Seller} instance with an approved seller status ({@code APPROVED}).
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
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
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The string {@code "Seller"}.
     */
    @Override
    public String getRoleDisplayName() {
        return "Seller";
    }

    /**
     * Returns the terminal ANSI color code associated with the Seller role.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Yellow ANSI color escape sequence.
     */
    @Override
    protected String getRoleColor() {
        return ANSI_YELLOW;
    }

    /**
     * Prints seller-specific product and sales management options (1-4) in color.
     * <p>Author: Berkay Kutlu</p>
     */
    protected void printSellerOptions() {
        System.out.println(ANSI_YELLOW + ANSI_BOLD + "  --- Seller Operations ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  1. Add New Product" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  2. Update / Delete Own Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  3. View Own Product Sales History" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  4. View Seller Statistics" + ANSI_RESET);
    }

    /**
     * Displays the dedicated Seller operations submenu (1-4) with a return option.
     * <p>Author: Berkay Kutlu</p>
     */
    public void showSellerSubmenu() {
        displayHeader();
        printSellerOptions();
        System.out.println(ANSI_RED + "  0. Back to Main Role Menu" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
    }

    /**
     * Displays the Seller role selector menu allowing the user to enter either
     * the Customer menu or the Seller menu separately.
     * <p>Author: Berkay Kutlu</p>
     */
    @Override
    public void showMenu() {
        displayHeader();
        System.out.println(ANSI_YELLOW + ANSI_BOLD + "  --- Select Menu ---" + ANSI_RESET);
        System.out.println(ANSI_CYAN + "  1. Customer Menu (Browse, Cart, Checkout, Coupons, Settings)" + ANSI_RESET);
        System.out.println(ANSI_YELLOW + "  2. Seller Menu (Add / Manage Products, Sales History, Statistics)" + ANSI_RESET);
        System.out.println(ANSI_RED + "  0. Logout" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
    }
}