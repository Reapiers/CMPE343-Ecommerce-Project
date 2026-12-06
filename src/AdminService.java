import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Service class providing read-only administrative oversight, seller application
 * review (with undo logging), and system-wide analytics for {@link Admin} users.
 * <p>
 * Strictly verifies administrator identity on privileged operations, never exposes
 * {@code password_hash}, never permits directly editing or deleting users or products,
 * uses only {@link PreparedStatement} with strict sorting whitelists, and executes
 * multi-step administrative mutations inside atomic JDBC transactions.
 * </p>
 *
 * @author Efe Deniz Işıkören
 * @author Berkay Kutlu
 * @author İsmet Hancıoğlu
 */
public class AdminService {

    /** Undo log action_type constant when an admin approves a seller application. */
    private static final String ACTION_APPROVE_SELLER = "ADMIN_SELLER_APPROVE";

    /** Undo log action_type constant when an admin rejects a seller application. */
    private static final String ACTION_REJECT_SELLER = "ADMIN_SELLER_REJECT";

    /** Base read-only projection for listing users without {@code password_hash}. */
    private static final String BASE_USER_SELECT =
            "SELECT user_id, username, name, surname, email, role, seller_status, created_at "
            + "FROM users ";

    /** Base read-only projection for listing products across all sellers. */
    private static final String BASE_PRODUCT_SELECT =
            "SELECT p.product_id, p.seller_id, p.name, p.category, p.price, "
            + "p.condition_type, p.vat_rate, p.stock_quantity, p.avg_rating, p.is_archived, "
            + "u.username AS seller_username "
            + "FROM products p "
            + "INNER JOIN users u ON p.seller_id = u.user_id ";

    /**
     * Constructs a new {@code AdminService} instance.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public AdminService() {
        // Default constructor
    }

    /**
     * Displays all registered users in a read-only formatted table.
     * Never exposes {@code password_hash} and provides no edit or delete capabilities.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     */
    public void viewAllUsers() {
        printUsersTable(BASE_USER_SELECT + "ORDER BY user_id ASC", null,
                "ALL REGISTERED USERS (READ-ONLY)");
    }

