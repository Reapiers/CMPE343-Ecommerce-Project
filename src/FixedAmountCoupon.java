import java.util.Locale;

/**
 * Fixed-amount discount coupon ({@code discount_type = 'FIXED'}).
 * <p>
 * Deducts a fixed currency amount from the eligible order amount, capped
 * at {@code amount} so the final payable total never drops below zero.
 * </p>
 *
 * @author İsmet Hancıoğlu
 */
public class FixedAmountCoupon extends Coupon {

    /**
     * Constructs an empty {@code FixedAmountCoupon} instance.
     * <p>Author: İsmet Hancıoğlu</p>
     */
    public FixedAmountCoupon() {
        super();
    }

    /**
     * Constructs a {@code FixedAmountCoupon} with the specified coupon details.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param couponId      Unique coupon ID.
     * @param userId        Owner user ID.
     * @param code          Unique coupon code.
     * @param discountValue Fixed discount amount (&gt; 0).
     * @param used          {@code true} if already redeemed; {@code false} otherwise.
     */
    public FixedAmountCoupon(int couponId, int userId, String code, double discountValue, boolean used) {
        super(couponId, userId, code, discountValue, used);
    }

    /**
     * Calculates the fixed discount for the specified order amount.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param amount Eligible order amount before discount.
     * @return {@code Math.min(getDiscountValue(), amount)}, never negative.
     */
    @Override
    public double calculateDiscount(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(getDiscountValue(), amount));
    }

    /**
     * Returns the database discount type identifier for fixed-amount coupons.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return {@code "FIXED"}.
     */
    @Override
    public String getDiscountType() {
        return "FIXED";
    }

    /**
     * Returns a human-readable description of this fixed-amount coupon.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Formatted string such as {@code "$50.00 OFF"}.
     */
    @Override
    public String getDescription() {
        return String.format(Locale.ROOT, "$%.2f OFF", getDiscountValue());
    }
}
