package algorithms;

import datastructures.MyArrayList;
import model.Product;

/**
 * Searching - linear search and binary search written by hand.
 */
public class Searching {

    /**
     * LINEAR SEARCH - used by the search bar.
     *
     * We look at every product one by one and keep those whose text contains
     * ALL the words the shopper typed (e.g. "blue notebook").
     *
     * Why linear? Keyword matching can't use a sorted order, so we must check each
     * product anyway. O(n) is perfectly fine for a catalog this size.
     */
    public static MyArrayList<Product> linearSearch(MyArrayList<Product> products, String query) {
        MyArrayList<Product> matches = new MyArrayList<>();
        String[] words = query.toLowerCase().trim().split("\\s+");

        for (int i = 0; i < products.size(); i++) {
            Product product = products.get(i);
            String text = product.searchText();

            boolean allWordsFound = true;
            for (String word : words) {
                if (!text.contains(word)) {
                    allWordsFound = false;
                    break;
                }
            }
            if (allWordsFound) {
                matches.add(product);
            }
        }
        return matches;
    }

    /** The answer from binary search: where it stopped, and how many steps it took. */
    public static class BinarySearchResult {
        public final int index; // last position with price <= max, or -1 if none
        public final int steps;

        BinarySearchResult(int index, int steps) {
            this.index = index;
            this.steps = steps;
        }
    }

    /**
     * BINARY SEARCH - used by the "Max price" slider.
     *
     * The list MUST already be sorted by price, lowest first.
     * We want the LAST product whose price is <= maxCents; everything up to and
     * including it is within budget.
     *
     * Each step looks at the middle of the remaining range and throws away the half
     * that can't contain the answer, so it takes about log2(n) steps instead of n.
     */
    public static BinarySearchResult lastIndexAtOrBelowPrice(MyArrayList<Product> sortedByPrice, int maxCents) {
        int low = 0;
        int high = sortedByPrice.size() - 1;
        int answer = -1;
        int steps = 0;

        while (low <= high) {
            steps++;
            int middle = (low + high) / 2;
            if (sortedByPrice.get(middle).getPriceCents() <= maxCents) {
                answer = middle;    // this one fits - maybe there's a later one that fits too
                low = middle + 1;   // so search the right half
            } else {
                high = middle - 1;  // too expensive - search the left half
            }
        }
        return new BinarySearchResult(answer, steps);
    }
}