    /**
     * Runs an interactive read-only user viewer allowing the administrator to inspect
     * all users or filter by role or pending seller application status.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    public void viewAllUsers(Scanner scanner) {
        if (scanner == null) {
            ConsoleUI.printError("Input scanner is unavailable.");
            return;
        }

        boolean viewing = true;
        while (viewing) {
            ConsoleUI.clearScreen();
            ConsoleUI.printSectionHeader("VIEW ALL USERS (READ-ONLY ADMIN VIEW)");
            ConsoleUI.printMenuOption("1", "All Users", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("2", "Customers Only", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("3", "Sellers Only", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("4", "Admins Only", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("5", "Pending Seller Applications", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("0", "Back to Admin Menu", ConsoleUI.RED);
            ConsoleUI.printDivider();

            int choice = InputHelper.readInt(scanner, "Select filter (0-5): ", 0, 5);
            ConsoleUI.clearScreen();
            switch (choice) {
                case 0:
                    viewing = false;
                    break;
                case 1:
                    viewAllUsers();
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 2:
                    printUsersTable(BASE_USER_SELECT + "WHERE role = ? ORDER BY user_id ASC",
                            "CUSTOMER", "CUSTOMERS ONLY (READ-ONLY)");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 3:
                    printUsersTable(BASE_USER_SELECT + "WHERE role = ? ORDER BY user_id ASC",
                            "SELLER", "SELLERS ONLY (READ-ONLY)");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 4:
                    printUsersTable(BASE_USER_SELECT + "WHERE role = ? ORDER BY user_id ASC",
                            "ADMIN", "ADMINS ONLY (READ-ONLY)");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 5:
                    printUsersTable(BASE_USER_SELECT + "WHERE seller_status = ? ORDER BY user_id ASC",
                            "PENDING", "PENDING SELLER APPLICATIONS (READ-ONLY)");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                default:
                    ConsoleUI.printWarning("Invalid option.");
                    break;
            }
        }
    }

    /**
     * Runs an interactive read-only product catalog viewer for administrators across
     * all sellers, supporting filtering, searching, and sorting without any add,
     * update, or delete capabilities.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    public void viewAllProductsReadOnly(Scanner scanner) {
        if (scanner == null) {
            ConsoleUI.printError("Input scanner is unavailable.");
            return;
        }

        boolean viewing = true;
        while (viewing) {
            ConsoleUI.clearScreen();
            ConsoleUI.printSectionHeader("VIEW ALL PRODUCTS [READ-ONLY ADMIN VIEW]");
            ConsoleUI.printMenuOption("1", "View All Products Across All Sellers", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("2", "Filter by Category", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("3", "Search Products by Name", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("4", "Sort Products (Price / Rating / Name)", ConsoleUI.WHITE);
            ConsoleUI.printMenuOption("0", "Back to Admin Menu", ConsoleUI.RED);
            ConsoleUI.printDivider();

            int choice = InputHelper.readInt(scanner, "Select an option (0-4): ", 0, 4);
            ConsoleUI.clearScreen();
            switch (choice) {
                case 0:
                    viewing = false;
                    break;
                case 1:
                    printProductsReadOnly(BASE_PRODUCT_SELECT + "ORDER BY p.product_id ASC",
                            null, "ALL PRODUCTS [READ-ONLY ADMIN VIEW]");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 2:
                    String category = promptCategoryFilter(scanner);
                    if (category != null) {
                        printProductsReadOnly(BASE_PRODUCT_SELECT + "WHERE p.category = ? ORDER BY p.product_id ASC",
                                category,
                                "CATEGORY: " + Product.formatCategoryDisplayName(category).toUpperCase(Locale.ROOT)
                                        + " [READ-ONLY]");
                        InputHelper.pressEnterToContinue(scanner);
                    }
                    break;
                case 3:
                    String keyword = InputHelper.readNonEmptyString(scanner, "Search product name keyword: ");
                    printProductsReadOnly(BASE_PRODUCT_SELECT + "WHERE p.name LIKE ? ORDER BY p.name ASC",
                            "%" + keyword + "%",
                            "SEARCH RESULTS: \"" + keyword + "\" [READ-ONLY]");
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 4:
                    handleReadOnlySort(scanner);
                    break;
                default:
                    ConsoleUI.printWarning("Invalid option.");
                    break;
            }
        }
    }

    /**
     * Allows an {@link Admin} to review pending seller applications (approve or reject)
     * inside an atomic JDBC transaction, recording the action in {@code undo_logs}
     * so it can be reverted later via {@link #undoLastAdminAction(Admin, Scanner)}.
     *
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     *
     * @param admin   The authenticated {@link Admin} performing the review.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return {@code true} if an application was approved or rejected; {@code false} otherwise.
     */
    public boolean reviewSellerApplications(Admin admin, Scanner scanner) {
        if (!isAuthorizedAdmin(admin)) {
            ConsoleUI.printError("Access denied: Administrator privileges are required.");
            return false;
        }
        if (scanner == null) {
            ConsoleUI.printError("Input scanner is unavailable.");
            return false;
        }

        int pendingCount = printUsersTable(
                BASE_USER_SELECT + "WHERE seller_status = ? ORDER BY user_id ASC",
                "PENDING",
                "PENDING SELLER APPLICATIONS");

        if (pendingCount == 0) {
            ConsoleUI.printInfo("There are currently no pending seller applications to review.");
            return false;
        }

        int targetUserId = InputHelper.readInt(scanner,
                "Enter target User ID to review (0 to cancel): ", 0, Integer.MAX_VALUE);
        if (targetUserId == 0) {
            ConsoleUI.printWarning("Seller application review cancelled.");
            return false;
        }

        String selectTargetSql = "SELECT user_id, username, name, surname, role, seller_status "
                + "FROM users WHERE user_id = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }

            String targetUsername;
            String targetFullName;
            String prevRole;
            String prevStatus;

            try (PreparedStatement selectPs = conn.prepareStatement(selectTargetSql)) {
                selectPs.setInt(1, targetUserId);
                try (ResultSet rs = selectPs.executeQuery()) {
                    if (!rs.next()) {
                        ConsoleUI.printError("No user found with ID " + targetUserId + ".");
                        return false;
                    }
                    targetUsername = rs.getString("username");
                    targetFullName = (rs.getString("name") + " " + rs.getString("surname")).trim();
                    prevRole = rs.getString("role");
                    prevStatus = rs.getString("seller_status");
                }
            }

            if ("ADMIN".equalsIgnoreCase(prevRole)) {
                ConsoleUI.printError("Administrator accounts cannot be modified through seller review.");
                return false;
            }
            if (!"PENDING".equalsIgnoreCase(prevStatus)) {
                ConsoleUI.printWarning("User @" + targetUsername + " does not have a PENDING seller application "
                        + "(Current status: " + prevStatus + ").");
                return false;
            }

            System.out.println();
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + "  Applicant: " + targetFullName + " (@" + targetUsername + ", ID: " + targetUserId + ")"
                    + ConsoleUI.RESET);
            ConsoleUI.printMenuOption("1", "Approve Application (Set Role = SELLER, Status = APPROVED)", ConsoleUI.GREEN);
            ConsoleUI.printMenuOption("2", "Reject Application (Keep Role = CUSTOMER, Status = REJECTED)", ConsoleUI.RED);
            ConsoleUI.printMenuOption("0", "Cancel", ConsoleUI.YELLOW);

            int decision = InputHelper.readInt(scanner, "Select decision (0-2): ", 0, 2);
            if (decision == 0) {
                ConsoleUI.printWarning("Review cancelled.");
                return false;
            }

            boolean approve = (decision == 1);
            String newRole = approve ? "SELLER" : "CUSTOMER";
            String newStatus = approve ? "APPROVED" : "REJECTED";
            String actionType = approve ? ACTION_APPROVE_SELLER : ACTION_REJECT_SELLER;
            String actionVerb = approve ? "APPROVE" : "REJECT";

            if (!InputHelper.readYesNo(scanner,
                    "Are you sure you want to " + actionVerb + " @" + targetUsername + "'s seller application? (Y/N): ")) {
                ConsoleUI.printWarning("Action cancelled.");
                return false;
            }

