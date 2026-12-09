package datastructures;

/**
 * MyHashMap - our own hash table using "separate chaining".
 *
 * WHERE IT IS USED:
 *   - ProductCatalog: product ID -> Product, so opening a product page or adding
 *     to the cart finds the product in O(1) instead of scanning the whole catalog.
 *   - ProductCatalog: category ID -> list of products in that category.
 *   - OrderQueue: order ID -> Order, for the confirmation page.
 *   - ApiServer: holds the parameters of each web request.
 *
 * HOW IT WORKS:
 *   1. We keep an array of "buckets".
 *   2. key.hashCode() turns the key into a number; (number % buckets.length)
 *      picks a bucket.
 *   3. Two keys can land in the same bucket (a "collision"), so each bucket
 *      holds a small linked chain of entries.
 *   4. When the map gets more than 75% full we double the bucket array and
 *      re-insert everything ("rehash") so chains stay short.
 */
public class MyHashMap<K, V> {

    /** One key/value pair in a bucket's chain. */
    private static class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private static final double MAX_LOAD_FACTOR = 0.75;

    private Entry<K, V>[] buckets;
    private int size;

    public MyHashMap() {
        buckets = makeBuckets(16);
    }

    // Java can't create an array of a generic type directly, so we create a plain one and cast it.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Entry<K, V>[] makeBuckets(int count) {
        return (Entry<K, V>[]) new Entry[count];
    }

    /** Turns a key into a bucket number between 0 and bucketCount - 1. */
    private int bucketIndex(K key, int bucketCount) {
        int hash = key.hashCode();
        return Math.abs(hash % bucketCount);
    }

    /** Adds or updates a key. O(1) on average. */
    public void put(K key, V value) {
        if (key == null) {
            throw new IllegalArgumentException("Keys cannot be null");
        }
        int index = bucketIndex(key, buckets.length);

        // If the key is already in this bucket's chain, just update the value.
        Entry<K, V> current = buckets[index];
        while (current != null) {
            if (current.key.equals(key)) {
                current.value = value;
                return;
            }
            current = current.next;
        }

        // Otherwise put a new entry at the front of the chain.
        buckets[index] = new Entry<>(key, value, buckets[index]);
        size++;

        if (size > buckets.length * MAX_LOAD_FACTOR) {
            resize();
        }
    }

    /** Finds the value for a key, or null. O(1) on average. */
    public V get(K key) {
        if (key == null) {
            return null;
        }
        Entry<K, V> current = buckets[bucketIndex(key, buckets.length)];
        while (current != null) {
            if (current.key.equals(key)) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    /** Like get, but returns a default value when the key is missing. */
    public V getOrDefault(K key, V defaultValue) {
        V value = get(key);
        return value == null ? defaultValue : value;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    /** Removes a key and returns its old value (or null). */
    public V remove(K key) {
        int index = bucketIndex(key, buckets.length);
        Entry<K, V> current = buckets[index];
        Entry<K, V> previous = null;
        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) {
                    buckets[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    /** Doubles the bucket array and re-inserts every entry. */
    private void resize() {
        Entry<K, V>[] old = buckets;
        buckets = makeBuckets(old.length * 2);
        for (Entry<K, V> head : old) {
            Entry<K, V> current = head;
            while (current != null) {
                int index = bucketIndex(current.key, buckets.length);
                buckets[index] = new Entry<>(current.key, current.value, buckets[index]);
                current = current.next;
            }
        }
    }

    public int size() {
        return size;
    }

    /** All keys (in bucket order, which looks "random" - that is normal for hash maps). */
    public MyArrayList<K> keys() {
        MyArrayList<K> result = new MyArrayList<>();
        for (Entry<K, V> head : buckets) {
            Entry<K, V> current = head;
            while (current != null) {
                result.add(current.key);
                current = current.next;
            }
        }
        return result;
    }

    // ---- Helpers for the "Under the Hood" page ----

    public int bucketCount() {
        return buckets.length;
    }

    /** How many entries sit in each bucket (shows how well keys are spread out). */
    public int[] bucketSizes() {
        int[] sizes = new int[buckets.length];
        for (int i = 0; i < buckets.length; i++) {
            Entry<K, V> current = buckets[i];
            while (current != null) {
                sizes[i]++;
                current = current.next;
            }
        }
        return sizes;
    }
}
