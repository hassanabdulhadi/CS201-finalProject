package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import datastructures.MyArrayList;
import datastructures.MyHashMap;
import model.CartItem;
import model.Category;
import model.GiftSet;
import model.Order;
import model.Product;
import store.MerchStore;
import store.Pricing;
import store.ProductCatalog;
import store.ShoppingCart;
import util.Json;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ApiServer - a tiny web server built on Java's own com.sun.net.httpserver (no frameworks).
 *
 * It does two jobs:
 *   1. /api/...  -> JSON API. ALL store logic happens in Java (catalog, cart, history, orders).
 *   2. anything else -> serves the static frontend files (HTML/CSS/JS) from the frontend folder.
 *
 * API overview (GET reads, POST changes something):
 *   GET  /api/products?q=&category=&sort=&maxPrice=   search + filter + sort
 *   GET  /api/products/{id}?peek=1                    one product (pushes it on the history stack unless peek=1)
 *   GET  /api/featured                                featured products
 *   GET  /api/categories                              categories with product counts
 *   GET  /api/gift-sets                               the catalogue's gift sets
 *   GET  /api/history          POST /api/history/back   POST /api/history/clear
 *   GET  /api/cart?payment=    POST /api/cart/add | add-set | update | remove | undo
 *   GET  /api/orders           POST /api/orders          POST /api/orders/process
 *   GET  /api/orders/{id}
 *   GET  /api/structures                              live snapshot of every data structure
 */
public class ApiServer {

    private final MerchStore store;
    private final Path frontendDir;

    public ApiServer(MerchStore store, Path frontendDir) {
        this.store = store;
        this.frontendDir = frontendDir.toAbsolutePath().normalize();
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", this::handleApi);
        server.createContext("/", this::handleStaticFile);
        // No executor = requests are handled one at a time on a single thread,
        // so two requests can never change the cart or queue at the same moment.
        server.setExecutor(null);
        server.start();
    }

    // =====================================================================
    //  API
    // =====================================================================

