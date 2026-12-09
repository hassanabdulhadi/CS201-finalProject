// ui.js - small helpers shared by every page: formatting, product cards, the buy box,
// the quick-view modal, toasts, the cart badge and scroll animations.

const app = document.getElementById("app");
const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

// 6800 -> "¥68"   950 -> "¥9.50"   (Java sends every price in fen)
function money(fen) {
  const yuan = fen / 100;
  return "¥" + (Number.isInteger(yuan) ? yuan.toLocaleString("en-US") : yuan.toFixed(2));
}

// "¥68", or "¥8 – ¥9" when the catalogue only gives a range
function priceText(product) {
  return product.maxPrice > product.price ? `${money(product.price)} – ${money(product.maxPrice)}` : money(product.price);
}

// Escape text before putting it into HTML, so a product name can never break the page.
function esc(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function swatchClass(color) {
  return "sw-" + color.toLowerCase();
}

function productLink(product) {
  return "#/product/" + encodeURIComponent(product.id);
}

// One product tile, used on the home page, shop page and "related" rows
function productCard(product, index = 0) {
  const needsChoice = product.needsChoice;
  return `
    <article class="card" style="--i:${index % 12}">
      <div class="card-visual">
      <a href="${productLink(product)}" class="card-media" aria-label="${esc(product.name)}">
        ${product.badge ? `<span class="card-badge">${esc(product.badge)}</span>` : ""}
        <img src="${esc(product.images[0])}" alt="${esc(product.name)}" loading="lazy" decoding="async">
      </a>
      <div class="card-actions">
        <button type="button" class="quick-view" data-quick-view="${esc(product.id)}" aria-label="Quick view: ${esc(product.name)}">
          ${ICONS.eye}<span>Quick view</span>
        </button>
        <button type="button" class="quick-add" data-quick-add="${esc(product.id)}" data-needs-choice="${needsChoice}"
                aria-label="${needsChoice ? "Choose options for" : "Add to cart:"} ${esc(product.name)}">
          ${needsChoice ? ICONS.sliders : ICONS.plus}<span>${needsChoice ? "Choose" : "Add to cart"}</span>
        </button>
      </div>
      </div>
      <div class="card-body">
        <p class="card-cat">${esc(product.categoryName)}</p>
        <h3 class="card-title"><a href="${productLink(product)}">${esc(product.name)}</a></h3>
        <div class="card-meta">
          <span class="price">${priceText(product)}</span>
          ${product.colors.length > 1 ? `<span class="card-swatches" aria-label="${product.colors.length} colours">${product.colors.map((c) => `<i class="${swatchClass(c)}" title="${esc(c)}"></i>`).join("")}</span>` : ""}
        </div>
      </div>
    </article>`;
}

function productGrid(products) {
  return products.map((p, i) => productCard(p, i)).join("");
}

// ---------------------------------------------------------------
//  Buy box: colour / size / option pickers, quantity and Add to cart.
//  Used by the product page and the quick-view modal.
// ---------------------------------------------------------------
function buyBoxHtml(p, { titleTag = "h1", compact = false } = {}) {
  const choice = (kind, label, values, render) => values.length > 1 ? `
    <div class="choice-block" data-kind="${kind}">
      <div class="choice-head"><span>${esc(label)}</span><em data-picked>Select</em></div>
      <div class="choice-options">${values.map(render).join("")}</div>
    </div>` : values.length === 1 ? `
    <div class="choice-block"><div class="choice-head"><span>${esc(label)}</span><em>${esc(values[0])}</em></div></div>` : "";

  const titleClass = titleTag === "h1" ? "" : ' class="qv-title" id="modal-title"';
  return `
    <div class="buy-box">
      <p class="eyebrow">${esc(p.categoryName)}${p.badge ? " · " + esc(p.badge) : ""}</p>
      <${titleTag}${titleClass}>${esc(p.name)}</${titleTag}>
      <p class="code">Product code ${esc(p.code)}</p>
      <div class="buy-price">
        <strong data-price>${priceText(p)}</strong>
        ${p.priceIsEstimate ? `<span>Price depends on the variant; the store confirms it</span>` : ""}
      </div>
      ${compact ? "" : `<p class="desc">${esc(p.description)}</p>`}
      ${choice("color", "Colour", p.colors, (c) => `<button type="button" data-value="${esc(c)}"><i class="${swatchClass(c)}"></i>${esc(c)}</button>`)}
      ${choice("size", "Size", p.sizes, (s) => `<button type="button" data-value="${esc(s)}">${esc(s)}</button>`)}
      ${choice("option", p.optionLabel, p.options, (o, i) => `<button type="button" data-value="${esc(o)}">${esc(o)}${p.optionPrices.length ? ` <small>${money(p.optionPrices[i])}</small>` : ""}</button>`)}
      <div class="buy-row">
        <div class="qty" aria-label="Quantity">
          <button type="button" data-qty="-1" aria-label="Decrease quantity" disabled>−</button>
          <span data-qty-value>1</span>
          <button type="button" data-qty="1" aria-label="Increase quantity">+</button>
        </div>
        <button type="button" class="btn btn-primary btn-lg" data-add>
          ${ICONS.bag}<span>Add to cart · <b data-total>${money(p.price)}</b></span>
        </button>
      </div>
    </div>`;
}

// Wires up a buy box that is already in the page. onAdded runs after Java accepted the item.
function wireBuyBox(root, p, imageEl, onAdded) {
  const picked = {
    color: p.colors.length === 1 ? p.colors[0] : "",
    size: p.sizes.length === 1 ? p.sizes[0] : "",
    option: p.options.length === 1 ? p.options[0] : "",
  };
  let quantity = 1;

  const unitPrice = () => {
    const i = p.options.indexOf(picked.option);
    return p.optionPrices.length && i >= 0 ? p.optionPrices[i] : p.price;
  };
  const refresh = () => {
    const unit = unitPrice();
    root.querySelector("[data-total]").textContent = money(unit * quantity);
    if (p.optionPrices.length) root.querySelector("[data-price]").textContent = picked.option ? money(unit) : priceText(p);
    root.querySelector("[data-qty-value]").textContent = quantity;
    root.querySelector('[data-qty="-1"]').disabled = quantity <= 1;
    root.querySelector('[data-qty="1"]').disabled = quantity >= 10;
  };

  root.querySelectorAll(".choice-block[data-kind]").forEach((block) => {
    block.addEventListener("click", (e) => {
      const button = e.target.closest("button[data-value]");
      if (!button) return;
      picked[block.dataset.kind] = button.dataset.value;
      block.querySelectorAll("button").forEach((b) => b.classList.toggle("active", b === button));
      block.querySelector("[data-picked]").textContent = button.dataset.value;
      block.classList.remove("needs-pick");
      refresh();
    });
  });

  root.querySelectorAll("[data-qty]").forEach((button) => {
    button.addEventListener("click", () => {
      quantity = Math.min(10, Math.max(1, quantity + Number(button.dataset.qty)));
      refresh();
    });
  });

  root.querySelector("[data-add]").addEventListener("click", async () => {
    const missing = [...root.querySelectorAll(".choice-block[data-kind]")].filter((b) => !picked[b.dataset.kind]);
    if (missing.length) {
      missing.forEach((b) => { b.classList.remove("needs-pick"); void b.offsetWidth; b.classList.add("needs-pick"); });
      const names = missing.map((b) => b.querySelector(".choice-head span").textContent.toLowerCase());
      toast("Please choose a " + names.join(" and a "), { type: "error" });
      return;
    }
    try {
      const cart = await API.post("/cart/add", { productId: p.id, ...picked, quantity });
      flyToCart(imageEl);
      setCartCount(cart.count);
      toast(cart.message, { link: { href: "#/cart", label: "View cart" } });
      if (onAdded) onAdded(cart);
    } catch (err) {
      toast(err.message, { type: "error" });
    }
  });
  refresh();
}

// ---------------------------------------------------------------
//  Quick view modal
// ---------------------------------------------------------------
const modal = document.getElementById("modal");
const modalPanel = document.getElementById("modal-panel");
let modalReturnFocus = null;

async function openQuickView(id) {
  modalReturnFocus = document.activeElement;
  const { product: p } = await API.get("/products/" + encodeURIComponent(id), { peek: 1 }); // peek: not a history visit
  modalPanel.innerHTML = `
    <button type="button" class="modal-close" data-close-modal aria-label="Close">${ICONS.close}</button>
    <div class="qv-media"><img src="${esc(p.images[0])}" alt="${esc(p.name)}"></div>
    <div class="qv-body">
      ${buyBoxHtml(p, { titleTag: "h2", compact: false })}
      <a class="link-arrow qv-more" href="${productLink(p)}">View full details <span>→</span></a>
    </div>`;
  modal.hidden = false;
  modal.classList.remove("closing");
  document.body.classList.add("modal-open");
  wireBuyBox(modalPanel.querySelector(".qv-body"), p, modalPanel.querySelector(".qv-media img"), () => closeModal());
  modalPanel.querySelector(".modal-close").focus();
}

function closeModal() {
  if (modal.hidden) return;
  modal.classList.add("closing");
  setTimeout(() => {
    modal.hidden = true;
    modal.classList.remove("closing");
    document.body.classList.remove("modal-open");
    if (modalReturnFocus && document.contains(modalReturnFocus)) modalReturnFocus.focus();
  }, reduceMotion ? 0 : 240);
}

modal.addEventListener("click", (e) => {
  if (e.target.closest("[data-close-modal]")) closeModal();
  if (e.target.closest(".qv-more")) closeModal();
});
document.addEventListener("keydown", (e) => {
  if (e.key === "Escape") closeModal();
});

// ---------------------------------------------------------------
//  Feedback: toasts, cart badge, fly-to-cart
// ---------------------------------------------------------------
function toast(message, options = {}) {
  const stack = document.getElementById("toasts");
  const el = document.createElement("div");
  el.className = "toast" + (options.type ? " toast-" + options.type : "");
  el.innerHTML = `<span>${esc(message)}</span>`;

  if (options.actionLabel) {
    const button = document.createElement("button");
    button.textContent = options.actionLabel;
    button.addEventListener("click", () => {
      options.onAction();
      close();
    });
    el.appendChild(button);
  }
  if (options.link) {
    const a = document.createElement("a");
    a.href = options.link.href;
    a.textContent = options.link.label;
    el.appendChild(a);
  }

  stack.appendChild(el);
  requestAnimationFrame(() => el.classList.add("show"));

  function close() {
    el.classList.remove("show");
    setTimeout(() => el.remove(), 350);
  }
  setTimeout(close, options.duration || 4000);
}

// Update the little number on the cart button (with a bounce when it changes)
let lastCartCount = 0;
function setCartCount(count) {
  const badge = document.getElementById("cart-count");
  badge.textContent = count;
  badge.classList.toggle("empty", count === 0);
  if (count !== lastCartCount) {
    badge.classList.remove("bump");
    void badge.offsetWidth; // restart the animation
    badge.classList.add("bump");
  }
  lastCartCount = count;
}

// A small copy of the product photo flies into the cart button
function flyToCart(imageEl) {
  const cartBtn = document.getElementById("cart-btn");
  if (!imageEl || reduceMotion || !imageEl.getBoundingClientRect) return;
  const from = imageEl.getBoundingClientRect();
  const to = cartBtn.getBoundingClientRect();
  if (!from.width) return;
  const size = Math.min(from.width, 140);
  const ghost = document.createElement("img");
  ghost.src = imageEl.currentSrc || imageEl.src;
  ghost.className = "fly-img";
  Object.assign(ghost.style, {
    width: size + "px", height: size + "px",
    left: from.left + from.width / 2 - size / 2 + "px", top: from.top + from.height / 2 - size / 2 + "px",
  });
  document.body.appendChild(ghost);
  const dx = to.left + to.width / 2 - (from.left + from.width / 2);
  const dy = to.top + to.height / 2 - (from.top + from.height / 2);
  ghost.animate([
    { transform: "translate(0,0) scale(1)", opacity: 1 },
    { transform: `translate(${dx * 0.5}px, ${dy * 0.5 - 60}px) scale(.55)`, opacity: 1, offset: 0.55 },
    { transform: `translate(${dx}px, ${dy}px) scale(.12)`, opacity: 0.2 },
  ], { duration: 750, easing: "cubic-bezier(.5,0,.3,1)" }).onfinish = () => {
    ghost.remove();
    cartBtn.classList.remove("receive");
    void cartBtn.offsetWidth;
    cartBtn.classList.add("receive");
  };
}

// ---------------------------------------------------------------
//  Small pieces
// ---------------------------------------------------------------
function emptyState(icon, title, text, href, label) {
  return `
    <div class="empty-state">
      <div class="empty-icon">${icon}</div>
      <h2>${title}</h2>
      <p>${text}</p>
      ${href ? `<a class="btn btn-primary" href="${href}">${label}</a>` : ""}
    </div>`;
}

function loadingGrid(count = 8) {
  let html = "";
  for (let i = 0; i < count; i++) {
    html += `<div class="card skeleton"><div class="card-media"></div><div class="card-body"><i></i><i></i><i></i></div></div>`;
  }
  return html;
}

// Tiny debounce: wait until the user stops typing before calling Java
function debounce(fn, wait) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), wait);
  };
}

