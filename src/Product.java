import java.util.Locale;

/**
 * Encapsulated domain model representing a product in the e-commerce catalog,
 * mapped to the {@code products} database table.
 * <p>
 * Enforces non-negative price and stock values, valid VAT percentages (0-100),
 * valid rating bounds (0-5), and provides human-readable display helpers for
 * product categories and conditions.
 * </p>
 *
 * @author Emir Gündoğdu
 * @author Berkay Kutlu
 */
public class Product {

    /** Database enum value for the Home and Furniture category. */
    public static final String CATEGORY_HOME_AND_FURNITURE = "HOME_AND_FURNITURE";

    /** Database enum value for the Stationery and Office category. */
    public static final String CATEGORY_STATIONERY_AND_OFFICE = "STATIONERY_AND_OFFICE";

    /** Database enum value for the Electronics category. */
    public static final String CATEGORY_ELECTRONICS = "ELECTRONICS";

    /** Database enum value for brand-new product condition. */
    public static final String CONDITION_NEW = "NEW";

    /** Database enum value for second-hand product condition. */
    public static final String CONDITION_SECOND_HAND = "SECOND_HAND";

    /** Unique product identifier in the database. */
    private int productId;

    /** User ID of the seller who listed this product. */
    private int sellerId;

    /** Product name (UTF-8 / Turkish characters supported). */
    private String name;

    /** Product category enum string. */
    private String category;

    /** Unit price excluding VAT. */
    private double price;

    /** Product condition enum string ({@code NEW} or {@code SECOND_HAND}). */
    private String conditionType;

    /** Value-Added Tax percentage (0.00 to 100.00). */
    private double vatRate;

    /** Available stock quantity. */
    private int stockQuantity;

    /** Average customer rating (0.00 to 5.00). */
    private double avgRating;

    /** Optional username of the seller for catalog display purposes. */
    private String sellerUsername;

    /** Whether this product has been soft-deleted (archived) from the active catalog. */
    private boolean archived;

    /**
     * Constructs an empty {@code Product} instance with safe default values.
     * <p>Author: Emir Gündoğdu | Updated by: Berkay Kutlu</p>
     */
    public Product() {
        this.productId = 0;
        this.sellerId = 0;
        this.name = "";
        this.category = CATEGORY_HOME_AND_FURNITURE;
        this.price = 0.0;
        this.conditionType = CONDITION_NEW;
        this.vatRate = 20.0;
        this.stockQuantity = 0;
        this.avgRating = 0.0;
        this.sellerUsername = "";
        this.archived = false;
    }

    /**
     * Constructs a {@code Product} instance without a seller username.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param productId     Unique product ID.
     * @param sellerId      Seller's user ID.
     * @param name          Product name.
     * @param category      Category enum string.
     * @param price         Unit price excluding VAT.
     * @param conditionType Condition enum string ({@code NEW} or {@code SECOND_HAND}).
     * @param vatRate       VAT rate percentage (0-100).
     * @param stockQuantity Available stock quantity.
     * @param avgRating     Average rating (0-5).
     */
    public Product(int productId, int sellerId, String name, String category,
                   double price, String conditionType, double vatRate,
                   int stockQuantity, double avgRating) {
        this(productId, sellerId, name, category, price, conditionType,
                vatRate, stockQuantity, avgRating, "");
    }

    /**
     * Constructs a {@code Product} instance including the seller's username for catalog display.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param productId      Unique product ID.
     * @param sellerId       Seller's user ID.
     * @param name           Product name.
     * @param category       Category enum string.
     * @param price          Unit price excluding VAT.
     * @param conditionType  Condition enum string ({@code NEW} or {@code SECOND_HAND}).
     * @param vatRate        VAT rate percentage (0-100).
     * @param stockQuantity  Available stock quantity.
     * @param avgRating      Average rating (0-5).
     * @param sellerUsername Seller's username.
     */
    public Product(int productId, int sellerId, String name, String category,
                   double price, String conditionType, double vatRate,
                   int stockQuantity, double avgRating, String sellerUsername) {
        this();
        setProductId(productId);
        setSellerId(sellerId);
        setName(name);
        setCategory(category);
        setPrice(price);
        setConditionType(conditionType);
        setVatRate(vatRate);
        setStockQuantity(stockQuantity);
        setAvgRating(avgRating);
        setSellerUsername(sellerUsername);
    }

