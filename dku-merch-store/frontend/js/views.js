// views.js - one function per page. Each one asks the Java API for data and draws it.
// No store logic lives here: searching, sorting, totals and order processing all happen in Java.

// ============================================================
//  HOME
// ============================================================
async function renderHome() {
  app.innerHTML = `<div class="container section-tight"><div class="product-grid">${loadingGrid(4)}</div></div>`;

  const [categories, featured, giftSets, history] = await Promise.all([
    API.get("/categories"),
    API.get("/featured"),
    API.get("/gift-sets"),
    API.get("/history"),
  ]);

  const totalProducts = categories.items.reduce((sum, c) => sum + c.count, 0);
  const heroProduct = featured.items.find((p) => p.id === "embroidered-hoodie") || featured.items[0];

  app.innerHTML = `
    <section class="hero">
      <div class="container hero-grid">
        <div class="hero-copy">
          <p class="eyebrow">Duke Kunshan University · Kunshan, Jiangsu</p>
          <h1><span class="line"><span>Represent</span></span><span class="line"><span><em>DKU.</em></span></span></h1>
          <p class="hero-lead">Discover the official Duke Kunshan University merchandise collection. Wear your university pride,
            from the classroom to the Water Pavilion.</p>
          <div class="hero-actions">
            <a class="btn btn-primary btn-lg" href="#/shop">Shop the collection ${ICONS.arrow}</a>
            <a class="link-arrow" href="#/gift-sets">Explore gift sets <span>→</span></a>
          </div>
          <ul class="hero-facts">
            <li><strong>${totalProducts}</strong><span>products</span></li>
            <li><strong>${categories.items.length}</strong><span>collections</span></li>
            <li><strong>${giftSets.items.length}</strong><span>gift sets</span></li>
          </ul>
        </div>
        <div class="hero-visual">
          <figure class="hero-photo">
            <img src="images/campus/cover.jpg" alt="A Duke Kunshan University building reflected in still water" fetchpriority="high">
            <figcaption>Duke Kunshan University campus</figcaption>
          </figure>
          <div class="hero-stamp" aria-hidden="true"><span><b>10%</b>off with your<br>DKU Card</span></div>
          ${heroProduct ? `
          <a class="hero-card" href="${productLink(heroProduct)}">
            <div class="hero-card-img"><img src="${esc(heroProduct.images[0])}" alt=""></div>
            <div class="hero-card-body">
              <small>${esc(heroProduct.badge || "Featured")}</small>
              <strong>${esc(heroProduct.name)}</strong>
              <span>${priceText(heroProduct)}</span>
            </div>
          </a>` : ""}
        </div>
      </div>
    </section>

    <hr class="rule">

    <section class="section">
      <div class="container">
        <div class="section-head" data-reveal>
          <div>
            <p class="eyebrow">The collections</p>
            <h2 class="section-title">Shop by <em>collection</em></h2>
          </div>
          <a class="link-arrow" href="#/shop">View all ${totalProducts} products <span>→</span></a>
        </div>
        <div class="collections">
          ${categories.items.map((c, i) => `
            <a class="collection" href="#/shop?category=${c.id}" data-reveal style="--i:${i}">
              <img src="${esc(c.image)}" alt="" loading="lazy">
              <span class="num">0${i + 1}</span>
              <div>
                <div><h3>${esc(c.name)}</h3><p>${esc(c.tagline)} · ${c.count} products</p></div>
                <span class="go">${ICONS.arrow}</span>
              </div>
            </a>`).join("")}
        </div>
      </div>
    </section>

    <section class="section" style="padding-top:0">
      <div class="container">
        <div class="section-head" data-reveal>
          <div>
            <p class="eyebrow">Featured</p>
            <h2 class="section-title">Pieces worth <em>owning</em></h2>
          </div>
          <a class="link-arrow" href="#/shop?sort=new">New arrivals <span>→</span></a>
        </div>
        <div class="product-grid">${productGrid(featured.items)}</div>
      </div>
    </section>

    <section class="section gift-band">
      <div class="container">
        <div class="section-head" data-reveal>
          <div>
            <p class="eyebrow light">Gift sets</p>
            <h2 class="section-title">Gifts for every <em>milestone</em></h2>
            <p class="sub">Four combinations recommended in the DKU Store catalogue, from welcome packs to formal visits.</p>
          </div>
          <a class="btn btn-ghost-light" href="#/gift-sets">All gift sets</a>
        </div>
        <div class="gift-grid">${giftSets.items.map(giftCard).join("")}</div>
      </div>
    </section>

    <section class="section">
      <div class="container identity">
        <figure class="identity-photo" data-reveal>
          <img src="images/campus/gifts.jpg" alt="The South Tower on the Duke Kunshan University campus" loading="lazy">
          <figcaption>The South Tower</figcaption>
        </figure>
        <div data-reveal style="--i:1">
          <p class="eyebrow">Our campus</p>
          <h2>Made for the <em>DKU</em> community.</h2>
          <p>Students, faculty, staff, alumni and visitors: this collection is for everyone who calls Duke Kunshan home.
            The South Tower, the Water Pavilion, the library and the residence halls appear on magnets, scented tags and bags,
            so a piece of campus can travel with you.</p>
          <div class="identity-facts">
            <div><strong>Kunshan, Jiangsu</strong><span>Home of Duke Kunshan University</span></div>
            <div><strong>10% off</strong><span>on every product when you pay with a DKU Card</span></div>
            <div><strong>Online or in store</strong><span>Order here, or collect at the DKU Store</span></div>
          </div>
        </div>
      </div>
    </section>

    ${history.items.length ? `
    <section class="section" style="padding-top:0">
      <div class="container">
        <div class="section-head" data-reveal>
          <div><p class="eyebrow">Browsing history · Java Stack</p><h2 class="section-title">Recently <em>viewed</em></h2></div>
        </div>
        <div class="product-grid">${productGrid(history.items.slice(0, 4))}</div>
      </div>
    </section>` : ""}
  `;
  wireGiftButtons();
  observeReveals(app);
}

