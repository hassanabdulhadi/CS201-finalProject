package model;

import datastructures.MyArrayList;
import util.Json;

/**
 * GiftSet - one of the catalogue's gift set recommendations, e.g. "Welcome Package".
 *
 * A set is not a product of its own: it is a list of ordinary products (as CartItems,
 * so each one already has its colour / option chosen). Adding the set to the cart adds
 * each of those products. The total is just the sum of their prices, which matches the
 * catalogue's "estimated total" for every set.
 */
public class GiftSet {

    private final String id;
    private final String name;
    private final String description;
    private final MyArrayList<CartItem> items;

    public GiftSet(String id, String name, String description, MyArrayList<CartItem> items) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.items = items;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public MyArrayList<CartItem> getItems() { return items; }

    public int totalCents() {
        int total = 0;
        for (CartItem item : items) {
            total += item.getLineTotalCents();
        }
        return total;
    }

    public String toJson() {
        MyArrayList<String> itemJson = new MyArrayList<>();
        for (CartItem item : items) {
            itemJson.add(item.toJson());
        }
        return new Json()
                .put("id", id)
                .put("name", name)
                .put("description", description)
                .putRaw("items", Json.array(itemJson))
                .put("total", totalCents())
                .build();
    }
}
