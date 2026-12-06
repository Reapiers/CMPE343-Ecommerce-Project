    import java.sql.Connection;
    import java.sql.PreparedStatement;
    import java.sql.ResultSet;
    import java.sql.SQLException;
    import java.sql.Statement;
    import java.sql.Timestamp;
    import java.text.SimpleDateFormat;
    import java.util.ArrayList;
    import java.util.List;
    import java.util.Locale;
    import java.util.Scanner;
    import java.util.regex.Pattern;

    /**
     * Service class for product catalog browsing, searching, sorting, seller product
     * management (CRUD), seller sales history, and seller activity statistics.
     * <p>
     * All database operations use {@link PreparedStatement} with strict query whitelists
     * for sorting and column updates to prevent SQL injection. Console inputs reuse
     * the caller's {@link Scanner}. Product creation checks for end of input before saving.
     * </p>
     *
     * @author Emir Gündoğdu
     * @author Berkay Kutlu
     * @author İsmet Hancıoğlu
     * @author Efe Deniz Işıkören
     */
    public class SellerService {

        /** ANSI escape code to reset terminal text formatting. */
        private static final String ANSI_RESET = "\u001B[0m";

        /** ANSI escape code for bold terminal text. */
        private static final String ANSI_BOLD = "\u001B[1m";

        /** ANSI escape code for cyan terminal text. */
        private static final String ANSI_CYAN = "\u001B[36m";

        /** ANSI escape code for green terminal text. */
        private static final String ANSI_GREEN = "\u001B[32m";

        /** ANSI escape code for yellow terminal text. */
        private static final String ANSI_YELLOW = "\u001B[33m";

        /** ANSI escape code for red terminal text. */
        private static final String ANSI_RED = "\u001B[31m";

        /** ANSI escape code for blue terminal text. */
        private static final String ANSI_BLUE = "\u001B[34m";

        /** ANSI escape code for white terminal text. */
        private static final String ANSI_WHITE = "\u001B[37m";

        /** Maximum product name length matching {@code products.name VARCHAR(150)}. */
        private static final int MAX_PRODUCT_NAME_LENGTH = 150;

        /** Maximum allowed product price matching {@code DECIMAL(10, 2)}. */
        private static final double MAX_PRODUCT_PRICE = 99999999.99;

        /** Product price format with up to two decimal places. */
        private static final Pattern PRODUCT_DECIMAL_PATTERN =
                Pattern.compile("^[+-]?(\\d+(\\.\\d{1,2})?|\\.\\d{1,2})$");

        /** Base SELECT projection joining {@code products} with {@code users} for seller username. */
        private static final String BASE_PRODUCT_SELECT =
                "SELECT p.product_id, p.seller_id, p.name, p.category, p.price, "
                + "p.condition_type, p.vat_rate, p.stock_quantity, p.avg_rating, p.is_archived, "
                + "u.username AS seller_username "
                + "FROM products p "
                + "INNER JOIN users u ON p.seller_id = u.user_id ";

        /**
         * Constructs a new {@code SellerService} instance.
         *
         * <p>Author: Emir Gündoğdu</p>
         */
        public SellerService() {
            // Default constructor
        }

        /**
         * Retrieves all products from the catalog ordered by product ID ascending.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @return A {@link List} of all {@link Product} entries (empty list if none or on error).
         */
        public List<Product> getAllProducts() {
            List<Product> products = new ArrayList<>();
                String sql = BASE_PRODUCT_SELECT + "WHERE p.is_archived = FALSE ORDER BY p.product_id ASC";

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql);
                    ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        products.add(mapResultSetToProduct(rs));
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load products: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Retrieves all products belonging to a specific category.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param category Validated category enum string ({@code HOME_AND_FURNITURE},
         *                 {@code STATIONERY_AND_OFFICE}, or {@code ELECTRONICS}).
         * @return A {@link List} of matching {@link Product} entries.
         */
        public List<Product> getProductsByCategory(String category) {
            List<Product> products = new ArrayList<>();
            if (category == null || category.trim().isEmpty()) {
                return products;
            }

            String normalized = category.trim().toUpperCase(Locale.ROOT);
            if (!Product.CATEGORY_HOME_AND_FURNITURE.equals(normalized)
                    && !Product.CATEGORY_STATIONERY_AND_OFFICE.equals(normalized)
                    && !Product.CATEGORY_ELECTRONICS.equals(normalized)) {
                System.out.println(ANSI_RED + "[ERROR] Invalid product category." + ANSI_RESET);
                return products;
            }

                String sql = BASE_PRODUCT_SELECT
                + "WHERE p.is_archived = FALSE AND p.category = ? ORDER BY p.product_id ASC";
            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, normalized);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            products.add(mapResultSetToProduct(rs));
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to filter products by category: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Searches for a literal substring in product names using a parameterized {@code LIKE} query.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param keyword Search keyword entered by the user.
         * @return A {@link List} of matching {@link Product} entries.
         */
        public List<Product> searchProductsByName(String keyword) {
            List<Product> products = new ArrayList<>();
            if (keyword == null || keyword.trim().isEmpty()) {
                return products;
            }

            String literalKeyword = keyword.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
            String sql = BASE_PRODUCT_SELECT
            + "WHERE p.is_archived = FALSE AND p.name LIKE ? ESCAPE '!' ORDER BY p.name ASC";
            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, "%" + literalKeyword + "%");
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            products.add(mapResultSetToProduct(rs));
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to search products: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Retrieves all products sorted by a strictly whitelisted column and direction.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param sortFieldChoice     Sort field choice ({@code 1} = Price, {@code 2} = Rating, {@code 3} = Name).
         * @param sortDirectionChoice Sort direction choice ({@code 1} = Ascending, {@code 2} = Descending).
         * @return A sorted {@link List} of {@link Product} entries.
         */
        public List<Product> getSortedProducts(int sortFieldChoice, int sortDirectionChoice) {
            String orderColumn;
            switch (sortFieldChoice) {
                case 1:
                    orderColumn = "p.price";
                    break;
                case 2:
                    orderColumn = "p.avg_rating";
                    break;
                case 3:
                default:
                    orderColumn = "p.name";
                    break;
            }

            String orderDirection = (sortDirectionChoice == 2) ? "DESC" : "ASC";
            String sql = BASE_PRODUCT_SELECT
            + "WHERE p.is_archived = FALSE ORDER BY " + orderColumn + " " + orderDirection + ", p.product_id ASC";

            List<Product> products = new ArrayList<>();
            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql);
                    ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        products.add(mapResultSetToProduct(rs));
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to sort products: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Retrieves all products owned by the specified seller ID.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param sellerId The seller's {@code user_id}.
         * @return A {@link List} of {@link Product} entries belonging to that seller.
         */
        public List<Product> getProductsBySeller(int sellerId) {
            List<Product> products = new ArrayList<>();
                String sql = BASE_PRODUCT_SELECT
                + "WHERE p.is_archived = FALSE AND p.seller_id = ? ORDER BY p.product_id ASC";

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, sellerId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            products.add(mapResultSetToProduct(rs));
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load seller products: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Retrieves the archived (taken off sale) products owned by the specified seller,
         * so the seller can choose one to put back on sale.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param sellerId The seller's {@code user_id}.
         * @return A {@link List} of the seller's archived {@link Product} entries.
         */
        public List<Product> getArchivedProductsBySeller(int sellerId) {
            List<Product> products = new ArrayList<>();
            String sql = BASE_PRODUCT_SELECT
                    + "WHERE p.is_archived = TRUE AND p.seller_id = ? ORDER BY p.product_id ASC";

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return products;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, sellerId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            products.add(mapResultSetToProduct(rs));
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load archived products: "
                        + e.getMessage() + ANSI_RESET);
            }
            return products;
        }

        /**
         * Displays a list of products in a neatly aligned, ANSI-colored console table.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param products The list of {@link Product} items to render.
         * @param title    Header title displayed above the table.
         */
        public void printProductsTable(List<Product> products, String title) {
            System.out.println();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================================================================="
                    + ANSI_RESET);
            System.out.println(ANSI_CYAN + ANSI_BOLD + "  " + title + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================================================================="
                    + ANSI_RESET);

            if (products == null || products.isEmpty()) {
                System.out.println(ANSI_YELLOW + "  No products found matching your criteria." + ANSI_RESET);
                System.out.println(ANSI_BLUE
                        + "-----------------------------------------------------------------------------------------------------------------"
                        + ANSI_RESET);
                return;
            }

            System.out.printf(Locale.ROOT,
                    ANSI_BOLD + "  %-4s | %-28s | %-21s | %10s | %-11s | %6s | %5s | %6s | %-12s%n" + ANSI_RESET,
                    "ID", "Product Name", "Category", "Price", "Condition", "VAT %", "Stock", "Rating", "Seller");
            System.out.println(ANSI_BLUE
                    + "  -----+------------------------------+-----------------------+------------+-------------+--------+-------+--------+-------------"
                    + ANSI_RESET);

            for (Product product : products) {
                String stockColor = (product.getStockQuantity() == 0) ? ANSI_RED : ANSI_GREEN;
                System.out.printf(Locale.ROOT,
                        "  %-4d | %-28s | %-21s | %10.2f | %-11s | %5.1f%% | "
                        + stockColor + "%5d" + ANSI_RESET + " | %6.2f | %-12s%n",
                        product.getProductId(),
                        truncate(product.getName(), 28),
                        truncate(product.getCategoryDisplayName(), 21),
                        product.getPrice(),
                        truncate(product.getConditionDisplayName(), 11),
                        product.getVatRate(),
                        product.getStockQuantity(),
                        product.getAvgRating(),
                        truncate(product.getSellerUsername(), 12));
            }

            System.out.println(ANSI_BLUE
                    + "-----------------------------------------------------------------------------------------------------------------"
                    + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  Total products displayed: " + products.size() + ANSI_RESET);
        }

        /**
         * Runs the interactive Browse / Search / Sort catalog menu usable by
         * Customer, Seller, and Admin roles.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören</p>
         *
         * @param scanner The shared UTF-8 {@link Scanner}.
         */
           public void browseSearchSortMenu(Scanner scanner) {
        browseSearchSortMenu(scanner, null, null);
    }

    /**
     * Runs the interactive Browse / Search / Sort catalog menu usable by
     * Customer, Seller, and Admin roles, allowing the user to add products
     * directly to their cart right below the displayed product table.
     *
     * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param scanner     The shared UTF-8 {@link Scanner}.
     * @param currentUser The logged-in {@link User} (or {@code null} for view-only mode).
     * @param cartService The {@link CartAndOrderService} used to add items (or {@code null}).
     */
    public void browseSearchSortMenu(Scanner scanner, User currentUser, CartAndOrderService cartService) {
        if (scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] Input scanner is unavailable." + ANSI_RESET);
            return;
        }

        boolean inCatalog = true;
        while (inCatalog) {
            ConsoleUI.clearScreen();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_CYAN + ANSI_BOLD
                    + "             PRODUCT CATALOG (BROWSE / SEARCH / SORT)" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  1. View All Products" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  2. Filter by Category" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  3. Search Products by Name" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  4. Sort Products (Price / Rating / Name)" + ANSI_RESET);
            System.out.println(ANSI_RED + "  0. Back to Previous Menu" + ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "----------------------------------------------------------------" + ANSI_RESET);

            Integer choice = readWholeNumber(scanner, "Select an option (0-4): ", 0, 4);
            if (choice == null) {
                return;
            }
            ConsoleUI.clearScreen();
            switch (choice) {
                case 0:
                    inCatalog = false;
                    break;
                case 1: {
                    List<Product> products = getAllProducts();
                    printProductsTable(products, "ALL AVAILABLE PRODUCTS");
                    promptQuickAddToCart(products, currentUser, cartService, scanner);
                    break;
                }
                case 2: {
                    String category = promptCategory(scanner, true);
                    if (category != null) {
                        List<Product> products = getProductsByCategory(category);
                        printProductsTable(products,
                                "CATEGORY: " + Product.formatCategoryDisplayName(category).toUpperCase(Locale.ROOT));
                        promptQuickAddToCart(products, currentUser, cartService, scanner);
                    }
                    break;
                }
                case 3: {
                    String keyword = InputHelper.readNonEmptyString(scanner, "Enter search keyword (product name): ");
                    if (keyword.isEmpty()) {
                        return;
                    }
                    List<Product> products = searchProductsByName(keyword);
                    printProductsTable(products, "SEARCH RESULTS FOR: \"" + keyword + "\"");
                    promptQuickAddToCart(products, currentUser, cartService, scanner);
                    break;
                }
                case 4:
                    handleSortMenu(scanner, currentUser, cartService);
                    break;
                default:
                    System.out.println(ANSI_YELLOW + "[WARNING] Invalid option." + ANSI_RESET);
                    break;
            }
        }
    }

        /**
         * Prompts the logged-in {@link Seller} for product details and inserts a new
         * product record owned by that seller into the {@code products} table.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param seller  The authenticated {@link Seller}.
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @return {@code true} if the product was created successfully; {@code false} otherwise.
         */
        public boolean addProduct(Seller seller, Scanner scanner) {
            if (seller == null || scanner == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session or input scanner is missing." + ANSI_RESET);
                return false;
            }

                        System.out.println();
            System.out.println(ANSI_YELLOW + ANSI_BOLD + "--- Add New Product ---" + ANSI_RESET);
            System.out.println(ANSI_YELLOW + "Type 0 at any step to cancel and go back." + ANSI_RESET);

            String name = InputHelper.readNonEmptyString(scanner, "Product Name (max 150 chars, 0 to cancel): ");
            if (name.isEmpty() || "0".equals(name)) {
                return cancelAddProduct();
            }
            if (name.length() > MAX_PRODUCT_NAME_LENGTH) {
                System.out.println(ANSI_RED + "[ERROR] Product name cannot exceed "
                        + MAX_PRODUCT_NAME_LENGTH + " characters." + ANSI_RESET);
                return false;
            }

            String category = promptCategory(scanner, true);
            if (category == null) {
                return cancelAddProduct();
            }

            double vatRate = vatRateForCategory(category);
            System.out.printf(Locale.ROOT, ANSI_CYAN + "VAT for this category: %.0f%%" + ANSI_RESET + "%n", vatRate);

            Double price = readProductPrice(scanner, "Unit Price excluding VAT (e.g., 249.99, 0 to cancel): ");
            if (price == null) {
                return cancelAddProduct();
            }

            String conditionType = promptCondition(scanner, true);
            if (conditionType == null) {
                return cancelAddProduct();
            }

            Integer stockQuantity = readWholeNumber(scanner, "Initial Stock Quantity (>= 1, 0 to cancel): ", 0, Integer.MAX_VALUE);
            if (stockQuantity == null || stockQuantity == 0) {
                return cancelAddProduct();
            }

            String insertSql = "INSERT INTO products "
                    + "(seller_id, name, category, price, condition_type, vat_rate, stock_quantity, avg_rating) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, 0.00)";

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return false;
                }
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, seller.getUserId());
                    ps.setString(2, name);
                    ps.setString(3, category);
                    ps.setDouble(4, price);
                    ps.setString(5, conditionType);
                    ps.setDouble(6, vatRate);
                    ps.setInt(7, stockQuantity);

                    int affected = ps.executeUpdate();
                    if (affected > 0) {
                        int newId = 0;
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                newId = keys.getInt(1);
                            }
                        }
                        System.out.println(ANSI_GREEN + "[SUCCESS] Product '" + name
                                + "' added successfully (Product ID: " + newId + ")." + ANSI_RESET);
                        return true;
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to add product: "
                        + e.getMessage() + ANSI_RESET);
            }
            return false;
        }

        /**
         * Reports a cancelled product creation and returns its unsuccessful result.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @return Always returns {@code false}.
         */
        private boolean cancelAddProduct() {
            System.out.println(ANSI_YELLOW + "[CANCELLED] Add product cancelled." + ANSI_RESET);
            return false;
        }

        /**
         * Returns the demo VAT percentage for a validated product category.
         * Keep the sample rates in seed.sql consistent with this policy.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param category The database value of a product category.
         * @return VAT percentage assigned to that category.
         */
        private static double vatRateForCategory(String category) {
            switch (category) {
                case Product.CATEGORY_HOME_AND_FURNITURE:
                    return 10.0;
                case Product.CATEGORY_STATIONERY_AND_OFFICE:
                case Product.CATEGORY_ELECTRONICS:
                    return 20.0;
                default:
                    throw new IllegalArgumentException("Unknown product category: " + category);
            }
        }

        /**
         * Reads a positive unit price, or returns {@code null} if cancelled ({@code 0}) or input ends.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @param prompt  The prompt displayed to the seller.
         * @return Validated positive unit price, or {@code null} if cancelled or input ends.
         */
        private Double readProductPrice(Scanner scanner, String prompt) {
            while (true) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
                if (!scanner.hasNextLine()) {
                    return null;
                }

                String input = scanner.nextLine().trim().replace(',', '.');
                if ("0".equals(input)) {
                    return null;
                }
                if (PRODUCT_DECIMAL_PATTERN.matcher(input).matches()) {
                    double value = Double.parseDouble(input);
                    if (value > 0.0 && value <= MAX_PRODUCT_PRICE) {
                        return value;
                    }
                }
                System.out.printf(Locale.ROOT, ANSI_RED
                        + "[ERROR] Enter a positive price up to %.2f with up to two decimal places"
                        + " (e.g., 49.99 or 49,99), or 0 to cancel."
                        + ANSI_RESET + "%n", MAX_PRODUCT_PRICE);
            }
        }

        /**
         * Reads an integer in the allowed range, or returns {@code null} if input ends.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @param prompt  The prompt displayed to the user.
         * @param minimum Minimum inclusive valid integer.
         * @param maximum Maximum inclusive valid integer.
         * @return Validated integer within {@code [minimum, maximum]}, or {@code null} if input ends.
         */
        private Integer readWholeNumber(Scanner scanner, String prompt, int minimum, int maximum) {
            while (true) {
                System.out.print(ANSI_CYAN + prompt + ANSI_RESET);
                if (!scanner.hasNextLine()) {
                    return null;
                }

                try {
                    int value = Integer.parseInt(scanner.nextLine().trim());
                    if (value >= minimum && value <= maximum) {
                        return value;
                    }
                } catch (NumberFormatException ignored) {
                    // Report the accepted range and retry below.
                }
                System.out.println(ANSI_RED + "[ERROR] Enter a whole number between " + minimum
                        + " and " + maximum + "." + ANSI_RESET);
            }
        }

        /**
         * Displays the Seller product management submenu allowing the seller to view,
         * update, archive, or restore (put back on sale) only their own products.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, İsmet Hancıoğlu</p>
         *
         * @param seller  The authenticated {@link Seller}.
         * @param scanner The shared UTF-8 {@link Scanner}.
         */
        public void manageOwnProductsMenu(Seller seller, Scanner scanner) {
            if (seller == null || scanner == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session or input scanner is missing." + ANSI_RESET);
                return;
            }

            boolean managing = true;
            while (managing) {
                ConsoleUI.clearScreen();
                System.out.println(ANSI_BLUE + ANSI_BOLD
                        + "================================================================" + ANSI_RESET);
                System.out.println(ANSI_YELLOW + ANSI_BOLD
                        + "              MANAGE MY LISTED PRODUCTS" + ANSI_RESET);
                System.out.println(ANSI_BLUE + ANSI_BOLD
                        + "================================================================" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  1. View My Listed Products" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  2. Update a Product" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  3. Delete / Archive a Product" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  4. Restore an Archived Product" + ANSI_RESET);
                System.out.println(ANSI_RED + "  0. Back to Seller Menu" + ANSI_RESET);
                System.out.println(ANSI_BLUE
                        + "----------------------------------------------------------------" + ANSI_RESET);

                Integer choice = readWholeNumber(scanner, "Select an option (0-4): ", 0, 4);
                if (choice == null) {
                    return;
                }
                ConsoleUI.clearScreen();
                switch (choice) {
                    case 0:
                        managing = false;
                        break;
                    case 1:
                        printProductsTable(getProductsBySeller(seller.getUserId()),
                                "MY LISTED PRODUCTS (@" + seller.getUsername() + ")");
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 2:
                        updateProduct(seller, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 3:
                        deleteProduct(seller, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    case 4:
                        restoreProduct(seller, scanner);
                        InputHelper.pressEnterToContinue(scanner);
                        break;
                    default:
                        System.out.println(ANSI_YELLOW + "[WARNING] Invalid option." + ANSI_RESET);
                        break;
                }
            }
        }

        /**
         * Allows the logged-in {@link Seller} to update one field of a product they own.
         * Enforces ownership both before prompting for edits and in SQL via
         * {@code WHERE product_id = ? AND seller_id = ?}.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu, İsmet Hancıoğlu</p>
         *
         * @param seller  The authenticated {@link Seller}.
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @return {@code true} if the product was updated; {@code false} otherwise.
         */
        public boolean updateProduct(Seller seller, Scanner scanner) {
            if (seller == null || scanner == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session or input scanner is missing." + ANSI_RESET);
                return false;
            }

            List<Product> ownProducts = getProductsBySeller(seller.getUserId());
            printProductsTable(ownProducts, "MY LISTED PRODUCTS (SELECT ONE TO UPDATE)");
            if (ownProducts.isEmpty()) {
                return false;
            }

            Integer productId = readWholeNumber(scanner,
                    "Enter Product ID to update (0 to cancel): ", 0, Integer.MAX_VALUE);
            if (productId == null || productId == 0) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled." + ANSI_RESET);
                return false;
            }

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return false;
                }

                Product target = getProductByIdForSeller(conn, productId, seller.getUserId());
                if (target == null) {
                    System.out.println(ANSI_RED
                            + "[ERROR] No product found with ID " + productId
                            + " under your seller account." + ANSI_RESET);
                    return false;
                }

                System.out.println();
                System.out.println(ANSI_YELLOW + ANSI_BOLD + "Selected Product: "
                        + target.getName() + " (ID: " + target.getProductId() + ")" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  1. Update Name          (current: "
                        + describeProductField(target, 1) + ")" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  2. Update Category      (current: "
                        + describeProductField(target, 2) + "; VAT is recalculated)" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  3. Update Price         (current: "
                        + describeProductField(target, 3) + ")" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  4. Update Condition     (current: "
                        + describeProductField(target, 4) + ")" + ANSI_RESET);
                System.out.println(ANSI_WHITE + "  5. Update Stock Quantity (current: "
                        + describeProductField(target, 5) + ")" + ANSI_RESET);
                System.out.println(ANSI_RED + "  0. Cancel" + ANSI_RESET);

                Integer fieldChoice = readWholeNumber(scanner, "Select field to update (0-5): ", 0, 5);
                if (fieldChoice == null || fieldChoice == 0) {
                    System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled." + ANSI_RESET);
                    return false;
                }

                String sql;
                try (PreparedStatement ps = buildUpdateStatement(conn, fieldChoice, target, seller.getUserId(), scanner)) {
                    if (ps == null) {
                        return false;
                    }
                    int updated = ps.executeUpdate();
                    if (updated > 0) {
                        // Read the product again so the message can show the value before and after.
                        Product updatedProduct = getProductByIdForSeller(conn, productId, seller.getUserId());
                        String productName = (updatedProduct != null) ? updatedProduct.getName() : target.getName();
                        String change = (updatedProduct != null)
                                ? ": " + describeProductField(target, fieldChoice) + " -> "
                                        + describeProductField(updatedProduct, fieldChoice)
                                : ".";
                        System.out.println(ANSI_GREEN + "[SUCCESS] '" + productName + "' (ID: " + productId
                                + ") updated" + change + ANSI_RESET);
                        return true;
                    }
                    sql = "[ERROR] Product could not be updated.";
                    System.out.println(ANSI_RED + sql + ANSI_RESET);
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to update product: "
                        + e.getMessage() + ANSI_RESET);
            }
            return false;
        }

        /**
         * Allows the logged-in {@link Seller} to soft-delete (archive) one of their own active
         * products after confirmation so it is removed from the active catalog while past sales
         * records remain preserved. Enforces {@code WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE}
         * in SQL.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param seller  The authenticated {@link Seller}.
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @return {@code true} if the product was archived; {@code false} otherwise.
         */
        public boolean deleteProduct(Seller seller, Scanner scanner) {
            if (seller == null || scanner == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session or input scanner is missing." + ANSI_RESET);
                return false;
            }

            List<Product> ownProducts = getProductsBySeller(seller.getUserId());
            printProductsTable(ownProducts, "MY LISTED PRODUCTS (SELECT ONE TO ARCHIVE)");
            if (ownProducts.isEmpty()) {
                return false;
            }

            Integer productId = readWholeNumber(scanner,
                    "Enter Product ID to archive (0 to cancel): ", 0, Integer.MAX_VALUE);
            if (productId == null || productId == 0) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Archive cancelled." + ANSI_RESET);
                return false;
            }

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return false;
                }

                Product target = getProductByIdForSeller(conn, productId, seller.getUserId());
                if (target == null) {
                    System.out.println(ANSI_RED
                            + "[ERROR] No active product found with ID " + productId
                            + " under your seller account." + ANSI_RESET);
                    return false;
                }

                System.out.println(ANSI_YELLOW + "You are about to archive: '"
                        + target.getName() + "' (ID: " + target.getProductId() + ")." + ANSI_RESET);
                System.out.println(ANSI_CYAN
                        + "Archived products are removed from the active catalog while past sales records remain preserved."
                        + ANSI_RESET);
                if (!InputHelper.readYesNo(scanner, "Are you sure you want to archive this product? (Y/N): ")) {
                    System.out.println(ANSI_YELLOW + "[CANCELLED] Archive cancelled." + ANSI_RESET);
                    return false;
                }

                String archiveSql = "UPDATE products SET is_archived = TRUE "
                        + "WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE";
                try (PreparedStatement ps = conn.prepareStatement(archiveSql)) {
                    ps.setInt(1, productId);
                    ps.setInt(2, seller.getUserId());
                    int archivedRows = ps.executeUpdate();
                    if (archivedRows > 0) {
                        System.out.println(ANSI_GREEN + "[SUCCESS] Product '" + target.getName()
                                + "' (ID: " + productId
                                + ") has been archived and removed from the active catalog. Past sales records remain preserved."
                                + ANSI_RESET);
                        return true;
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to archive product: "
                        + e.getMessage() + ANSI_RESET);
            }
            return false;
        }

        /**
         * Lets the logged-in {@link Seller} put one of their own archived products back on sale.
         * Only the seller's own archived products are listed, and ownership is enforced again in
         * SQL via {@code WHERE product_id = ? AND seller_id = ? AND is_archived = TRUE}.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param seller  The authenticated {@link Seller}.
         * @param scanner The shared UTF-8 {@link Scanner}.
         * @return {@code true} if the product was restored; {@code false} otherwise.
         */
        public boolean restoreProduct(Seller seller, Scanner scanner) {
            if (seller == null || scanner == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session or input scanner is missing." + ANSI_RESET);
                return false;
            }

            List<Product> archivedProducts = getArchivedProductsBySeller(seller.getUserId());
            printProductsTable(archivedProducts, "MY ARCHIVED PRODUCTS (SELECT ONE TO PUT BACK ON SALE)");
            if (archivedProducts.isEmpty()) {
                return false;
            }

            Integer productId = readWholeNumber(scanner,
                    "Enter Product ID to restore (0 to cancel): ", 0, Integer.MAX_VALUE);
            if (productId == null || productId == 0) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Restore cancelled." + ANSI_RESET);
                return false;
            }

            Product target = null;
            for (Product product : archivedProducts) {
                if (product.getProductId() == productId) {
                    target = product;
                    break;
                }
            }
            if (target == null) {
                System.out.println(ANSI_RED + "[ERROR] No archived product found with ID " + productId
                        + " under your seller account." + ANSI_RESET);
                return false;
            }

            if (!InputHelper.readYesNo(scanner, "Put '" + target.getName() + "' back on sale? (Y/N): ")) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Restore cancelled." + ANSI_RESET);
                return false;
            }

            String restoreSql = "UPDATE products SET is_archived = FALSE "
                    + "WHERE product_id = ? AND seller_id = ? AND is_archived = TRUE";
            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return false;
                }
                try (PreparedStatement ps = conn.prepareStatement(restoreSql)) {
                    ps.setInt(1, productId);
                    ps.setInt(2, seller.getUserId());
                    if (ps.executeUpdate() > 0) {
                        System.out.println(ANSI_GREEN + "[SUCCESS] '" + target.getName() + "' (ID: " + productId
                                + ") is back on sale." + ANSI_RESET);
                        if (target.getStockQuantity() == 0) {
                            System.out.println(ANSI_YELLOW + "[INFO] Its stock is 0. Update the stock quantity "
                                    + "so customers can buy it." + ANSI_RESET);
                        }
                        return true;
                    }
                    System.out.println(ANSI_RED + "[ERROR] Product could not be restored." + ANSI_RESET);
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to restore product: "
                        + e.getMessage() + ANSI_RESET);
            }
            return false;
        }

        /**
         * Displays the sales history of products owned by the logged-in {@link Seller},
         * ordered from newest to oldest order.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param seller The authenticated {@link Seller}.
         */
        public void viewSalesHistory(Seller seller) {
            if (seller == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session is missing." + ANSI_RESET);
                return;
            }

            String sql = "SELECT o.order_id, o.created_at, "
                    + "COALESCE(NULLIF(oi.product_name, ''), p.name, '[Deleted Product]') AS product_name, "
                    + "u.name AS buyer_name, u.surname AS buyer_surname, "
                    + "oi.quantity, oi.unit_price, oi.vat_rate "
                    + "FROM order_items oi "
                    + "INNER JOIN orders o ON oi.order_id = o.order_id "
                    + "INNER JOIN products p ON oi.product_id = p.product_id "
                    + "INNER JOIN users u ON o.customer_id = u.user_id "
                    + "WHERE p.seller_id = ? "
                    + "ORDER BY o.created_at DESC, o.order_id DESC";

            System.out.println();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "=========================================================================================================="
                    + ANSI_RESET);
            System.out.println(ANSI_YELLOW + ANSI_BOLD
                    + "  MY PRODUCT SALES HISTORY (@" + seller.getUsername() + ")" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "=========================================================================================================="
                    + ANSI_RESET);

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return;
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, seller.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        boolean hasRows = false;
                        int totalUnits = 0;
                        double totalRevenueWithVat = 0.0;
                        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);

                        while (rs.next()) {
                            if (!hasRows) {
                                System.out.printf(Locale.ROOT,
                                        ANSI_BOLD + "  %-7s | %-16s | %-24s | %-18s | %4s | %10s | %6s | %11s%n" + ANSI_RESET,
                                        "Order#", "Date", "Product", "Buyer", "Qty", "Unit Price", "VAT %", "Total (VAT)");
                                System.out.println(ANSI_BLUE
                                        + "  --------+------------------+--------------------------+--------------------+------+------------+--------+------------"
                                        + ANSI_RESET);
                                hasRows = true;
                            }

                            int orderId = rs.getInt("order_id");
                            Timestamp createdAt = rs.getTimestamp("created_at");
                            String dateStr = (createdAt == null) ? "-" : dateFormat.format(createdAt);
                            String productName = rs.getString("product_name");
                            String buyerFullName = (rs.getString("buyer_name") + " "
                                    + rs.getString("buyer_surname")).trim();
                            int qty = rs.getInt("quantity");
                            double unitPrice = rs.getDouble("unit_price");
                            double vatRate = rs.getDouble("vat_rate");
                            double lineTotalWithVat = qty * unitPrice * (1.0 + vatRate / 100.0);

                            totalUnits += qty;
                            totalRevenueWithVat += lineTotalWithVat;

                            System.out.printf(Locale.ROOT,
                                    "  %-7d | %-16s | %-24s | %-18s | %4d | %10.2f | %5.1f%% | %11.2f%n",
                                    orderId,
                                    dateStr,
                                    truncate(productName, 24),
                                    truncate(buyerFullName, 18),
                                    qty,
                                    unitPrice,
                                    vatRate,
                                    lineTotalWithVat);
                        }

                        if (!hasRows) {
                            System.out.println(ANSI_YELLOW
                                    + "  You have not made any sales yet." + ANSI_RESET);
                        } else {
                            System.out.println(ANSI_BLUE
                                    + "----------------------------------------------------------------------------------------------------------"
                                    + ANSI_RESET);
                            System.out.printf(Locale.ROOT,
                                    ANSI_GREEN + ANSI_BOLD + "  Total Units Sold: %d   |   Total Gross Revenue (incl. VAT): %.2f%n" + ANSI_RESET,
                                    totalUnits, totalRevenueWithVat);
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load sales history: "
                        + e.getMessage() + ANSI_RESET);
            }

            System.out.println(ANSI_BLUE
                    + "----------------------------------------------------------------------------------------------------------"
                    + ANSI_RESET);
        }

        /**
         * Queries and displays a formatted activity statistics dashboard for the logged-in {@link Seller}.
         * Safely handles sellers with zero listed products or zero completed sales.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param seller The authenticated {@link Seller}.
         */
        public void viewSellerStatistics(Seller seller) {
            if (seller == null) {
                System.out.println(ANSI_RED + "[ERROR] Seller session is missing." + ANSI_RESET);
                return;
            }

            String catalogStatsSql = "SELECT COUNT(*) AS total_products, "
                    + "COALESCE(SUM(stock_quantity), 0) AS total_stock, "
                    + "COALESCE(SUM(CASE WHEN stock_quantity = 0 THEN 1 ELSE 0 END), 0) AS out_of_stock_count, "
                    + "COALESCE(AVG(avg_rating), 0.00) AS avg_product_rating "
                    + "FROM products WHERE seller_id = ? AND is_archived = FALSE";

            String salesStatsSql = "SELECT COALESCE(SUM(oi.quantity), 0) AS total_units_sold, "
                    + "COALESCE(SUM(oi.quantity * oi.unit_price), 0.00) AS net_revenue, "
                    + "COALESCE(SUM(oi.quantity * oi.unit_price * (1 + oi.vat_rate / 100.0)), 0.00) AS gross_revenue "
                    + "FROM order_items oi "
                    + "INNER JOIN products p ON oi.product_id = p.product_id "
                    + "WHERE p.seller_id = ?";

            String bestSellerSql = "SELECT COALESCE(NULLIF(MAX(oi.product_name), ''), p.name, '[Deleted Product]') AS product_name, "
                    + "SUM(oi.quantity) AS units_sold "
                    + "FROM order_items oi "
                    + "INNER JOIN products p ON oi.product_id = p.product_id "
                    + "WHERE p.seller_id = ? "
                    + "GROUP BY p.product_id, p.name "
                    + "ORDER BY units_sold DESC, p.product_id ASC LIMIT 1";

            String topRatedSql = "SELECT name, avg_rating FROM products "
                    + "WHERE seller_id = ? AND is_archived = FALSE "
                    + "ORDER BY avg_rating DESC, product_id ASC LIMIT 1";

            int totalProducts = 0;
            int totalStock = 0;
            int outOfStockCount = 0;
            double avgRating = 0.0;
            int totalUnitsSold = 0;
            double netRevenue = 0.0;
            double grossRevenue = 0.0;
            String bestSellingProduct = "No sales yet";
            String highestRatedProduct = "No products listed";

            try (Connection conn = Database.getConnection()) {
                if (conn == null) {
                    return;
                }

                try (PreparedStatement ps = conn.prepareStatement(catalogStatsSql)) {
                    ps.setInt(1, seller.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            totalProducts = rs.getInt("total_products");
                            totalStock = rs.getInt("total_stock");
                            outOfStockCount = rs.getInt("out_of_stock_count");
                            avgRating = rs.getDouble("avg_product_rating");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(salesStatsSql)) {
                    ps.setInt(1, seller.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            totalUnitsSold = rs.getInt("total_units_sold");
                            netRevenue = rs.getDouble("net_revenue");
                            grossRevenue = rs.getDouble("gross_revenue");
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(bestSellerSql)) {
                    ps.setInt(1, seller.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            bestSellingProduct = rs.getString("product_name")
                                    + " (" + rs.getInt("units_sold") + " units)";
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(topRatedSql)) {
                    ps.setInt(1, seller.getUserId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            highestRatedProduct = String.format(Locale.ROOT,
                                    "%s (%.2f / 5.00)", rs.getString("name"), rs.getDouble("avg_rating"));
                        }
                    }
                }
            } catch (SQLException e) {
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to calculate seller statistics: "
                        + e.getMessage() + ANSI_RESET);
                return;
            }

            System.out.println();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_YELLOW + ANSI_BOLD
                    + "  SELLER ACTIVITY STATISTICS — " + seller.getFullName()
                    + " (@" + seller.getUsername() + ")" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%d%s%n",
                    "Active Listed Products", ANSI_CYAN, totalProducts, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%d%s%n",
                    "Total Units in Stock", ANSI_CYAN, totalStock, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%d%s%n",
                    "Out-of-Stock Products", (outOfStockCount > 0 ? ANSI_RED : ANSI_GREEN), outOfStockCount, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%.2f / 5.00%s%n",
                    "Average Product Rating", ANSI_YELLOW, avgRating, ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "  --------------------------------------------------------------" + ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%d%s%n",
                    "Total Units Sold", ANSI_GREEN, totalUnitsSold, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%.2f%s%n",
                    "Net Revenue (excl. VAT)", ANSI_GREEN, netRevenue, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%.2f%s%n",
                    "Gross Revenue (incl. VAT)", ANSI_GREEN + ANSI_BOLD, grossRevenue, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%s%s%n",
                    "Best-Selling Product", ANSI_WHITE, bestSellingProduct, ANSI_RESET);
            System.out.printf(Locale.ROOT, "  %-32s : %s%s%s%n",
                    "Highest-Rated Product", ANSI_WHITE, highestRatedProduct, ANSI_RESET);
                                int inStockProducts = Math.max(0, totalProducts - outOfStockCount);
            double stockHealthRatio = (totalProducts == 0) ? 0.0 : (inStockProducts / (double) totalProducts);
            double ratingRatio = Math.max(0.0, Math.min(1.0, avgRating / 5.0));
            ConsoleUI.playBarChart(
                    "SELLER PERFORMANCE SNAPSHOT",
                    new String[]{"In-Stock Catalog", "Rating Score"},
                    new double[]{stockHealthRatio, ratingRatio},
                    new String[]{
                            inStockProducts + "/" + totalProducts + " active",
                            String.format(Locale.ROOT, "%.2f / 5.00", avgRating)
                    },
                    new int[]{46, 220});
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
        }

        /**
         * Handles the interactive product sorting prompt and prints the sorted catalog.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
         *
         * @param scanner     The shared UTF-8 {@link Scanner}.
         * @param currentUser The logged-in {@link User} (or {@code null} for view-only mode).
         * @param cartService The {@link CartAndOrderService} used to add items (or {@code null}).
         */
    private void handleSortMenu(Scanner scanner, User currentUser, CartAndOrderService cartService) {
        System.out.println();
        System.out.println(ANSI_CYAN + ANSI_BOLD + "--- Sort Products ---" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  1. Price" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  2. Average Rating" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  3. Product Name" + ANSI_RESET);
        System.out.println(ANSI_RED + "  0. Cancel" + ANSI_RESET);

        Integer fieldChoice = readWholeNumber(scanner, "Sort by field (0-3): ", 0, 3);
        if (fieldChoice == null || fieldChoice == 0) {
            return;
        }

        System.out.println(ANSI_WHITE + "  1. Ascending (A-Z / Low to High)" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  2. Descending (Z-A / High to Low)" + ANSI_RESET);
        Integer directionChoice = readWholeNumber(scanner, "Sort order (1-2): ", 1, 2);
        if (directionChoice == null) {
            return;
        }

        String fieldLabel = (fieldChoice == 1) ? "PRICE" : (fieldChoice == 2) ? "RATING" : "NAME";
        String dirLabel = (directionChoice == 2) ? "DESC" : "ASC";

        List<Product> sortedProducts = getSortedProducts(fieldChoice, directionChoice);
        printProductsTable(sortedProducts, "SORTED BY " + fieldLabel + " (" + dirLabel + ")");
        promptQuickAddToCart(sortedProducts, currentUser, cartService, scanner);
    }

    /**
     * Prompts the user to add one or more products directly to their cart right beneath
     * a catalog table, or type {@code 0} to return to the catalog menu.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param displayedProducts The products currently shown in the table.
     * @param currentUser       The logged-in {@link User}.
     * @param cartService       The {@link CartAndOrderService} used to add products.
     * @param scanner           The shared UTF-8 {@link Scanner}.
     */
    private void promptQuickAddToCart(List<Product> displayedProducts,
                                      User currentUser,
                                      CartAndOrderService cartService,
                                      Scanner scanner) {
        if (currentUser == null || cartService == null
                || displayedProducts == null || displayedProducts.isEmpty()) {
            InputHelper.pressEnterToContinue(scanner);
            return;
        }

        while (true) {
            Integer productId = readWholeNumber(scanner,
                    "Enter Product ID to add to cart (0 to go back): ", 0, Integer.MAX_VALUE);
            if (productId == null || productId == 0) {
                return;
            }
            cartService.addProductById(currentUser, scanner, productId);
        }
    }

        /**
         * Prompts the user to select one of the three valid product categories.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param scanner     The shared UTF-8 {@link Scanner}.
         * @param allowCancel If {@code true}, displays {@code 0. Cancel} and may return {@code null}.
         * @return Selected database category enum string, or {@code null} if cancelled.
         */
        private String promptCategory(Scanner scanner, boolean allowCancel) {
            System.out.println(ANSI_CYAN + "Select Category:" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  1. Home and Furniture" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  2. Stationery and Office" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  3. Electronics" + ANSI_RESET);
            if (allowCancel) {
                System.out.println(ANSI_RED + "  0. Cancel" + ANSI_RESET);
            }

            int min = allowCancel ? 0 : 1;
            Integer choice = readWholeNumber(scanner, "Category (" + min + "-3): ", min, 3);
            if (choice == null) {
                return null;
            }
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
         * Prompts the user to select a product condition ({@code NEW} or {@code SECOND_HAND}).
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param scanner     The shared UTF-8 {@link Scanner}.
         * @param allowCancel If {@code true}, displays {@code 0. Cancel} and may return {@code null}.
         * @return Selected database condition enum string, or {@code null} if cancelled.
         */
        private String promptCondition(Scanner scanner, boolean allowCancel) {
            System.out.println(ANSI_CYAN + "Select Condition:" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  1. New" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  2. Second-Hand" + ANSI_RESET);
            if (allowCancel) {
                System.out.println(ANSI_RED + "  0. Cancel" + ANSI_RESET);
            }

            int min = allowCancel ? 0 : 1;
            Integer choice = readWholeNumber(scanner, "Condition (" + min + "-2): ", min, 2);
            if (choice == null) {
                return null;
            }
            switch (choice) {
                case 1:
                    return Product.CONDITION_NEW;
                case 2:
                    return Product.CONDITION_SECOND_HAND;
                default:
                    return null;
            }
        }

        /**
         * Builds a parameterized {@code UPDATE} statement for the selected product field,
         * restricting the update strictly to {@code WHERE product_id = ? AND seller_id = ?}.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu, İsmet Hancıoğlu</p>
         *
         * @param conn        An open database connection.
         * @param fieldChoice Selected update field menu number (1-5).
         * @param target      The product being updated; its current values are shown in the prompts.
         * @param sellerId    Authenticated seller's user ID.
         * @param scanner     The shared UTF-8 {@link Scanner}.
         * @return Prepared {@link PreparedStatement} ready for execution, or {@code null} if cancelled/invalid.
         * @throws SQLException If preparing the statement fails.
         */
        private PreparedStatement buildUpdateStatement(Connection conn, int fieldChoice,
                                                    Product target, int sellerId,
                                                    Scanner scanner) throws SQLException {
            int productId = target.getProductId();
            PreparedStatement ps;
            switch (fieldChoice) {
                case 1: {
                    String newName = InputHelper.readNonEmptyString(scanner,
                            "New Product Name (current: " + describeProductField(target, 1)
                                    + ", max 150 chars, 0 to cancel): ");
                    if (newName.isEmpty() || "0".equals(newName)) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled. Name was not changed." + ANSI_RESET);
                        return null;
                    }
                    if (newName.length() > MAX_PRODUCT_NAME_LENGTH) {
                        System.out.println(ANSI_RED + "[ERROR] Product name cannot exceed "
                                + MAX_PRODUCT_NAME_LENGTH + " characters." + ANSI_RESET);
                        return null;
                    }
                    ps = conn.prepareStatement("UPDATE products SET name = ? WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE");
                    ps.setString(1, newName);
                    break;
                }
                case 2: {
                    System.out.println(ANSI_YELLOW + "Current category: " + describeProductField(target, 2) + ANSI_RESET);
                    String newCategory = promptCategory(scanner, true);
                    if (newCategory == null) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled." + ANSI_RESET);
                        return null;
                    }
                    ps = conn.prepareStatement(
                        "UPDATE products SET category = ?, vat_rate = ? WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE");
                    ps.setString(1, newCategory);
                    ps.setDouble(2, vatRateForCategory(newCategory));
                    ps.setInt(3, productId);
                    ps.setInt(4, sellerId);
                    return ps;
                }
                case 3: {
                    Double newPrice = readProductPrice(scanner, String.format(Locale.ROOT,
                            "New Unit Price excluding VAT (current: $%.2f, 0 to cancel): ", target.getPrice()));
                    if (newPrice == null) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled. Price was not changed." + ANSI_RESET);
                        return null;
                    }
                    ps = conn.prepareStatement("UPDATE products SET price = ? WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE");
                    ps.setDouble(1, newPrice);
                    break;
                }
                case 4: {
                    System.out.println(ANSI_YELLOW + "Current condition: " + describeProductField(target, 4) + ANSI_RESET);
                    String newCondition = promptCondition(scanner, true);
                    if (newCondition == null) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled." + ANSI_RESET);
                        return null;
                    }
                    ps = conn.prepareStatement("UPDATE products SET condition_type = ? WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE");
                    ps.setString(1, newCondition);
                    break;
                }
                case 5: {
                    Integer newStock = readWholeNumber(scanner,
                            "New Stock Quantity (current: " + target.getStockQuantity() + ", >= 0): ",
                            0, Integer.MAX_VALUE);
                    if (newStock == null) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Update cancelled. Stock was not changed." + ANSI_RESET);
                        return null;
                    }
                    ps = conn.prepareStatement("UPDATE products SET stock_quantity = ? WHERE product_id = ? AND seller_id = ? AND is_archived = FALSE");
                    ps.setInt(1, newStock);
                    break;
                }
                default:
                    return null;
            }

            ps.setInt(2, productId);
            ps.setInt(3, sellerId);
            return ps;
        }

        /**
         * Returns the current value of one editable product field as display text, so the seller
         * can see what is being changed.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param product     The product to describe.
         * @param fieldChoice Update menu number: 1 = name, 2 = category, 3 = price, 4 = condition, 5 = stock.
         * @return The field value formatted for display.
         */
        private String describeProductField(Product product, int fieldChoice) {
            switch (fieldChoice) {
                case 1:
                    return "'" + product.getName() + "'";
                case 2:
                    return String.format(Locale.ROOT, "%s, VAT %.0f%%",
                            product.getCategoryDisplayName(), product.getVatRate());
                case 3:
                    return String.format(Locale.ROOT, "$%.2f excl. VAT", product.getPrice());
                case 4:
                    return product.getConditionDisplayName();
                case 5:
                    return product.getStockQuantity() + " in stock";
                default:
                    return "-";
            }
        }

        /**
         * Fetches a product only if it is owned by the specified seller.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param conn      An open database connection.
         * @param productId Target product ID.
         * @param sellerId  Authenticated seller's user ID.
         * @return Matching {@link Product}, or {@code null} if not found or owned by another seller.
         * @throws SQLException If the database query fails.
         */
        private Product getProductByIdForSeller(Connection conn, int productId, int sellerId) throws SQLException {
            String sql = BASE_PRODUCT_SELECT + "WHERE p.is_archived = FALSE AND p.product_id = ? AND p.seller_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, productId);
                ps.setInt(2, sellerId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? mapResultSetToProduct(rs) : null;
                }
            }
        }

        /**
         * Maps the current {@link ResultSet} row to a {@link Product} instance.
         *
         * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
         *
         * @param rs Positioned {@link ResultSet} containing product and seller columns.
         * @return Populated {@link Product} object.
         * @throws SQLException If reading any column fails.
         */
            private Product mapResultSetToProduct(ResultSet rs) throws SQLException {
            Product product = new Product(
                    rs.getInt("product_id"),
                    rs.getInt("seller_id"),
                    rs.getString("name"),
                    rs.getString("category"),
                    rs.getDouble("price"),
                    rs.getString("condition_type"),
                    rs.getDouble("vat_rate"),
                    rs.getInt("stock_quantity"),
                    rs.getDouble("avg_rating"),
                    rs.getString("seller_username")
            );
            product.setArchived(rs.getBoolean("is_archived"));
            return product;
        }

        /**
         * Truncates a string to fit fixed-width console table columns cleanly.
         *
         * <p>Author: Emir Gündoğdu</p>
         *
         * @param text   Input string.
         * @param maxLen Maximum allowed display length.
         * @return Trimmed or ellipsis-truncated string.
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
