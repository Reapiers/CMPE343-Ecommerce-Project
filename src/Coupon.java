import java.util.Locale;

/**
 * Abstract base class representing a discount coupon in the e-commerce system,
 * mapped to the {@code coupons} database table.
 * <p>
 * Demonstrates polymorphism and abstraction across discount strategies: subclasses
 * ({@link PercentageCoupon} and {@link FixedAmountCoupon}) implement their own
 * {@link #calculateDiscount(double)}, {@link #getDiscountType()}, and
 * {@link #getDescription()} behavior.
 * </p>
 *
 * @author İsmet Hancıoğlu
 */
public abstract class Coupon {

    /** Unique coupon identifier in the database. */
    private int couponId;

    /** User ID of the customer who owns this coupon. */
    private int userId;

    /** Unique coupon redemption code (e.g., {@code WHEEL-84A2F9}). */
    private String code;

    /** Discount magnitude (percentage 1-100 or fixed currency amount). */
    private double discountValue;

    /** Whether this coupon has already been redeemed. */
    private boolean used;

    /**
     * Constructs an empty {@code Coupon} instance with safe default values.
     * <p>Author: İsmet Hancıoğlu</p>
     */
    protected Coupon() {
        this.couponId = 0;
        this.userId = 0;
        this.code = "";
        this.discountValue = 0.0;
        this.used = false;
    }

    /**
     * Constructs a {@code Coupon} instance with the specified details.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param couponId      Unique coupon ID.
     * @param userId        Owner user ID.
     * @param code          Unique coupon code.
     * @param discountValue Positive discount value.
     * @param used          {@code true} if already redeemed; {@code false} otherwise.
     */
    protected Coupon(int couponId, int userId, String code, double discountValue, boolean used) {
        this();
        setCouponId(couponId);
        setUserId(userId);
        setCode(code);
        setDiscountValue(discountValue);
        setUsed(used);
    }

    /**
     * Returns the unique coupon ID.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return The {@code coupon_id} value.
     */
    public int getCouponId() {
        return couponId;
    }

    /**
     * Sets the unique coupon ID.
     * Negative values are ignored.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param couponId Coupon ID to assign (0 or positive).
     */
    public void setCouponId(int couponId) {
        if (couponId >= 0) {
            this.couponId = couponId;
        }
    }

    /**
     * Returns the owner user's ID.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return The {@code user_id} value.
     */
    public int getUserId() {
        return userId;
    }

    /**
     * Sets the owner user's ID.
     * Negative values are ignored.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param userId Owner user ID to assign (0 or positive).
     */
    public void setUserId(int userId) {
        if (userId >= 0) {
            this.userId = userId;
        }
    }

    /**
     * Returns the coupon code.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Uppercase coupon code string.
     */
    public String getCode() {
        return code;
    }

    /**
     * Sets the coupon code normalized with {@link Locale#ROOT}.
     * Defaults to an empty string if {@code null} is passed.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param code Coupon code string.
     */
    public void setCode(String code) {
        this.code = (code == null) ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Returns the numeric discount value.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Discount percentage or fixed amount.
     */
    public double getDiscountValue() {
        return discountValue;
    }

    /**
     * Sets the numeric discount value.
     * Rejects non-positive, {@code NaN}, and infinite values.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param discountValue Positive discount value.
     */
    public void setDiscountValue(double discountValue) {
        if (!Double.isNaN(discountValue) && !Double.isInfinite(discountValue) && discountValue > 0.0) {
            this.discountValue = discountValue;
        }
    }

    /**
     * Returns whether this coupon has already been used.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return {@code true} if redeemed; {@code false} if still available.
     */
    public boolean isUsed() {
        return used;
    }

    /**
     * Updates the redemption status of this coupon.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param used {@code true} to mark as used; {@code false} otherwise.
     */
    public void setUsed(boolean used) {
        this.used = used;
    }

    /**
     * Calculates the discount amount applicable to the given order amount.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param amount Eligible order amount before discount.
     * @return Non-negative discount amount capped at {@code amount}.
     */
    public abstract double calculateDiscount(double amount);

    /**
     * Returns the database enum identifier for this coupon type.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return {@code "PERCENT"} or {@code "FIXED"}.
     */
    public abstract String getDiscountType();

    /**
     * Returns a concise, human-readable description of the coupon benefit.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Formatted description (e.g., {@code "15% OFF"} or {@code "$50.00 OFF"}).
     */
    public abstract String getDescription();

    /**
     * Returns a string summary of the coupon.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Formatted coupon summary string.
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT,
                "Coupon{id=%d, code='%s', type='%s', value=%.2f, used=%s}",
                couponId, code, getDiscountType(), discountValue, used);
    }
}