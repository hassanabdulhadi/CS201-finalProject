package datastructures;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * MyLinkedList - our own doubly linked list.
 *
 * WHERE IT IS USED:
 *   - ShoppingCart stores its CartItems in a MyLinkedList.
 *   - MyStack is built on top of a MyLinkedList (push/pop happen at the head).
 *
 * WHY A LINKED LIST FOR THE CART:
 *   - Shoppers add and remove items all the time, in any order.
 *   - Removing a node from a linked list only re-points two links (no shifting
 *     every element left like an array has to).
 *   - Adding to the end is O(1) because we keep a pointer to the tail.
 *
 * HOW IT WORKS:
 *   head <-> node <-> node <-> tail
 *   Each Node knows the node before it (prev) and the node after it (next).
 */
public class MyLinkedList<T> implements Iterable<T> {

    /** One box in the chain. */
    private class Node {
        T value;
        Node prev;
        Node next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node head; // first node (or null if empty)
    private Node tail; // last node (or null if empty)
    private int size;

    /** Adds to the front. O(1). */
    public void addFirst(T value) {
        Node node = new Node(value);
        if (head == null) {
            head = node;
            tail = node;
        } else {
            node.next = head;
            head.prev = node;
            head = node;
        }
        size++;
    }

    /** Adds to the back. O(1) thanks to the tail pointer. */
    public void addLast(T value) {
        Node node = new Node(value);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            tail.next = node;
            node.prev = tail;
            tail = node;
        }
        size++;
    }

    /** Removes and returns the first value. O(1). */
    public T removeFirst() {
        if (head == null) {
            throw new NoSuchElementException("List is empty");
        }
        T value = head.value;
        unlink(head);
        return value;
    }

    /** Removes and returns the last value. O(1). */
    public T removeLast() {
        if (tail == null) {
            throw new NoSuchElementException("List is empty");
        }
        T value = tail.value;
        unlink(tail);
        return value;
    }

    public T getFirst() {
        if (head == null) {
            throw new NoSuchElementException("List is empty");
        }
        return head.value;
    }

    public T getLast() {
        if (tail == null) {
            throw new NoSuchElementException("List is empty");
        }
        return tail.value;
    }

    /**
     * Removes the first node holding this exact value.
     * Finding the node is O(n); unlinking it is O(1).
     */
    public boolean remove(T value) {
        Node current = head;
        while (current != null) {
            if (current.value == value) {
                unlink(current);
                return true;
            }
            current = current.next;
        }
        return false;
    }

    /** Takes a node out of the chain by connecting its neighbours to each other. */
    private void unlink(Node node) {
        if (node.prev == null) {
            head = node.next;      // node was the head
        } else {
            node.prev.next = node.next;
        }

        if (node.next == null) {
            tail = node.prev;      // node was the tail
        } else {
            node.next.prev = node.prev;
        }

        node.prev = null;
        node.next = null;
        size--;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Walks from head to tail. Lets us write: for (CartItem item : list) { ... } */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node current = head;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public T next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                T value = current.value;
                current = current.next;
                return value;
            }
        };
    }
}
