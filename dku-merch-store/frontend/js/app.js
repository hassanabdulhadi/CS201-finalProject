// app.js - starts the frontend: a small hash router plus a few site-wide event handlers.
//
// URLs look like  #/shop?category=apparel   #/product/classic-t-shirt   #/cart
// Changing the part after "#" never reloads the page; we just draw a different view.

function parseHash() {
  const hash = location.hash.slice(1) || "/";
  const [path, query] = hash.split("?");
  return {
    parts: path.split("/").filter(Boolean),
    params: new URLSearchParams(query || ""),
  };
}

// Highlight the current category / page in the navigation bar
function highlightNav() {
  const { parts, params } = parseHash();
  const page = parts[0] || "";
  const category = params.get("category") || "all";
  document.querySelectorAll(".cat-nav [data-cat]").forEach((link) => {
    link.classList.toggle("active", page === "shop" && link.dataset.cat === category);
  });
  document.querySelectorAll(".cat-nav [data-page]").forEach((link) => {
    link.classList.toggle("active", link.dataset.page === page);
  });
}

async function router() {
  const { parts, params } = parseHash();
  const page = parts[0] || "";
  highlightNav();
  closeModal();

  // Restart the page-enter animation for the new page
  app.classList.remove("view-enter");
  void app.offsetWidth;
  app.classList.add("view-enter");

  // Keep the header search box in sync with the shop search
  document.getElementById("header-q").value = page === "shop" ? params.get("q") || "" : "";

  try {
    if (page === "") await renderHome();
    else if (page === "shop") await renderShop(params);
    else if (page === "product" && parts[1]) await renderProduct(decodeURIComponent(parts[1]));
    else if (page === "gift-sets") await renderGiftSets();
    else if (page === "cart") await renderCart();
    else if (page === "checkout") await renderCheckout();
    else if (page === "order" && parts[1]) await renderConfirmation(decodeURIComponent(parts[1]));
    else if (page === "orders") await renderOrders();
    else if (page === "under-the-hood") await renderUnderTheHood();
    else renderNotFound();
  } catch (err) {
    console.error(err);
    renderError(err);
  }
  window.scrollTo({ top: 0, behavior: "instant" });
}

// Header search -> shop page with ?q=
document.getElementById("header-search").addEventListener("submit", (e) => {
  e.preventDefault();
  const q = document.getElementById("header-q").value.trim();
  location.hash = q ? "#/shop?q=" + encodeURIComponent(q) : "#/shop";
});

// Product card buttons work on every page via event delegation:
//   "Quick view"  opens the modal
//   "Add to cart" adds products that need no choices straight away
//   "Choose"      opens the modal so the shopper can pick a colour / size / option
document.addEventListener("click", async (e) => {
  const viewButton = e.target.closest("[data-quick-view]");
  if (viewButton) {
    e.preventDefault();
    openQuickView(viewButton.dataset.quickView).catch((err) => toast(err.message, { type: "error" }));
    return;
  }

  const button = e.target.closest("[data-quick-add]");
  if (!button) return;
  e.preventDefault();

  const productId = button.dataset.quickAdd;
  if (button.dataset.needsChoice === "true") {
    openQuickView(productId).catch((err) => toast(err.message, { type: "error" }));
    return;
  }
  try {
    button.classList.add("added");
    const cart = await API.post("/cart/add", { productId, quantity: 1 });
    flyToCart(button.closest(".card").querySelector(".card-media img"));
    setCartCount(cart.count);
    toast(cart.message, { link: { href: "#/cart", label: "View cart" } });
  } catch (err) {
    toast(err.message, { type: "error" });
  } finally {
    setTimeout(() => button.classList.remove("added"), 700);
  }
});

// A soft shadow under the sticky header once the page scrolls
const header = document.getElementById("site-header");
window.addEventListener("scroll", () => header.classList.toggle("scrolled", window.scrollY > 8), { passive: true });

window.addEventListener("hashchange", router);

// First load: draw the page and fetch the cart count
router();
API.get("/cart").then((cart) => setCartCount(cart.count)).catch(() => {});