// One gift set card: a 2x2 collage of its products, the list, the total and an "Add set" button
function giftCard(set, index = 0) {
  return `
    <article class="gift-card" data-reveal style="--i:${index}">
      <div class="gift-collage">
        ${set.items.map((item) => `<a href="${productLink(item.product)}" title="${esc(item.product.name)}"><img src="${esc(item.product.images[0])}" alt="${esc(item.product.name)}" loading="lazy"></a>`).join("")}
      </div>
      <div class="gift-body">
        <h3>${esc(set.name)}</h3>
        <p>${esc(set.description)}</p>
        <ul class="gift-items">
          ${set.items.map((item) => `<li><span>${esc(item.product.name)}${item.variant ? ` <em>(${esc(item.variant)})</em>` : ""}</span><em>${money(item.lineTotal)}</em></li>`).join("")}
        </ul>
        <div class="gift-foot">
          <div><small>Estimated total</small><strong>${money(set.total)}</strong></div>
          <button type="button" class="btn btn-light" data-add-set="${esc(set.id)}">${ICONS.bag} Add set</button>
        </div>
      </div>
    </article>`;
}

function wireGiftButtons() {
  app.querySelectorAll("[data-add-set]").forEach((button) => {
    button.addEventListener("click", async () => {
      try {
        button.classList.add("loading");
        const cart = await API.post("/cart/add-set", { setId: button.dataset.addSet });
        flyToCart(button.closest(".gift-card").querySelector("img"));
        setCartCount(cart.count);
        toast(cart.message, { link: { href: "#/cart", label: "View cart" } });
      } catch (err) {
        toast(err.message, { type: "error" });
      } finally {
        button.classList.remove("loading");
      }
    });
  });
}

// ============================================================
//  GIFT SETS
// ============================================================
async function renderGiftSets() {
  const sets = await API.get("/gift-sets");
  app.innerHTML = `
    <div class="gift-page">
      <section class="page-banner">
        <img src="images/campus/ordering.jpg" alt="">
        <div class="container">
          <nav class="crumbs"><a href="#/">Home</a><span>/</span><span>Gift sets</span></nav>
          <h1>Gift sets</h1>
          <p>Recommended combinations from the DKU Store catalogue.</p>
        </div>
      </section>
      <section class="section gift-band">
        <div class="container">
          <div class="gift-grid">${sets.items.map(giftCard).join("")}</div>
          <p class="gift-note">Each set adds its products to your cart one by one, so you can change quantities or remove
            items there. The total is the sum of the catalogue prices. The catalogue notes that items may be swapped, added or
            removed, and that orders of 20 or more sets need lead times confirmed in advance.</p>
        </div>
      </section>
    </div>`;
  wireGiftButtons();
  observeReveals(app);
}

// ============================================================
//  SHOP (search + filter + sort)
// ============================================================
const shopState = { q: "", category: "all", sort: "featured", maxPrice: 0 };
let shopRequestId = 0; // ignore old responses if the user types quickly

const SORT_OPTIONS = [
  ["featured", "Featured"],
  ["new", "New arrivals"],
  ["price-asc", "Price: low to high"],
  ["price-desc", "Price: high to low"],
  ["name", "Name: A to Z"],
];
const PRICE_STOPS = [0, 20, 50, 100, 200, 500]; // 0 = any price

