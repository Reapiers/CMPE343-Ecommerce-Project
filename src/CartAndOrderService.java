import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * Service class managing shopping carts, Cash on Delivery (COD) checkout with
 * JDBC transaction safety, polymorphic discount coupons, the Wheel of Fortune
 * coupon game, customer purchase history, and purchased-product ratings.
 * <p>
 * Accepts {@link User} across all public operations so {@link Customer}, {@link Seller},
 * and {@link Admin} accounts (all of which inherit Customer shopping privileges)
 * can shop seamlessly. All SQL queries use {@link PreparedStatement}, and all
 * user prompts go through {@link InputHelper}.
 * </p>
 *
 * @author İsmet Hancıoğlu
 * @author Efe Deniz Işıkören
 * @author Berkay Kutlu
 */
public class CartAndOrderService {

       /** Shipping fee rate (10%) applied below the free-shipping threshold. */
    public static final double SHIPPING_FEE_RATE = 0.10;

    /** VAT-inclusive merchandise subtotal required to qualify for free shipping. */
    public static final double FREE_SHIPPING_THRESHOLD = 1000.00;

    /**
     * Calculates shipping fee: FREE for orders {@code >= $1000.00}, otherwise 10% of the cart subtotal.
     *
     * <p>Author: Berkay Kutlu</p>
     *
     * @param vatInclusiveSubtotal VAT-inclusive merchandise subtotal.
     * @return Computed shipping fee rounded to 2 decimal places.
     */
    private static double calculateShippingFee(double vatInclusiveSubtotal) {
        if (vatInclusiveSubtotal >= FREE_SHIPPING_THRESHOLD) {
            return 0.0;
        }
        return Math.round(vatInclusiveSubtotal * SHIPPING_FEE_RATE * 100.0) / 100.0;
    }   

    /**
     * Largest amount the {@code DECIMAL(15, 2)} money columns of the {@code orders} table can store.
     * Update this value together with {@code schema.sql} if those columns are ever changed.
     */
    public static final double MAX_ORDER_AMOUNT = 9999999999999.99;

    /** Checkout result code: prices changed after confirmation, so no order was created. */
    private static final int CHECKOUT_PRICE_CHANGED = -2;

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

    /** ANSI escape code for purple terminal text. */
    private static final String ANSI_PURPLE = "\u001B[35m";

    /** ANSI escape code for white terminal text. */
    private static final String ANSI_WHITE = "\u001B[37m";

    /** Percentage coupon rewards offered by the Wheel of Fortune. */
    private static final double[] WHEEL_PERCENT_REWARDS = {5.0, 10.0, 15.0, 20.0};

    /** Fixed-amount coupon rewards offered by the Wheel of Fortune. */
    private static final double[] WHEEL_FIXED_REWARDS = {25.0, 50.0, 75.0, 100.0};

    /** Character set used to generate unique coupon codes. */
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /** How many different random codes are tried if a generated coupon code is already taken. */
    private static final int MAX_COUPON_CODE_ATTEMPTS = 5;

    /** MySQL error code for a duplicate value in a {@code UNIQUE} column. */
    private static final int MYSQL_DUPLICATE_ENTRY_ERROR = 1062;

    /** Per-user in-memory shopping carts mapping {@code userId -> (productId -> quantity)}. */
    private final Map<Integer, Map<Integer, Integer>> userCarts = new HashMap<>();

    /** Sort order each user last chose for the product table, mapping {@code userId -> sort order}. */
    private final Map<Integer, ShopSortOrder> userSortOrders = new HashMap<>();

    /** Cryptographically strong random generator for Wheel of Fortune rewards and coupon codes. */
    private final SecureRandom random = new SecureRandom();

    /**
     * Internal representation of a resolved cart item with live database pricing and stock.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
        private static final class CartLineItem {
        /** Product ID. */
        private final int productId;
        /** Product name. */
        private final String productName;
        /** Unit price excluding VAT. */
        private final double unitPrice;
        /** VAT percentage. */
        private final double vatRate;
        /** Current available stock in the database. */
        private final int stockQuantity;
        /** Quantity currently in the user's cart. */
        private final int quantity;
        /** Whether the product is currently archived. */
        private final boolean archived;

        /**
         * Creates a resolved cart line item.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param productId     Product ID.
         * @param productName   Product name.
         * @param unitPrice     Unit price excluding VAT.
         * @param vatRate       VAT percentage.
         * @param stockQuantity Current stock in database.
         * @param quantity      Quantity in user's cart.
         * @param archived      Whether the product is currently archived.
         */
        private CartLineItem(int productId, String productName, double unitPrice,
                             double vatRate, int stockQuantity, int quantity, boolean archived) {
            this.productId = productId;
            this.productName = productName;
            this.unitPrice = unitPrice;
            this.vatRate = vatRate;
            this.stockQuantity = stockQuantity;
            this.quantity = quantity;
            this.archived = archived;
        }

        /**
         * Computes the net line amount excluding VAT.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @return Net amount ({@code unitPrice * quantity}).
         */
        private double getLineNet() {
            return unitPrice * quantity;
        }

        /**
         * Computes the VAT amount for this cart line.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @return VAT amount for the line item.
         */
        private double getLineVat() {
            return getLineNet() * (vatRate / 100.0);
        }

