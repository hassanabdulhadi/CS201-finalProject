package model;

import util.Json;

/**
 * Product - one item from the DKU Store catalogue (a T-shirt, a notebook, a teddy bear, ...).
 *
 * Prices are stored in FEN as an int (6800 = ¥68.00). Whole numbers avoid rounding
 * problems like 0.1 + 0.2 = 0.30000000000000004.
 *
 * A product can have up to three kinds of choice, all taken from the catalogue:
 *   colors   e.g. White / Blue
 *   sizes    e.g. S to 3XL (apparel)
 *   options  anything else, with its own label, e.g. "Capacity": 650 ml / 850 ml
 * When the catalogue gives a separate price for each option, optionPrices holds them.
 * When it only gives a range (e.g. ¥8 – ¥9) without saying which option costs what,
 * priceCents is the low end, maxPriceCents the high end, and the cart marks the line
 * as "from" because the store confirms the final price.
 */
public class Product {

    private final String id;
    private final String code;           // the catalogue's product code, e.g. "42-00004"
    private final String name;
    private final String categoryId;
    private final String categoryName;
    private final int priceCents;        // lowest price
    private final int maxPriceCents;     // highest price (same as priceCents when there is one price)
    private final String description;
    private final String[] details;
    private final String[] images;       // paths under frontend/, first one is the main photo
    private final String[] colors;       // empty = no colour choice
    private final String[] sizes;        // empty = no size choice
    private final String optionLabel;    // e.g. "Design" ("" when there are no options)
    private final String[] options;
    private final int[] optionPrices;    // empty, or one price per option
    private final String[][] sizeChart;  // measurement table in cm (empty when the catalogue has none)
    private final String badge;          // "New" or ""
    private final boolean featured;

    public Product(String id, String code, String name, String categoryId, String categoryName,
                   int priceCents, int maxPriceCents, String description, String[] details, String[] images,
                   String[] colors, String[] sizes, String optionLabel, String[] options, int[] optionPrices,
                   String[][] sizeChart, String badge, boolean featured) {
        if (optionPrices.length != 0 && optionPrices.length != options.length) {
            throw new IllegalArgumentException(id + ": need one price per option");
        }
        this.id = id;
        this.code = code;
        this.name = name;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.priceCents = priceCents;
        this.maxPriceCents = Math.max(priceCents, maxPriceCents);
        this.description = description;
        this.details = details;
        this.images = images;
        this.colors = colors;
        this.sizes = sizes;
        this.optionLabel = optionLabel;
        this.options = options;
        this.optionPrices = optionPrices;
        this.sizeChart = sizeChart;
        this.badge = badge;
        this.featured = featured;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public int getPriceCents() { return priceCents; }
    public boolean isFeatured() { return featured; }
    public boolean isNew() { return badge.equals("New"); }
    public String getMainImage() { return images.length > 0 ? images[0] : ""; }

    public boolean hasColors() { return colors.length > 0; }
    public boolean hasSizes() { return sizes.length > 0; }
    public boolean hasOptions() { return options.length > 0; }

    /** True when the shopper must pick something before adding to the cart. */
    public boolean needsChoice() {
        return colors.length > 1 || sizes.length > 1 || options.length > 1;
    }

    public boolean offersColor(String color) { return contains(colors, color); }
    public boolean offersSize(String size) { return contains(sizes, size); }
    public boolean offersOption(String option) { return contains(options, option); }

    /** The price of one unit with this option chosen. */
    public int priceFor(String option) {
        for (int i = 0; i < optionPrices.length; i++) {
            if (options[i].equals(option)) {
                return optionPrices[i];
            }
        }
        return priceCents;
    }

    /**
     * True when the price is only known as a range (e.g. ¥8 – ¥9) and the catalogue does not say
     * which option costs what. The cart then charges the low end and labels it "from".
     */
    public boolean priceIsEstimate() {
        return maxPriceCents > priceCents && optionPrices.length == 0;
    }

    /** The only choice (if a product comes in one colour, that colour is used automatically). */
    public String defaultColor() { return colors.length == 1 ? colors[0] : ""; }
    public String defaultSize() { return sizes.length == 1 ? sizes[0] : ""; }
    public String defaultOption() { return options.length == 1 ? options[0] : ""; }

    /** All the text a shopper might search for, in lower case. Used by linear search. */
    public String searchText() {
        return (name + " " + code + " " + categoryName + " " + description + " " + badge + " "
                + String.join(" ", colors) + " " + String.join(" ", options) + " " + String.join(" ", details))
                .toLowerCase();
    }

    private static boolean contains(String[] values, String value) {
        for (String v : values) {
            if (v.equals(value)) {
                return true;
            }
        }
        return false;
    }

    public String toJson() {
        StringBuilder prices = new StringBuilder("[");
        for (int i = 0; i < optionPrices.length; i++) {
            prices.append(i == 0 ? "" : ",").append(optionPrices[i]);
        }
        prices.append("]");

        StringBuilder chart = new StringBuilder("[");
        for (int r = 0; r < sizeChart.length; r++) {
            chart.append(r == 0 ? "" : ",").append(Json.stringArray(sizeChart[r]));
        }
        chart.append("]");

        return new Json()
                .put("id", id)
                .put("code", code)
                .put("name", name)
                .put("category", categoryId)
                .put("categoryName", categoryName)
                .put("price", priceCents)
                .put("maxPrice", maxPriceCents)
                .put("priceIsEstimate", priceIsEstimate())
                .put("description", description)
                .putStrings("details", details)
                .putStrings("images", images)
                .putStrings("colors", colors)
                .putStrings("sizes", sizes)
                .put("optionLabel", optionLabel)
                .putStrings("options", options)
                .putRaw("optionPrices", prices.toString())
                .putRaw("sizeChart", chart.toString())
                .put("needsChoice", needsChoice())
                .put("badge", badge)
                .put("featured", featured)
                .build();
    }
}