async function renderShop(params) {
  shopState.q = params.get("q") || "";
  shopState.category = params.get("category") || "all";
  shopState.sort = params.get("sort") || "featured";
  shopState.maxPrice = Number(params.get("maxPrice")) || 0;

  const categories = await API.get("/categories");
  const allCats = [{ id: "all", name: "All products", count: categories.items.reduce((s, c) => s + c.count, 0) }]
    .concat(categories.items);
  const current = categories.items.find((c) => c.id === shopState.category);

  app.innerHTML = `
    ${current ? `
    <section class="page-banner">
      <img src="${esc(current.image)}" alt="">
      <div class="container">
        <nav class="crumbs"><a href="#/">Home</a><span>/</span><a href="#/shop">Shop</a><span>/</span><span>${esc(current.name)}</span></nav>
        <h1 id="shop-title">${esc(current.name)}</h1>
        <p id="shop-sub">${esc(current.tagline)}</p>
      </div>
    </section>` : `
    <section class="page-head">
      <div class="container">
        <nav class="crumbs"><a href="#/">Home</a><span>/</span><span>Shop</span></nav>
        <h1 id="shop-title">Shop all</h1>
        <p id="shop-sub" class="page-sub">Every product in the DKU Store catalogue: apparel, accessories, bags, stationery, keepsakes and home goods.</p>
      </div>
    </section>`}

    <div class="container shop-layout">
      <aside class="filters" aria-label="Filters">
        <div>
          <label class="filter-label" for="shop-q">Search</label>
          <div class="input-icon">${ICONS.search}<input id="shop-q" type="search" placeholder="Try “blue notebook”" value="${esc(shopState.q)}" autocomplete="off"></div>
        </div>
        <div>
          <p class="filter-label">Category</p>
          <div class="cat-list" id="cat-list">
            ${allCats.map((c) => `
              <button type="button" data-cat="${c.id}" class="${c.id === shopState.category ? "active" : ""}">
                <span>${esc(c.name)}</span><em>${c.count}</em>
              </button>`).join("")}
          </div>
        </div>
        <div>
          <p class="filter-label">Max price</p>
          <div class="price-stops" id="price-stops">
            ${PRICE_STOPS.map((v) => `<button type="button" data-max="${v}" class="${v === shopState.maxPrice ? "active" : ""}">${v ? "¥" + v : "Any"}</button>`).join("")}
          </div>
        </div>
        <button type="button" class="link-btn" id="clear-filters">Clear all filters</button>
      </aside>

      <section class="results">
        <div class="results-bar">
          <p id="result-count" class="result-count"></p>
          <label class="sort-select">Sort by
            <select id="shop-sort">
              ${SORT_OPTIONS.map(([v, l]) => `<option value="${v}" ${v === shopState.sort ? "selected" : ""}>${l}</option>`).join("")}
            </select>
          </label>
        </div>
        <div id="product-grid" class="product-grid cols-3">${loadingGrid(6)}</div>
        <details class="algo-log">
          <summary>How the Java backend built these results</summary>
          <ol id="algo-steps"></ol>
        </details>
      </section>
    </div>`;

  // --- wire up the controls ---
  const qInput = document.getElementById("shop-q");
  qInput.addEventListener("input", debounce(() => {
    shopState.q = qInput.value;
    loadShopResults();
  }, 250));

  document.getElementById("cat-list").addEventListener("click", (e) => {
    const button = e.target.closest("button[data-cat]");
    if (!button) return;
    // A different category has its own banner, so redraw the page for it
    const params = new URLSearchParams();
    if (button.dataset.cat !== "all") params.set("category", button.dataset.cat);
    if (shopState.q.trim()) params.set("q", shopState.q.trim());
    if (shopState.sort !== "featured") params.set("sort", shopState.sort);
    if (shopState.maxPrice) params.set("maxPrice", shopState.maxPrice);
    const qs = params.toString();
    location.hash = "#/shop" + (qs ? "?" + qs : "");
  });

  document.getElementById("price-stops").addEventListener("click", (e) => {
    const button = e.target.closest("button[data-max]");
    if (!button) return;
    shopState.maxPrice = Number(button.dataset.max);
    document.querySelectorAll("#price-stops button").forEach((b) => b.classList.toggle("active", b === button));
    loadShopResults();
  });

  document.getElementById("shop-sort").addEventListener("change", (e) => {
    shopState.sort = e.target.value;
    loadShopResults();
  });

  document.getElementById("clear-filters").addEventListener("click", () => {
    location.hash = "#/shop";
  });

  // On phones the category list scrolls sideways - make sure the active one is visible
  const activeCat = document.querySelector("#cat-list button.active");
  if (activeCat && window.innerWidth <= 900) {
    document.getElementById("cat-list").scrollLeft = activeCat.offsetLeft - 16;
  }

  await loadShopResults(true);
}

async function loadShopResults(first = false) {
  const requestId = ++shopRequestId;

  // Build the query string that Java's ProductCatalog.query() reads
  const params = {};
  if (shopState.q.trim()) params.q = shopState.q.trim();
  if (shopState.category !== "all") params.category = shopState.category;
  if (shopState.sort !== "featured") params.sort = shopState.sort;
  if (shopState.maxPrice) params.maxPrice = shopState.maxPrice;

  // Keep the address bar in sync (without reloading the page) so the URL can be shared
  const qs = new URLSearchParams(params).toString();
  history.replaceState(null, "", "#/shop" + (qs ? "?" + qs : ""));
  highlightNav();

  const grid = document.getElementById("product-grid");
  if (!first) grid.classList.add("swapping");
  const [data] = await Promise.all([
    API.get("/products", params),
    new Promise((r) => setTimeout(r, first || reduceMotion ? 0 : 180)), // let the fade-out finish
  ]);
  if (requestId !== shopRequestId) return;  // a newer request already started
  if (!document.contains(grid)) return;     // the shopper already left the shop page

  if (shopState.q.trim()) {
    document.getElementById("shop-title").innerHTML = `Results for “${esc(shopState.q.trim())}”`;
  }
  document.getElementById("result-count").innerHTML = `<strong>${data.count}</strong> ${data.count === 1 ? "product" : "products"}`;

  grid.innerHTML = data.items.length
    ? productGrid(data.items)
    : emptyState(ICONS.search, "No matches", "Try a different word, another category or a higher price limit.", "#/shop", "Clear filters");
  grid.classList.remove("swapping");

  document.getElementById("algo-steps").innerHTML = data.steps.map((s) => `<li>${esc(s)}</li>`).join("");
}

