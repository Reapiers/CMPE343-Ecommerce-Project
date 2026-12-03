/**
 * Represents an Administrator (Admin) role in the e-commerce system.
 * <p>
 * Inherits from {@link Customer}, retaining all customer privileges while adding
 * administrative capabilities to review seller applications (approve/reject),
 * view all users and products (without directly editing them), inspect system-wide
 * statistics, and undo own administrative actions.
 * </p>
 */
public class Admin extends Customer {

    /**
     * Constructs an empty {@code Admin} instance with default administrator values.
     */
    public Admin() {
        super();
        setRole("ADMIN");
        setSellerStatus("NONE");
    }

    /**
     * Constructs an {@code Admin} instance with the specified administrator details.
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
     *
     * @return The string {@code "Admin"}.
     */
    @Override
    public String getRoleDisplayName() {
        return "Admin";
    }

    /**
     * Returns the terminal ANSI color code associated with the Admin role.
     *
     * @return Purple ANSI color escape sequence.
     */
    @Override
    protected String getRoleColor() {
        return ANSI_PURPLE;
    }

    /**
     * Prints administrator-specific oversight, approval, and system management
     * options (8-12) in color.
     */
    protected void printAdminOptions() {
        System.out.println(ANSI_PURPLE + ANSI_BOLD + "  --- Admin Operations ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  8. Review Seller Applications (Approve / Reject)" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  9. View All Users" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  10. View All Products" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  11. View System-Wide Statistics" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  12. Undo Administrative Actions" + ANSI_RESET);
    }

    /**
     * Displays the Admin main menu including the header, inherited customer options,
     * and administrator-specific operations.
     * <p>
     * This skeleton method lists all available options; the interactive selection loop
     * and corresponding service handlers will be wired in during the integration stage.
     * </p>
     */
    @Override
    public void showMenu() {
        displayHeader();
        printCustomerOptions();
        printAdminOptions();
        System.out.println(ANSI_RED + "  0. Logout" + ANSI_RESET);
        System.out.println(ANSI_BLUE + "----------------------------------------------------------------" + ANSI_RESET);
        // TODO: Input selection loop and admin/customer service handlers will be connected in the next phase.
    }
}