            String updateUserSql = "UPDATE users SET role = ?, seller_status = ? "
                    + "WHERE user_id = ? AND seller_status = 'PENDING'";
            String insertUndoSql = "INSERT INTO undo_logs (user_id, action_type, target_id, old_value, new_value) "
                    + "VALUES (?, ?, ?, ?, ?)";

            conn.setAutoCommit(false);
            try {
                try (PreparedStatement updatePs = conn.prepareStatement(updateUserSql)) {
                    updatePs.setString(1, newRole);
                    updatePs.setString(2, newStatus);
                    updatePs.setInt(3, targetUserId);
                    if (updatePs.executeUpdate() == 0) {
                        Database.rollbackQuietly(conn);
                        ConsoleUI.printError("Application status changed before update. Operation rolled back.");
                        return false;
                    }
                }

                String oldVal = prevRole.trim().toUpperCase(Locale.ROOT)
                        + "|" + prevStatus.trim().toUpperCase(Locale.ROOT);
                String newVal = newRole + "|" + newStatus;

                try (PreparedStatement undoPs = conn.prepareStatement(insertUndoSql)) {
                    undoPs.setInt(1, admin.getUserId());
                    undoPs.setString(2, actionType);
                    undoPs.setInt(3, targetUserId);
                    undoPs.setString(4, oldVal);
                    undoPs.setString(5, newVal);
                    undoPs.executeUpdate();
                }

                conn.commit();
              ConsoleUI.playAdminStamp(
                      approve ? "APPROVED" : "REJECTED",
                      "@" + targetUsername + (approve ? " is now an active Seller" : " application declined"),
                      approve ? 46 : 196);
              ConsoleUI.printSuccess("Seller application for @" + targetUsername
                      + " has been " + (approve ? "APPROVED" : "REJECTED") + " and logged for Undo.");
                return true;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                ConsoleUI.printError("Failed to process seller application: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            ConsoleUI.printError("Database transaction error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Reverts the most recent seller approval/rejection performed by the given {@link Admin}
     * after displaying the exact state transition and obtaining confirmation.
     * <p>
     * Uses distinct {@code ADMIN_SELLER_%} action types in {@code undo_logs} so
     * administrative undo never collides with personal account-setting undo records.
     * </p>
     *
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu, İsmet Hancıoğlu</p>
     *
     * @param admin   The authenticated {@link Admin} reverting their own last action.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return {@code true} if the action was reverted; {@code false} otherwise.
     */
    public boolean undoLastAdminAction(Admin admin, Scanner scanner) {
        if (!isAuthorizedAdmin(admin)) {
            ConsoleUI.printError("Access denied: Administrator privileges are required.");
            return false;
        }
        if (scanner == null) {
            ConsoleUI.printError("Input scanner is unavailable.");
            return false;
        }

        String latestUndoSql = "SELECT log_id, action_type, target_id, old_value, new_value, created_at "
                + "FROM undo_logs "
                + "WHERE user_id = ? AND action_type IN ('" + ACTION_APPROVE_SELLER + "', '"
                + ACTION_REJECT_SELLER + "') "
                + "ORDER BY log_id DESC LIMIT 1";
        String targetUserSql = "SELECT username, name, surname, role, seller_status FROM users WHERE user_id = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }

            int logId;
            String actionType;
            int targetUserId;
            String oldValue;
            String newValue;
            Timestamp actionTime;

            try (PreparedStatement ps = conn.prepareStatement(latestUndoSql)) {
                ps.setInt(1, admin.getUserId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        ConsoleUI.printInfo("No undoable administrative actions were found for your account.");
                        return false;
                    }
                    logId = rs.getInt("log_id");
                    actionType = rs.getString("action_type");
                    targetUserId = rs.getInt("target_id");
                    oldValue = rs.getString("old_value");
                    newValue = rs.getString("new_value");
                    actionTime = rs.getTimestamp("created_at");
                }
            }

            String[] oldParts = parseStatePair(oldValue, "CUSTOMER", "PENDING");
            String[] newParts = parseStatePair(newValue, "CUSTOMER", "NONE");
            String restoredRole = oldParts[0];
            String restoredStatus = oldParts[1];
            String appliedRole = newParts[0];
            String appliedStatus = newParts[1];

            String targetUsername = "(User ID #" + targetUserId + ")";
            String targetFullName = "";
            String currentRole = appliedRole;
            String currentStatus = appliedStatus;

            try (PreparedStatement userPs = conn.prepareStatement(targetUserSql)) {
                userPs.setInt(1, targetUserId);
                try (ResultSet rs = userPs.executeQuery()) {
                    if (!rs.next()) {
                        ConsoleUI.printError("Target user (ID: " + targetUserId + ") no longer exists.");
                        return false;
                    }
                    targetUsername = rs.getString("username");
                    targetFullName = (rs.getString("name") + " " + rs.getString("surname")).trim();
                    currentRole = rs.getString("role");
                    currentStatus = rs.getString("seller_status");
                }
            }

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
            String actionLabel = ACTION_APPROVE_SELLER.equals(actionType)
                    ? "Seller Application Approval"
                    : "Seller Application Rejection";

            ConsoleUI.printSectionHeader("UNDO LAST ADMINISTRATIVE ACTION");
            System.out.println(ConsoleUI.WHITE + "  Action Type     : " + actionLabel + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Action Date     : "
                    + (actionTime == null ? "-" : dateFormat.format(actionTime)) + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Target User     : " + targetFullName
                    + " (@" + targetUsername + ", ID: " + targetUserId + ")" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.YELLOW + "  Current State   : Role = " + currentRole
                    + ", Seller Status = " + currentStatus + ConsoleUI.RESET);
            System.out.println(ConsoleUI.GREEN + "  Restored State  : Role = " + restoredRole
                    + ", Seller Status = " + restoredStatus + ConsoleUI.RESET);

            // If the user stops being a seller, nobody could manage their listings any more,
            // so they are archived (taken off sale) in the same transaction as the undo.
            boolean losesSellerRole = "SELLER".equals(currentRole) && !"SELLER".equals(restoredRole);
            if (losesSellerRole) {
                int activeProducts = 0;
                try (PreparedStatement countPs = conn.prepareStatement(
                        "SELECT COUNT(*) FROM products WHERE seller_id = ? AND is_archived = FALSE")) {
                    countPs.setInt(1, targetUserId);
                    try (ResultSet rs = countPs.executeQuery()) {
                        if (rs.next()) {
                            activeProducts = rs.getInt(1);
                        }
                    }
                }
                if (activeProducts > 0) {
                    System.out.println(ConsoleUI.RED + "  Warning         : @" + targetUsername + " will no longer be a seller, so "
                            + activeProducts + " active product(s) will be archived." + ConsoleUI.RESET);
                }
            }
            ConsoleUI.printDivider();

            if (!InputHelper.readYesNo(scanner, "Are you sure you want to undo this administrative action? (Y/N): ")) {
                ConsoleUI.printWarning("Undo operation cancelled.");
                return false;
            }

            String revertUserSql = "UPDATE users SET role = ?, seller_status = ? WHERE user_id = ?";
            String deleteLogSql = "DELETE FROM undo_logs WHERE log_id = ? AND user_id = ?";
            String archiveProductsSql = "UPDATE products SET is_archived = TRUE "
                    + "WHERE seller_id = ? AND is_archived = FALSE";
            int archivedProducts = 0;

            conn.setAutoCommit(false);
            try {
                try (PreparedStatement revertPs = conn.prepareStatement(revertUserSql)) {
                    revertPs.setString(1, restoredRole);
                    revertPs.setString(2, restoredStatus);
                    revertPs.setInt(3, targetUserId);
                    if (revertPs.executeUpdate() == 0) {
                        Database.rollbackQuietly(conn);
                        ConsoleUI.printError("Failed to restore user status.");
                        return false;
                    }
                }

                if (losesSellerRole) {
                    try (PreparedStatement archivePs = conn.prepareStatement(archiveProductsSql)) {
                        archivePs.setInt(1, targetUserId);
                        archivedProducts = archivePs.executeUpdate();
                    }
                }

                try (PreparedStatement deletePs = conn.prepareStatement(deleteLogSql)) {
                    deletePs.setInt(1, logId);
                    deletePs.setInt(2, admin.getUserId());
                    deletePs.executeUpdate();
                }

                conn.commit();
              ConsoleUI.playAdminStamp(
                      "ACTION REVERTED",
                      "@" + targetUsername + " restored to " + restoredRole + " (" + restoredStatus + ")",
                      220);
              ConsoleUI.printSuccess("Reverted action on @" + targetUsername
                      + " (Restored Role: " + restoredRole + ", Seller Status: " + restoredStatus + ").");
                if (archivedProducts > 0) {
                    ConsoleUI.printInfo(archivedProducts + " product(s) listed by @" + targetUsername
                            + " were archived and can no longer be bought. Past sales records are kept.");
                }
                return true;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                ConsoleUI.printError("Failed to undo administrative action: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            ConsoleUI.printError("Database transaction error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Queries and displays a comprehensive system-wide analytics dashboard covering
     * user demographics, catalog inventory, sales &amp; revenue totals, coupon usage,
     * top 3 best-selling products, and top 3 sellers by revenue.
     *
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     */
    public void viewSystemStatistics() {
        String userStatsSql = "SELECT COUNT(*) AS total_users, "
                + "COALESCE(SUM(CASE WHEN role = 'CUSTOMER' THEN 1 ELSE 0 END), 0) AS customer_count, "
                + "COALESCE(SUM(CASE WHEN role = 'SELLER' THEN 1 ELSE 0 END), 0) AS seller_count, "
                + "COALESCE(SUM(CASE WHEN role = 'ADMIN' THEN 1 ELSE 0 END), 0) AS admin_count, "
                + "COALESCE(SUM(CASE WHEN seller_status = 'PENDING' THEN 1 ELSE 0 END), 0) AS pending_apps "
                + "FROM users";

        String catalogStatsSql = "SELECT COUNT(*) AS total_products, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE THEN 1 ELSE 0 END), 0) AS active_products, "
                + "COALESCE(SUM(CASE WHEN is_archived = TRUE THEN 1 ELSE 0 END), 0) AS archived_products, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE AND category = 'HOME_AND_FURNITURE' THEN 1 ELSE 0 END), 0) AS home_count, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE AND category = 'STATIONERY_AND_OFFICE' THEN 1 ELSE 0 END), 0) AS stationery_count, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE AND category = 'ELECTRONICS' THEN 1 ELSE 0 END), 0) AS electronics_count, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE THEN stock_quantity ELSE 0 END), 0) AS total_stock, "
                + "COALESCE(SUM(CASE WHEN is_archived = FALSE AND stock_quantity = 0 THEN 1 ELSE 0 END), 0) AS out_of_stock, "
                + "COALESCE(AVG(CASE WHEN is_archived = FALSE THEN avg_rating END), 0.00) AS overall_avg_rating "
                + "FROM products";

        String orderStatsSql = "SELECT COUNT(*) AS total_orders, "
                + "COALESCE(SUM(total_amount), 0.00) AS total_revenue, "
                + "COALESCE(SUM(shipping_fee), 0.00) AS total_shipping, "
                + "COALESCE(SUM(discount_amount), 0.00) AS total_discounts "
                + "FROM orders";

        String unitsStatsSql = "SELECT COALESCE(SUM(quantity), 0) AS total_units_sold FROM order_items";

        String couponStatsSql = "SELECT COUNT(*) AS total_coupons, "
                + "COALESCE(SUM(CASE WHEN is_used = TRUE THEN 1 ELSE 0 END), 0) AS used_coupons "
                + "FROM coupons";

        String topProductsSql = "SELECT p.product_id, p.name, SUM(oi.quantity) AS units_sold, "
                + "COALESCE(SUM(oi.quantity * oi.unit_price * (1 + oi.vat_rate / 100.0)), 0.00) AS product_revenue "
                + "FROM order_items oi "
                + "INNER JOIN products p ON oi.product_id = p.product_id "
                + "GROUP BY p.product_id, p.name "
                + "ORDER BY units_sold DESC, product_revenue DESC LIMIT 3";

        String topSellersSql = "SELECT u.user_id, u.username, u.name, u.surname, "
                + "COALESCE(SUM(oi.quantity), 0) AS units_sold, "
                + "COALESCE(SUM(oi.quantity * oi.unit_price * (1 + oi.vat_rate / 100.0)), 0.00) AS seller_revenue "
                + "FROM order_items oi "
                + "INNER JOIN products p ON oi.product_id = p.product_id "
                + "INNER JOIN users u ON p.seller_id = u.user_id "
                + "GROUP BY u.user_id, u.username, u.name, u.surname "
                + "ORDER BY seller_revenue DESC, units_sold DESC LIMIT 3";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return;
            }

            int totalUsers = 0, customers = 0, sellers = 0, admins = 0, pendingApps = 0;
            int totalProducts = 0, activeProducts = 0, archivedProducts = 0;
            int homeCount = 0, stationeryCount = 0, electronicsCount = 0;
            int totalStock = 0, outOfStock = 0;
            double overallAvgRating = 0.0;
            int totalOrders = 0, totalUnitsSold = 0;
            double totalRevenue = 0.0, totalShipping = 0.0, totalDiscounts = 0.0;
            int totalCoupons = 0, usedCoupons = 0;

            try (PreparedStatement ps = conn.prepareStatement(userStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalUsers = rs.getInt("total_users");
                    customers = rs.getInt("customer_count");
                    sellers = rs.getInt("seller_count");
                    admins = rs.getInt("admin_count");
                    pendingApps = rs.getInt("pending_apps");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(catalogStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalProducts = rs.getInt("total_products");
                    activeProducts = rs.getInt("active_products");
                    archivedProducts = rs.getInt("archived_products");
                    homeCount = rs.getInt("home_count");
                    stationeryCount = rs.getInt("stationery_count");
                    electronicsCount = rs.getInt("electronics_count");
                    totalStock = rs.getInt("total_stock");
                    outOfStock = rs.getInt("out_of_stock");
                    overallAvgRating = rs.getDouble("overall_avg_rating");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(orderStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalOrders = rs.getInt("total_orders");
                    totalRevenue = rs.getDouble("total_revenue");
                    totalShipping = rs.getDouble("total_shipping");
                    totalDiscounts = rs.getDouble("total_discounts");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(unitsStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalUnitsSold = rs.getInt("total_units_sold");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(couponStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalCoupons = rs.getInt("total_coupons");
                    usedCoupons = rs.getInt("used_coupons");
                }
            }

            List<String> topProducts = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(topProductsSql);
                 ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    topProducts.add(String.format(Locale.ROOT,
                            "    #%d %-30s | Sold: %4d units | Gross Sales: $%.2f",
                            rank++,
                            truncate(rs.getString("name"), 30),
                            rs.getInt("units_sold"),
                            rs.getDouble("product_revenue")));
                }
            }

            List<String> topSellers = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(topSellersSql);
                 ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    String sellerDisplay = (rs.getString("name") + " " + rs.getString("surname")).trim()
                            + " (@" + rs.getString("username") + ")";
                    topSellers.add(String.format(Locale.ROOT,
                            "    #%d %-30s | Units: %4d | Revenue: $%.2f",
                            rank++,
                            truncate(sellerDisplay, 30),
                            rs.getInt("units_sold"),
                            rs.getDouble("seller_revenue")));
                }
            }

            ConsoleUI.printSectionHeader("SYSTEM-WIDE ANALYTICS DASHBOARD (ADMIN)");

            System.out.println(ConsoleUI.PURPLE + ConsoleUI.BOLD + "  [1] User Overview" + ConsoleUI.RESET);
            System.out.printf(Locale.ROOT, "    %-34s : %d%n", "Total Registered Users", totalUsers);
            System.out.printf(Locale.ROOT, "    %-34s : %d Customers | %d Sellers | %d Admins%n",
                    "Users by Role", customers, sellers, admins);
            System.out.printf(Locale.ROOT, "    %-34s : %s%d%s%n",
                    "Pending Seller Applications",
                    (pendingApps > 0 ? ConsoleUI.YELLOW : ConsoleUI.GREEN), pendingApps, ConsoleUI.RESET);

            System.out.println();
                       System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD + "  [2] Catalog Overview" + ConsoleUI.RESET);
            System.out.printf(Locale.ROOT, "    %-34s : %d (%s%d active%s, %s%d archived%s)%n",
                    "Total Listed Products", totalProducts,
                    ConsoleUI.GREEN, activeProducts, ConsoleUI.RESET,
                    ConsoleUI.YELLOW, archivedProducts, ConsoleUI.RESET);
            System.out.printf(Locale.ROOT,
                    "    %-34s : Home & Furniture (%d) | Stationery & Office (%d) | Electronics (%d)%n",
                    "Active Products per Category", homeCount, stationeryCount, electronicsCount);
            System.out.printf(Locale.ROOT, "    %-34s : %d units%n", "Active Inventory in Stock", totalStock);
            System.out.printf(Locale.ROOT, "    %-34s : %s%d%s%n",
                    "Active Out-of-Stock Products",
                    (outOfStock > 0 ? ConsoleUI.RED : ConsoleUI.GREEN), outOfStock, ConsoleUI.RESET);
            System.out.printf(Locale.ROOT, "    %-34s : %.2f / 5.00%n", "Active Avg Product Rating", overallAvgRating);

            System.out.println();
            System.out.println(ConsoleUI.GREEN + ConsoleUI.BOLD + "  [3] Sales & Revenue Overview" + ConsoleUI.RESET);
            System.out.printf(Locale.ROOT, "    %-34s : %d orders (%d total units sold)%n",
                    "Completed Orders", totalOrders, totalUnitsSold);
            System.out.printf(Locale.ROOT, "    %-34s : %s$%.2f%s%n",
                    "Total Order Revenue (Net+VAT+Ship)", ConsoleUI.GREEN + ConsoleUI.BOLD, totalRevenue, ConsoleUI.RESET);
            System.out.printf(Locale.ROOT, "    %-34s : $%.2f%n", "Total Shipping Collected", totalShipping);
            System.out.printf(Locale.ROOT, "    %-34s : $%.2f%n", "Total Coupon Discounts Applied", totalDiscounts);
            System.out.printf(Locale.ROOT, "    %-34s : %d issued (%d used, %d available)%n",
                    "Coupons Summary", totalCoupons, usedCoupons, Math.max(0, totalCoupons - usedCoupons));

            System.out.println();
            System.out.println(ConsoleUI.YELLOW + ConsoleUI.BOLD + "  [4] Leaderboards" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + ConsoleUI.BOLD + "    Top 3 Best-Selling Products:" + ConsoleUI.RESET);
            if (topProducts.isEmpty()) {
                System.out.println(ConsoleUI.YELLOW + "    No product sales recorded yet." + ConsoleUI.RESET);
            } else {
                for (String line : topProducts) {
                    System.out.println(ConsoleUI.WHITE + line + ConsoleUI.RESET);
                }
            }

            System.out.println(ConsoleUI.WHITE + ConsoleUI.BOLD + "    Top 3 Sellers (by Revenue):" + ConsoleUI.RESET);
            if (topSellers.isEmpty()) {
                System.out.println(ConsoleUI.YELLOW + "    No seller sales recorded yet." + ConsoleUI.RESET);
            } else {
                for (String line : topSellers) {
                    System.out.println(ConsoleUI.WHITE + line + ConsoleUI.RESET);
                }
            }
                        int catTotal = Math.max(1, homeCount + stationeryCount + electronicsCount);
            ConsoleUI.playBarChart(
                    "  [5] Catalog Distribution by Category",
                    new String[]{"Home & Furniture", "Stationery & Office", "Electronics"},
                    new double[]{
                            homeCount / (double) catTotal,
                            stationeryCount / (double) catTotal,
                            electronicsCount / (double) catTotal
                    },
                    new String[]{homeCount + " items", stationeryCount + " items", electronicsCount + " items"},
                    new int[]{220, 39, 177});
            ConsoleUI.printDivider();
        } catch (SQLException e) {
            ConsoleUI.printError("Failed to compute system-wide statistics: " + e.getMessage());
        }
    }

    /**
     * Verifies that the supplied {@link Admin} instance is non-null and holds the {@code ADMIN} role.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param admin The {@link Admin} object to validate.
     * @return {@code true} if valid administrator; {@code false} otherwise.
     */
    private boolean isAuthorizedAdmin(Admin admin) {
        return admin != null && "ADMIN".equalsIgnoreCase(admin.getRole());
    }

    /**
     * Executes a read-only user query and renders a formatted table excluding {@code password_hash}.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param sql         Parameterized {@code SELECT} query on {@code users}.
     * @param filterParam Optional single string filter parameter (or {@code null}).
     * @param title       Banner title displayed above the table.
     * @return Number of user rows displayed.
     */
    private int printUsersTable(String sql, String filterParam, String title) {
        System.out.println();
        System.out.println(ConsoleUI.BLUE + ConsoleUI.BOLD
                + "================================================================================================================="
                + ConsoleUI.RESET);
        System.out.println(ConsoleUI.PURPLE + ConsoleUI.BOLD + "  " + title + ConsoleUI.RESET);
        System.out.println(ConsoleUI.BLUE + ConsoleUI.BOLD
                + "================================================================================================================="
                + ConsoleUI.RESET);

        int count = 0;
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return 0;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (filterParam != null) {
                    ps.setString(1, filterParam);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (count == 0) {
                            System.out.printf(Locale.ROOT,
                                    ConsoleUI.BOLD + "  %-4s | %-15s | %-22s | %-26s | %-8s | %-10s | %-16s%n"
                                    + ConsoleUI.RESET,
                                    "ID", "Username", "Full Name", "Email", "Role", "SellerSt.", "Created At");
                            System.out.println(ConsoleUI.BLUE
                                    + "  -----+-----------------+------------------------+----------------------------+----------+------------+-----------------"
                                    + ConsoleUI.RESET);
                        }

                        int userId = rs.getInt("user_id");
                        String username = rs.getString("username");
                        String fullName = (rs.getString("name") + " " + rs.getString("surname")).trim();
                        String email = rs.getString("email");
                        String role = rs.getString("role");
                        String sellerStatus = rs.getString("seller_status");
                        Timestamp createdAt = rs.getTimestamp("created_at");
                        String createdStr = (createdAt == null) ? "-" : dateFormat.format(createdAt);

                        System.out.printf(Locale.ROOT,
                                "  %-4d | %-15s | %-22s | %-26s | %-8s | %-10s | %-16s%n",
                                userId,
                                truncate(username, 15),
                                truncate(fullName, 22),
                                truncate(email, 26),
                                role,
                                sellerStatus,
                                createdStr);
                        count++;
                    }
                }
            }
        } catch (SQLException e) {
            ConsoleUI.printError("Failed to load users: " + e.getMessage());
            return 0;
        }

        if (count == 0) {
            System.out.println(ConsoleUI.YELLOW + "  No users matched the selected filter." + ConsoleUI.RESET);
        } else {
            System.out.println(ConsoleUI.BLUE
                    + "-----------------------------------------------------------------------------------------------------------------"
                    + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Total users displayed: " + count + ConsoleUI.RESET);
        }
        return count;
    }

    /**
     * Executes a read-only product query and renders a formatted table across sellers.
     *
     * <p>Author: Efe Deniz Işıkören | Updated by: Berkay Kutlu</p>
     *
     * @param sql   Parameterized {@code SELECT} query on {@code products}.
     * @param param Optional single string parameter (or {@code null}).
     * @param title Banner title displayed above the table.
     */
    private void printProductsReadOnly(String sql, String param, String title) {
        System.out.println();
        System.out.println(ConsoleUI.BLUE + ConsoleUI.BOLD
                + "============================================================================================================================"
                + ConsoleUI.RESET);
        System.out.println(ConsoleUI.PURPLE + ConsoleUI.BOLD + "  " + title + ConsoleUI.RESET);
        System.out.println(ConsoleUI.BLUE + ConsoleUI.BOLD
                + "============================================================================================================================"
                + ConsoleUI.RESET);

        int count = 0;
        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (param != null) {
                    ps.setString(1, param);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        if (count == 0) {
                            System.out.printf(Locale.ROOT,
                                    ConsoleUI.BOLD + "  %-4s | %-28s | %-21s | %10s | %-11s | %6s | %5s | %6s | %-12s | %-8s%n"
                                    + ConsoleUI.RESET,
                                    "ID", "Product Name", "Category", "Price", "Condition", "VAT %", "Stock", "Rating", "Seller", "Status");
                            System.out.println(ConsoleUI.BLUE
                                    + "  -----+------------------------------+-----------------------+------------+-------------+--------+-------+--------+--------------+---------"
                                    + ConsoleUI.RESET);
                        }

                        int stock = rs.getInt("stock_quantity");
                        String stockColor = (stock == 0) ? ConsoleUI.RED : ConsoleUI.GREEN;
                        boolean isArchived = rs.getBoolean("is_archived");
                        String statusLabel = isArchived ? "ARCHIVED" : "ACTIVE";
                        String statusColor = isArchived ? ConsoleUI.YELLOW : ConsoleUI.GREEN;

                        System.out.printf(Locale.ROOT,
                                "  %-4d | %-28s | %-21s | %10.2f | %-11s | %5.1f%% | "
                                + stockColor + "%5d" + ConsoleUI.RESET + " | %6.2f | %-12s | "
                                + statusColor + "%-8s" + ConsoleUI.RESET + "%n",
                                rs.getInt("product_id"),
                                truncate(rs.getString("name"), 28),
                                truncate(Product.formatCategoryDisplayName(rs.getString("category")), 21),
                                rs.getDouble("price"),
                                truncate(Product.formatConditionDisplayName(rs.getString("condition_type")), 11),
                                rs.getDouble("vat_rate"),
                                stock,
                                rs.getDouble("avg_rating"),
                                truncate(rs.getString("seller_username"), 12),
                                statusLabel);
                        count++;
                    }
                }
            }
        } catch (SQLException e) {
            ConsoleUI.printError("Failed to load products: " + e.getMessage());
            return;
        }

        if (count == 0) {
            System.out.println(ConsoleUI.YELLOW + "  No products found." + ConsoleUI.RESET);
        } else {
            System.out.println(ConsoleUI.BLUE
                    + "----------------------------------------------------------------------------------------------------------------------------"
                    + ConsoleUI.RESET);
            System.out.println(ConsoleUI.WHITE + "  Total products displayed: " + count + ConsoleUI.RESET);
        }
    }

    /**
     * Handles the read-only product sorting prompt using a strict {@code switch-case} whitelist.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    private void handleReadOnlySort(Scanner scanner) {
        System.out.println();
        System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD + "--- Sort Products (Read-Only) ---" + ConsoleUI.RESET);
        ConsoleUI.printMenuOption("1", "Price", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("2", "Average Rating", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("3", "Product Name", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("0", "Cancel", ConsoleUI.RED);

        int fieldChoice = InputHelper.readInt(scanner, "Sort by field (0-3): ", 0, 3);
        if (fieldChoice == 0) {
            return;
        }

        ConsoleUI.printMenuOption("1", "Ascending (A-Z / Low to High)", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("2", "Descending (Z-A / High to Low)", ConsoleUI.WHITE);
        int dirChoice = InputHelper.readInt(scanner, "Sort order (1-2): ", 1, 2);

        String orderCol;
        String fieldLabel;
        switch (fieldChoice) {
            case 1:
                orderCol = "p.price";
                fieldLabel = "PRICE";
                break;
            case 2:
                orderCol = "p.avg_rating";
                fieldLabel = "RATING";
                break;
            case 3:
            default:
                orderCol = "p.name";
                fieldLabel = "NAME";
                break;
        }
        String orderDir = (dirChoice == 2) ? "DESC" : "ASC";

        printProductsReadOnly(
                BASE_PRODUCT_SELECT + "ORDER BY " + orderCol + " " + orderDir + ", p.product_id ASC",
                null,
                "ALL PRODUCTS SORTED BY " + fieldLabel + " (" + orderDir + ") [READ-ONLY]");
        InputHelper.pressEnterToContinue(scanner);
    }

    /**
     * Prompts the admin to select one of the three valid product categories for filtering.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return Selected database category enum string, or {@code null} if cancelled.
     */
    private String promptCategoryFilter(Scanner scanner) {
        System.out.println(ConsoleUI.CYAN + "Select Category:" + ConsoleUI.RESET);
        ConsoleUI.printMenuOption("1", "Home and Furniture", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("2", "Stationery and Office", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("3", "Electronics", ConsoleUI.WHITE);
        ConsoleUI.printMenuOption("0", "Cancel", ConsoleUI.RED);

        int choice = InputHelper.readInt(scanner, "Category (0-3): ", 0, 3);
        switch (choice) {
            case 1:
                return Product.CATEGORY_HOME_AND_FURNITURE;
            case 2:
                return Product.CATEGORY_STATIONERY_AND_OFFICE;
            case 3:
                return Product.CATEGORY_ELECTRONICS;
            default:
                return null;
        }
    }

    /**
     * Parses a serialized {@code ROLE|STATUS} pair from {@code undo_logs}.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param serialized    Stored string in {@code ROLE|STATUS} format.
     * @param defaultRole   Fallback role if malformed.
     * @param defaultStatus Fallback status if malformed.
     * @return Two-element array {@code [role, status]}.
     */
    private String[] parseStatePair(String serialized, String defaultRole, String defaultStatus) {
        if (serialized == null || !serialized.contains("|")) {
            return new String[]{defaultRole, defaultStatus};
        }
        String[] parts = serialized.split("\\|", 2);
        String role = parts[0].trim().isEmpty() ? defaultRole : parts[0].trim().toUpperCase(Locale.ROOT);
        String status = parts[1].trim().isEmpty() ? defaultStatus : parts[1].trim().toUpperCase(Locale.ROOT);
        return new String[]{role, status};
    }

    /**
     * Truncates a string to fit fixed-width console table columns cleanly.
     *
     * <p>Author: Efe Deniz Işıkören</p>
     *
     * @param text   Input string.
     * @param maxLen Maximum allowed display length.
     * @return Original or ellipsis-truncated string.
     */
    private String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLen) {
            return text;
        }
        if (maxLen <= 3) {
            return text.substring(0, maxLen);
        }
        return text.substring(0, maxLen - 3) + "...";
    }
}
