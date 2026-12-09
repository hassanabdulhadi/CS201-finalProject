package store;

import datastructures.MyArrayList;
import datastructures.MyHashMap;
import datastructures.MyQueue;
import model.CartItem;
import model.Order;

/**
 * OrderQueue - simulated order processing.
 *
 * DATA STRUCTURES USED HERE:
 *   waiting    MyQueue<Order>             orders waiting to be packed. FIFO: the order
 *                                         placed first is always processed first.
 *   processed  MyArrayList<Order>         finished orders, oldest first.
 *   ordersById MyHashMap<String, Order>   order id -> order, so the confirmation page
 *                                         can find any order in O(1).
 */
public class OrderQueue {

    private final MyQueue<Order> waiting = new MyQueue<>();
    private final MyArrayList<Order> processed = new MyArrayList<>();
    private final MyHashMap<String, Order> ordersById = new MyHashMap<>();
    private int nextOrderNumber = 1001;

    /** Turns the cart into an order and puts it at the back of the queue. */
    public Order placeOrder(String name, String email, String address, String fulfilment,
                            String paymentMethod, ShoppingCart cart) {
        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty");
        }

        // Copy the cart lines into a new list so clearing the cart doesn't change the order.
        MyArrayList<CartItem> orderItems = new MyArrayList<>();
        for (CartItem item : cart.getItems()) {
            orderItems.add(item.copy());
        }

        int subtotal = cart.subtotalCents();
        int discount = Pricing.discountCents(subtotal, paymentMethod);

        String id = "DKU-" + nextOrderNumber;
        nextOrderNumber++;

        Order order = new Order(id, name, email, address, fulfilment, paymentMethod,
                orderItems, subtotal, discount);
        waiting.enqueue(order);      // join the back of the line
        ordersById.put(id, order);
        return order;
    }

    /** Takes the order at the FRONT of the queue and marks it processed. */
    public Order processNext() {
        if (waiting.isEmpty()) {
            return null;
        }
        Order order = waiting.dequeue();
        order.markProcessed();
        processed.add(order);
        return order;
    }

    public Order findById(String id) {
        return ordersById.get(id);
    }

    /** 1 = next in line, 2 = second, ... 0 = not waiting (already processed). */
    public int positionOf(Order order) {
        int position = 1;
        for (Order o : waiting) {
            if (o == order) {
                return position;
            }
            position++;
        }
        return 0;
    }

    public MyQueue<Order> getWaiting() {
        return waiting;
    }

    public MyArrayList<Order> getProcessed() {
        return processed;
    }
}