// ============================================================
//  PRODUCT DETAIL
// ============================================================
async function renderProduct(id) {
  const data = await API.get("/products/" + encodeURIComponent(id)); // Java also pushes this onto the history stack
  const p = data.product;

  app.innerHTML = `
    <div class="container product-page">
      <div class="product-top">
        <nav class="crumbs"><a href="#/">Home</a><span>/</span>
          <a href="#/shop?category=${p.category}">${esc(p.categoryName)}</a><span>/</span><span>${esc(p.name)}</span></nav>
        <button type="button" class="back-btn" id="history-back" ${data.canGoBack ? "" : "disabled"}
                title="Pops the current product off the browsing-history stack">← Previous product</button>
      </div>

      <div class="product-layout">
        <div class="gallery">
          <div class="gallery-main" id="gallery-main">
            <img src="${esc(p.images[0])}" alt="${esc(p.name)}" id="gallery-img">
          </div>
          ${p.images.length > 1 ? `
          <div class="gallery-thumbs" id="gallery-thumbs">
            ${p.images.map((src, i) => `<button type="button" data-src="${esc(src)}" class="${i === 0 ? "active" : ""}" aria-label="Photo ${i + 1}"><img src="${esc(src)}" alt=""></button>`).join("")}
          </div>` : ""}
          <p class="gallery-note">Product photo from the DKU Store catalogue.</p>
        </div>

        <div class="product-info">
          ${buyBoxHtml(p)}
          <ul class="buy-notes">
            <li>${ICONS.card}<span>Pay with your DKU Card at checkout for ${10}% off.</span></li>
            <li>${ICONS.store}<span>Order online and collect at the DKU Store, or ask for delivery.</span></li>
          </ul>
          <div class="accordion">
            ${p.sizeChart.length ? `
            <details>
              <summary>Size guide</summary>
              <div class="acc-body">
                <div class="size-table-wrap">
                  <table class="size-table">
                    <thead><tr>${p.sizeChart[0].map((h) => `<th>${esc(h)}</th>`).join("")}</tr></thead>
                    <tbody>${p.sizeChart.slice(1).map((row) => `<tr>${row.map((c) => `<td>${esc(c)}</td>`).join("")}</tr>`).join("")}</tbody>
                  </table>
                </div>
                <p class="size-note">Measurements in cm, from the catalogue; they may vary by 1 to 2 cm.
                  ${p.sizeChart.some((r) => r[0].endsWith("*")) ? "*The catalogue lists these body weights without a unit." : ""}</p>
              </div>
            </details>` : ""}
            <details ${p.sizeChart.length ? "" : "open"}>
              <summary>Product details</summary>
              <div class="acc-body"><ul>${p.details.map((d) => `<li>${esc(d)}</li>`).join("")}</ul></div>
            </details>
          </div>
        </div>
      </div>

      ${data.related.length ? `
      <section class="section-tight">
        <div class="section-head" data-reveal>
          <div><p class="eyebrow">Same collection</p><h2 class="section-title">You may also <em>like</em></h2></div>
          <a class="link-arrow" href="#/shop?category=${p.category}">All ${esc(p.categoryName)} <span>→</span></a>
        </div>
        <div class="product-grid">${productGrid(data.related)}</div>
      </section>` : ""}

      ${data.history.length > 1 ? `
      <section class="section-tight" style="padding-top:0">
        <div class="section-head">
          <div><p class="eyebrow">Java Stack · newest on top</p><h2 class="section-title">Recently <em>viewed</em></h2></div>
          <button type="button" class="link-btn" id="clear-history">Clear history</button>
        </div>
        <div class="history-row">
          ${data.history.map((h, i) => `
            <a href="${productLink(h)}" class="history-chip ${i === 0 ? "current" : ""}">
              <img src="${esc(h.images[0])}" alt="" loading="lazy">
              <span><small>${i === 0 ? "Top · you are here" : "#" + (i + 1)}</small>${esc(h.name)}</span>
            </a>`).join("")}
        </div>
      </section>` : ""}
    </div>`;

  const img = document.getElementById("gallery-img");
  wireBuyBox(app.querySelector(".product-info"), p, img);

  // --- gallery: thumbnails and hover zoom ---
  const thumbs = document.getElementById("gallery-thumbs");
  if (thumbs) {
    thumbs.addEventListener("click", (e) => {
      const button = e.target.closest("button[data-src]");
      if (!button) return;
      thumbs.querySelectorAll("button").forEach((b) => b.classList.toggle("active", b === button));
      img.classList.add("fading");
      setTimeout(() => { img.src = button.dataset.src; img.classList.remove("fading"); }, 180);
    });
  }
  const main = document.getElementById("gallery-main");
  main.addEventListener("mousemove", (e) => {
    const r = main.getBoundingClientRect();
    img.style.transformOrigin = `${((e.clientX - r.left) / r.width) * 100}% ${((e.clientY - r.top) / r.height) * 100}%`;
  });
  main.addEventListener("click", () => main.classList.toggle("zoomed"));
  main.addEventListener("mouseleave", () => main.classList.remove("zoomed"));

  // --- back button: pops the browsing-history stack in Java ---
  document.getElementById("history-back").addEventListener("click", async () => {
    const result = await API.post("/history/back");
    if (result.product) {
      location.hash = productLink(result.product);
    }
  });

  const clearHistory = document.getElementById("clear-history");
  if (clearHistory) {
    clearHistory.addEventListener("click", async () => {
      await API.post("/history/clear");
      toast("Browsing history cleared");
      renderProduct(p.id);
    });
  }
  observeReveals(app);
}

// ============================================================
//  CART
// ============================================================
async function renderCart() {
  const cart = await API.get("/cart");
  drawCart(cart);
}

function variantText(item) {
  return item.variant || item.product.categoryName;
}

