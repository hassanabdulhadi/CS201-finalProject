package algorithms;

import datastructures.MyArrayList;
import model.Product;

/**
 * Sorting - simple sorting algorithms written by hand.
 *
 * Each method sorts the list IN PLACE and returns how many comparisons it made,
 * so the website can show how much work the algorithm did.
 * (ProductCatalog always sorts a COPY, so the real catalog order never changes.)
 */
public class Sorting {

    /**
     * INSERTION SORT by price - used for "Price: Low to High" and "Price: High to Low".
     *
     * Idea: walk left to right. Take the current product and slide it left past
     * every product that should come after it, like sorting playing cards in your hand.
     *
     * Time: O(n^2) worst case, but very fast when the list is small or already almost
     * sorted - which suits a store catalogue of about a hundred items. It is also "stable":
     * products with the same price keep their original order.
     */
    public static int insertionSortByPrice(MyArrayList<Product> list, boolean ascending) {
        int comparisons = 0;
        for (int i = 1; i < list.size(); i++) {
            Product current = list.get(i);
            int j = i - 1;

            while (j >= 0) {
                comparisons++;
                int leftPrice = list.get(j).getPriceCents();
                boolean leftShouldMoveRight = ascending
                        ? leftPrice > current.getPriceCents()
                        : leftPrice < current.getPriceCents();
                if (!leftShouldMoveRight) {
                    break;
                }
                list.set(j + 1, list.get(j)); // shift the bigger item one step right
                j--;
            }
            list.set(j + 1, current);         // drop the current item into the gap
        }
        return comparisons;
    }

    /**
     * SELECTION SORT by name (A to Z).
     *
     * Idea: find the alphabetically smallest name in the unsorted part and swap it
     * to the front. Repeat for the next position.
     *
     * Time: always O(n^2) comparisons, but at most n swaps.
     */
    public static int selectionSortByName(MyArrayList<Product> list) {
        int comparisons = 0;
        for (int i = 0; i < list.size() - 1; i++) {
            int smallest = i;
            for (int j = i + 1; j < list.size(); j++) {
                comparisons++;
                if (list.get(j).getName().compareToIgnoreCase(list.get(smallest).getName()) < 0) {
                    smallest = j;
                }
            }
            if (smallest != i) {
                list.swap(i, smallest);
            }
        }
        return comparisons;
    }

    /**
     * SELECTION SORT with new arrivals first - used for "New arrivals".
     * Products the catalogue marks NEW move to the front; within each group the
     * selection uses the name (A to Z) so the order is always the same.
     */
    public static int selectionSortNewFirst(MyArrayList<Product> list) {
        int comparisons = 0;
        for (int i = 0; i < list.size() - 1; i++) {
            int best = i;
            for (int j = i + 1; j < list.size(); j++) {
                comparisons++;
                if (comesBefore(list.get(j), list.get(best))) {
                    best = j;
                }
            }
            if (best != i) {
                list.swap(i, best);
            }
        }
        return comparisons;
    }

    private static boolean comesBefore(Product a, Product b) {
        if (a.isNew() != b.isNew()) {
            return a.isNew();
        }
        return a.getName().compareToIgnoreCase(b.getName()) < 0;
    }
}
