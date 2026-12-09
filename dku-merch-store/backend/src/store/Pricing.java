package store;

/**
 * Pricing - the money rules, kept in one place so the cart page, the checkout page and the
 * placed order all agree on the numbers.
 *
 * Both rules come from the DKU Store catalogue ("Stock & Ordering"):
 *   - Paying with a DKU card gives 10% off all products.
 *   - Orders are collected in store, or delivered; the store confirms any delivery cost,
 *     so no delivery fee is added here.
 * Catalogue prices are final shelf prices, so no tax is added either.
 */
public class Pricing {

    public static final int DKU_CARD_PERCENT_OFF = 10;
    public static final String DKU_CARD = "DKU Card";

    /** Only allow the two methods we know about. */
    public static String normalizeMethod(String method) {
        return "delivery".equals(method) ? "delivery" : "pickup";
    }

    public static boolean isDkuCard(String payment) {
        return DKU_CARD.equals(payment);
    }

    /** 10% of the subtotal when paying with a DKU card, rounded to the nearest fen. */
    public static int discountCents(int subtotalCents, String payment) {
        if (!isDkuCard(payment)) {
            return 0;
        }
        return (int) Math.round(subtotalCents * DKU_CARD_PERCENT_OFF / 100.0);
    }
}
