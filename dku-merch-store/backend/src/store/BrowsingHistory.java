package store;

import datastructures.MyArrayList;
import datastructures.MyStack;
import model.Product;

/**
 * BrowsingHistory - "Recently viewed" and the product page's Back button.
 *
 * DATA STRUCTURE USED HERE:
 *   visited  MyStack<Product>
 *     - Opening a product page PUSHES it on top.
 *     - "Back" POPS the current product; the one underneath is where you go.
 *     - "Recently viewed" reads the stack from top to bottom (newest first).
 *   A stack is the natural fit: the last page you saw is the first one you return to.
 */
public class BrowsingHistory {

    private static final int MAX_ENTRIES = 15;

    private final MyStack<Product> visited = new MyStack<>();

    /** Records a visit. Viewing the same product twice in a row only counts once. */
    public void visit(Product product) {
        if (visited.peek() == product) {
            return;
        }
        visited.push(product);
        if (visited.size() > MAX_ENTRIES) {
            visited.removeBottom(); // forget the oldest page so the stack can't grow forever
        }
    }

    /**
     * Pops the current product and returns the previous one (now on top).
     * Returns null when there is nothing to go back to.
     */
    public Product goBack() {
        if (visited.size() <= 1) {
            return null;
        }
        visited.pop();
        return visited.peek();
    }

    public boolean canGoBack() {
        return visited.size() > 1;
    }

    /** Newest first. */
    public MyArrayList<Product> recent() {
        return visited.toListTopFirst();
    }

    public void clear() {
        visited.clear();
    }
}
