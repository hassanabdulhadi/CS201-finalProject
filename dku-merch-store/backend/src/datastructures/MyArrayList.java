package datastructures;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * MyArrayList - our own simple version of java.util.ArrayList (a "dynamic array").
 *
 * WHERE IT IS USED:
 *   - ProductCatalog keeps the whole product catalog in a MyArrayList.
 *   - Search / filter / sort results are also returned as MyArrayLists.
 *
 * WHY AN ARRAY LIST:
 *   - Getting an item by its position is O(1): items[index].
 *   - The catalog is mostly read (browse, search, sort) and rarely changed.
 *   - Sorting algorithms like insertion sort need fast get(i) / set(i).
 *
 * HOW IT WORKS:
 *   Items live in a normal Java array. When the array is full we make a new array
 *   twice as big and copy everything across ("grow"). That copy is O(n), but it
 *   happens rarely, so add() is O(1) on average.
 */
public class MyArrayList<T> implements Iterable<T> {

    private Object[] items; // the real storage
    private int size;       // how many slots are actually used

    public MyArrayList() {
        this(8);
    }

    public MyArrayList(int startCapacity) {
        items = new Object[Math.max(1, startCapacity)];
        size = 0;
    }

    /** Adds an item to the end. O(1) on average. */
    public void add(T item) {
        if (size == items.length) {
            grow();
        }
        items[size] = item;
        size++;
    }

    /** Returns the item at a position. O(1). */
    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) items[index];
    }

    /** Replaces the item at a position. O(1). */
    public void set(int index, T item) {
        checkIndex(index);
        items[index] = item;
    }

    /** Removes the item at a position and shifts everything after it left. O(n). */
    @SuppressWarnings("unchecked")
    public T removeAt(int index) {
        checkIndex(index);
        T removed = (T) items[index];
        for (int i = index; i < size - 1; i++) {
            items[i] = items[i + 1];
        }
        items[size - 1] = null; // let the garbage collector clean it up
        size--;
        return removed;
    }

    /** Swaps two items. Used by selection sort. O(1). */
    public void swap(int i, int j) {
        checkIndex(i);
        checkIndex(j);
        Object temp = items[i];
        items[i] = items[j];
        items[j] = temp;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Length of the underlying array (shown on the "Under the Hood" page). */
    public int capacity() {
        return items.length;
    }

    /** Returns a new list with the same items (so sorting a copy never changes the catalog). */
    public MyArrayList<T> copy() {
        MyArrayList<T> result = new MyArrayList<>(Math.max(8, size));
        for (int i = 0; i < size; i++) {
            result.add(get(i));
        }
        return result;
    }

    /** Doubles the size of the storage array. */
    private void grow() {
        Object[] bigger = new Object[items.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = items[i];
        }
        items = bigger;
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + " is outside a list of size " + size);
        }
    }

    /** Lets us write: for (Product p : list) { ... } */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private int position = 0;

            @Override
            public boolean hasNext() {
                return position < size;
            }

            @Override
            public T next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                T item = get(position);
                position++;
                return item;
            }
        };
    }
}
