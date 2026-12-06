import java.util.Locale;

/**
 * Percentage-based discount coupon ({@code discount_type = 'PERCENT'}).
 * <p>
 * Deducts a percentage of the eligible order amount, capped so the discount
 * never exceeds the order total and never becomes negative.
 * </p>
 *
 * @author İsmet Hancıoğlu
 */
public class PercentageCoupon extends Coupon {

    /**
     * Constructs an empty {@code PercentageCoupon} instance.
     * <p>Author: İsmet Hancıoğlu</p>
     */
    public PercentageCoupon() {
        super();
    }

    /**
     * Constructs a {@code PercentageCoupon} with the specified coupon details.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param couponId      Unique coupon ID.
     * @param userId        Owner user ID.
     * @param code          Unique coupon code.
     * @param discountValue Discount percentage within {@code (0, 100]}.
     * @param used          {@code true} if already redeemed; {@code false} otherwise.
     */
    public PercentageCoupon(int couponId, int userId, String code, double discountValue, boolean used) {
        super(couponId, userId, code, discountValue, used);
    }

    /**
     * Sets the percentage discount value, clamping values above {@code 100.0} to {@code 100.0}.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param discountValue Positive percentage value in {@code (0, 100]}.
     */
    @Override
    public void setDiscountValue(double discountValue) {
        if (!Double.isNaN(discountValue) && !Double.isInfinite(discountValue) && discountValue > 0.0) {
            super.setDiscountValue(Math.min(100.0, discountValue));
        }
    }

    /**
     * Calculates the percentage discount for the specified order amount.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @param amount Eligible order amount before discount.
     * @return {@code amount * (getDiscountValue() / 100.0)}, capped at {@code amount} and at least {@code 0.0}.
     */
    @Override
    public double calculateDiscount(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0.0) {
            return 0.0;
        }
        double discount = amount * (getDiscountValue() / 100.0);
        return Math.max(0.0, Math.min(discount, amount));
    }

    /**
     * Returns the database discount type identifier for percentage coupons.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return {@code "PERCENT"}.
     */
    @Override
    public String getDiscountType() {
        return "PERCENT";
    }

    /**
     * Returns a human-readable description of this percentage coupon.
     * <p>Author: İsmet Hancıoğlu</p>
     *
     * @return Formatted string such as {@code "15% OFF"} or {@code "12.50% OFF"}.
     */
    @Override
    public String getDescription() {
        double val = getDiscountValue();
        if (val == Math.rint(val)) {
            return String.format(Locale.ROOT, "%.0f%% OFF", val);
        }
        return String.format(Locale.ROOT, "%.2f%% OFF", val);
    }
}
