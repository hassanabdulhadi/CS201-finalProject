package store;

import datastructures.MyLinkedList;
import datastructures.MyStack;
import model.CartItem;
import model.Product;

/**
 * ShoppingCart - the shopper's cart.
 *
 * DATA STRUCTURES USED HERE:
 *   items         MyLinkedList<CartItem>  the cart lines, in the order they were added.
 *                                         Adding goes to the tail in O(1); removing a line
 *                                         just re-links its neighbours (no shifting).
 *   removedItems  MyStack<CartItem>       an UNDO stack: each removed line is pushed, and
 *                                         "Undo" pops the most recently removed one back.
 */
public class ShoppingCart {

    public static final int MAX_QUANTITY = 10;

    private final MyLinkedList<CartItem> items = new MyLinkedList<>();
    private final MyStack<CartItem> removedItems = new MyStack<>();

    /** Walks the linked list looking for a line with this key. O(n). */
    private CartItem findByKey(String key) {
        for (CartItem item : items) {
            if (item.getKey().equals(key)) {
                return item;
            }
        }
        return null;
    }

    /**
     * Adds a product with the shopper's choices. If the same product with the same choices is
     * already in the cart, we add to its quantity instead of creating a second line.
     */
    public void add(Product product, String color, String size, String option, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        color = choose(color, product.defaultColor());
        size = choose(size, product.defaultSize());
        option = choose(option, product.defaultOption());

        if (product.hasColors() && !product.offersColor(color)) {
            throw new IllegalArgumentException("Please choose a colour for " + product.getName());
        }
        if (product.hasSizes() && !product.offersSize(size)) {
            throw new IllegalArgumentException("Please choose a size for " + product.getName());
        }
        if (product.hasOptions() && !product.offersOption(option)) {
            throw new IllegalArgumentException("Please choose an option for " + product.getName());
        }
        if (!product.hasColors()) color = "";
        if (!product.hasSizes()) size = "";
        if (!product.hasOptions()) option = "";

        String key = CartItem.makeKey(product, color, size, option);
        CartItem existing = findByKey(key);
        if (existing != null) {
            existing.setQuantity(Math.min(MAX_QUANTITY, existing.getQuantity() + quantity));
        } else {
            items.addLast(new CartItem(product, color, size, option, Math.min(MAX_QUANTITY, quantity)));
        }
    }

    private static String choose(String picked, String onlyChoice) {
        return picked == null || picked.isEmpty() ? onlyChoice : picked;
    }

    /** Sets a new quantity. Zero (or less) removes the line. */
    public void updateQuantity(String key, int quantity) {
        CartItem item = findByKey(key);
        if (item == null) {
            throw new IllegalArgumentException("That item is no longer in your cart");
        }
        if (quantity <= 0) {
            remove(key);
        } else {
            item.setQuantity(Math.min(MAX_QUANTITY, quantity));
        }
    }

    /** Removes a line and remembers it on the undo stack. */
    public CartItem remove(String key) {
        CartItem item = findByKey(key);
        if (item == null) {
            throw new IllegalArgumentException("That item is no longer in your cart");
        }
        items.remove(item);
        removedItems.push(item);
        return item;
    }

    /** Pops the most recently removed line and puts it back. Returns null if nothing to undo. */
    public CartItem undoRemove() {
        if (removedItems.isEmpty()) {
            return null;
        }
        CartItem restored = removedItems.pop();
        CartItem existing = findByKey(restored.getKey());
        if (existing != null) {
            existing.setQuantity(Math.min(MAX_QUANTITY, existing.getQuantity() + restored.getQuantity()));
        } else {
            items.addLast(restored);
        }
        return restored;
    }

    public boolean canUndo() {
        return !removedItems.isEmpty();
    }

    /** Empties the cart after an order is placed (and forgets the undo history). */
    public void clear() {
        items.clear();
        removedItems.clear();
    }

    public MyLinkedList<CartItem> getItems() {
        return items;
    }

    public int undoStackSize() {
        return removedItems.size();
    }

    /** Total number of units (2 T-shirts + 1 mug = 3). */
    public int itemCount() {
        int count = 0;
        for (CartItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    /** Adds up every line total by walking the linked list. */
    public int subtotalCents() {
        int total = 0;
        for (CartItem item : items) {
            total += item.getLineTotalCents();
        }
        return total;
    }

    /** True when at least one line has a "from" price that the store confirms. */
    public boolean hasEstimates() {
        for (CartItem item : items) {
            if (item.isEstimate()) {
                return true;
            }
        }
        return false;
    }
}
