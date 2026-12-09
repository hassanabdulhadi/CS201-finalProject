package datastructures;

/**
 * MyStack - a Last-In-First-Out (LIFO) stack.
 *
 * WHERE IT IS USED:
 *   - BrowsingHistory: every product page you open is pushed on the stack.
 *     The "Back" button pops the current product and shows the one underneath.
 *   - ShoppingCart: removed items are pushed on an "undo" stack, so
 *     "Undo" always brings back the most recently removed item first.
 *
 * WHY A STACK:
 *   History and undo are naturally "last thing in is the first thing out".
 *
 * HOW IT WORKS:
 *   We reuse MyLinkedList. The HEAD of the list is the TOP of the stack, so
 *   push = addFirst and pop = removeFirst, both O(1).
 *   removeBottom() is an extra helper so BrowsingHistory can cap its size by
 *   throwing away the oldest entry (the tail of the list).
 */
public class MyStack<T> {

    private final MyLinkedList<T> list = new MyLinkedList<>();

    /** Puts an item on top. O(1). */
    public void push(T item) {
        list.addFirst(item);
    }

    /** Removes and returns the top item. O(1). */
    public T pop() {
        if (list.isEmpty()) {
            throw new IllegalStateException("Stack is empty");
        }
        return list.removeFirst();
    }

    /** Looks at the top item without removing it. O(1). */
    public T peek() {
        if (list.isEmpty()) {
            return null;
        }
        return list.getFirst();
    }

    /** Drops the oldest item (the bottom of the stack). O(1). */
    public T removeBottom() {
        return list.removeLast();
    }

    public int size() {
        return list.size();
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }

    public void clear() {
        list.clear();
    }

    /** Items from TOP to BOTTOM (used to show "Recently viewed"). */
    public MyArrayList<T> toListTopFirst() {
        MyArrayList<T> result = new MyArrayList<>();
        for (T item : list) {
            result.add(item);
        }
        return result;
    }
}
