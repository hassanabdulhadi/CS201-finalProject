package datastructures;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * MyQueue - a First-In-First-Out (FIFO) queue.
 *
 * WHERE IT IS USED:
 *   - OrderQueue: every placed order waits in this queue. The warehouse
 *     processes the order at the FRONT first, so whoever ordered first is
 *     served first - exactly like a line at a checkout.
 *
 * HOW IT WORKS:
 *   A singly linked chain with two pointers:
 *     front -> node -> node -> back
 *   enqueue adds at the back, dequeue removes from the front. Both are O(1).
 */
public class MyQueue<T> implements Iterable<T> {

    private class Node {
        T value;
        Node next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node front; // next item to be served
    private Node back;  // most recently added item
    private int size;

    /** Joins the back of the line. O(1). */
    public void enqueue(T value) {
        Node node = new Node(value);
        if (back == null) {
            front = node;
            back = node;
        } else {
            back.next = node;
            back = node;
        }
        size++;
    }

    /** Leaves from the front of the line. O(1). */
    public T dequeue() {
        if (front == null) {
            throw new NoSuchElementException("Queue is empty");
        }
        T value = front.value;
        front = front.next;
        if (front == null) {
            back = null; // the queue is now empty
        }
        size--;
        return value;
    }

    /** Looks at the front without removing it. */
    public T peek() {
        return front == null ? null : front.value;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Walks from FRONT to BACK. */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node current = front;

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