// Fade elements marked data-reveal in as they scroll into view
const revealObserver = "IntersectionObserver" in window && !reduceMotion
  ? new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("in");
          revealObserver.unobserve(entry.target);
        }
      });
    }, { rootMargin: "0px 0px -8% 0px", threshold: 0.08 })
  : null;

function observeReveals(root = document) {
  root.querySelectorAll("[data-reveal]:not(.in)").forEach((el) => {
    if (revealObserver) revealObserver.observe(el);
    else el.classList.add("in");
  });
}

const ICONS = {
  bag: `<svg viewBox="0 0 24 24"><path d="M5 8h14l-1.2 12H6.2L5 8z"/><path d="M9 8V6.5a3 3 0 0 1 6 0V8"/></svg>`,
  search: `<svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>`,
  queue: `<svg viewBox="0 0 24 24"><path d="M3 7h18M3 12h18M3 17h12"/></svg>`,
  check: `<svg viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>`,
  arrow: `<svg viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg>`,
  card: `<svg viewBox="0 0 24 24"><rect x="3" y="5.5" width="18" height="13" rx="1.5"/><path d="M3 10h18M7 15h4"/></svg>`,
  store: `<svg viewBox="0 0 24 24"><path d="M4 10v10h16V10"/><path d="M3 10l2-6h14l2 6"/><path d="M9.5 20v-5h5v5"/></svg>`,
  ruler: `<svg viewBox="0 0 24 24"><path d="M3 16.5L16.5 3 21 7.5 7.5 21z"/><path d="M7 13l2 2M10 10l2 2M13 7l2 2"/></svg>`,
  undo: `<svg viewBox="0 0 24 24"><path d="M9 14L4 9l5-5"/><path d="M4 9h10a6 6 0 0 1 0 12h-3"/></svg>`,
  shield: `<svg viewBox="0 0 24 24"><path d="M12 3l8 3v6c0 4.5-3.4 8.3-8 9-4.6-.7-8-4.5-8-9V6l8-3z"/></svg>`,
  eye: `<svg viewBox="0 0 24 24"><path d="M2 12s3.6-6.5 10-6.5S22 12 22 12s-3.6 6.5-10 6.5S2 12 2 12z"/><circle cx="12" cy="12" r="2.8"/></svg>`,
  plus: `<svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg>`,
  sliders: `<svg viewBox="0 0 24 24"><path d="M4 7h10M18 7h2M4 17h4M12 17h8"/><circle cx="16" cy="7" r="2"/><circle cx="10" cy="17" r="2"/></svg>`,
  close: `<svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18"/></svg>`,
  gift: `<svg viewBox="0 0 24 24"><rect x="3.5" y="8" width="17" height="4"/><path d="M5 12v8h14v-8M12 8v12M12 8S10.5 3.5 8 4.5 9 8 12 8zm0 0s1.5-4.5 4-3.5S15 8 12 8z"/></svg>`,
};