function drawCart(cart) {
  setCartCount(cart.count);

  if (!cart.items.length) {
    app.innerHTML = `
      <div class="container cart-page">
        ${emptyState(ICONS.bag, "Your cart is empty", "Find something you love: tees, notebooks, teddy bears and more.", "#/shop", "Start shopping")}
        ${cart.canUndo ? `<div class="center"><button type="button" class="btn btn-outline" id="undo-remove">${ICONS.undo} Undo last removal</button></div>` : ""}
      </div>`;
    wireUndo();
    return;
  }

  app.innerHTML = `
    <div class="container cart-page">
      <div class="cart-head">
        <h1>Your cart <span>${cart.count} ${cart.count === 1 ? "item" : "items"}</span></h1>
        <a class="link-arrow" href="#/shop">← Continue shopping</a>
      </div>
      <div class="cart-layout">
        <div>
          <div class="cart-lines" id="cart-lines">
            ${cart.items.map((item, i) => `
              <article class="cart-line" data-key="${esc(item.key)}" data-qty="${item.quantity}" style="--i:${i}">
                <a href="${productLink(item.product)}" class="line-art"><img src="${esc(item.product.images[0])}" alt="${esc(item.product.name)}"></a>
                <div class="line-info">
                  <a href="${productLink(item.product)}" class="line-name">${esc(item.product.name)}</a>
                  <p>${esc(variantText(item))}</p>
                  <p>${item.estimate ? `<span class="est">From ${money(item.unitPrice)} each · the store confirms the final price</span>` : `${money(item.unitPrice)} each`}</p>
                </div>
                <div class="qty qty-sm">
                  <button type="button" data-act="dec" aria-label="Decrease quantity">−</button>
                  <span>${item.quantity}</span>
                  <button type="button" data-act="inc" aria-label="Increase quantity" ${item.quantity >= 10 ? "disabled" : ""}>+</button>
                </div>
                <p class="line-total">${money(item.lineTotal)}</p>
                <button type="button" class="line-remove" data-act="remove" aria-label="Remove ${esc(item.product.name)}">${ICONS.close}</button>
              </article>`).join("")}
          </div>
          ${cart.canUndo ? `<button type="button" class="link-btn undo-inline" id="undo-remove">${ICONS.undo}Undo last removal</button>` : ""}
        </div>

        <aside class="summary">
          <h3>Order summary</h3>
          <dl class="totals">
            <div><dt>Subtotal</dt><dd>${money(cart.subtotal)}</dd></div>
            <div><dt>Collection</dt><dd>At checkout</dd></div>
            <div class="grand"><dt>Total</dt><dd>${money(cart.total)}</dd></div>
          </dl>
          <div class="card-perk">${ICONS.card}<span>Pay with your DKU Card at checkout and save <strong>${money(cart.dkuCardSaving)}</strong> (${cart.dkuCardPercent}% off).</span></div>
          <a class="btn btn-primary btn-lg btn-block" href="#/checkout">Proceed to checkout</a>
          ${cart.hasEstimates ? `<p class="summary-note">${ICONS.shield}<span>Some items have a price range. They are counted at the lowest price; the store confirms the final price.</span></p>` : ""}
          <p class="summary-note">${ICONS.shield}<span>Demo checkout. No payment is taken.</span></p>
        </aside>
      </div>
    </div>`;

  // One click handler for every + / − / remove button (event delegation)
  document.getElementById("cart-lines").addEventListener("click", async (e) => {
    const button = e.target.closest("button[data-act]");
    if (!button) return;
    const line = button.closest(".cart-line");
    const key = line.dataset.key;
    const qty = Number(line.dataset.qty);

    try {
      if (button.dataset.act === "inc") {
        drawCart(await API.post("/cart/update", { key, quantity: qty + 1 }));
      } else if (button.dataset.act === "dec") {
        const cartAfter = await API.post("/cart/update", { key, quantity: qty - 1 });
        drawCart(cartAfter);
        if (qty - 1 === 0) offerUndo("Item removed from your cart");
      } else if (button.dataset.act === "remove") {
        line.classList.add("leaving");
        const cartAfter = await API.post("/cart/remove", { key });
        setTimeout(() => {
          drawCart(cartAfter);
          offerUndo(cartAfter.message);
        }, 240);
      }
    } catch (err) {
      toast(err.message, { type: "error" });
    }
  });
  wireUndo();
}

// The cart's undo button pops Java's undo stack
async function undoRemove() {
  const cart = await API.post("/cart/undo");
  toast(cart.message);
  if (location.hash.startsWith("#/cart")) drawCart(cart);
  else setCartCount(cart.count);
}

function offerUndo(message) {
  toast(message, { actionLabel: "Undo", onAction: undoRemove, duration: 6000 });
}

function wireUndo() {
  const button = document.getElementById("undo-remove");
  if (button) button.addEventListener("click", undoRemove);
}

