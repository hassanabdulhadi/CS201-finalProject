package model;

import datastructures.MyArrayList;
import util.Json;

/** Order - a placed (simulated) order. It waits in the OrderQueue until processed. */
public class Order {

    public static final String WAITING = "Waiting";
    public static final String PROCESSED = "Processed";

    private final String id;
    private final String customerName;
    private final String email;
    private final String address;
    private final String fulfilment;       // "pickup" or "delivery"
    private final String paymentMethod;
    private final MyArrayList<CartItem> items;
    private final int subtotalCents;
    private final int discountCents;
    private final int totalCents;
    private final boolean hasEstimates;    // true if some prices are "from" prices the store confirms
    private final long placedAt;

    private String status = WAITING;
    private long processedAt = 0;

    public Order(String id, String customerName, String email, String address, String fulfilment,
                 String paymentMethod, MyArrayList<CartItem> items, int subtotalCents, int discountCents) {
        this.id = id;
        this.customerName = customerName;
        this.email = email;
        this.address = address;
        this.fulfilment = fulfilment;
        this.paymentMethod = paymentMethod;
        this.items = items;
        this.subtotalCents = subtotalCents;
        this.discountCents = discountCents;
        this.totalCents = subtotalCents - discountCents;
        boolean estimates = false;
        for (CartItem item : items) {
            estimates = estimates || item.isEstimate();
        }
        this.hasEstimates = estimates;
        this.placedAt = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getStatus() { return status; }

    public void markProcessed() {
        status = PROCESSED;
        processedAt = System.currentTimeMillis();
    }

    public int itemCount() {
        int count = 0;
        for (CartItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    /** queuePosition: 1 = next in line, 0 = already processed. */
    public String toJson(int queuePosition) {
        MyArrayList<String> itemJson = new MyArrayList<>();
        for (CartItem item : items) {
            itemJson.add(item.toJson());
        }
        return new Json()
                .put("id", id)
                .put("customerName", customerName)
                .put("email", email)
                .put("address", address)
                .put("fulfilment", fulfilment)
                .put("paymentMethod", paymentMethod)
                .putRaw("items", Json.array(itemJson))
                .put("itemCount", itemCount())
                .put("subtotal", subtotalCents)
                .put("discount", discountCents)
                .put("total", totalCents)
                .put("hasEstimates", hasEstimates)
                .put("status", status)
                .put("placedAt", placedAt)
                .put("processedAt", processedAt)
                .put("queuePosition", queuePosition)
                .build();
    }
}
