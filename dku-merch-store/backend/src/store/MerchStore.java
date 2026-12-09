package store;

/**
 * MerchStore - holds every part of the store in one object.
 *
 * This is a demo: there is ONE shared cart, history and order queue for whoever is
 * using the site, and everything lives in memory (restarting the server resets it).
 */
public class MerchStore {

    public final ProductCatalog catalog = new ProductCatalog();
    public final ShoppingCart cart = new ShoppingCart();
    public final BrowsingHistory history = new BrowsingHistory();
    public final OrderQueue orders = new OrderQueue();

    public MerchStore() {
        SampleData.load(catalog);
    }
}