// ============================================================
//  CHECKOUT
// ============================================================
async function renderCheckout() {
  let payment = "DKU Card";
  const cart = await API.get("/cart", { payment });
  if (!cart.items.length) {
    location.hash = "#/cart";
    return;
  }
  setCartCount(cart.count);

  app.innerHTML = `
    <div class="container checkout-page">
      <ol class="steps-bar">
        <li class="done"><span>1</span>Cart</li>
        <li class="active"><span>2</span>Details</li>
        <li><span>3</span>Confirmation</li>
      </ol>
      <div class="checkout-layout">
        <form id="checkout-form" class="checkout-form" novalidate>
          <section class="form-card">
            <h3><span>01</span>Contact</h3>
            <div class="field-row">
              <label class="field"><span>Full name</span><input name="name" required autocomplete="name" placeholder="Your name"></label>
              <label class="field"><span>Email</span><input name="email" type="email" required autocomplete="email" placeholder="you@example.com"></label>
            </div>
          </section>

          <section class="form-card">
            <h3><span>02</span>Collection</h3>
            <div class="choice-grid" id="fulfilment-options">
              <label class="choice"><input type="radio" name="fulfilment" value="pickup" checked>
                <span><strong>Collect in store</strong><em>Pick up at the DKU Store</em><b>Free</b></span></label>
              <label class="choice"><input type="radio" name="fulfilment" value="delivery">
                <span><strong>Delivery</strong><em>To your address</em><b>Cost confirmed by the store</b></span></label>
            </div>
            <div id="address-fields" class="hidden">
              <label class="field"><span>Address</span><input name="address" autocomplete="street-address" placeholder="Street, building, room"></label>
              <div class="field-row three">
                <label class="field"><span>City</span><input name="city" autocomplete="address-level2" placeholder="Kunshan"></label>
                <label class="field"><span>Province</span><input name="province" autocomplete="address-level1" placeholder="Jiangsu"></label>
                <label class="field"><span>Postcode</span><input name="postcode" autocomplete="postal-code" placeholder="Postcode" maxlength="10"></label>
              </div>
            </div>
          </section>

          <section class="form-card">
            <h3><span>03</span>Payment</h3>
            <div class="choice-grid" id="payment-options">
              <label class="choice"><input type="radio" name="payment" value="DKU Card" checked>
                <span><strong>DKU Card</strong><em>Simulated</em><b>10% off all products</b></span></label>
              <label class="choice"><input type="radio" name="payment" value="Bank card">
                <span><strong>Bank card</strong><em>Simulated</em></span></label>
            </div>
            <p class="demo-note">${ICONS.shield} This is a demo store. No card details are collected and nothing is charged.</p>
          </section>

          <p class="form-error" id="form-error" role="alert"></p>
          <button type="submit" class="btn btn-primary btn-lg btn-block" id="place-order">
            Place order · <span id="place-total">${money(cart.total)}</span>
          </button>
        </form>

        <aside class="summary" id="checkout-summary"></aside>
      </div>
    </div>`;

  drawCheckoutSummary(cart);

  document.getElementById("fulfilment-options").addEventListener("change", (e) => {
    document.getElementById("address-fields").classList.toggle("hidden", e.target.value !== "delivery");
  });

  // Changing the payment method asks Java to recalculate the DKU Card discount
  document.getElementById("payment-options").addEventListener("change", async (e) => {
    payment = e.target.value;
    drawCheckoutSummary(await API.get("/cart", { payment }));
  });

  document.getElementById("checkout-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const form = e.target;
    const errorBox = document.getElementById("form-error");
    const button = document.getElementById("place-order");
    errorBox.textContent = "";
    button.disabled = true;
    button.classList.add("loading");

    try {
      // Java validates the form, builds the Order and puts it in the queue
      const result = await API.post("/orders", Object.fromEntries(new FormData(form)));
      setCartCount(0);
      location.hash = "#/order/" + encodeURIComponent(result.order.id);
    } catch (err) {
      errorBox.textContent = err.message;
      button.disabled = false;
      button.classList.remove("loading");
    }
  });
}

function miniLine(item) {
  return `
    <div class="mini-line">
      <span class="mini-art"><img src="${esc(item.product.images[0])}" alt=""><b>${item.quantity}</b></span>
      <span class="mini-name">${esc(item.product.name)}<small>${esc(item.variant)}</small></span>
      <span>${item.estimate ? "from " : ""}${money(item.lineTotal)}</span>
    </div>`;
}

function drawCheckoutSummary(cart) {
  document.getElementById("checkout-summary").innerHTML = `
    <h3>Order summary</h3>
    <div class="mini-lines">${cart.items.map(miniLine).join("")}</div>
    <dl class="totals">
      <div><dt>Subtotal</dt><dd>${money(cart.subtotal)}</dd></div>
      ${cart.discount ? `<div class="saving"><dt>DKU Card (${cart.dkuCardPercent}% off)</dt><dd>−${money(cart.discount)}</dd></div>` : ""}
      <div class="grand"><dt>Total</dt><dd>${money(cart.total)}</dd></div>
    </dl>
    ${cart.hasEstimates ? `<p class="summary-note">${ICONS.shield}<span>Includes items priced “from”. The store confirms final prices.</span></p>` : ""}`;
  document.getElementById("place-total").textContent = money(cart.total);
}

