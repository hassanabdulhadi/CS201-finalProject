# DKU Merch Store

A CS201 project: an online store for **Duke Kunshan University** merchandise, with a **Java backend** built on
**hand-written data structures** (ArrayList, LinkedList, Stack, Queue, HashMap) and simple **sorting and searching
algorithms**. The frontend is plain HTML/CSS/JavaScript and only handles display. Every store decision (search results,
sort order, cart totals, the DKU Card discount, order processing) is made in Java.

All 90 products, product codes, prices (CNY), colours, sizes, size charts and the four gift sets come from the
**DKU Store product catalogue** (`产品手册261124.pdf`). The product photos and campus photos were extracted from that
catalogue.

> Student project. Not an official Duke Kunshan University website. No real orders or payments.

## Run it

You need a **JDK 17 or newer** (`javac -version`). Nothing else: no Maven, no frameworks, no database.

```bash
# Windows
run.bat

# macOS / Linux
./run.sh
```

Then open **http://localhost:8080**. To use another port, run `run.bat 9090` or `./run.sh 9090`.

The scripts just do this:

```bash
javac -encoding UTF-8 -d out -sourcepath backend/src backend/src/Main.java
java -cp out Main
```

Everything is stored in memory, so restarting the server resets the cart, history and orders.

## What's in the store

* **6 collections:** Apparel (15), Accessories (15), Bags (11), Stationery (17), Keepsakes & Gifts (24), Home & Drinkware (8).
* **Product choices from the catalogue:** colours, sizes, and other options such as capacity, edition or design.
  Where the catalogue prices each option separately (e.g. Paper Gift Bag S ¥9.50 / L ¥11), that price is used.
  Where it only gives a range without saying which variant costs what (e.g. Letter Car Decal ¥8 – ¥9), the cart counts the
  lowest price and marks it "from", as the catalogue says the store confirms the final price.
* **Size guides** for apparel, transcribed from the catalogue's size charts (cm).
* **Gift sets:** Welcome Package, For Mentors, Campus Memories and Official Reception. "Add set" puts each product in the
  cart; the totals match the catalogue's estimated totals (¥101.50, ¥66.50, ¥131, ¥1,229).
* **DKU Card:** paying with a DKU Card gives 10% off all products (from the catalogue). No tax or delivery fee is
  invented; delivery costs are "confirmed by the store".
* No ratings, reviews or stock numbers are shown, because the catalogue has none.

## Where each data structure is used

| Structure | Java file | What it does in the store |
|---|---|---|
| **ArrayList** (dynamic array) | `datastructures/MyArrayList.java` | Holds the whole catalogue (`ProductCatalog.products`), the gift sets and every search/sort result. O(1) access by index; doubles its capacity when full. |
| **HashMap** (separate chaining) | `datastructures/MyHashMap.java` | `productId → Product` for O(1) product lookup, `categoryId → products` for category filtering, `setId → GiftSet`, `orderId → Order`, and web request parameters. |
| **LinkedList** (doubly linked) | `datastructures/MyLinkedList.java` | The shopping cart (`ShoppingCart.items`). Adding to the tail is O(1); removing a line just re-links its neighbours. |
| **Stack** (LIFO) | `datastructures/MyStack.java` | Browsing history (`BrowsingHistory`): opening a product pushes it, **Previous product** pops it. Also the cart's **Undo remove** stack. Quick view does not push. |
| **Queue** (FIFO) | `datastructures/MyQueue.java` | Placed orders wait in `OrderQueue.waiting`; **Process next order** always dequeues the oldest. |

| Algorithm | Java file | Used for |
|---|---|---|
| **Linear search** | `algorithms/Searching.java` | The search bar (keywords across name, product code, category, colours and description) |
| **Binary search** | `algorithms/Searching.java` | The max-price filter: finds the cut-off in a price-sorted list in about log₂(n) steps |
| **Insertion sort** | `algorithms/Sorting.java` | Price: low to high and high to low |
| **Selection sort** | `algorithms/Sorting.java` | Name A to Z, and New arrivals first (products the catalogue marks NEW) |

Two places in the site show the data structures at work:
- **Shop page → "How the Java backend built these results"** lists each step Java took, with comparison and step counts.
- **Under the Hood** (`#/under-the-hood`) shows a live view of the ArrayList, HashMap buckets, cart nodes, history stack and order queue.

## Project layout

```
duke-merch-store/
├── run.bat / run.sh            compile + start
├── backend/src/
│   ├── Main.java               starts the server
│   ├── datastructures/         MyArrayList, MyLinkedList, MyStack, MyQueue, MyHashMap
│   ├── algorithms/             Sorting (insertion, selection), Searching (linear, binary)
│   ├── model/                  Product, Category, CartItem, GiftSet, Order
│   ├── store/                  ProductCatalog, ShoppingCart, BrowsingHistory, OrderQueue,
│   │                           Pricing, SampleData (the 90 products + 4 gift sets), MerchStore
│   ├── server/ApiServer.java   JSON API + serves the frontend (JDK's built-in HttpServer)
│   └── util/Json.java          tiny JSON builder (no libraries)
└── frontend/
    ├── index.html
    ├── css/styles.css
    ├── images/products/        one photo per product (from the catalogue)
    ├── images/campus/          campus photos from the catalogue's cover and section pages
    ├── images/brand/           the DKU emblem and favicon
    └── js/
        ├── api.js              the only file that calls the Java API
        ├── ui.js               product cards, buy box, quick view, toasts, animations
        ├── views.js            one function per page
        └── app.js              hash router (#/shop, #/product/id, #/gift-sets, #/cart, ...)
```

## API

| Method | URL | What it does |
|---|---|---|
| GET | `/api/products?q=&category=&sort=&maxPrice=` | Search, filter and sort (`sort` = `featured`, `new`, `price-asc`, `price-desc`, `name`; `maxPrice` in yuan) |
| GET | `/api/products/{id}?peek=1` | One product, plus related products and history (pushes it onto the history stack unless `peek=1`) |
| GET | `/api/featured`, `/api/categories`, `/api/gift-sets` | Home page data |
| GET / POST | `/api/history`, `/api/history/back`, `/api/history/clear` | Browsing-history stack |
| GET | `/api/cart?payment=DKU%20Card` | Cart with totals (and the DKU Card discount if that payment is chosen) |
| POST | `/api/cart/add` (`productId`, `color`, `size`, `option`, `quantity`) | Add to cart |
| POST | `/api/cart/add-set` (`setId`) | Add every product of a gift set |
| POST | `/api/cart/update` (`key`, `quantity`), `/api/cart/remove` (`key`), `/api/cart/undo` | Change the cart |
| POST | `/api/orders` (`name`, `email`, `fulfilment`, `payment`, `address`, `city`, `province`, `postcode`) | Place an order (enqueue) |
| GET / POST | `/api/orders`, `/api/orders/{id}`, `/api/orders/process` | View the queue, look up an order, or dequeue the next one |
| GET | `/api/structures` | Snapshot for the Under the Hood page |

## Adding a product

Open `backend/src/store/SampleData.java`, copy one of the `item(...)` blocks, change the id, code, name, price and
choices, put a photo at `frontend/images/products/<id>.jpg`, and restart.