    private void handleApi(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();          // e.g. /api/products/hd-classic
            String[] parts = path.substring("/api/".length()).split("/");

            MyHashMap<String, String> query = parseParams(exchange.getRequestURI().getRawQuery());
            MyHashMap<String, String> body = method.equals("POST")
                    ? parseParams(readBody(exchange))
                    : new MyHashMap<>();

            String json = route(method, parts, query, body);
            if (json == null) {
                sendJson(exchange, 404, error("Not found: " + method + " " + path));
            } else {
                sendJson(exchange, 200, json);
            }
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, error(e.getMessage()));          // the shopper did something invalid
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, error("Server error: " + e.getMessage()));
        }
    }

    /** Picks the right method for each URL. Returns null for unknown URLs (-> 404). */
    private String route(String method, String[] parts, MyHashMap<String, String> query,
                         MyHashMap<String, String> body) {
        String resource = parts[0];
        boolean get = method.equals("GET");
        boolean post = method.equals("POST");
        String action = parts.length > 1 ? decode(parts[1]) : "";

        switch (resource) {
            case "products":
                if (get && parts.length == 1) return listProducts(query);
                if (get && parts.length == 2) return productDetail(action, query.getOrDefault("peek", "").equals("1"));
                return null;

            case "featured":
                if (get) return new Json().putRaw("items", productsJson(store.catalog.featured())).build();
                return null;

            case "categories":
                if (get) return categoriesJson();
                return null;

            case "gift-sets":
                if (get) return giftSetsJson();
                return null;

            case "history":
                if (get && parts.length == 1) return historyJson();
                if (post && action.equals("back")) return historyBack();
                if (post && action.equals("clear")) {
                    store.history.clear();
                    return historyJson();
                }
                return null;

            case "cart":
                if (get && parts.length == 1) return cartJson(query.getOrDefault("payment", ""), "");
                if (post) return cartAction(action, body);
                return null;

            case "orders":
                if (get && parts.length == 1) return ordersJson("");
                if (get && parts.length == 2) return orderDetail(action);
                if (post && parts.length == 1) return placeOrder(body);
                if (post && action.equals("process")) return processNextOrder();
                return null;

            case "structures":
                if (get) return structuresJson();
                return null;

            default:
                return null;
        }
    }

    // ---------- Products ----------

    private String listProducts(MyHashMap<String, String> query) {
        int maxCents = 0;
        String maxPrice = query.getOrDefault("maxPrice", "");
        if (!maxPrice.isEmpty()) {
            maxCents = parseIntOr(maxPrice, 0) * 100;
        }

        ProductCatalog.QueryResult result = store.catalog.query(
                query.getOrDefault("q", ""),
                query.getOrDefault("category", ""),
                query.getOrDefault("sort", "featured"),
                maxCents);

        return new Json()
                .putRaw("items", productsJson(result.items))
                .put("count", result.items.size())
                .putRaw("steps", Json.stringArray(result.steps))
                .build();
    }

    private String productDetail(String id, boolean peek) {
        Product product = store.catalog.findById(id);       // HashMap lookup, O(1)
        if (product == null) {
            throw new IllegalArgumentException("No product with id \"" + id + "\"");
        }
        if (!peek) {
            store.history.visit(product);                   // push onto the history stack
        }                                                   // (a quick-view peek doesn't count as a visit)

        return new Json()
                .putRaw("product", product.toJson())
                .putRaw("related", productsJson(store.catalog.related(product, 4)))
                .putRaw("history", productsJson(store.history.recent()))
                .put("canGoBack", store.history.canGoBack())
                .build();
    }

    private String categoriesJson() {
        MyArrayList<String> items = new MyArrayList<>();
        for (Category category : store.catalog.getCategories()) {
            items.add(category.toJson(store.catalog.countInCategory(category.getId())));
        }
        return new Json().putRaw("items", Json.array(items)).build();
    }

    private String giftSetsJson() {
        MyArrayList<String> items = new MyArrayList<>();
        for (GiftSet set : store.catalog.getGiftSets()) {
            items.add(set.toJson());
        }
        return new Json().putRaw("items", Json.array(items)).build();
    }

    // ---------- Browsing history (stack) ----------

    private String historyJson() {
        return new Json()
                .putRaw("items", productsJson(store.history.recent()))
                .put("canGoBack", store.history.canGoBack())
                .build();
    }

    private String historyBack() {
        Product previous = store.history.goBack();          // pop
        return new Json()
                .putRaw("product", previous == null ? null : previous.toJson())
                .put("canGoBack", store.history.canGoBack())
                .build();
    }

    // ---------- Cart (linked list + undo stack) ----------

    private String cartAction(String action, MyHashMap<String, String> body) {
        ShoppingCart cart = store.cart;
        String payment = body.getOrDefault("payment", "");

        switch (action) {
            case "add": {
                Product product = store.catalog.findById(body.getOrDefault("productId", ""));
                if (product == null) {
                    throw new IllegalArgumentException("Product not found");
                }
                int quantity = parseIntOr(body.getOrDefault("quantity", "1"), 1);
                cart.add(product, body.getOrDefault("color", ""), body.getOrDefault("size", ""),
                        body.getOrDefault("option", ""), quantity);
                return cartJson(payment, product.getName() + " added to your cart");
            }
            case "add-set": {
                GiftSet set = store.catalog.findGiftSet(body.getOrDefault("setId", ""));   // HashMap lookup
                if (set == null) {
                    throw new IllegalArgumentException("Gift set not found");
                }
                for (CartItem line : set.getItems()) {
                    cart.add(line.getProduct(), line.getColor(), line.getSize(), line.getOption(), line.getQuantity());
                }
                return cartJson(payment, "The " + set.getName() + " set (" + set.getItems().size() + " items) was added to your cart");
            }
            case "update": {
                int quantity = parseIntOr(body.getOrDefault("quantity", "1"), 1);
                cart.updateQuantity(body.getOrDefault("key", ""), quantity);
                return cartJson(payment, "");
            }
            case "remove": {
                CartItem removed = cart.remove(body.getOrDefault("key", ""));
                return cartJson(payment, removed.getProduct().getName() + " removed");
            }
            case "undo": {
                CartItem restored = cart.undoRemove();
                return cartJson(payment, restored == null ? "Nothing to undo" : restored.getProduct().getName() + " is back in your cart");
            }
            default:
                return null;
        }
    }

    private String cartJson(String payment, String message) {
        ShoppingCart cart = store.cart;
        int subtotal = cart.subtotalCents();
        int discount = Pricing.discountCents(subtotal, payment);

        MyArrayList<String> items = new MyArrayList<>();
        for (CartItem item : cart.getItems()) {             // walk the linked list head -> tail
            items.add(item.toJson());
        }

        return new Json()
                .putRaw("items", Json.array(items))
                .put("count", cart.itemCount())
                .put("subtotal", subtotal)
                .put("discount", discount)
                .put("total", subtotal - discount)
                .put("dkuCardSaving", Pricing.discountCents(subtotal, Pricing.DKU_CARD))
                .put("dkuCardPercent", Pricing.DKU_CARD_PERCENT_OFF)
                .put("hasEstimates", cart.hasEstimates())
                .put("canUndo", cart.canUndo())
                .put("message", message)
                .build();
    }

    // ---------- Orders (queue) ----------

    private String placeOrder(MyHashMap<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String fulfilment = Pricing.normalizeMethod(body.getOrDefault("fulfilment", "pickup"));
        String payment = body.getOrDefault("payment", "Bank card").trim();

        if (name.isEmpty()) {
            throw new IllegalArgumentException("Please enter your name");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new IllegalArgumentException("Please enter a valid email address");
        }

        String address;
        if (fulfilment.equals("pickup")) {
            address = "Collect in store - DKU Store";
        } else {
            String street = body.getOrDefault("address", "").trim();
            String city = body.getOrDefault("city", "").trim();
            String province = body.getOrDefault("province", "").trim();
            String postcode = body.getOrDefault("postcode", "").trim();
            if (street.isEmpty() || city.isEmpty() || province.isEmpty() || postcode.isEmpty()) {
                throw new IllegalArgumentException("Please fill in your full delivery address");
            }
            address = street + ", " + city + ", " + province + " " + postcode;
        }

        Order order = store.orders.placeOrder(name, email, address, fulfilment, payment, store.cart);
        store.cart.clear();

        return new Json().putRaw("order", order.toJson(store.orders.positionOf(order))).build();
    }

    private String orderDetail(String id) {
        Order order = store.orders.findById(id);            // HashMap lookup
        if (order == null) {
            throw new IllegalArgumentException("No order with id \"" + id + "\"");
        }
        return new Json().putRaw("order", order.toJson(store.orders.positionOf(order))).build();
    }

    private String processNextOrder() {
        Order order = store.orders.processNext();           // dequeue from the front
        return ordersJson(order == null ? "" : order.getId());
    }

    private String ordersJson(String justProcessedId) {
        MyArrayList<String> waiting = new MyArrayList<>();
        int position = 1;
        for (Order order : store.orders.getWaiting()) {     // front -> back
            waiting.add(order.toJson(position));
            position++;
        }

        MyArrayList<String> processed = new MyArrayList<>();
        MyArrayList<Order> done = store.orders.getProcessed();
        for (int i = done.size() - 1; i >= 0; i--) {        // newest first
            processed.add(done.get(i).toJson(0));
        }

        return new Json()
                .putRaw("waiting", Json.array(waiting))
                .putRaw("processed", Json.array(processed))
                .put("justProcessed", justProcessedId)
                .build();
    }

    // ---------- "Under the Hood" snapshot ----------

    private String structuresJson() {
        MyArrayList<Product> products = store.catalog.getAllProducts();

        MyArrayList<String> catalogIds = new MyArrayList<>();
        for (Product p : products) {
            catalogIds.add(Json.quote(p.getId()));
        }

        MyArrayList<String> bucketSizes = new MyArrayList<>();
        for (int size : store.catalog.getProductsById().bucketSizes()) {
            bucketSizes.add(String.valueOf(size));
        }

        MyArrayList<String> categories = new MyArrayList<>();
        for (Category c : store.catalog.getCategories()) {
            categories.add(new Json().put("id", c.getId()).put("name", c.getName())
                    .put("count", store.catalog.countInCategory(c.getId())).build());
        }

        MyArrayList<String> cartNodes = new MyArrayList<>();
        for (CartItem item : store.cart.getItems()) {
            cartNodes.add(new Json().put("name", item.getProduct().getName()).put("size", item.variantLabel())
                    .put("quantity", item.getQuantity()).build());
        }

        MyArrayList<String> historyNodes = new MyArrayList<>();
        for (Product p : store.history.recent()) {
            historyNodes.add(new Json().put("id", p.getId()).put("name", p.getName()).build());
        }

        MyArrayList<String> queueNodes = new MyArrayList<>();
        for (Order o : store.orders.getWaiting()) {
            queueNodes.add(new Json().put("id", o.getId()).put("items", o.itemCount()).build());
        }

        return new Json()
                .putRaw("arrayList", new Json()
                        .put("size", products.size())
                        .put("capacity", products.capacity())
                        .putRaw("ids", Json.array(catalogIds))
                        .build())
                .putRaw("hashMap", new Json()
                        .put("size", store.catalog.getProductsById().size())
                        .put("buckets", store.catalog.getProductsById().bucketCount())
                        .putRaw("bucketSizes", Json.array(bucketSizes))
                        .build())
                .putRaw("categoryMap", Json.array(categories))
                .putRaw("linkedList", Json.array(cartNodes))
                .putRaw("stack", Json.array(historyNodes))
                .put("undoStackSize", store.cart.undoStackSize())
                .putRaw("queue", Json.array(queueNodes))
                .put("processedCount", store.orders.getProcessed().size())
                .build();
    }

    // ---------- JSON helpers ----------

    private String productsJson(MyArrayList<Product> products) {
        MyArrayList<String> items = new MyArrayList<>();
        for (Product p : products) {
            items.add(p.toJson());
        }
        return Json.array(items);
    }

    private String error(String message) {
        return new Json().put("error", message).build();
    }

    // =====================================================================
    //  Static frontend files
    // =====================================================================

    private void handleStaticFile(HttpExchange exchange) throws IOException {
        String path = decode(exchange.getRequestURI().getPath());
        if (path.equals("/")) {
            path = "/index.html";
        }

        Path file = frontendDir.resolve(path.substring(1)).normalize();

        // Safety check: never serve files from outside the frontend folder.
        if (!file.startsWith(frontendDir) || !Files.isRegularFile(file)) {
            byte[] notFound = "404 - Not found".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(404, notFound.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(notFound);
            }
            return;
        }

        byte[] bytes = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType(file.toString()));
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String contentType(String fileName) {
        String name = fileName.toLowerCase();
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".webp")) return "image/webp";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    // =====================================================================
    //  Small HTTP helpers
    // =====================================================================

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Turns "a=1&b=hello%20world" into a MyHashMap {a=1, b=hello world}. */
    private MyHashMap<String, String> parseParams(String text) {
        MyHashMap<String, String> params = new MyHashMap<>();
        if (text == null || text.isEmpty()) {
            return params;
        }
        for (String pair : text.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int equals = pair.indexOf('=');
            String key = equals >= 0 ? pair.substring(0, equals) : pair;
            String value = equals >= 0 ? pair.substring(equals + 1) : "";
            params.put(decode(key), decode(value));
        }
        return params;
    }

    private String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private int parseIntOr(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