    /**
     * Returns the unique product ID.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return The {@code product_id} value.
     */
    public int getProductId() {
        return productId;
    }

    /**
     * Sets the unique product ID.
     * Negative values are ignored.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param productId Product ID to assign (0 or positive).
     */
    public void setProductId(int productId) {
        if (productId >= 0) {
            this.productId = productId;
        }
    }

    /**
     * Returns the seller's user ID.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return The {@code seller_id} value.
     */
    public int getSellerId() {
        return sellerId;
    }

    /**
     * Sets the seller's user ID.
     * Negative values are ignored.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param sellerId Seller user ID to assign (0 or positive).
     */
    public void setSellerId(int sellerId) {
        if (sellerId >= 0) {
            this.sellerId = sellerId;
        }
    }

    /**
     * Returns the product name.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Product name.
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the product name.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param name Product name to assign.
     */
    public void setName(String name) {
        this.name = (name == null) ? "" : name.trim();
    }

    /**
     * Returns the database category enum string.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Category enum value.
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the product category if it matches one of the three valid categories.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param category Category enum string ({@code HOME_AND_FURNITURE},
     *                 {@code STATIONERY_AND_OFFICE}, or {@code ELECTRONICS}).
     */
    public void setCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return;
        }
        String normalized = category.trim().toUpperCase(Locale.ROOT);
        if (CATEGORY_HOME_AND_FURNITURE.equals(normalized)
                || CATEGORY_STATIONERY_AND_OFFICE.equals(normalized)
                || CATEGORY_ELECTRONICS.equals(normalized)) {
            this.category = normalized;
        }
    }

    /**
     * Returns the product unit price (excluding VAT).
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Unit price.
     */
    public double getPrice() {
        return price;
    }

    /**
     * Sets the product unit price.
     * Rejects negative, {@code NaN}, and infinite values.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param price Unit price to assign (&gt;= 0).
     */
    public void setPrice(double price) {
        if (!Double.isNaN(price) && !Double.isInfinite(price) && price >= 0.0) {
            this.price = price;
        }
    }

    /**
     * Returns the database condition enum string.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Condition enum value ({@code NEW} or {@code SECOND_HAND}).
     */
    public String getConditionType() {
        return conditionType;
    }

    /**
     * Sets the product condition if it matches {@code NEW} or {@code SECOND_HAND}.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param conditionType Condition enum string.
     */
    public void setConditionType(String conditionType) {
        if (conditionType == null || conditionType.trim().isEmpty()) {
            return;
        }
        String normalized = conditionType.trim().toUpperCase(Locale.ROOT);
        if (CONDITION_NEW.equals(normalized) || CONDITION_SECOND_HAND.equals(normalized)) {
            this.conditionType = normalized;
        }
    }

    /**
     * Returns the VAT rate percentage.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return VAT rate (0.0 to 100.0).
     */
    public double getVatRate() {
        return vatRate;
    }

    /**
     * Sets the VAT rate percentage within {@code [0, 100]}.
     * Out-of-range, {@code NaN}, or infinite values are ignored.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param vatRate VAT percentage to assign.
     */
    public void setVatRate(double vatRate) {
        if (!Double.isNaN(vatRate) && !Double.isInfinite(vatRate)
                && vatRate >= 0.0 && vatRate <= 100.0) {
            this.vatRate = vatRate;
        }
    }

    /**
     * Returns the available stock quantity.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Stock count.
     */
    public int getStockQuantity() {
        return stockQuantity;
    }

    /**
     * Sets the available stock quantity.
     * Negative values are ignored.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param stockQuantity Stock quantity to assign (&gt;= 0).
     */
    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity >= 0) {
            this.stockQuantity = stockQuantity;
        }
    }

    /**
     * Returns the average product rating.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Average rating (0.00 to 5.00).
     */
    public double getAvgRating() {
        return avgRating;
    }

    /**
     * Sets the average product rating within {@code [0, 5]}.
     * Out-of-range, {@code NaN}, or infinite values are ignored.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param avgRating Average rating to assign.
     */
    public void setAvgRating(double avgRating) {
        if (!Double.isNaN(avgRating) && !Double.isInfinite(avgRating)
                && avgRating >= 0.0 && avgRating <= 5.0) {
            this.avgRating = avgRating;
        }
    }

    /**
     * Returns the seller's username associated with this product.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Seller username, or an empty string if not loaded.
     */
    public String getSellerUsername() {
        return sellerUsername;
    }

    /**
     * Sets the seller's username for catalog display.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param sellerUsername Seller username to assign.
     */
    public void setSellerUsername(String sellerUsername) {
        this.sellerUsername = (sellerUsername == null) ? "" : sellerUsername.trim();
    }

    /**
     * Returns whether this product has been archived (soft-deleted).
     * <p>Author: Berkay Kutlu</p>
     *
     * @return {@code true} if archived; {@code false} if active in the catalog.
     */
    public boolean isArchived() {
        return archived;
    }

    /**
     * Sets whether this product is archived (soft-deleted).
     * <p>Author: Berkay Kutlu</p>
     *
     * @param archived {@code true} to mark archived; {@code false} for active.
     */
    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    /**
     * Returns the human-readable category name for display in the console UI.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return {@code "Home and Furniture"}, {@code "Stationery and Office"}, or {@code "Electronics"}.
     */
    public String getCategoryDisplayName() {
        return formatCategoryDisplayName(this.category);
    }

    /**
     * Converts a database category enum string into a human-readable display name.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param category Database category string.
     * @return Formatted category name, or {@code "Unknown"} if unrecognized.
     */
    public static String formatCategoryDisplayName(String category) {
        if (category == null) {
            return "Unknown";
        }
        switch (category.trim().toUpperCase(Locale.ROOT)) {
            case CATEGORY_HOME_AND_FURNITURE:
                return "Home and Furniture";
            case CATEGORY_STATIONERY_AND_OFFICE:
                return "Stationery and Office";
            case CATEGORY_ELECTRONICS:
                return "Electronics";
            default:
                return category;
        }
    }

    /**
     * Returns the human-readable product condition name for display in the console UI.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return {@code "New"} or {@code "Second-Hand"}.
     */
    public String getConditionDisplayName() {
        return formatConditionDisplayName(this.conditionType);
    }

    /**
     * Converts a database condition enum string into a human-readable display name.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @param conditionType Database condition string.
     * @return {@code "New"}, {@code "Second-Hand"}, or the original value if unrecognized.
     */
    public static String formatConditionDisplayName(String conditionType) {
        if (conditionType == null) {
            return "Unknown";
        }
        switch (conditionType.trim().toUpperCase(Locale.ROOT)) {
            case CONDITION_NEW:
                return "New";
            case CONDITION_SECOND_HAND:
                return "Second-Hand";
            default:
                return conditionType;
        }
    }

    /**
     * Calculates the VAT-inclusive unit price of this product.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Price including VAT.
     */
    public double getPriceWithVat() {
        return price * (1.0 + (vatRate / 100.0));
    }

    /**
     * Returns a concise string summary of the product.
     * <p>Author: Emir Gündoğdu</p>
     *
     * @return Formatted product summary string.
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT,
                "Product{id=%d, name='%s', category='%s', price=%.2f, condition='%s', vat=%.2f%%, stock=%d, rating=%.2f}",
                productId, name, category, price, conditionType, vatRate, stockQuantity, avgRating);
    }
}
