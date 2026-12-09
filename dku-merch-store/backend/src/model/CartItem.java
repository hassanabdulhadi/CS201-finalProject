package model;

import util.Json;

/**
 * CartItem - one line in the shopping cart: a product, the choices made, and a quantity.
 * The same T-shirt in Blue / M and in White / L are two different cart lines.
 */
public class CartItem {

    private final Product product;
    private final String color;    // "" when the product has no colour choice
    private final String size;     // "" when the product has no sizes
    private final String option;   // "" when the product has no other options
    private int quantity;

    public CartItem(Product product, String color, String size, String option, int quantity) {
        this.product = product;
        this.color = color;
        this.size = size;
        this.option = option;
        this.quantity = quantity;
    }

    /** A unique name for this line, e.g. "classic-t-shirt|Blue|M|". */
    public String getKey() {
        return makeKey(product, color, size, option);
    }

    public static String makeKey(Product product, String color, String size, String option) {
        return product.getId() + "|" + color + "|" + size + "|" + option;
    }

    public Product getProduct() { return product; }
    public String getColor() { return color; }
    public String getSize() { return size; }
    public String getOption() { return option; }
    public int getQuantity() { return quantity; }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getUnitPriceCents() {
        return product.priceFor(option);
    }

    public int getLineTotalCents() {
        return getUnitPriceCents() * quantity;
    }

    /** True when the unit price is the low end of a range that the store confirms. */
    public boolean isEstimate() {
        return product.priceIsEstimate();
    }

    /** The choices in words, e.g. "Blue · M". */
    public String variantLabel() {
        StringBuilder label = new StringBuilder();
        for (String part : new String[] {color, size, option}) {
            if (!part.isEmpty()) {
                if (label.length() > 0) {
                    label.append(" · ");
                }
                label.append(part);
            }
        }
        return label.toString();
    }

    public CartItem copy() {
        return new CartItem(product, color, size, option, quantity);
    }

    public String toJson() {
        return new Json()
                .put("key", getKey())
                .putRaw("product", product.toJson())
                .put("color", color)
                .put("size", size)
                .put("option", option)
                .put("variant", variantLabel())
                .put("quantity", quantity)
                .put("unitPrice", getUnitPriceCents())
                .put("lineTotal", getLineTotalCents())
                .put("estimate", isEstimate())
                .build();
    }
}