        /**
         * Computes the VAT-inclusive total for this cart line.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @return Total line amount including VAT.
         */
        private double getLineTotal() {
            return getLineNet() + getLineVat();
        }
    }

    /**
     * Internal summary of calculated cart totals.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static final class CartSummary {
        /** Resolved cart line items. */
        private final List<CartLineItem> items;
        /** Total merchandise subtotal excluding VAT. */
        private final double itemsNet;
        /** Total VAT amount across all cart items. */
        private final double totalVat;
        /** Subtotal including VAT ({@code itemsNet + totalVat}). */
        private final double vatInclusiveSubtotal;
        /** Computed shipping fee for this cart. */
        private final double shippingFee;

        /**
         * Creates a cart summary snapshot.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param items       Resolved cart items.
         * @param itemsNet    Total price excluding VAT.
         * @param totalVat    Total VAT amount.
         * @param shippingFee Computed shipping fee.
         */
        private CartSummary(List<CartLineItem> items, double itemsNet,
                            double totalVat, double shippingFee) {
            this.items = items;
            this.itemsNet = itemsNet;
            this.totalVat = totalVat;
            this.vatInclusiveSubtotal = itemsNet + totalVat;
            this.shippingFee = shippingFee;
        }
    }

    /**
     * Internal record representing a distinct purchased product eligible for rating.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static final class PurchasedProductOption {
        /** Purchased product ID. */
        private final int productId;
        /** Product display name at purchase time or current catalog name. */
        private final String productName;
        /** Product's current overall average rating. */
        private final double avgRating;
        /** Existing score given by this user ({@code 0} if not yet rated). */
        private final int userRating;

        /**
         * Creates a purchased product rating option.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param productId   Product ID.
         * @param productName Product name.
         * @param avgRating   Current overall average rating.
         * @param userRating  Existing rating given by this user (0 if not yet rated).
         */
        private PurchasedProductOption(int productId, String productName,
                                       double avgRating, int userRating) {
            this.productId = productId;
            this.productName = productName;
            this.avgRating = avgRating;
            this.userRating = userRating;
        }
    }

    /**
     * Sort orders the user can choose for the "Add Product to Cart" product table. Each value
     * holds the text shown to the user and the fixed SQL {@code ORDER BY} clause it uses, so the
     * user's choice is never written into the SQL query directly. Prices are compared including
     * VAT, because that is the price shown in the table.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private enum ShopSortOrder {
        /** In-stock products first, then by category and name (the original order). */
        DEFAULT('D', "Default", "In stock first, then by category", "(stock_quantity = 0) ASC, category ASC, name ASC"),
        /** Cheapest product first. */
        PRICE_LOW_TO_HIGH('L', "Price low-high", "Price: Low to High", "price * (1 + vat_rate / 100) ASC, name ASC"),
        /** Most expensive product first. */
        PRICE_HIGH_TO_LOW('H', "Price high-low", "Price: High to Low", "price * (1 + vat_rate / 100) DESC, name ASC"),
        /** Alphabetical order. */
        NAME_A_TO_Z('A', "Name A-Z", "Name: A to Z", "name ASC"),
        /** Reverse alphabetical order. */
        NAME_Z_TO_A('Z', "Name Z-A", "Name: Z to A", "name DESC"),
        /** Best rated product first. */
        RATING_HIGH_TO_LOW('R', "Best rated", "Rating: High to Low", "avg_rating DESC, name ASC");

        /** Letter the user types below the product table to switch to this order. */
        private final char key;
        /** Short text shown next to the letter below the product table. */
        private final String shortLabel;
        /** Text shown to the user. */
        private final String label;
        /** SQL used after {@code ORDER BY}. */
        private final String orderByClause;

        /**
         * Creates a sort order.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param key           Letter the user types below the product table to choose this order.
         * @param shortLabel    Short text shown next to the letter below the product table.
         * @param label         Text shown to the user.
         * @param orderByClause SQL used after {@code ORDER BY}.
         */
        ShopSortOrder(char key, String shortLabel, String label, String orderByClause) {
            this.key = key;
            this.shortLabel = shortLabel;
            this.label = label;
            this.orderByClause = orderByClause;
        }

        /**
         * Finds the sort order whose letter matches the user's input (case-insensitive).
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param input Text typed by the user.
         * @return The matching {@link ShopSortOrder}, or {@code null} if the input is not a sort letter.
         */
        private static ShopSortOrder fromKey(String input) {
            if (input == null || input.length() != 1) {
                return null;
            }
            char typed = Character.toUpperCase(input.charAt(0));
            for (ShopSortOrder order : values()) {
                if (order.key == typed) {
                    return order;
                }
            }
            return null;
        }
    }

    /**
     * Internal read-only view of a product shown in the "Add Product to Cart" selection table.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    private static final class ShopProduct {
        /** Product ID. */
        private final int productId;
        /** Product name. */
        private final String productName;
        /** Category enum value from the database. */
        private final String category;
        /** Condition enum value ({@code NEW} or {@code SECOND_HAND}). */
        private final String conditionType;
        /** Unit price excluding VAT. */
        private final double unitPrice;
        /** VAT percentage. */
        private final double vatRate;
        /** Current stock in the database. */
        private final int stockQuantity;
        /** Current average rating (0 if not rated yet). */
        private final double avgRating;

        /**
         * Creates a product row for the selection table.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @param productId     Product ID.
         * @param productName   Product name.
         * @param category      Category enum value.
         * @param conditionType Condition enum value.
         * @param unitPrice     Unit price excluding VAT.
         * @param vatRate       VAT percentage.
         * @param stockQuantity Current stock.
         * @param avgRating     Current average rating.
         */
        private ShopProduct(int productId, String productName, String category, String conditionType,
                            double unitPrice, double vatRate, int stockQuantity, double avgRating) {
            this.productId = productId;
            this.productName = productName;
            this.category = category;
            this.conditionType = conditionType;
            this.unitPrice = unitPrice;
            this.vatRate = vatRate;
            this.stockQuantity = stockQuantity;
            this.avgRating = avgRating;
        }

        /**
         * Returns the unit price including VAT.
         *
         * <p>Author: İsmet Hancıoğlu</p>
         *
         * @return Unit price multiplied by {@code (1 + VAT / 100)}.
         */
        private double getPriceWithVat() {
            return unitPrice * (1.0 + vatRate / 100.0);
        }
    }

    /**
     * Constructs a new {@code CartAndOrderService} instance.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     */
    public CartAndOrderService() {
        // Default constructor
    }

    /**
     * Runs the interactive Shopping Cart management submenu for the given {@link User}.
     * Supports viewing the cart, adding products (with live stock validation), removing
     * or decreasing item quantities, clearing the cart, and proceeding directly to checkout.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param user    The logged-in {@link User} ({@link Customer}, {@link Seller}, or {@link Admin}).
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    public void manageCartMenu(User user, Scanner scanner) {
        if (user == null || scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] User session or input scanner is unavailable." + ANSI_RESET);
            return;
        }

        boolean inCart = true;
        while (inCart) {
            ConsoleUI.clearScreen();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_CYAN + ANSI_BOLD
                    + "                    SHOPPING CART MENU" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  1. View Shopping Cart" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  2. Add Product to Cart (browse / search)" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  3. Remove Product / Decrease Quantity" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  4. Clear Shopping Cart" + ANSI_RESET);
            System.out.println(ANSI_GREEN + "  5. Proceed to Checkout (Cash on Delivery)" + ANSI_RESET);
            System.out.println(ANSI_RED + "  0. Back to Previous Menu" + ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "----------------------------------------------------------------" + ANSI_RESET);

            int choice = InputHelper.readInt(scanner, "Select an option (0-5): ", 0, 5);
            ConsoleUI.clearScreen();
            switch (choice) {
                case 0:
                    inCart = false;
                    break;
                case 1:
                    viewCart(user);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 2:
                    if (addProductToCart(user, scanner)) {
                        ConsoleUI.clearScreen();
                        viewCart(user);
                        InputHelper.pressEnterToContinue(scanner);
                    }
                    break;
                case 3:
                    removeFromCart(user, scanner);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 4:
                    clearCartWithConfirmation(user, scanner);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 5:
                    checkout(user, scanner);
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                default:
                    System.out.println(ANSI_YELLOW + "[WARNING] Invalid option." + ANSI_RESET);
                    break;
            }
        }
    }

    /**
     * Completes a Cash on Delivery (COD) checkout for the user's current shopping cart
     * inside an atomic JDBC transaction.
     * <p>
     * Allows optionally applying one unused {@link Coupon}, re-verifies live stock via
     * {@code SELECT ... FOR UPDATE}, records {@code orders} and {@code order_items},
     * decrements product stock, marks the applied coupon as used, clears the cart,
     * prints an official COD receipt marked Delivered, awards 1 Wheel of Fortune spin,
     * and offers to spin immediately.
     * </p>
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param user    The logged-in {@link User} checking out.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return {@code true} if the order was completed successfully; {@code false} otherwise.
     */
    public boolean checkout(User user, Scanner scanner) {
        if (user == null || scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] User session or input scanner is unavailable." + ANSI_RESET);
            return false;
        }

        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        if (cart.isEmpty()) {
            System.out.println(ANSI_YELLOW + "[INFO] Your shopping cart is empty. Add products before checking out."
                    + ANSI_RESET);
            return false;
        }

        CartSummary summary = loadCartSummary(user);
        if (summary == null || summary.items.isEmpty()) {
            System.out.println(ANSI_YELLOW + "[INFO] No purchasable items remain in your shopping cart."
                    + ANSI_RESET);
            return false;
        }

        summary = adjustCartToAvailableStock(user, scanner, summary);
        if (summary == null) {
            return false;
        }

        displayCartSummaryTable(summary, "CHECKOUT SUMMARY");

        Coupon selectedCoupon = chooseCouponForCheckout(user, scanner, summary.vatInclusiveSubtotal);
        double couponDiscount = (selectedCoupon == null)
                ? 0.0
                : selectedCoupon.calculateDiscount(summary.vatInclusiveSubtotal);
        double rawTotal = summary.itemsNet + summary.totalVat + summary.shippingFee - couponDiscount;
        double finalTotal = Math.max(0.0, rawTotal);

        if (!isWithinOrderAmountLimit(finalTotal, couponDiscount)) {
            printOrderAmountLimitExceeded(finalTotal);
            return false;
        }

        if (selectedCoupon != null && couponDiscount > 0.0) {
          double beforeCouponTotal = summary.vatInclusiveSubtotal + summary.shippingFee;
          ConsoleUI.playCouponDiscount(selectedCoupon.getCode(), beforeCouponTotal, finalTotal, couponDiscount);
        }

        System.out.println();
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD + "  FINAL ORDER BREAKDOWN" + ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
        System.out.printf(Locale.ROOT, "  %-30s : $%.2f%n", "Items Subtotal (excl. VAT)", summary.itemsNet);
        System.out.printf(Locale.ROOT, "  %-30s : $%.2f%n", "Total VAT", summary.totalVat);
        System.out.printf(Locale.ROOT, "  %-30s : %s%n", "Shipping Fee",
                summary.shippingFee == 0.0
                        ? (ANSI_GREEN + "FREE" + ANSI_RESET)
                        : String.format(Locale.ROOT, "$%.2f", summary.shippingFee));
        if (selectedCoupon != null) {
            System.out.printf(Locale.ROOT, "  %-30s : %s-$%.2f (%s - %s)%s%n",
                    "Coupon Discount", ANSI_GREEN, couponDiscount,
                    selectedCoupon.getCode(), selectedCoupon.getDescription(), ANSI_RESET);
        } else {
            System.out.printf(Locale.ROOT, "  %-30s : $0.00%n", "Coupon Discount");
        }
        System.out.println(ANSI_BLUE
                + "  --------------------------------------------------------------" + ANSI_RESET);
        System.out.printf(Locale.ROOT, "  %-30s : %s$%.2f%s%n",
                "Total Payable", ANSI_GREEN + ANSI_BOLD, finalTotal, ANSI_RESET);
        System.out.printf(Locale.ROOT, "  %-30s : %sCash on Delivery (COD)%s%n",
                "Payment Method", ANSI_YELLOW + ANSI_BOLD, ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "================================================================" + ANSI_RESET);

        if (!InputHelper.readYesNo(scanner, "Confirm and place this Cash on Delivery order? (Y/N): ")) {
            System.out.println(ANSI_YELLOW + "[CANCELLED] Checkout cancelled. Your cart items were kept."
                    + ANSI_RESET);
            return false;
        }

        int createdOrderId = executeCheckoutTransaction(user, cart, selectedCoupon, finalTotal);
        while (createdOrderId == CHECKOUT_PRICE_CHANGED) {
            summary = loadCartSummary(user);
            if (summary == null || summary.items.isEmpty()) {
                System.out.println(ANSI_YELLOW + "[INFO] No purchasable items remain in your shopping cart."
                        + ANSI_RESET);
                return false;
            }

            summary = adjustCartToAvailableStock(user, scanner, summary);
            if (summary == null) {
                return false;
            }
            couponDiscount = (selectedCoupon == null)
                    ? 0.0
                    : selectedCoupon.calculateDiscount(summary.vatInclusiveSubtotal);
            finalTotal = Math.max(0.0,
                    summary.itemsNet + summary.totalVat + summary.shippingFee - couponDiscount);

            displayCartSummaryTable(summary, "UPDATED CHECKOUT SUMMARY (PRICES CHANGED)");
            if (!isWithinOrderAmountLimit(finalTotal, couponDiscount)) {
                printOrderAmountLimitExceeded(finalTotal);
                return false;
            }
            System.out.printf(Locale.ROOT, "  %-30s : %s$%.2f%s%n",
                    "New Total Payable", ANSI_GREEN + ANSI_BOLD, finalTotal, ANSI_RESET);
            if (!InputHelper.readYesNo(scanner, "Confirm and place the order with the NEW total? (Y/N): ")) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Checkout cancelled. Your cart items were kept."
                        + ANSI_RESET);
                return false;
            }
            createdOrderId = executeCheckoutTransaction(user, cart, selectedCoupon, finalTotal);
        }
        if (createdOrderId <= 0) {
            return false;
        }

        cart.clear();
        int previousXp = user.getLoyaltyXp();
        user.addOrderXp();
        printOrderReceipt(createdOrderId, user, summary, selectedCoupon, couponDiscount, finalTotal);
        ConsoleUI.playOrderCelebration();
        ConsoleUI.playXpProgress(previousXp, user.getLoyaltyXp());

        // The new order is already saved, so the database count includes the spin it earned.
        int updatedSpins = getAvailableSpins(user.getUserId());

        System.out.println(ANSI_PURPLE + ANSI_BOLD
                + "  [REWARD] You earned 1 Coupon Wheel of Fortune spin! (Available spins: "
                + updatedSpins + ")" + ANSI_RESET);
        if (InputHelper.readYesNo(scanner, "Would you like to spin the Wheel of Fortune now? (Y/N): ")) {
            spinWheelOfFortune(user);
        } else {
            System.out.println(ANSI_CYAN
                    + "  Your spin has been saved. You can use it anytime in 'My Coupons / Win a Coupon'."
                    + ANSI_RESET);
        }
        return true;
    }

    /**
     * Displays the user's remaining Wheel of Fortune spin rights and coupon list,
     * and allows spinning the Wheel of Fortune if at least one spin right is available.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    public void winCouponMenu(User user, Scanner scanner) {
        if (user == null || scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] User session or input scanner is unavailable." + ANSI_RESET);
            return;
        }

        while (true) {
            int spins = getAvailableSpins(user.getUserId());
            List<Coupon> allCoupons = getUserCoupons(user.getUserId(), false);

            ConsoleUI.clearScreen();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_PURPLE + ANSI_BOLD
                    + "           MY COUPONS & WHEEL OF FORTUNE" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_CYAN + "  Available Wheel Spins : " + ANSI_BOLD + spins + ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "  --------------------------------------------------------------" + ANSI_RESET);

            if (allCoupons.isEmpty()) {
                System.out.println(ANSI_YELLOW
                        + "  You do not have any coupons yet." + ANSI_RESET);
            } else {
                System.out.printf(Locale.ROOT,
                        ANSI_BOLD + "  %-14s | %-10s | %-16s | %-10s%n" + ANSI_RESET,
                        "Coupon Code", "Type", "Benefit", "Status");
                System.out.println(ANSI_BLUE
                        + "  ---------------+------------+------------------+-----------" + ANSI_RESET);
                for (Coupon coupon : allCoupons) {
                    String statusLabel = coupon.isUsed()
                            ? (ANSI_RED + "Used" + ANSI_RESET)
                            : (ANSI_GREEN + "Available" + ANSI_RESET);
                    System.out.printf(Locale.ROOT,
                            "  %-14s | %-10s | %-16s | %s%n",
                            coupon.getCode(),
                            coupon.getDiscountType(),
                            coupon.getDescription(),
                            statusLabel);
                }
            }
            System.out.println(ANSI_BLUE
                    + "================================================================" + ANSI_RESET);

            if (spins <= 0) {
                System.out.println(ANSI_YELLOW
                        + "  Complete a purchase at Checkout to earn 1 Wheel of Fortune spin!" + ANSI_RESET);
                return;
            }

            if (!InputHelper.readYesNo(scanner, "You have " + spins
                    + " spin(s) available! Spin the Wheel of Fortune now? (Y/N): ")) {
                return;
            }

            spinWheelOfFortune(user);
            // Let the user read the prize before the coupon page is redrawn on a clean screen.
            InputHelper.pressEnterToContinue(scanner);
        }
    }

    /**
     * Displays the logged-in user's complete purchase history ordered from newest
     * to oldest order, including itemized line details, shipping fees, coupon discounts,
     * and total amounts paid, followed by a short summary of all orders.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Berkay Kutlu</p>
     *
     * @param user The logged-in {@link User}.
     */
    public void viewPurchaseHistory(User user) {
        if (user == null) {
            System.out.println(ANSI_RED + "[ERROR] User session is unavailable." + ANSI_RESET);
            return;
        }

        String ordersSql = "SELECT o.order_id, o.total_amount, o.shipping_fee, o.discount_amount, "
                + "o.created_at, c.code AS coupon_code "
                + "FROM orders o "
                + "LEFT JOIN coupons c ON o.coupon_id = c.coupon_id "
                + "WHERE o.customer_id = ? "
                + "ORDER BY o.created_at DESC, o.order_id DESC";

        String itemsSql = "SELECT oi.product_id, "
                + "COALESCE(NULLIF(oi.product_name, ''), p.name, '[Deleted Product]') AS product_name, "
                + "oi.quantity, oi.unit_price, oi.vat_rate "
                + "FROM order_items oi "
                + "LEFT JOIN products p ON oi.product_id = p.product_id "
                + "WHERE oi.order_id = ? "
                + "ORDER BY oi.item_id ASC";

        System.out.println();
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "======================================================================================="
                + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD
                + "  MY PURCHASE HISTORY — " + user.getFullName() + " (@" + user.getUsername() + ")"
                + ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "======================================================================================="
                + ANSI_RESET);

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return;
            }

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
            boolean hasOrders = false;
            int orderCount = 0;
            double totalSpent = 0.0;
            double totalSaved = 0.0;
            int itemsBought = 0;

            try (PreparedStatement ordersPs = conn.prepareStatement(ordersSql)) {
                ordersPs.setInt(1, user.getUserId());
                try (ResultSet ordersRs = ordersPs.executeQuery()) {
                    while (ordersRs.next()) {
                        hasOrders = true;
                        int orderId = ordersRs.getInt("order_id");
                        double totalAmount = ordersRs.getDouble("total_amount");
                        double shippingFee = ordersRs.getDouble("shipping_fee");
                        double discountAmount = ordersRs.getDouble("discount_amount");
                        Timestamp createdAt = ordersRs.getTimestamp("created_at");
                        String couponCode = ordersRs.getString("coupon_code");
                        String dateStr = (createdAt == null) ? "-" : dateFormat.format(createdAt);
                        orderCount++;
                        totalSpent += totalAmount;
                        totalSaved += discountAmount;

                        System.out.println();
                        System.out.printf(Locale.ROOT,
                                ANSI_YELLOW + ANSI_BOLD + "  Order #%d  |  Date: %s  |  Status: Delivered (COD)%n"
                                + ANSI_RESET, orderId, dateStr);
                        System.out.println(ANSI_BLUE
                                + "  -----------------------------------------------------------------------------------"
                                + ANSI_RESET);
                        System.out.printf(Locale.ROOT,
                                ANSI_BOLD + "    %-32s | %5s | %10s | %6s | %11s%n" + ANSI_RESET,
                                "Product", "Qty", "Unit Price", "VAT %", "Line Total");

                        try (PreparedStatement itemsPs = conn.prepareStatement(itemsSql)) {
                            itemsPs.setInt(1, orderId);
                            try (ResultSet itemsRs = itemsPs.executeQuery()) {
                                while (itemsRs.next()) {
                                    String productName = itemsRs.getString("product_name");
                                    int qty = itemsRs.getInt("quantity");
                                    double unitPrice = itemsRs.getDouble("unit_price");
                                    double vatRate = itemsRs.getDouble("vat_rate");
                                    double lineTotal = qty * unitPrice * (1.0 + vatRate / 100.0);
                                    itemsBought += qty;

                                    System.out.printf(Locale.ROOT,
                                            "    %-32s | %5d | $%9.2f | %5.1f%% | $%10.2f%n",
                                            truncate(productName, 32), qty, unitPrice, vatRate, lineTotal);
                                }
                            }
                        }

                        System.out.println(ANSI_BLUE
                                + "  -----------------------------------------------------------------------------------"
                                + ANSI_RESET);
                        System.out.printf(Locale.ROOT,
                                "    Shipping: %s  |  Discount: $%.2f%s  |  %sTotal Paid: $%.2f%s%n",
                                (shippingFee == 0.0 ? "FREE" : String.format(Locale.ROOT, "$%.2f", shippingFee)),
                                discountAmount,
                                (couponCode != null ? " (" + couponCode + ")" : ""),
                                ANSI_GREEN + ANSI_BOLD, totalAmount, ANSI_RESET);
                    }
                }
            }

            if (!hasOrders) {
                System.out.println(ANSI_YELLOW + "  You have not placed any orders yet." + ANSI_RESET);
            } else {
                System.out.println();
                System.out.println(ANSI_BLUE + ANSI_BOLD
                        + "======================================================================================="
                        + ANSI_RESET);
                System.out.println(ANSI_CYAN + ANSI_BOLD + "  PURCHASE SUMMARY" + ANSI_RESET);
                System.out.printf(Locale.ROOT, "  %-22s : %d%n", "Total Orders", orderCount);
                System.out.printf(Locale.ROOT, "  %-22s : %d%n", "Items Bought", itemsBought);
                System.out.printf(Locale.ROOT, "  %-22s : %s$%,.2f%s%n",
                        "Total Spent", ANSI_GREEN + ANSI_BOLD, totalSpent, ANSI_RESET);
                System.out.printf(Locale.ROOT, "  %-22s : $%,.2f%n", "Saved with Coupons", totalSaved);
                System.out.printf(Locale.ROOT, "  %-22s : $%,.2f%n", "Average Order Value", totalSpent / orderCount);
            }
            System.out.println(ANSI_BLUE
                    + "======================================================================================="
                    + ANSI_RESET);
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load purchase history: "
                    + e.getMessage() + ANSI_RESET);
        }
    }

    /**
     * Allows the logged-in {@link User} to rate (1-5) only products they have previously
     * purchased, automatically recalculating and updating {@code products.avg_rating}.
     * If an ID that is not in the list is entered, the user is asked again.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return {@code true} if a rating was saved successfully; {@code false} otherwise.
     */
    public boolean ratePurchasedProduct(User user, Scanner scanner) {
        if (user == null || scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] User session or input scanner is unavailable." + ANSI_RESET);
            return false;
        }

        List<PurchasedProductOption> purchasedProducts = getPurchasedProductsForRating(user.getUserId());
        if (purchasedProducts.isEmpty()) {
            System.out.println(ANSI_YELLOW
                    + "[INFO] You can only rate products you have purchased. Complete an order first!"
                    + ANSI_RESET);
            return false;
        }

        System.out.println();
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "=========================================================================" + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD
                + "  RATE YOUR PURCHASED PRODUCTS" + ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "=========================================================================" + ANSI_RESET);
        System.out.printf(Locale.ROOT,
                ANSI_BOLD + "  %-5s | %-34s | %-11s | %-12s%n" + ANSI_RESET,
                "ID", "Product Name", "Avg Rating", "Your Rating");
        System.out.println(ANSI_BLUE
                + "  ------+------------------------------------+-------------+-------------" + ANSI_RESET);

        Map<Integer, PurchasedProductOption> allowedById = new HashMap<>();
        for (PurchasedProductOption option : purchasedProducts) {
            allowedById.put(option.productId, option);
            String myRatingText = (option.userRating > 0)
                    ? (option.userRating + " / 5")
                    : "Not rated";
            // An average of 0 means nobody has rated the product yet (ratings are 1-5).
            String avgRatingText = (option.avgRating > 0.0)
                    ? String.format(Locale.ROOT, "%.2f / 5", option.avgRating)
                    : "No ratings";
            System.out.printf(Locale.ROOT,
                    "  %-5d | %-34s | %11s | %-12s%n",
                    option.productId,
                    truncate(option.productName, 34),
                    avgRatingText,
                    myRatingText);
        }
        System.out.println(ANSI_BLUE
                + "-------------------------------------------------------------------------" + ANSI_RESET);

        int productId;
        PurchasedProductOption selected;
        while (true) {
            productId = InputHelper.readInt(scanner,
                    "Enter Product ID to rate (0 to cancel): ", 0, Integer.MAX_VALUE);
            if (productId == 0) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Rating cancelled." + ANSI_RESET);
                return false;
            }
            selected = allowedById.get(productId);
            if (selected != null) {
                break;
            }
            System.out.println(ANSI_RED
                    + "[ERROR] You can only rate products from your purchase history (Invalid ID: "
                    + productId + "). Please choose an ID from the list above." + ANSI_RESET);
        }

        int score = InputHelper.readInt(scanner,
                "Enter rating for '" + selected.productName + "' (1 to 5): ", 1, 5);

        String upsertSql = "INSERT INTO ratings (user_id, product_id, score) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE score = ?";
        String avgSql = "SELECT COALESCE(AVG(score), 0.00) AS new_avg FROM ratings WHERE product_id = ?";
        String updateProductSql = "UPDATE products SET avg_rating = ? WHERE product_id = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement upsertPs = conn.prepareStatement(upsertSql)) {
                    upsertPs.setInt(1, user.getUserId());
                    upsertPs.setInt(2, productId);
                    upsertPs.setInt(3, score);
                    upsertPs.setInt(4, score);
                    upsertPs.executeUpdate();
                }

                double newAvg = 0.0;
                try (PreparedStatement avgPs = conn.prepareStatement(avgSql)) {
                    avgPs.setInt(1, productId);
                    try (ResultSet rs = avgPs.executeQuery()) {
                        if (rs.next()) {
                            newAvg = rs.getDouble("new_avg");
                        }
                    }
                }

                try (PreparedStatement updatePs = conn.prepareStatement(updateProductSql)) {
                    updatePs.setDouble(1, newAvg);
                    updatePs.setInt(2, productId);
                    updatePs.executeUpdate();
                }

                conn.commit();
                ConsoleUI.playStarRating(selected.productName, score, newAvg);
                return true;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to save rating: "
                        + e.getMessage() + ANSI_RESET);
                return false;
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Database transaction error: "
                    + e.getMessage() + ANSI_RESET);
            return false;
        }
    }

    /**
     * Displays the user's current shopping cart table and totals.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user The logged-in {@link User}.
     */
    private void viewCart(User user) {
        CartSummary summary = loadCartSummary(user);
        if (summary == null || summary.items.isEmpty()) {
            System.out.println();
            System.out.println(ANSI_YELLOW + "[INFO] Your shopping cart is currently empty." + ANSI_RESET);
            return;
        }
        displayCartSummaryTable(summary, "YOUR SHOPPING CART");
    }

    /**
     * Runs the "Add Product to Cart" screen. Instead of asking for a product ID that the user
     * would have to look up elsewhere, it lets the user list all products, filter by category,
     * or search by name, and then pick a product directly from the table shown. Users who
     * already know a product ID can still add it directly.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return {@code true} if the user finished adding products and wants to see the cart;
     *         {@code false} if the user went back without asking for the cart.
     */
    private boolean addProductToCart(User user, Scanner scanner) {
        while (true) {
            ConsoleUI.clearScreen();
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_CYAN + ANSI_BOLD
                    + "                    ADD PRODUCT TO CART" + ANSI_RESET);
            System.out.println(ANSI_BLUE + ANSI_BOLD
                    + "================================================================" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  Items currently in your cart: " + ANSI_BOLD
                    + countCartUnits(user.getUserId()) + ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "----------------------------------------------------------------" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  1. Show All Products" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  2. Category: Home and Furniture" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  3. Category: Stationery and Office" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  4. Category: Electronics" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  5. Search by Product Name" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  6. Add by Product ID (if you already know it)" + ANSI_RESET);
            System.out.println(ANSI_WHITE + "  7. Change Sort Order (current: "
                    + getShopSortOrder(user.getUserId()).label + ")" + ANSI_RESET);
            System.out.println(ANSI_RED + "  0. Back to Cart Menu" + ANSI_RESET);
            System.out.println(ANSI_BLUE
                    + "----------------------------------------------------------------" + ANSI_RESET);

            int choice = InputHelper.readInt(scanner, "Select an option (0-7): ", 0, 7);
            boolean showCart = false;
            switch (choice) {
                case 0:
                    return false;
                case 1:
                    showCart = pickProductFromList(user, scanner, null, null, "ALL PRODUCTS");
                    break;
                case 2:
                    showCart = pickProductFromList(user, scanner, Product.CATEGORY_HOME_AND_FURNITURE, null,
                            "CATEGORY: HOME AND FURNITURE");
                    break;
                case 3:
                    showCart = pickProductFromList(user, scanner, Product.CATEGORY_STATIONERY_AND_OFFICE, null,
                            "CATEGORY: STATIONERY AND OFFICE");
                    break;
                case 4:
                    showCart = pickProductFromList(user, scanner, Product.CATEGORY_ELECTRONICS, null,
                            "CATEGORY: ELECTRONICS");
                    break;
                case 5:
                    String keyword = InputHelper.readNonEmptyString(scanner,
                            "Enter a product name or part of it (e.g. lamp): ");
                    if (keyword.isEmpty()) {
                        // readNonEmptyString only returns "" when the terminal input has ended.
                        throw new EndOfInputException();
                    }
                    showCart = pickProductFromList(user, scanner, null, keyword,
                            "SEARCH RESULTS FOR \"" + keyword + "\"");
                    break;
                case 6:
                    int productId = InputHelper.readInt(scanner,
                            "Enter Product ID to add (0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (productId != 0) {
                        addProductById(user, scanner, productId);
                    }
                    InputHelper.pressEnterToContinue(scanner);
                    break;
                case 7:
                    chooseShopSortOrder(user.getUserId(), scanner);
                    break;
                default:
                    break;
            }
            if (showCart) {
                return true;
            }
        }
    }

    /**
     * Shows the products matching the given filter in a table and lets the user add products
     * from it one after another. The table is reloaded after each addition, so the stock and
     * "In Cart" columns always show current values. Typing a sort letter (for example A for
     * A to Z) re-sorts the same list right away, for example only the selected category.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user     The logged-in {@link User}.
     * @param scanner  The shared UTF-8 {@link Scanner}.
     * @param category Category to filter by, or {@code null} for all categories.
     * @param keyword  Text to search for in product names, or {@code null} for no name filter.
     * @param title    Title shown above the product table.
     * @return {@code true} if the user finished shopping and wants to see the cart;
     *         {@code false} to go back to the product selection screen.
     */
    private boolean pickProductFromList(User user, Scanner scanner, String category,
                                        String keyword, String title) {
        while (true) {
            ShopSortOrder sortOrder = getShopSortOrder(user.getUserId());
            List<ShopProduct> products = loadShopProducts(user.getUserId(), category, keyword, sortOrder);
            if (products == null) {
                // The database error has already been printed.
                InputHelper.pressEnterToContinue(scanner);
                return false;
            }

            ConsoleUI.clearScreen();
            printShopProductTable(user, products, title, sortOrder);
            if (products.isEmpty()) {
                InputHelper.pressEnterToContinue(scanner);
                return false;
            }

            Integer productId = readProductIdOrSortKey(user.getUserId(), scanner);
            if (productId == null) {
                // A sort letter was typed: show the same list again in the new order.
                continue;
            }
            if (productId == 0) {
                return false;
            }

            if (!addProductById(user, scanner, productId)) {
                InputHelper.pressEnterToContinue(scanner);
                continue;
            }

            if (!InputHelper.readYesNo(scanner,
                    "Add another product? (Y = keep shopping, N = view my cart): ")) {
                return true;
            }
        }
    }

    /**
     * Prints the one-letter sort shortcuts below the product table, with the active one highlighted.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param current The sort order the table is currently shown in.
     */
    private void printSortKeyLegend(ShopSortOrder current) {
        StringBuilder legend = new StringBuilder(ANSI_WHITE + "  Sort:");
        for (ShopSortOrder order : ShopSortOrder.values()) {
            String entry = "  [" + order.key + "] " + order.shortLabel;
            if (order == current) {
                legend.append(ANSI_GREEN).append(ANSI_BOLD).append(entry).append(ANSI_RESET).append(ANSI_WHITE);
            } else {
                legend.append(entry);
            }
        }
        System.out.println(legend.append(ANSI_RESET));
    }

    /**
     * Reads the answer below the product table: a product ID to add, 0 to go back, or a sort
     * letter (see {@link ShopSortOrder}). A sort letter is saved as the user's new sort order
     * right away. Anything else is rejected and the question is asked again.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId  The user's ID.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @return The entered product ID ({@code 0} means go back), or {@code null} if the sort order changed.
     * @throws EndOfInputException If the terminal input ended.
     */
    private Integer readProductIdOrSortKey(int userId, Scanner scanner) {
        while (true) {
            String input = InputHelper.readNonEmptyString(scanner,
                    "Enter a Product ID to add, a sort letter, or 0 to go back: ");
            if (input.isEmpty()) {
                throw new EndOfInputException();
            }
            ShopSortOrder chosen = ShopSortOrder.fromKey(input);
            if (chosen != null) {
                userSortOrders.put(userId, chosen);
                return null;
            }
            try {
                int productId = Integer.parseInt(input);
                if (productId >= 0) {
                    return productId;
                }
            } catch (NumberFormatException e) {
                // Not a number: fall through to the error message below.
            }
            System.out.println(ANSI_RED + "[ERROR] Please enter a product ID from the table, a sort letter, or 0."
                    + ANSI_RESET);
        }
    }

    /**
     * Returns the sort order the user last chose for the product table, or the default order
     * if the user has not chosen one yet.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId The user's ID.
     * @return The user's current {@link ShopSortOrder}.
     */
    private ShopSortOrder getShopSortOrder(int userId) {
        return userSortOrders.getOrDefault(userId, ShopSortOrder.DEFAULT);
    }

    /**
     * Shows the available sort orders and saves the user's choice. The chosen order is used for
     * every product list (all products, a single category, or search results) until the user
     * changes it again.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId  The user's ID.
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    private void chooseShopSortOrder(int userId, Scanner scanner) {
        ShopSortOrder current = getShopSortOrder(userId);
        ShopSortOrder[] orders = ShopSortOrder.values();

        System.out.println();
        System.out.println(ANSI_CYAN + ANSI_BOLD + "  SORT PRODUCTS BY" + ANSI_RESET);
        for (int i = 0; i < orders.length; i++) {
            String currentMark = (orders[i] == current) ? ANSI_GREEN + "  (current)" + ANSI_RESET : "";
            System.out.println(ANSI_WHITE + "  " + (i + 1) + ". " + orders[i].label + ANSI_RESET + currentMark);
        }
        System.out.println(ANSI_RED + "  0. Keep the current order" + ANSI_RESET);

        int choice = InputHelper.readInt(scanner,
                "Select a sort order (0-" + orders.length + "): ", 0, orders.length);
        if (choice != 0) {
            userSortOrders.put(userId, orders[choice - 1]);
        }
    }

    /**
     * Loads the active (not archived) products that the user can buy, optionally filtered by
     * category and/or name, in the given sort order. The user's own listings are left out
     * because sellers cannot buy their own products. Sorting is done on the filtered list, so
     * for example "Price: Low to High" inside a category sorts only that category's products.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId    ID of the logged-in user.
     * @param category  Category to filter by, or {@code null} for all categories.
     * @param keyword   Text to search for in product names, or {@code null} for no name filter.
     * @param sortOrder Order in which the products are returned.
     * @return Matching products, or {@code null} if the database could not be read.
     */
    private List<ShopProduct> loadShopProducts(int userId, String category, String keyword,
                                               ShopSortOrder sortOrder) {
        StringBuilder sql = new StringBuilder(
                "SELECT product_id, name, category, condition_type, price, vat_rate, stock_quantity, avg_rating "
                + "FROM products WHERE is_archived = FALSE AND seller_id <> ?");
        if (category != null) {
            sql.append(" AND category = ?");
        }
        if (keyword != null) {
            sql.append(" AND name LIKE ? ESCAPE '!'");
        }
        sql.append(" ORDER BY ").append(sortOrder.orderByClause).append(", product_id ASC");

        List<ShopProduct> products = new ArrayList<>();
        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                int index = 1;
                ps.setInt(index++, userId);
                if (category != null) {
                    ps.setString(index++, category);
                }
                if (keyword != null) {
                    ps.setString(index, "%" + escapeLikePattern(keyword) + "%");
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        products.add(new ShopProduct(
                                rs.getInt("product_id"),
                                rs.getString("name"),
                                rs.getString("category"),
                                rs.getString("condition_type"),
                                rs.getDouble("price"),
                                rs.getDouble("vat_rate"),
                                rs.getInt("stock_quantity"),
                                rs.getDouble("avg_rating")));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load products: "
                    + e.getMessage() + ANSI_RESET);
            return null;
        }
        return products;
    }

    /**
     * Escapes the special {@code LIKE} characters ({@code %}, {@code _}) and the escape
     * character {@code !} so the user's search text is matched literally.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param text Raw search text typed by the user.
     * @return Text that is safe to place inside a {@code LIKE ... ESCAPE '!'} pattern.
     */
    private static String escapeLikePattern(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    /**
     * Prints the product selection table. Prices are shown including VAT so the user sees
     * what they will actually pay; out-of-stock products are shown in red, low stock in
     * yellow, and products already in the cart are highlighted in green.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user      The logged-in {@link User}.
     * @param products  Products to show.
     * @param title     Title shown above the table.
     * @param sortOrder Sort order the products are listed in, shown under the title.
     */
    private void printShopProductTable(User user, List<ShopProduct> products, String title,
                                       ShopSortOrder sortOrder) {
        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        String thickLine = "==========================================================================================================";
        String thinLine = "----------------------------------------------------------------------------------------------------------";

        System.out.println(ANSI_BLUE + ANSI_BOLD + thickLine + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD + "  " + title + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  Sorted by: " + ANSI_BOLD + sortOrder.label + ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD + thickLine + ANSI_RESET);

        if (products.isEmpty()) {
            System.out.println(ANSI_YELLOW + "  No products found. Try another category or search word." + ANSI_RESET);
            System.out.println(ANSI_BLUE + thinLine + ANSI_RESET);
            return;
        }

        System.out.printf(Locale.ROOT,
                ANSI_BOLD + "  %-4s | %-26s | %-21s | %-4s | %10s | %5s | %6s | %7s%n" + ANSI_RESET,
                "ID", "Product Name", "Category", "Cond", "Price+VAT", "Stock", "Rating", "In Cart");
        System.out.println(ANSI_BLUE
                + "  -----+----------------------------+-----------------------+------+------------+-------+--------+--------"
                + ANSI_RESET);

        for (ShopProduct p : products) {
            int inCart = cart.getOrDefault(p.productId, 0);

            String stockColor;
            if (p.stockQuantity == 0) {
                stockColor = ANSI_RED;
            } else if (p.stockQuantity <= 3) {
                stockColor = ANSI_YELLOW;
            } else {
                stockColor = ANSI_WHITE;
            }
            String stockCell = stockColor + String.format(Locale.ROOT, "%5d", p.stockQuantity) + ANSI_RESET;
            String ratingCell = (p.avgRating > 0.0)
                    ? String.format(Locale.ROOT, "%6.2f", p.avgRating)
                    : String.format(Locale.ROOT, "%6s", "-");
            String inCartCell = (inCart > 0)
                    ? ANSI_GREEN + ANSI_BOLD + String.format(Locale.ROOT, "%7d", inCart) + ANSI_RESET
                    : String.format(Locale.ROOT, "%7s", "-");
            String rowColor = (p.stockQuantity == 0) ? ANSI_RED : "";

            System.out.printf(Locale.ROOT, "%s  %-4d | %-26s | %-21s | %-4s | $%9.2f%s | %s | %s | %s%n",
                    rowColor,
                    p.productId,
                    truncate(p.productName, 26),
                    Product.formatCategoryDisplayName(p.category),
                    Product.CONDITION_SECOND_HAND.equals(p.conditionType) ? "Used" : "New",
                    p.getPriceWithVat(),
                    ANSI_RESET,
                    stockCell,
                    ratingCell,
                    inCartCell);
        }

        System.out.println(ANSI_BLUE + thinLine + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  " + products.size() + " product(s) listed. Prices include VAT. "
                + "Products in " + ANSI_RED + "red" + ANSI_WHITE + " are out of stock." + ANSI_RESET);
        printSortKeyLegend(sortOrder);
        if ("SELLER".equalsIgnoreCase(user.getRole())) {
            System.out.println(ANSI_WHITE + "  Your own listings are not shown because sellers cannot buy their own products."
                    + ANSI_RESET);
        }
        System.out.println(ANSI_BLUE + thinLine + ANSI_RESET);
    }

    /**
     * Returns the total number of units (sum of all quantities) in the user's cart.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId The user's ID.
     * @return Total quantity of all products in the cart.
     */
    private int countCartUnits(int userId) {
        int total = 0;
        for (int qty : getOrCreateCart(userId).values()) {
            total += qty;
        }
        return total;
    }

    /**
     * Validates the given product against live database data (exists, not archived, not the
     * user's own listing, in stock), asks for a quantity, and adds it to the user's in-memory cart.
     * The quantity prompt only accepts values that fit the remaining stock, so the user is asked
     * again instead of the operation being cancelled when too many units are entered.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param user      The logged-in {@link User}.
     * @param scanner   The shared UTF-8 {@link Scanner}.
     * @param productId ID of the product to add.
     * @return {@code true} if the product was added to the cart; {@code false} otherwise.
     */
    public boolean addProductById(User user, Scanner scanner, int productId) {
        if (user == null || scanner == null) {
            System.out.println(ANSI_RED + "[ERROR] User session or input scanner is unavailable." + ANSI_RESET);
            return false;
        }
        String sql = "SELECT product_id, seller_id, name, price, vat_rate, stock_quantity, is_archived "
                + "FROM products WHERE product_id = ?";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println(ANSI_RED + "[ERROR] No product found with ID "
                                + productId + "." + ANSI_RESET);
                        return false;
                    }

                    if (rs.getBoolean("is_archived")) {
                        System.out.println(ANSI_RED
                                + "[ERROR] This product has been archived and is no longer available for purchase."
                                + ANSI_RESET);
                        return false;
                    }

                    String productName = rs.getString("name");
                    int availableStock = rs.getInt("stock_quantity");
                    double unitPrice = rs.getDouble("price");
                    double vatRate = rs.getDouble("vat_rate");

                    if (rs.getInt("seller_id") == user.getUserId()) {
                        System.out.println(ANSI_YELLOW + "[NOT ALLOWED] '" + productName
                                + "' is your own listing. Sellers cannot buy their own products." + ANSI_RESET);
                        return false;
                    }

                    if (availableStock <= 0) {
                        System.out.println(ANSI_RED + "[OUT OF STOCK] '" + productName
                                + "' is currently out of stock (Available: 0)." + ANSI_RESET);
                        return false;
                    }

                    Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
                    int existingQty = cart.getOrDefault(productId, 0);

                    System.out.printf(Locale.ROOT,
                            ANSI_CYAN + "  Selected: %s | Price: $%.2f (+%.0f%% VAT) | Available Stock: %d | In Your Cart: %d%n"
                            + ANSI_RESET, productName, unitPrice, vatRate, availableStock, existingQty);

                    int remainingAllowed = availableStock - existingQty;
                    if (remainingAllowed <= 0) {
                        System.out.println(ANSI_YELLOW + "[WARNING] You already have the maximum available stock ("
                                + availableStock + ") in your cart." + ANSI_RESET);
                        return false;
                    }

                    int addQty = InputHelper.readInt(scanner,
                            "Enter quantity to add (1-" + remainingAllowed + ", 0 to cancel): ", 0, remainingAllowed);
                    if (addQty == 0) {
                        System.out.println(ANSI_YELLOW + "[CANCELLED] Product was not added." + ANSI_RESET);
                        return false;
                    }

                    int newQty = existingQty + addQty;
                    cart.put(productId, newQty);
                    System.out.println(ANSI_GREEN + "[SUCCESS] Added " + addQty + " x '" + productName
                            + "' to cart (Cart quantity: " + newQty + ")." + ANSI_RESET);
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to check product stock: "
                    + e.getMessage() + ANSI_RESET);
            return false;
        }
    }

    /**
     * Prompts the user to remove a product or decrease its quantity in the cart.
     * If an ID that is not in the cart is entered, the user is asked again.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    private void removeFromCart(User user, Scanner scanner) {
        CartSummary summary = loadCartSummary(user);
        if (summary == null || summary.items.isEmpty()) {
            System.out.println(ANSI_YELLOW + "[INFO] Your shopping cart is empty." + ANSI_RESET);
            return;
        }
        displayCartSummaryTable(summary, "SELECT ITEM TO REMOVE / DECREASE");

        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        int productId;
        while (true) {
            productId = InputHelper.readInt(scanner,
                    "Enter Product ID to remove/decrease (0 to cancel): ", 0, Integer.MAX_VALUE);
            if (productId == 0) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Operation cancelled." + ANSI_RESET);
                return;
            }
            if (cart.containsKey(productId)) {
                break;
            }
            System.out.println(ANSI_RED + "[ERROR] Product ID " + productId + " is not in your cart. "
                    + "Please choose an ID from the table above." + ANSI_RESET);
        }

        String productLabel = "'" + findCartItemName(summary, productId) + "' (ID: " + productId + ")";
        int currentQty = cart.get(productId);
        int removeQty = InputHelper.readInt(scanner,
                "Quantity of " + productLabel + " to remove (1-" + currentQty + ", enter " + currentQty
                        + " to remove completely): ",
                1, currentQty);

        if (removeQty >= currentQty) {
            cart.remove(productId);
            System.out.println(ANSI_GREEN + "[SUCCESS] " + productLabel + " was removed from your cart."
                    + ANSI_RESET);
        } else {
            int remaining = currentQty - removeQty;
            cart.put(productId, remaining);
            System.out.println(ANSI_GREEN + "[SUCCESS] Decreased the quantity of " + productLabel
                    + " to " + remaining + "." + ANSI_RESET);
        }
    }

    /**
     * Returns the name of a product in the cart summary, so messages can show the product name
     * together with its ID.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param summary   The cart summary shown to the user.
     * @param productId ID of the product to look up.
     * @return The product name, or {@code "Unknown product"} if it is not in the summary.
     */
    private String findCartItemName(CartSummary summary, int productId) {
        for (CartLineItem item : summary.items) {
            if (item.productId == productId) {
                return item.productName;
            }
        }
        return "Unknown product";
    }

    /**
     * Clears the user's shopping cart after confirmation.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     */
    private void clearCartWithConfirmation(User user, Scanner scanner) {
        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        if (cart.isEmpty()) {
            System.out.println(ANSI_YELLOW + "[INFO] Your shopping cart is already empty." + ANSI_RESET);
            return;
        }

        if (InputHelper.readYesNo(scanner, "Are you sure you want to clear your entire cart? (Y/N): ")) {
            cart.clear();
            System.out.println(ANSI_GREEN + "[SUCCESS] Your shopping cart has been cleared." + ANSI_RESET);
        } else {
            System.out.println(ANSI_YELLOW + "[CANCELLED] Clear cart cancelled." + ANSI_RESET);
        }
    }

    /**
     * Loads live product pricing and stock from the database for all items in the user's cart
     * and computes net subtotal, total VAT, and shipping fee. Products that no longer exist or
     * have been archived by their seller are removed from the cart automatically, and the user
     * is told which ones were removed.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Berkay Kutlu</p>
     *
     * @param user The logged-in {@link User}.
     * @return Populated {@link CartSummary}, or {@code null} on database connection error.
     */
    private CartSummary loadCartSummary(User user) {
        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        List<CartLineItem> items = new ArrayList<>();
        if (cart.isEmpty()) {
            return new CartSummary(items, 0.0, 0.0, 0.0);
        }

        String sql = "SELECT product_id, name, price, vat_rate, stock_quantity, is_archived "
                + "FROM products WHERE product_id = ?";
        List<Integer> staleProductIds = new ArrayList<>();
        Map<Integer, String> archivedProducts = new LinkedHashMap<>();
        double itemsNet = 0.0;
        double totalVat = 0.0;

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return null;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
                    int productId = entry.getKey();
                    int qty = entry.getValue();
                    ps.setInt(1, productId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            staleProductIds.add(productId);
                        } else if (rs.getBoolean("is_archived")) {
                            archivedProducts.put(productId, rs.getString("name"));
                        } else {
                            CartLineItem item = new CartLineItem(
                                    productId,
                                    rs.getString("name"),
                                    rs.getDouble("price"),
                                    rs.getDouble("vat_rate"),
                                    rs.getInt("stock_quantity"),
                                    qty,
                                    false
                            );
                            items.add(item);
                            itemsNet += item.getLineNet();
                            totalVat += item.getLineVat();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load shopping cart details: "
                    + e.getMessage() + ANSI_RESET);
            return null;
        }

        for (Integer staleId : staleProductIds) {
            cart.remove(staleId);
            System.out.println(ANSI_YELLOW + "[NOTICE] Product ID " + staleId
                    + " is no longer available and was removed from your cart." + ANSI_RESET);
        }
        for (Map.Entry<Integer, String> archived : archivedProducts.entrySet()) {
            cart.remove(archived.getKey());
            System.out.println(ANSI_YELLOW + "[NOTICE] '" + archived.getValue() + "' (ID: " + archived.getKey()
                    + ") is no longer sold by the seller and was removed from your cart." + ANSI_RESET);
        }

        if (items.isEmpty()) {
            return new CartSummary(items, 0.0, 0.0, 0.0);
        }

        double vatInclusiveSubtotal = itemsNet + totalVat;
        double shippingFee = calculateShippingFee(vatInclusiveSubtotal);
        return new CartSummary(items, itemsNet, totalVat, shippingFee);
    }

    /**
     * Checks every cart item against its current stock before checkout. If a product has
     * fewer units left than the user has in the cart, the user is asked whether to reduce the
     * quantity to the available stock (or remove the product if it is out of stock) and continue,
     * instead of the checkout simply being stopped. The cart is only changed after the user has
     * accepted every adjustment, so cancelling leaves the cart exactly as it was.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user    The logged-in {@link User}.
     * @param scanner The shared UTF-8 {@link Scanner}.
     * @param summary Resolved {@link CartSummary} of the current cart.
     * @return The summary to continue the checkout with (reloaded if the cart was changed), or
     *         {@code null} if the user cancelled or no purchasable items remain.
     */
    private CartSummary adjustCartToAvailableStock(User user, Scanner scanner, CartSummary summary) {
        // productId -> new quantity (0 means the product is removed from the cart)
        Map<Integer, Integer> adjustments = new LinkedHashMap<>();

        for (CartLineItem item : summary.items) {
            if (item.quantity <= item.stockQuantity) {
                continue;
            }

            String question;
            if (item.stockQuantity <= 0) {
                System.out.println(ANSI_RED + "[OUT OF STOCK] '" + item.productName
                        + "' is now out of stock (you have " + item.quantity + " in your cart)." + ANSI_RESET);
                question = "Remove it from your cart and continue to checkout? (Y/N): ";
            } else {
                System.out.println(ANSI_YELLOW + "[LOW STOCK] Only " + item.stockQuantity + " unit(s) of '"
                        + item.productName + "' are left (you have " + item.quantity + " in your cart)."
                        + ANSI_RESET);
                question = "Reduce the quantity to " + item.stockQuantity + " and continue to checkout? (Y/N): ";
            }

            if (!InputHelper.readYesNo(scanner, question)) {
                System.out.println(ANSI_YELLOW + "[CANCELLED] Checkout cancelled. Your cart items were kept."
                        + ANSI_RESET);
                return null;
            }

            adjustments.put(item.productId, Math.max(0, item.stockQuantity));
        }

        if (adjustments.isEmpty()) {
            return summary;
        }

        Map<Integer, Integer> cart = getOrCreateCart(user.getUserId());
        for (Map.Entry<Integer, Integer> adjustment : adjustments.entrySet()) {
            if (adjustment.getValue() == 0) {
                cart.remove(adjustment.getKey());
            } else {
                cart.put(adjustment.getKey(), adjustment.getValue());
            }
        }

        CartSummary updated = loadCartSummary(user);
        if (updated == null || updated.items.isEmpty()) {
            System.out.println(ANSI_YELLOW + "[INFO] No purchasable items remain in your shopping cart."
                    + ANSI_RESET);
            return null;
        }
        System.out.println(ANSI_GREEN + "[INFO] Your cart was updated to match the available stock." + ANSI_RESET);
        return updated;
    }

    /**
     * Renders the cart line-item table and financial summary in ANSI colors.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Berkay Kutlu</p>
     *
     * @param summary Computed {@link CartSummary}.
     * @param title   Banner title above the table.
     */
    private void displayCartSummaryTable(CartSummary summary, String title) {
        System.out.println();
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "===================================================================================================="
                + ANSI_RESET);
        System.out.println(ANSI_CYAN + ANSI_BOLD + "  " + title + ANSI_RESET);
        System.out.println(ANSI_BLUE + ANSI_BOLD
                + "===================================================================================================="
                + ANSI_RESET);
        System.out.printf(Locale.ROOT,
                ANSI_BOLD + "  %-4s | %-28s | %10s | %4s | %6s | %10s | %9s | %10s%n" + ANSI_RESET,
                "ID", "Product Name", "Unit Price", "Qty", "VAT %", "Line Net", "Line VAT", "Line Total");
        System.out.println(ANSI_BLUE
                + "  -----+------------------------------+------------+------+--------+------------+-----------+-----------"
                + ANSI_RESET);

                boolean hasArchived = false;
        for (CartLineItem item : summary.items) {
            String displayName = item.archived
                    ? (truncate(item.productName, 17) + " [ARCHIVED]")
                    : truncate(item.productName, 28);
            if (item.archived) {
                hasArchived = true;
            }
            System.out.printf(Locale.ROOT,
                    "  %-4d | %-28s | $%9.2f | %4d | %5.1f%% | $%9.2f | $%8.2f | $%9.2f%n",
                    item.productId,
                    displayName,
                    item.unitPrice,
                    item.quantity,
                    item.vatRate,
                    item.getLineNet(),
                    item.getLineVat(),
                    item.getLineTotal());
        }

        if (hasArchived) {
            System.out.println(ANSI_YELLOW
                    + "  [WARNING] Archived item(s) in your cart cannot be purchased. Remove them before checkout."
                    + ANSI_RESET);
        }

        System.out.println(ANSI_BLUE
                + "----------------------------------------------------------------------------------------------------"
                + ANSI_RESET);
        System.out.printf(Locale.ROOT, "  %-34s : $%.2f%n", "Subtotal (excl. VAT)", summary.itemsNet);
        System.out.printf(Locale.ROOT, "  %-34s : $%.2f%n", "Total VAT", summary.totalVat);
        System.out.printf(Locale.ROOT, "  %-34s : $%.2f%n", "VAT-Inclusive Subtotal", summary.vatInclusiveSubtotal);

        if (summary.shippingFee == 0.0) {
            System.out.printf(Locale.ROOT, "  %-34s : %sFREE%s (Orders >= $%.2f qualify for free shipping)%n",
                    "Shipping Fee", ANSI_GREEN + ANSI_BOLD, ANSI_RESET, FREE_SHIPPING_THRESHOLD);
        } else {
            double remainingForFree = Math.max(0.0, FREE_SHIPPING_THRESHOLD - summary.vatInclusiveSubtotal);
            System.out.printf(Locale.ROOT, "  %-34s : $%.2f (10%% of cart - Add $%.2f more for FREE shipping!)%n",
                            "Shipping Fee", summary.shippingFee, remainingForFree);
        }

        ConsoleUI.playFreeShippingBar(summary.vatInclusiveSubtotal, FREE_SHIPPING_THRESHOLD);

        System.out.printf(Locale.ROOT, "  %-34s : %s$%.2f%s%n",
                "Estimated Total (before coupon)",
                ANSI_GREEN + ANSI_BOLD,
                summary.vatInclusiveSubtotal + summary.shippingFee,
                ANSI_RESET);
        System.out.println(ANSI_BLUE
                + "----------------------------------------------------------------------------------------------------"
                + ANSI_RESET);
    }

    /**
     * Loads the user's unused coupons and lets them optionally choose one to apply at checkout.
     * Shows how much each coupon saves on this order and warns before a fixed-amount coupon
     * is used on an order smaller than its value, because the unused part would be lost.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param user     The logged-in {@link User}.
     * @param scanner  The shared UTF-8 {@link Scanner}.
     * @param subtotal VAT-inclusive cart subtotal used to show each coupon's saving.
     * @return Selected {@link Coupon}, or {@code null} if skipped or none available.
     */
    private Coupon chooseCouponForCheckout(User user, Scanner scanner, double subtotal) {
        List<Coupon> unusedCoupons = getUserCoupons(user.getUserId(), true);
        if (unusedCoupons.isEmpty()) {
            System.out.println(ANSI_YELLOW + "  No unused coupons available. Proceeding without a coupon."
                    + ANSI_RESET);
            return null;
        }

        System.out.println();
        System.out.println(ANSI_PURPLE + ANSI_BOLD + "  Available Coupons:" + ANSI_RESET);
        for (int i = 0; i < unusedCoupons.size(); i++) {
            Coupon c = unusedCoupons.get(i);
            double saving = c.calculateDiscount(subtotal);
            System.out.printf(Locale.ROOT, "    %d. [%s] %s (%s) -> saves you $%.2f on this order%n",
                    (i + 1), c.getCode(), c.getDescription(), c.getDiscountType(), saving);
        }
        System.out.println(ANSI_RED + "    0. Checkout without a coupon" + ANSI_RESET);

        while (true) {
            int choice = InputHelper.readInt(scanner,
                    "Select a coupon to apply (0-" + unusedCoupons.size() + "): ",
                    0, unusedCoupons.size());
            if (choice == 0) {
                return null;
            }

            Coupon selected = unusedCoupons.get(choice - 1);
            double wasted = selected.getDiscountValue() - subtotal;
            if (selected instanceof FixedAmountCoupon && wasted > 0) {
                System.out.printf(Locale.ROOT,
                        ANSI_YELLOW + "[WARNING] This coupon is worth $%.2f but your items cost $%.2f. "
                        + "The remaining $%.2f will be lost." + ANSI_RESET + "%n",
                        selected.getDiscountValue(), subtotal, wasted);
                if (!InputHelper.readYesNo(scanner, "Use this coupon anyway? (Y/N): ")) {
                    continue;
                }
            }
            return selected;
        }
    }

    /**
     * Executes the atomic JDBC checkout transaction: locks and re-verifies product stock
     * and coupon status, inserts the {@code orders} and {@code order_items} rows, decrements
     * product stock, and marks the applied coupon as used.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Berkay Kutlu</p>
     *
     * @param user           The logged-in {@link User}.
     * @param cart           Map of {@code productId -> quantity}.
     * @param selectedCoupon Optional applied {@link Coupon} (or {@code null}).
     * @param confirmedTotal Total amount the customer saw and confirmed before checkout.
     * @return Generated {@code order_id} on success, {@link #CHECKOUT_PRICE_CHANGED} if the live
     *         total no longer matches {@code confirmedTotal}, or {@code -1} on failure/rollback.
     */
    private int executeCheckoutTransaction(User user, Map<Integer, Integer> cart, Coupon selectedCoupon,
                                           double confirmedTotal) {
        String lockProductSql = "SELECT product_id, name, price, vat_rate, stock_quantity, is_archived "
                + "FROM products WHERE product_id = ? FOR UPDATE";
        String lockCouponSql = "SELECT coupon_id, is_used FROM coupons WHERE coupon_id = ? AND user_id = ? FOR UPDATE";
        String insertOrderSql = "INSERT INTO orders (customer_id, total_amount, shipping_fee, discount_amount, coupon_id) "
                + "VALUES (?, ?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO order_items (order_id, product_id, product_name, quantity, unit_price, vat_rate) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String decrementStockSql = "UPDATE products SET stock_quantity = stock_quantity - ? "
                + "WHERE product_id = ? AND is_archived = FALSE AND stock_quantity >= ?";
        String markCouponUsedSql = "UPDATE coupons SET is_used = TRUE "
                + "WHERE coupon_id = ? AND user_id = ? AND is_used = FALSE";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return -1;
            }
            conn.setAutoCommit(false);
            try {
                // Sort product IDs to acquire row locks in deterministic order and avoid deadlocks
                List<Integer> sortedProductIds = new ArrayList<>(cart.keySet());
                Collections.sort(sortedProductIds);

                List<CartLineItem> lockedItems = new ArrayList<>();
                double itemsNet = 0.0;
                double totalVat = 0.0;

                try (PreparedStatement lockPs = conn.prepareStatement(lockProductSql)) {
                    for (Integer productId : sortedProductIds) {
                        int requestedQty = cart.get(productId);
                        lockPs.setInt(1, productId);
                        try (ResultSet rs = lockPs.executeQuery()) {
                            if (!rs.next()) {
                                Database.rollbackQuietly(conn);
                                System.out.println(ANSI_RED + "[ERROR] Checkout aborted: Product ID "
                                        + productId + " no longer exists." + ANSI_RESET);
                                return -1;
                            }
                            String name = rs.getString("name");
                            double price = rs.getDouble("price");
                            double vatRate = rs.getDouble("vat_rate");
                            int liveStock = rs.getInt("stock_quantity");
                            boolean archived = rs.getBoolean("is_archived");

                            if (archived) {
                                Database.rollbackQuietly(conn);
                                System.out.println(ANSI_RED + "[ERROR] Checkout aborted: '" + name + "' (ID: "
                                        + productId + ") has been archived and is no longer available for purchase. "
                                        + "Please remove it from your cart." + ANSI_RESET);
                                return -1;
                            }

                            if (liveStock < requestedQty) {
                                Database.rollbackQuietly(conn);
                                System.out.println(ANSI_RED + "[ERROR] Checkout aborted due to insufficient stock for '"
                                        + name + "' (Requested: " + requestedQty + ", Available: " + liveStock + ")."
                                        + ANSI_RESET);
                                System.out.println(ANSI_YELLOW + "Your cart was kept. Go to checkout again to adjust "
                                        + "the quantity to the available stock." + ANSI_RESET);
                                return -1;
                            }

                            CartLineItem lockedItem = new CartLineItem(
                                    productId, name, price, vatRate, liveStock, requestedQty, false);
                            lockedItems.add(lockedItem);
                            itemsNet += lockedItem.getLineNet();
                            totalVat += lockedItem.getLineVat();
                        }
                    }
                }

                if (selectedCoupon != null) {
                    try (PreparedStatement couponLockPs = conn.prepareStatement(lockCouponSql)) {
                        couponLockPs.setInt(1, selectedCoupon.getCouponId());
                        couponLockPs.setInt(2, user.getUserId());
                        try (ResultSet rs = couponLockPs.executeQuery()) {
                            if (!rs.next() || rs.getBoolean("is_used")) {
                                Database.rollbackQuietly(conn);
                                System.out.println(ANSI_RED
                                        + "[ERROR] Checkout aborted: Selected coupon is invalid or has already been used."
                                        + ANSI_RESET);
                                return -1;
                            }
                        }
                    }
                }

                double vatInclusiveSubtotal = itemsNet + totalVat;
                double shippingFee = calculateShippingFee(vatInclusiveSubtotal);
                double couponDiscount = (selectedCoupon == null)
                        ? 0.0
                        : selectedCoupon.calculateDiscount(vatInclusiveSubtotal);
                double finalTotal = Math.max(0.0, itemsNet + totalVat + shippingFee - couponDiscount);

                if (Math.round(finalTotal * 100.0) != Math.round(confirmedTotal * 100.0)) {
                    Database.rollbackQuietly(conn);
                    System.out.printf(Locale.ROOT,
                            ANSI_YELLOW + "[NOTICE] Prices changed after you confirmed. Confirmed total: $%.2f, "
                            + "current total: $%.2f. No order was created." + ANSI_RESET + "%n",
                            confirmedTotal, finalTotal);
                    return CHECKOUT_PRICE_CHANGED;
                }

                if (!isWithinOrderAmountLimit(finalTotal, couponDiscount)) {
                    Database.rollbackQuietly(conn);
                    printOrderAmountLimitExceeded(finalTotal);
                    return -1;
                }

                int orderId = -1;
                try (PreparedStatement orderPs = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                    orderPs.setInt(1, user.getUserId());
                    orderPs.setDouble(2, finalTotal);
                    orderPs.setDouble(3, shippingFee);
                    orderPs.setDouble(4, couponDiscount);
                    if (selectedCoupon != null) {
                        orderPs.setInt(5, selectedCoupon.getCouponId());
                    } else {
                        orderPs.setNull(5, Types.INTEGER);
                    }
                    orderPs.executeUpdate();
                    try (ResultSet keys = orderPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            orderId = keys.getInt(1);
                        }
                    }
                }

                if (orderId <= 0) {
                    Database.rollbackQuietly(conn);
                    System.out.println(ANSI_RED + "[ERROR] Failed to create order record." + ANSI_RESET);
                    return -1;
                }

                try (PreparedStatement itemPs = conn.prepareStatement(insertItemSql);
                     PreparedStatement stockPs = conn.prepareStatement(decrementStockSql)) {
                    for (CartLineItem item : lockedItems) {
                        itemPs.setInt(1, orderId);
                        itemPs.setInt(2, item.productId);
                        itemPs.setString(3, item.productName);
                        itemPs.setInt(4, item.quantity);
                        itemPs.setDouble(5, item.unitPrice);
                        itemPs.setDouble(6, item.vatRate);
                        itemPs.executeUpdate();

                        stockPs.setInt(1, item.quantity);
                        stockPs.setInt(2, item.productId);
                        stockPs.setInt(3, item.quantity);
                        if (stockPs.executeUpdate() == 0) {
                            Database.rollbackQuietly(conn);
                            System.out.println(ANSI_RED + "[ERROR] Stock update failed for '"
                                    + item.productName + "'. Transaction rolled back." + ANSI_RESET);
                            return -1;
                        }
                    }
                }

                if (selectedCoupon != null) {
                    try (PreparedStatement markCouponPs = conn.prepareStatement(markCouponUsedSql)) {
                        markCouponPs.setInt(1, selectedCoupon.getCouponId());
                        markCouponPs.setInt(2, user.getUserId());
                        if (markCouponPs.executeUpdate() == 0) {
                            Database.rollbackQuietly(conn);
                            System.out.println(ANSI_RED
                                    + "[ERROR] Coupon could not be redeemed. Transaction rolled back."
                                    + ANSI_RESET);
                            return -1;
                        }
                    }
                    selectedCoupon.setUsed(true);
                }

                conn.commit();
                return orderId;
            } catch (SQLException e) {
                Database.rollbackQuietly(conn);
                System.err.println(ANSI_RED + "[DATABASE ERROR] Checkout failed and was rolled back: "
                        + e.getMessage() + ANSI_RESET);
                return -1;
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Database transaction error: "
                    + e.getMessage() + ANSI_RESET);
            return -1;
        }
    }

    /**
     * Checks whether the order amounts fit into the {@code DECIMAL(15, 2)} columns of the
     * {@code orders} table, so an oversized order is rejected with a clear message instead
     * of failing with a database error.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param finalTotal     Final total amount payable.
     * @param couponDiscount Coupon discount amount.
     * @return {@code true} if both amounts can be stored; {@code false} otherwise.
     */
    private boolean isWithinOrderAmountLimit(double finalTotal, double couponDiscount) {
        return finalTotal <= MAX_ORDER_AMOUNT && couponDiscount <= MAX_ORDER_AMOUNT;
    }

    /**
     * Explains to the customer that the order total exceeds the maximum storable amount
     * and that the shopping cart has been kept unchanged.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param finalTotal The rejected final total amount.
     */
    private void printOrderAmountLimitExceeded(double finalTotal) {
        System.out.printf(Locale.ROOT,
                ANSI_RED + "[ERROR] Order total $%.2f exceeds the maximum allowed order amount of $%.2f."
                + ANSI_RESET + "%n", finalTotal, MAX_ORDER_AMOUNT);
        System.out.println(ANSI_YELLOW + "No order was created and your cart items were kept. "
                + "Please reduce item quantities or split your purchase into smaller orders." + ANSI_RESET);
    }

    /**
     * Prints a formatted Cash on Delivery order receipt after successful checkout.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param orderId        Generated order ID.
     * @param user           Customer who placed the order.
     * @param summary        Order line items and subtotal summary.
     * @param selectedCoupon Applied coupon, or {@code null}.
     * @param couponDiscount Discount amount applied.
     * @param finalTotal     Final total amount payable on delivery.
     */
    private void printOrderReceipt(int orderId, User user, CartSummary summary,
                                   Coupon selectedCoupon, double couponDiscount, double finalTotal) {
        System.out.println();
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "               ORDER RECEIPT — DELIVERED (COD)" + ANSI_RESET);
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  Order ID       : #" + orderId + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  Customer       : " + user.getFullName()
                + " (@" + user.getUsername() + ")" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "  Payment Method : Cash on Delivery (COD)" + ANSI_RESET);
        System.out.println(ANSI_GREEN + "  Order Status   : Delivered" + ANSI_RESET);
        System.out.println(ANSI_BLUE
                + "  --------------------------------------------------------------" + ANSI_RESET);
        for (CartLineItem item : summary.items) {
            System.out.printf(Locale.ROOT, "  %dx %-30s (VAT %.0f%%) -> $%.2f%n",
                    item.quantity, truncate(item.productName, 30), item.vatRate, item.getLineTotal());
        }
        System.out.println(ANSI_BLUE
                + "  --------------------------------------------------------------" + ANSI_RESET);
        System.out.printf(Locale.ROOT, "  Shipping Fee   : %s%n",
                summary.shippingFee == 0.0 ? "FREE" : String.format(Locale.ROOT, "$%.2f", summary.shippingFee));
        System.out.printf(Locale.ROOT, "  Coupon Applied : %s (-$%.2f)%n",
                (selectedCoupon == null ? "None" : selectedCoupon.getCode()), couponDiscount);
        System.out.printf(Locale.ROOT, "  Total Paid     : %s$%.2f%s%n",
                ANSI_GREEN + ANSI_BOLD, finalTotal, ANSI_RESET);
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "================================================================" + ANSI_RESET);
    }

    /**
     * Runs the Wheel of Fortune mini-game: picks one of the 8 wheel slices at random,
     * persists the won polymorphic {@link Coupon} to the database (generating a new code if the
     * random one is already taken), and then shows the
     * spinning wheel via {@link ConsoleUI#playPrizeWheel(String[], int)}. Saving the coupon uses up one spin, because available
     * spins are calculated as {@code orders - coupons} (see {@link #getAvailableSpins(int)}).
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param user The logged-in {@link User} spinning the wheel.
     */
    private void spinWheelOfFortune(User user) {
        int spins = getAvailableSpins(user.getUserId());
        if (spins <= 0) {
            System.out.println(ANSI_YELLOW + "[INFO] You have no spins remaining." + ANSI_RESET);
            return;
        }

        // Wheel slices alternate: even index = percentage reward, odd index = fixed reward.
        // Every slice has the same chance (1/8), exactly like the previous random logic.
        String[] wheelLabels = buildWheelLabels();
        int winningIndex = random.nextInt(wheelLabels.length);
        int rewardSlot = winningIndex / 2;

        String code = generateUniqueCouponCode();
        Coupon prizeCoupon;
        if (winningIndex % 2 == 0) {
            prizeCoupon = new PercentageCoupon(0, user.getUserId(), code,
                    WHEEL_PERCENT_REWARDS[rewardSlot], false);
        } else {
            prizeCoupon = new FixedAmountCoupon(0, user.getUserId(), code,
                    WHEEL_FIXED_REWARDS[rewardSlot], false);
        }

        String insertSql = "INSERT INTO coupons (user_id, code, discount_type, discount_value, is_used) "
                + "VALUES (?, ?, ?, ?, FALSE)";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return;
            }
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                for (int attempt = 1; ; attempt++) {
                    ps.setInt(1, user.getUserId());
                    ps.setString(2, prizeCoupon.getCode());
                    ps.setString(3, prizeCoupon.getDiscountType());
                    ps.setDouble(4, prizeCoupon.getDiscountValue());
                    try {
                        ps.executeUpdate();
                        break;
                    } catch (SQLException e) {
                        if (e.getErrorCode() != MYSQL_DUPLICATE_ENTRY_ERROR || attempt >= MAX_COUPON_CODE_ATTEMPTS) {
                            throw e;
                        }
                        // The random code already exists, so try again with a new one.
                        prizeCoupon.setCode(generateUniqueCouponCode());
                    }
                }
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        prizeCoupon.setCouponId(keys.getInt(1));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Could not save your won coupon: "
                    + e.getMessage() + ANSI_RESET);
            return;
        }

        // The coupon is already saved; the animation only shows the wheel stopping on it.
        ConsoleUI.playPrizeWheel(wheelLabels, winningIndex);

        System.out.println();
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "  **************************************************************" + ANSI_RESET);
        System.out.println(ANSI_YELLOW + ANSI_BOLD
                + "     CONGRATULATIONS! YOU WON A COUPON!" + ANSI_RESET);
        System.out.println(ANSI_WHITE + "     Coupon Code : " + ANSI_CYAN + ANSI_BOLD
                + prizeCoupon.getCode() + ANSI_RESET);
        System.out.println(ANSI_WHITE + "     Reward      : " + ANSI_GREEN + ANSI_BOLD
                + prizeCoupon.getDescription() + " (" + prizeCoupon.getDiscountType() + ")" + ANSI_RESET);
        System.out.println(ANSI_GREEN + ANSI_BOLD
                + "  **************************************************************" + ANSI_RESET);
    }

    /**
     * Builds the 8 wheel slice labels in clockwise order, alternating percentage and
     * fixed rewards ({@code 5% OFF, $25 OFF, 10% OFF, $50 OFF, ...}).
     * {@link #WHEEL_PERCENT_REWARDS} and {@link #WHEEL_FIXED_REWARDS} must have the same length.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @return Wheel labels; index {@code 2k} is a percentage reward, {@code 2k + 1} a fixed reward.
     */
    private static String[] buildWheelLabels() {
        String[] labels = new String[WHEEL_PERCENT_REWARDS.length + WHEEL_FIXED_REWARDS.length];
        for (int i = 0; i < WHEEL_PERCENT_REWARDS.length; i++) {
            labels[2 * i] = String.format(Locale.ROOT, "%.0f%% OFF", WHEEL_PERCENT_REWARDS[i]);
            labels[2 * i + 1] = String.format(Locale.ROOT, "$%.0f OFF", WHEEL_FIXED_REWARDS[i]);
        }
        return labels;
    }

    /**
     * Calculates the user's remaining Wheel of Fortune spins from the database.
     * <p>
     * Every completed order earns one spin and every won coupon uses one spin, so
     * {@code spins = number of orders - number of coupons}. Because both values are
     * stored in MySQL, spins are no longer lost when the application is restarted.
     * </p>
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören</p>
     *
     * @param userId The user's ID.
     * @return Number of available spins (never negative; {@code 0} on database error).
     */
    private int getAvailableSpins(int userId) {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM orders WHERE customer_id = ?) AS order_count, "
                + "(SELECT COUNT(*) FROM coupons WHERE user_id = ?) AS coupon_count";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return 0;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int spins = rs.getInt("order_count") - rs.getInt("coupon_count");
                        return Math.max(0, spins);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Could not load your wheel spins: "
                    + e.getMessage() + ANSI_RESET);
        }
        return 0;
    }

    /**
     * Generates a random coupon code prefixed with {@code WHEEL-}. Uniqueness is guaranteed by
     * the {@code UNIQUE} constraint on {@code coupons.code}: if the code is already taken, the
     * caller catches the duplicate-entry error and asks for a new code.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Random uppercase coupon code string.
     */
    private String generateUniqueCouponCode() {
        StringBuilder sb = new StringBuilder("WHEEL-");
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    /**
     * Loads the user's coupons from the {@code coupons} table polymorphically as
     * {@link PercentageCoupon} or {@link FixedAmountCoupon} instances.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId     Owner user ID.
     * @param unusedOnly If {@code true}, returns only unused coupons ({@code is_used = FALSE}).
     * @return A {@link List} of polymorphic {@link Coupon} objects.
     */
    private List<Coupon> getUserCoupons(int userId, boolean unusedOnly) {
        List<Coupon> coupons = new ArrayList<>();
        String sql = unusedOnly
                ? "SELECT coupon_id, user_id, code, discount_type, discount_value, is_used "
                  + "FROM coupons WHERE user_id = ? AND is_used = FALSE ORDER BY coupon_id DESC"
                : "SELECT coupon_id, user_id, code, discount_type, discount_value, is_used "
                  + "FROM coupons WHERE user_id = ? ORDER BY is_used ASC, coupon_id DESC";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return coupons;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int couponId = rs.getInt("coupon_id");
                        int ownerId = rs.getInt("user_id");
                        String code = rs.getString("code");
                        String type = rs.getString("discount_type");
                        double value = rs.getDouble("discount_value");
                        boolean isUsed = rs.getBoolean("is_used");

                        if ("PERCENT".equalsIgnoreCase(type)) {
                            coupons.add(new PercentageCoupon(couponId, ownerId, code, value, isUsed));
                        } else {
                            coupons.add(new FixedAmountCoupon(couponId, ownerId, code, value, isUsed));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load coupons: "
                    + e.getMessage() + ANSI_RESET);
        }
        return coupons;
    }

    /**
     * Queries distinct active products purchased by the user so only legitimately
     * purchased items can be rated.
     *
     * <p>Author: İsmet Hancıoğlu | Updated by: Efe Deniz Işıkören, Berkay Kutlu</p>
     *
     * @param userId User ID of the buyer.
     * @return List of {@link PurchasedProductOption} items.
     */
    private List<PurchasedProductOption> getPurchasedProductsForRating(int userId) {
        List<PurchasedProductOption> options = new ArrayList<>();
        String sql = "SELECT p.product_id, "
                + "COALESCE("
                + "(SELECT NULLIF(oi2.product_name, '') "
                + "FROM order_items oi2 "
                + "INNER JOIN orders o2 ON oi2.order_id = o2.order_id "
                + "WHERE o2.customer_id = ? AND oi2.product_id = p.product_id "
                + "ORDER BY o2.created_at DESC, oi2.item_id DESC "
                + "LIMIT 1), "
                + "p.name, "
                + "'[Deleted Product]') AS product_name, "
                + "p.avg_rating, COALESCE(r.score, 0) AS user_score "
                + "FROM products p "
                + "LEFT JOIN ratings r ON r.product_id = p.product_id AND r.user_id = ? "
                + "WHERE EXISTS ("
                + "SELECT 1 FROM orders o "
                + "INNER JOIN order_items oi ON o.order_id = oi.order_id "
                + "WHERE o.customer_id = ? AND oi.product_id = p.product_id"
                + ") "
                + "ORDER BY p.product_id ASC";

        try (Connection conn = Database.getConnection()) {
            if (conn == null) {
                return options;
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.setInt(3, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        options.add(new PurchasedProductOption(
                                rs.getInt("product_id"),
                                rs.getString("product_name"),
                                rs.getDouble("avg_rating"),
                                rs.getInt("user_score")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println(ANSI_RED + "[DATABASE ERROR] Failed to load purchased products: "
                    + e.getMessage() + ANSI_RESET);
        }
        return options;
    }

    /**
     * Returns or creates the in-memory shopping cart map for the specified user.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId The user's ID.
     * @return Mutable {@link Map} of {@code productId -> quantity}.
     */
    private Map<Integer, Integer> getOrCreateCart(int userId) {
        return userCarts.computeIfAbsent(userId, k -> new LinkedHashMap<>());
    }

    /**
     * Truncates a string to fit fixed-width console tables cleanly.
     *
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param text   Input string.
     * @param maxLen Maximum display width.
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
