/**
 * Represents an Administrator (Admin) role in the e-commerce system.
 * <p>
 * Inherits from {@link Customer}, retaining all customer privileges while adding
 * administrative capabilities to review seller applications (approve/reject),
 * view all users and products (without directly editing them), inspect system-wide
 * statistics, and undo own administrative actions.
 * </p>
 *
 * @author Berkay Kutlu
 */
public class Admin extends Customer {

    /**
     * Constructs an empty {@code Admin} instance with default administrator values.
     * <p>Author: Berkay Kutlu</p>
     */
    public Admin() {
        super();
        setRole("ADMIN");
        setSellerStatus("NONE");
    }

    /**
     * Constructs an {@code Admin} instance with the specified administrator details.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param userId   Unique user identifier.
     * @param username Username.
     * @param name     Administrator's first name.
     * @param surname  Administrator's surname.
     * @param email    Administrator's email address.
     */
    public Admin(int userId, String username, String name, String surname, String email) {
        super(userId, username, name, surname, email, "ADMIN", "NONE");
    }

    /**
     * Constructs an {@code Admin} instance with the seller status loaded from the database.
     * <p>Author: Berkay Kutlu</p>
     *
     * @param userId       Unique user identifier.
     * @param username     Username.
     * @param name         Administrator's first name.
     * @param surname      Administrator's surname.
     * @param email        Administrator's email address.
     * @param sellerStatus Seller application status value.
     */
    public Admin(int userId, String username, String name, String surname,
                 String email, String sellerStatus) {
        super(userId, username, name, surname, email, "ADMIN", sellerStatus);
    }

    /**
     * Returns the display label of the Admin role for the menu header.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return The string {@code "Admin"}.
     */
    @Override
    public String getRoleDisplayName() {
        return "Admin";
    }

    /**
     * Returns the terminal ANSI color code associated with the Admin role.
     * <p>Author: Berkay Kutlu</p>
     *
     * @return Purple ANSI color escape sequence.
     */
    @Override
    protected String getRoleColor() {
        return ANSI_PURPLE;
    }

    /**
     * Prints administrator-specific oversight, approval, and system management
     * options (1-5) in color.
     * <p>Author: Berkay Kutlu</p>
     */
    protected void printAdminOptions() {
        System.out.println(ANSI_PURPLE + ANSI_BOLD + "  --- Admin Operations ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  1. Review Seller Applications (Approve / Reject)" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  2. View All Users" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  3. View All Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  4. View System-Wide Statistics" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  5. Undo Administrative Actions" + ANSI_RESET);
    }

    /**
     * Displays the dedicated Admin operations submenu (1-5) with a return option.
     * <p>Author: Berkay Kutlu</p>
     */
    public void showAdminSubmenu() {
        displayHeader();
        printAdminOptions();
        System.out.println(ANSI_RED + "  0. Back to Main Role Menu" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
    }

    /**
     * Displays the Admin role selector menu allowing the user to enter either
     * the Customer menu or the Admin menu separately.
     * <p>Author: Berkay Kutlu</p>
     */
    @Override
    public void showMenu() {
        displayHeader();
        System.out.println(ANSI_PURPLE + ANSI_BOLD + "  --- Select Menu ---" + ANSI_RESET);
        System.out.println(ANSI_CYAN + "  1. Customer Menu (Browse, Cart, Checkout, Coupons, Settings)" + ANSI_RESET);
        System.out.println(ANSI_PURPLE + "  2. Admin Menu (Seller Applications, Users, Products, Stats, Undo)" + ANSI_RESET);
        System.out.println(ANSI_RED + "  0. Logout" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
    }
}