package store;

import algorithms.Searching;
import algorithms.Sorting;
import datastructures.MyArrayList;
import datastructures.MyHashMap;
import model.Category;
import model.GiftSet;
import model.Product;

/**
 * ProductCatalog - every product in the store, plus fast ways to find them.
 *
 * DATA STRUCTURES USED HERE:
 *   products       MyArrayList<Product>                  the full catalog, in display order
 *   productsById   MyHashMap<String, Product>             id -> product, O(1) lookup
 *   byCategory     MyHashMap<String, MyArrayList<Product>> category id -> its products
 *   categories     MyArrayList<Category>                  the six categories, in menu order
 *   giftSets       MyArrayList<GiftSet>                   the catalogue's four gift set recommendations
 *
 * ALGORITHMS USED HERE (see query()):
 *   linear search, insertion sort, selection sort, binary search
 */
public class ProductCatalog {

    private final MyArrayList<Product> products = new MyArrayList<>();
    private final MyHashMap<String, Product> productsById = new MyHashMap<>();
    private final MyHashMap<String, MyArrayList<Product>> byCategory = new MyHashMap<>();
    private final MyArrayList<Category> categories = new MyArrayList<>();
    private final MyHashMap<String, Category> categoriesById = new MyHashMap<>();
    private final MyArrayList<GiftSet> giftSets = new MyArrayList<>();
    private final MyHashMap<String, GiftSet> giftSetsById = new MyHashMap<>();

    public void addGiftSet(GiftSet set) {
        giftSets.add(set);
        giftSetsById.put(set.getId(), set);
    }

    public MyArrayList<GiftSet> getGiftSets() {
        return giftSets;
    }

    /** HashMap lookup - O(1). Returns null if there is no set with this id. */
    public GiftSet findGiftSet(String id) {
        return giftSetsById.get(id);
    }

    public void addCategory(Category category) {
        categories.add(category);
        categoriesById.put(category.getId(), category);
        byCategory.put(category.getId(), new MyArrayList<>());
    }

    /** Adds a product to the list AND to both hash maps. */
    public void addProduct(Product product) {
        products.add(product);
        productsById.put(product.getId(), product);
        byCategory.get(product.getCategoryId()).add(product);
    }

    /** HashMap lookup - O(1). Returns null if no product has this id. */
    public Product findById(String id) {
        return productsById.get(id);
    }

    public Category getCategory(String id) {
        return categoriesById.get(id);
    }

    public MyArrayList<Category> getCategories() {
        return categories;
    }

    public int countInCategory(String categoryId) {
        MyArrayList<Product> list = byCategory.get(categoryId);
        return list == null ? 0 : list.size();
    }

    public MyArrayList<Product> getAllProducts() {
        return products;
    }

    public MyHashMap<String, Product> getProductsById() {
        return productsById;
    }

    public MyHashMap<String, MyArrayList<Product>> getByCategory() {
        return byCategory;
    }

    /** Products flagged as featured, in catalog order (a simple linear scan). */
    public MyArrayList<Product> featured() {
        MyArrayList<Product> result = new MyArrayList<>();
        for (Product product : products) {
            if (product.isFeatured()) {
                result.add(product);
            }
        }
        return result;
    }

    /** Other products from the same category (HashMap lookup, then a scan). */
    public MyArrayList<Product> related(Product product, int limit) {
        MyArrayList<Product> result = new MyArrayList<>();
        for (Product other : byCategory.get(product.getCategoryId())) {
            if (other != product && result.size() < limit) {
                result.add(other);
            }
        }
        return result;
    }

    /** What query() hands back: the products plus a plain-English log of the steps taken. */
    public static class QueryResult {
        public final MyArrayList<Product> items;
        public final MyArrayList<String> steps;

        QueryResult(MyArrayList<Product> items, MyArrayList<String> steps) {
            this.items = items;
            this.steps = steps;
        }
    }

    /**
     * The shop page's search + filter + sort, all in one place.
     *
     * @param search      words typed in the search bar ("" = no search)
     * @param categoryId  category to show ("" or "all" = every category)
     * @param sort        "featured", "price-asc", "price-desc", "name" or "new"
     * @param maxCents    highest price allowed (0 or less = no limit)
     */
    public QueryResult query(String search, String categoryId, String sort, int maxCents) {
        MyArrayList<String> steps = new MyArrayList<>();
        MyArrayList<Product> result;

        // STEP 1 - FILTER BY CATEGORY using the HashMap (no need to scan every product).
        if (categoryId != null && !categoryId.isEmpty() && !categoryId.equals("all")) {
            MyArrayList<Product> inCategory = byCategory.get(categoryId);
            if (inCategory == null) {
                throw new IllegalArgumentException("Unknown category: " + categoryId);
            }
            result = inCategory.copy();
            steps.add("HashMap lookup: category \"" + categoryId + "\" gave " + result.size() + " products in O(1)");
        } else {
            result = products.copy();
            steps.add("ArrayList: started from all " + result.size() + " products in the catalog");
        }

        // STEP 2 - KEYWORD SEARCH using linear search.
        if (search != null && !search.trim().isEmpty()) {
            int checked = result.size();
            result = Searching.linearSearch(result, search);
            steps.add("Linear search for \"" + search.trim() + "\": checked " + checked
                    + " products, " + result.size() + " matched");
        }

        // STEP 3 - MAX PRICE using binary search (needs a price-sorted list first).
        boolean alreadySortedAscending = false;
        if (maxCents > 0 && !result.isEmpty()) {
            int comparisons = Sorting.insertionSortByPrice(result, true);
            Searching.BinarySearchResult found = Searching.lastIndexAtOrBelowPrice(result, maxCents);

            MyArrayList<Product> withinBudget = new MyArrayList<>();
            for (int i = 0; i <= found.index; i++) {
                withinBudget.add(result.get(i));
            }
            steps.add("Insertion sort by price (" + comparisons + " comparisons), then binary search for price <= ¥"
                    + (maxCents / 100) + " (" + found.steps + " steps) kept " + withinBudget.size() + " products");
            result = withinBudget;
            alreadySortedAscending = true;
        }

        // STEP 4 - SORT using the algorithm that matches the shopper's choice.
        if (sort == null) {
            sort = "featured";
        }
        switch (sort) {
            case "price-asc": {
                if (alreadySortedAscending) {
                    steps.add("Already sorted low to high by the price filter - no extra sorting needed");
                } else {
                    int c = Sorting.insertionSortByPrice(result, true);
                    steps.add("Insertion sort by price, low to high: " + c + " comparisons");
                }
                break;
            }
            case "price-desc": {
                int c = Sorting.insertionSortByPrice(result, false);
                steps.add("Insertion sort by price, high to low: " + c + " comparisons");
                break;
            }
            case "name": {
                int c = Sorting.selectionSortByName(result);
                steps.add("Selection sort by name, A to Z: " + c + " comparisons");
                break;
            }
            case "new": {
                int c = Sorting.selectionSortNewFirst(result);
                steps.add("Selection sort, new arrivals first: " + c + " comparisons");
                break;
            }
            default:
                if (alreadySortedAscending) {
                    steps.add("Featured order: results stay cheapest-first because the price filter sorted them");
                } else {
                    steps.add("Featured order: kept the catalog's original ArrayList order");
                }
        }

        return new QueryResult(result, steps);
    }
}