// ============================================================
//  ORDER CONFIRMATION
// ============================================================
async function renderConfirmation(id) {
  const { order } = await API.get("/orders/" + encodeURIComponent(id));
  const firstName = order.customerName.split(" ")[0];
  const fulfilmentLabel = order.fulfilment === "pickup" ? "Collect in store" : "Delivery (cost confirmed by the store)";

  app.innerHTML = `
    <div class="container confirm-page">
      <ol class="steps-bar">
        <li class="done"><span>1</span>Cart</li>
        <li class="done"><span>2</span>Details</li>
        <li class="active"><span>3</span>Confirmation</li>
      </ol>
      <div class="confirm-card">
        <div class="check-circle">${ICONS.check}</div>
        <p class="eyebrow">Order confirmed</p>
        <h1>Thank you, ${esc(firstName)}.</h1>
        <p class="confirm-lead">Order <strong>${esc(order.id)}</strong> has been placed. A (pretend) receipt is on its way to
          <strong>${esc(order.email)}</strong>.</p>

        <div class="queue-pill ${order.status === "Waiting" ? "" : "done"}">
          ${order.status === "Waiting"
            ? `${ICONS.queue}<span>Your order is <strong>#${order.queuePosition}</strong> in the processing queue</span>`
            : `${ICONS.check}<span>Processed and ready</span>`}
        </div>

        <div class="confirm-grid">
          <div class="confirm-items">
            <h4>Items (${order.itemCount})</h4>
            ${order.items.map(miniLine).join("")}
          </div>
          <div class="confirm-info">
            <h4>Collection</h4>
            <p><strong>${esc(order.customerName)}</strong><br>${esc(order.address)}<br>${fulfilmentLabel}</p>
            <h4>Payment</h4>
            <p>${esc(order.paymentMethod)} (simulated)</p>
            <dl class="totals">
              <div><dt>Subtotal</dt><dd>${money(order.subtotal)}</dd></div>
              ${order.discount ? `<div class="saving"><dt>DKU Card discount</dt><dd>−${money(order.discount)}</dd></div>` : ""}
              <div class="grand"><dt>Total</dt><dd>${money(order.total)}</dd></div>
            </dl>
            ${order.hasEstimates ? `<p class="summary-note">${ICONS.shield}<span>Some prices are “from” prices; the store confirms the final amount.</span></p>` : ""}
          </div>
        </div>

        <div class="confirm-actions">
          <a class="btn btn-primary" href="#/orders">See the order queue</a>
          <a class="btn btn-outline" href="#/shop">Keep shopping</a>
        </div>
      </div>
    </div>`;
}

// ============================================================
//  ORDER QUEUE (FIFO)
// ============================================================
async function renderOrders() {
  drawOrders(await API.get("/orders"));
}

function timeAgo(ms) {
  const seconds = Math.round((Date.now() - ms) / 1000);
  if (seconds < 60) return "just now";
  const minutes = Math.round(seconds / 60);
  if (minutes < 60) return minutes + " min ago";
  return Math.round(minutes / 60) + " h ago";
}

function drawOrders(data) {
  const waiting = data.waiting;

  app.innerHTML = `
    <section class="page-head">
      <div class="container">
        <nav class="crumbs"><a href="#/">Home</a><span>/</span><span>Order queue</span></nav>
        <h1>Order queue</h1>
        <p class="page-sub">Every placed order joins the back of a Java <code>MyQueue</code>. The store always processes the
          order at the <strong>front</strong> first: first in, first out.</p>
      </div>
    </section>

    <div class="container orders-page">
      <section class="queue-panel">
        <div class="queue-head">
          <h3>Waiting <span class="count-pill">${waiting.length}</span></h3>
          <button type="button" class="btn btn-primary" id="process-next" ${waiting.length ? "" : "disabled"}>
            Process next order ${ICONS.arrow}
          </button>
        </div>
        ${waiting.length ? `
          <div class="queue-lane">
            <span class="lane-end">FRONT<small>dequeue</small></span>
            ${waiting.map((o, i) => `
              <a href="#/order/${o.id}" class="queue-card ${i === 0 ? "next" : ""}" style="--i:${i}">
                <span class="queue-pos">#${o.queuePosition}</span>
                <strong>${esc(o.id)}</strong>
                <span>${esc(o.customerName)}</span>
                <span class="queue-meta">${o.itemCount} ${o.itemCount === 1 ? "item" : "items"} · ${money(o.total)}</span>
                <span class="queue-time">${timeAgo(o.placedAt)}</span>
              </a>`).join('<span class="lane-arrow">→</span>')}
            <span class="lane-end">BACK<small>enqueue</small></span>
          </div>`
        : emptyState(ICONS.queue, "The queue is empty", "Place an order and it will show up here, waiting to be processed.", "#/shop", "Go shopping")}
      </section>

      <section class="processed-panel">
        <h3>Processed <span class="count-pill light">${data.processed.length}</span></h3>
        ${data.processed.length ? `
          <div class="processed-list">
            ${data.processed.map((o) => `
              <a href="#/order/${o.id}" class="processed-row ${o.id === data.justProcessed ? "fresh" : ""}">
                <span class="done-dot">${ICONS.check}</span>
                <strong>${esc(o.id)}</strong>
                <span>${esc(o.customerName)}</span>
                <span>${o.itemCount} ${o.itemCount === 1 ? "item" : "items"}</span>
                <span class="processed-total">${money(o.total)}</span>
              </a>`).join("")}
          </div>`
        : `<p class="muted">Nothing processed yet. Click <em>Process next order</em> to dequeue the order at the front.</p>`}
      </section>
    </div>`;

  const button = document.getElementById("process-next");
  button.addEventListener("click", async () => {
    button.disabled = true;
    const first = document.querySelector(".queue-card.next");
    if (first) first.classList.add("leaving");
    const result = await API.post("/orders/process"); // Java dequeues from the front
    setTimeout(() => {
      drawOrders(result);
      if (result.justProcessed) toast(`${result.justProcessed} processed (dequeued from the front)`);
    }, 350);
  });
}

// ============================================================
//  UNDER THE HOOD - live view of every Java data structure
// ============================================================
async function renderUnderTheHood() {
  const s = await API.get("/structures");
  const maxBucket = Math.max(1, ...s.hashMap.bucketSizes);

  const arrayCells = [];
  for (let i = 0; i < s.arrayList.capacity; i++) {
    arrayCells.push(i < s.arrayList.size
      ? `<span class="cell filled" title="${esc(s.arrayList.ids[i])}"><b>${i}</b></span>`
      : `<span class="cell"><b>${i}</b></span>`);
  }

  app.innerHTML = `
    <section class="page-head">
      <div class="container">
        <nav class="crumbs"><a href="#/">Home</a><span>/</span><span>Under the hood</span></nav>
        <h1>Under the hood</h1>
        <p class="page-sub">A live snapshot of the data structures inside the Java backend. Browse products, fill your cart
          and place orders, then come back here to watch them change.</p>
      </div>
    </section>

    <div class="container hood-grid">
      <article class="hood-card">
        <header><span class="ds-tag">ArrayList</span><code>datastructures/MyArrayList.java</code></header>
        <h3>Product catalogue</h3>
        <p>All ${s.arrayList.size} products sit in a dynamic array. When it fills up, it doubles its capacity and copies
          the items over. Reading item <em>i</em> is O(1).</p>
        <div class="array-cells">${arrayCells.join("")}</div>
        <p class="hood-stat">size <strong>${s.arrayList.size}</strong> · capacity <strong>${s.arrayList.capacity}</strong></p>
      </article>

      <article class="hood-card">
        <header><span class="ds-tag">HashMap</span><code>datastructures/MyHashMap.java</code></header>
        <h3>Product lookup by ID</h3>
        <p>Product IDs are hashed into buckets so a product page finds its product in O(1). Bars show how many
          entries each bucket's chain holds (collisions).</p>
        <div class="bucket-bars">
          ${s.hashMap.bucketSizes.map((n, i) => `<span title="bucket ${i}: ${n}" style="--h:${(n / maxBucket) * 100}%" class="${n ? "" : "zero"}"></span>`).join("")}
        </div>
        <p class="hood-stat"><strong>${s.hashMap.size}</strong> entries in <strong>${s.hashMap.buckets}</strong> buckets
          · load factor ${(s.hashMap.size / s.hashMap.buckets).toFixed(2)}</p>
        <div class="map-rows">
          <p class="map-title">Second HashMap: category → products</p>
          ${s.categoryMap.map((c) => `<a href="#/shop?category=${c.id}" class="map-row"><code>"${c.id}"</code><span>→</span><em>${c.count} products</em></a>`).join("")}
        </div>
      </article>

      <article class="hood-card">
        <header><span class="ds-tag">LinkedList</span><code>store/ShoppingCart.java</code></header>
        <h3>Shopping cart</h3>
        <p>Each cart line is a node in a doubly linked list. New items go on the tail in O(1), and removing one only
          re-links its neighbours.</p>
        <div class="node-chain">
          <span class="node-label">head</span>
          ${s.linkedList.length
            ? s.linkedList.map((n) => `<span class="node">${esc(n.name)}<small>${n.size ? esc(n.size) + " · " : ""}×${n.quantity}</small></span>`).join('<span class="link">⇄</span>')
            : `<span class="node empty">empty</span>`}
          <span class="node-label">null</span>
        </div>
        <p class="hood-stat">Undo stack: <strong>${s.undoStackSize}</strong> removed ${s.undoStackSize === 1 ? "item" : "items"} waiting to be restored</p>
        <a class="link-arrow" href="#/cart">Open cart <span>→</span></a>
      </article>

      <article class="hood-card">
        <header><span class="ds-tag">Stack</span><code>store/BrowsingHistory.java</code></header>
        <h3>Browsing history</h3>
        <p>Opening a product pushes it on top. The product page's <em>Previous product</em> button pops the top and returns
          to the one underneath: last in, first out. Quick view does not push.</p>
        <div class="stack-view">
          ${s.stack.length
            ? s.stack.map((n, i) => `<a href="#/product/${n.id}" class="stack-item ${i === 0 ? "top" : ""}">${i === 0 ? "<em>TOP</em>" : ""}${esc(n.name)}</a>`).join("")
            : `<span class="stack-item empty">empty. Open a product to push it.</span>`}
        </div>
      </article>

      <article class="hood-card">
        <header><span class="ds-tag">Queue</span><code>store/OrderQueue.java</code></header>
        <h3>Order processing</h3>
        <p>Placed orders are enqueued at the back. Processing always dequeues the front: first in, first out.
          ${s.processedCount} processed so far.</p>
        <div class="node-chain">
          <span class="node-label">front</span>
          ${s.queue.length
            ? s.queue.map((o) => `<span class="node">${esc(o.id)}<small>${o.items} items</small></span>`).join('<span class="link">→</span>')
            : `<span class="node empty">empty</span>`}
          <span class="node-label">back</span>
        </div>
        <a class="link-arrow" href="#/orders">Open order queue <span>→</span></a>
      </article>

      <article class="hood-card">
        <header><span class="ds-tag">Algorithms</span><code>algorithms/Sorting.java · Searching.java</code></header>
        <h3>Searching &amp; sorting</h3>
        <ul class="algo-list">
          <li><strong>Linear search</strong>: the search bar checks every product for your keywords. <a href="#/shop?q=blue">Try it →</a></li>
          <li><strong>Insertion sort</strong>: price low to high and high to low. <a href="#/shop?sort=price-asc">Try it →</a></li>
          <li><strong>Selection sort</strong>: name A to Z, and new arrivals first. <a href="#/shop?sort=new">Try it →</a></li>
          <li><strong>Binary search</strong>: the max-price filter finds the cut-off in a price-sorted list. <a href="#/shop?maxPrice=50">Try it →</a></li>
        </ul>
        <p class="muted">Every shop page has a “How the Java backend built these results” panel listing the exact steps and comparison counts.</p>
      </article>
    </div>`;
}

function renderNotFound() {
  app.innerHTML = `<div class="container">${emptyState(ICONS.search, "Page not found", "That page doesn't exist.", "#/", "Back to home")}</div>`;
}

function renderError(err) {
  const offline = err instanceof TypeError; // fetch() throws TypeError when the server is down
  app.innerHTML = `<div class="container">${emptyState(ICONS.shield,
    offline ? "Can't reach the store server" : "Something went wrong",
    offline ? "Start the Java backend with <code>run.bat</code> (or <code>./run.sh</code>) and refresh this page." : esc(err.message),
    "#/", "Back to home")}</div>`;
}
