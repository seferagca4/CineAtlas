"use strict";

const $ = id => document.getElementById(id);
const state = {
  movies: [], genres: [], actors: [], users: [], user: null, authorization: null, csrf: null,
  favorites: [], watchlist: [], reviews: [],
  view: "discover", watchFilter: "all", heroId: null, editingId: null,
  authMode: "login", pendingMovie: null, detailId: null, catalogSelection: null
};
let toastTimer;
let locked = false;
let navigationVersion = 0;

function element(tag, text, className) {
  const node = document.createElement(tag);
  if (text !== undefined && text !== null) node.textContent = String(text);
  if (className) node.className = className;
  return node;
}

function button(text, handler, className = "outline") {
  const b = element("button", text, className);
  b.type = "button";
  b.addEventListener("click", () => runAction(handler, b));
  return b;
}

function notify(message, error = false) {
  const t = $("toast");
  t.textContent = message;
  t.classList.toggle("error-toast", error);
  t.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { t.hidden = true; }, 5000);
}

async function runAction(fn, control) {
  if (control?.disabled) return;
  if (control) control.disabled = true;
  try { await fn(); } catch (error) { notify(error.message, true); }
  finally { if (control) control.disabled = false; }
}

function safeUrl(value) {
  if (!value) return null;
  try {
    const url = new URL(value, location.origin);
    if (["https:", "http:"].includes(url.protocol)) return url.href;
  } catch (_) {}
  return null;
}

function basicAuth(username, password) {
  const bytes = new TextEncoder().encode(username + ":" + password);
  return "Basic " + btoa(Array.from(bytes, x => String.fromCharCode(x)).join(""));
}

async function api(path, options = {}) {
  const method = options.method || "GET";
  const registering = path === "/api/auth/register" && method === "POST";
  const headers = { Accept: registering ? "application/json, text/plain" : "application/json" };
  if (state.authorization && !options.anonymous) headers.Authorization = state.authorization;
  const write = !["GET", "HEAD"].includes(method);
  if (write && !options.anonymous) {
    if (!state.user) throw new Error("Önce giriş yapmalısın.");
    if (!state.csrf) state.csrf = await api("/api/auth/csrf");
    headers[state.csrf.headerName] = state.csrf.token;
  }
  if (options.body !== undefined) headers["Content-Type"] = "application/json";
  const response = await fetch(path, {
    method,
    headers,
    credentials: "same-origin",
    cache: "no-store",
    body: options.body === undefined ? undefined : JSON.stringify(options.body)
  });
  const raw = await response.text();
  let data = null;
  if (raw) { try { data = JSON.parse(raw); } catch (_) {} }
  if (!response.ok) {
    if (response.status === 403) state.csrf = null;
    const fallback = ({
      400: "Girdiğin bilgileri kontrol et.",
      401: "Kullanıcı adı veya şifre hatalı ya da giriş gerekiyor.",
      403: "Bu işlem için yetkin yok veya güvenlik anahtarı yenilenmeli.",
      404: "Kayıt bulunamadı.",
      409: "Bu kayıt zaten mevcut.",
      500: "Sunucuda bir hata oluştu."
    })[response.status] || "İşlem başarısız.";
    throw new Error((data?.message || data?.error || fallback) + " (" + response.status + ")");
  }
  if (response.status !== 204 && raw && data === null) {
    // Registration can return a successful plain-text message instead of JSON.
    // Other API endpoints still require JSON; never accept an HTML error page.
    if (registering && raw.trim() && !raw.trimStart().startsWith("<")) return raw;
    throw new Error("Sunucudan beklenmeyen yanıt alındı.");
  }
  return data;
}

function items(data) {
  if (!Array.isArray(data)) throw new Error("Sunucudan liste bekleniyordu.");
  return data;
}
const sameId = (a, b) => Number(a) === Number(b);
const isAdmin = () => state.user && ["ADMIN", "ROLE_ADMIN"].includes(
  String(state.user.role?.roleName || state.user.role || "").toUpperCase()
);
const owned = (list, id) => list.find(x => sameId(x.movieId, id));

async function loadMovies() {
  state.movies = items(await api("/api/movies", { anonymous: true }));
  updateYears();
}
async function loadPersonal() {
  if (!state.user) return;
  const id = state.user.userId;
  const [f, w, r] = await Promise.all([
    api("/api/favorites/user/" + id),
    api("/api/watchlists/user/" + id),
    api("/api/reviews/user/" + id)
  ]);
  state.favorites = items(f);
  state.watchlist = items(w);
  state.reviews = items(r);
}

function movieMeta(m) {
  return [m.releaseYear, m.duration ? m.duration + " dk" : "", m.director].filter(Boolean).join(" · ");
}
function movieRating(m) {
  return Number(m.ratingCount) > 0 ? Number(m.averageRating || 0).toFixed(1) : "—";
}

function poster(m) {
  const root = element("div", null, "poster");
  const fallback = element("div", null, "poster-fallback");
  fallback.append(element("span", null, "film-symbol"), element("strong", m.title || "Film"));
  root.append(fallback);
  const url = safeUrl(m.posterUrl);
  if (url) {
    const img = element("img");
    img.alt = m.title + " afişi";
    img.loading = "lazy";
    img.referrerPolicy = "no-referrer";
    img.addEventListener("error", () => img.remove(), { once: true });
    img.src = url;
    root.append(img);
  }
  return root;
}

function renderHero() {
  const visible = state.view === "discover" && state.movies.length > 0;
  $("hero").hidden = !visible;
  if (!visible) return;
  const best = [...state.movies].sort((a, b) => Number(b.averageRating || 0) - Number(a.averageRating || 0) || Number(b.ratingCount || 0) - Number(a.ratingCount || 0))[0];
  state.heroId = best.movieId;
  $("heroTitle").textContent = best.title;
  $("heroMeta").textContent = movieMeta(best) + "  •  ★ " + movieRating(best);
  $("heroDesc").textContent = best.description || "";
  $("heroArt").replaceChildren();
  const url = safeUrl(best.posterUrl);
  if (url) {
    const img = element("img");
    img.alt = "";
    img.referrerPolicy = "no-referrer";
    img.addEventListener("error", () => img.remove(), { once: true });
    img.src = url;
    $("heroArt").append(img);
  }
}

function updateYears() {
  const select = $("yearFilter");
  const current = select.value;
  select.replaceChildren(new Option("Tüm yıllar", ""));
  [...new Set(state.movies.map(m => m.releaseYear).filter(Boolean))]
    .sort((a, b) => b-a).forEach(y => select.add(new Option(y, y)));
  if ([...select.options].some(x => x.value === current)) select.value = current;
}

function updateAccount() {
  $("accountName").hidden = !state.user;
  $("accountName").textContent = state.user ? state.user.username : "";
  $("loginBtn").hidden = !!state.user;
  $("registerBtn").hidden = !!state.user;
  $("logoutBtn").hidden = !state.user;
  $("adminNav").hidden = !isAdmin();
  $("usersNav").hidden = !isAdmin();
  $("profileNav").hidden = !state.user;
}

const pages = {
  discover: ["Filmleri keşfet", "Film arşivinden yeni favorini bul."],
  favorites: ["Favorilerim", "Sevdiğin filmler bir arada."],
  watchlist: ["İzleme listem", "İzlemek istediğin ve izlediğin filmler."],
  reviews: ["Yorumlarım", "Puan verdiğin filmler ve değerlendirmelerin."],
  admin: ["Film yönetimi", "Kataloğa film ekle, düzenle veya kaldır."],
  users: ["Kullanıcılar", "Kayıtlı kullanıcıları ve rollerini görüntüle."],
  library: ["Türler ve oyuncular", "Film türlerini ve oyuncu kataloğunu keşfet."],
  profile: ["Profilim", "Hesap bilgilerin ve film arşivinin özeti."]
};

const directoryLabel = (entry, kind) => kind === "genre"
  ? (entry.genreName || entry.name || "")
  : (entry.fullName || entry.actorName || entry.name || "");
const directoryId = (entry, kind) => kind === "genre"
  ? (entry.genreId ?? entry.id) : (entry.actorId ?? entry.id);

async function loadDirectory() {
  const [genres, actors] = await Promise.all([
    api("/api/genres", {anonymous:true}), api("/api/actors", {anonymous:true})
  ]);
  state.genres = items(genres); state.actors = items(actors);
}

async function showCatalogMovies(kind, id, label) {
  if (!["genre", "actor"].includes(kind) || !Number.isInteger(Number(id)) || Number(id) < 1) {
    throw new Error("Geçerli tür veya oyuncu bulunamadı.");
  }
  const version = ++navigationVersion;
  const ids = items(await api("/api/movies/catalog/" + kind + "/" + Number(id), {anonymous:true}));
  if (version !== navigationVersion) return false;
  state.catalogSelection = {kind, id, label, ids: new Set(ids.map(Number))};
  state.view = "related";
  $("search").value = "";
  $("yearFilter").value = "";
  $("sortFilter").value = "default";
  render();
  window.scrollTo({top: 0, behavior: "smooth"});
  return true;
}

async function navigate(view) {
  const version = ++navigationVersion;
  if (!pages[view]) return;
  if (!["discover", "library"].includes(view) && !state.user) { showAuth("login"); return; }
  if (["admin", "users"].includes(view) && !isAdmin()) { notify("Yönetici yetkisi gerekiyor.", true); return; }
  if (view === "library") {
    await loadDirectory();
  } else if (view === "users") {
    state.users = items(await api("/api/users"));
  } else if (["favorites","watchlist","reviews","profile"].includes(view)) {
    await loadPersonal();
  }
  if (version !== navigationVersion) return;
  state.catalogSelection = null;
  state.view = view;
  state.watchFilter = "all";
  $("search").value = "";
  $("yearFilter").value = "";
  $("sortFilter").value = "default";
  render();
}

function render() {
  const related = state.view === "related" && state.catalogSelection;
  const page = related ? [
    related.label,
    related.kind === "genre" ? "Bu türdeki filmler" : "Bu oyuncunun rol aldığı filmler"
  ] : pages[state.view];
  $("pageTitle").textContent = page[0];
  $("pageSubtitle").textContent = page[1];
  $("catalogBackBtn").hidden = !related;
  const navView = related ? "library" : state.view;
  document.querySelectorAll("[data-view]").forEach(b => b.classList.toggle("active", b.dataset.view === navView));
  $("watchFilters").hidden = state.view !== "watchlist";
  document.querySelectorAll("[data-watch]").forEach(b => b.classList.toggle("active", b.dataset.watch === state.watchFilter));
  $("newMovieBtn").hidden = state.view !== "admin" || !isAdmin();
  updateAccount();
  renderHero();
  const extra = ["profile", "users", "library"].includes(state.view);
  $("filters").hidden = extra;
  $("resultCount").hidden = extra;
  $("movieGrid").hidden = extra;
  $("extraContent").hidden = !extra;
  if (extra) {
    $("empty").hidden = true;
    renderExtra();
  } else {
    renderCards();
  }
}

function displayRole(user) {
  return user.role?.roleName || user.roleName || (typeof user.role === "string" ? user.role : null) || "—";
}

function renderExtra() {
  const root = $("extraContent");
  root.replaceChildren();
  if (state.view === "profile" && state.user) {
    const profile = element("section", null, "profile-card");
    const avatar = element("div", (state.user.fullName || state.user.username || "?").slice(0,1).toLocaleUpperCase("tr"), "avatar");
    const copy = element("div");
    copy.append(element("h2", state.user.fullName || state.user.username),
      element("p", "@" + state.user.username, "muted"),
      element("p", state.user.email || "", "muted"),
      element("p", displayRole(state.user), "role-chip"));
    profile.append(avatar, copy);
    root.append(profile);
    const stats = element("div", null, "stats-grid");
    for (const [title, value, view] of [
      ["Favori film", state.favorites.length, "favorites"],
      ["İzleme listem", state.watchlist.length, "watchlist"],
      ["İzlenen film", state.watchlist.filter(x => x.isWatched).length, "watchlist"],
      ["Değerlendirme", state.reviews.length, "reviews"]
    ]) {
      const b = button("", () => navigate(view), "stat-card");
      b.append(element("strong", value), element("span", title));
      stats.append(b);
    }
    root.append(stats);
  }
  if (state.view === "library") {
    const columns = element("div", null, "directory-columns");
    for (const [title, data, kind] of [
      ["Film türleri", state.genres, "genre"], ["Oyuncular", state.actors, "actor"]
    ]) {
      const panel = element("section", null, "directory-panel");
      panel.append(element("h2", title), element("p", data.length + " kayıt", "muted"));
      const search = element("input");
      search.type = "search"; search.placeholder = title + " içinde ara";
      search.setAttribute("aria-label", search.placeholder);
      const list = element("div", null, "directory-list");
      const label = x => directoryLabel(x, kind);
      const draw = () => {
        list.replaceChildren();
        const q = search.value.trim().toLocaleLowerCase("tr");
        const filtered = data.filter(x => String(label(x)).toLocaleLowerCase("tr").includes(q));
        if (!filtered.length) list.append(element("p","Kayıt bulunamadı.","muted"));
        filtered.forEach(x => {
          const row = button("", () => showCatalogMovies(kind, directoryId(x, kind), label(x)), "directory-entry directory-link");
          row.setAttribute("aria-label", (label(x) || "Kayıt") + " filmlerini göster");
          const info = element("span", null, "directory-info");
          info.append(element("strong", label(x) || "İsimsiz kayıt"));
          if (kind === "actor" && x.birthDate) info.append(element("span", "Doğum: " + x.birthDate, "muted"));
          if (kind === "actor" && x.nationality) info.append(element("span", x.nationality, "muted"));
          if (x.description || x.biography) info.append(element("span", String(x.description || x.biography), "muted"));
          const arrow = element("span", "→", "directory-arrow");
          arrow.setAttribute("aria-hidden", "true");
          row.append(info, arrow); list.append(row);
        });
      };
      search.addEventListener("input", draw); draw();
      panel.append(search, list); columns.append(panel);
    }
    root.append(columns);
  }
  if (state.view === "users" && isAdmin()) {
    const panel = element("section", null, "directory-panel");
    const search = element("input");
    search.type = "search"; search.placeholder = "Kullanıcı adı, ad soyad veya e-posta ara";
    search.setAttribute("aria-label", search.placeholder);
    const scroll = element("div", null, "table-scroll");
    const table = element("table", null, "users-table");
    const head = element("thead"); const tr = element("tr");
    ["ID","Kullanıcı adı","Ad soyad","E-posta","Rol","Durum"].forEach(x => tr.append(element("th", x)));
    head.append(tr); const body = element("tbody");
    table.append(head,body); scroll.append(table);
    const count = element("p", null, "muted");
    const draw = () => {
      const q = search.value.trim().toLocaleLowerCase("tr");
      const rows = state.users.filter(x => [x.username,x.fullName,x.email].some(v => String(v||"").toLocaleLowerCase("tr").includes(q)));
      count.textContent = rows.length + " kullanıcı";
      body.replaceChildren();
      rows.forEach(u => {
        const r = element("tr");
        const active = u.isActive ?? u.active;
        [u.userId,u.username,u.fullName,u.email,displayRole(u),active===true?"Aktif":active===false?"Pasif":"—"]
          .forEach(value => r.append(element("td", value ?? "—")));
        body.append(r);
      });
    };
    search.addEventListener("input",draw); draw();
    panel.append(search,count,scroll);root.append(panel);
  }
}

function filteredMovies() {
  let list = [...state.movies];
  if (state.view === "related") list = list.filter(m => state.catalogSelection?.ids.has(Number(m.movieId)));
  if (state.view === "favorites") list = list.filter(m => owned(state.favorites, m.movieId));
  if (state.view === "watchlist") list = list.filter(m => {
    const item = owned(state.watchlist, m.movieId);
    return item && (state.watchFilter === "all" || !!item.isWatched === (state.watchFilter === "watched"));
  });
  if (state.view === "reviews") list = list.filter(m => owned(state.reviews, m.movieId));
  const q = $("search").value.trim().toLocaleLowerCase("tr");
  const year = $("yearFilter").value;
  if (q) list = list.filter(m => (m.title + " " + m.director).toLocaleLowerCase("tr").includes(q));
  if (year) list = list.filter(m => String(m.releaseYear) === year);
  const sort = $("sortFilter").value;
  if (sort === "rating") list.sort((a,b) => Number(b.averageRating || 0) - Number(a.averageRating || 0));
  if (sort === "latest") list.sort((a,b) => b.releaseYear - a.releaseYear);
  if (sort === "popular") list.sort((a,b) => b.ratingCount - a.ratingCount);
  if (sort === "az") list.sort((a,b) => a.title.localeCompare(b.title, "tr"));
  return list;
}

function renderCards() {
  const list = filteredMovies();
  const grid = $("movieGrid");
  grid.replaceChildren();
  $("resultCount").textContent = list.length + " film";
  $("empty").hidden = !!list.length;
  if (!list.length) {
    const messages = {discover: "Aramana uygun film bulunamadı.", favorites:"Henüz favori film eklemedin.",watchlist:"Bu listede film yok.",reviews:"Henüz değerlendirme yazmadın.",admin:"Film bulunamadı.",related:state.catalogSelection?.ids.size ? "Aramana uygun film bulunamadı." : "Bu kayda bağlı film henüz bulunmuyor."};
    $("empty").textContent = messages[state.view];
    return;
  }
  list.forEach(m => grid.append(movieCard(m)));
}

function movieCard(m) {
  const card = element("article", null, "movie-card");
  const imageButton = button("", () => openDetail(m.movieId), "poster-button");
  imageButton.setAttribute("aria-label", m.title + " detayları");
  imageButton.append(poster(m), element("span", "★ " + movieRating(m), "rating-badge"));
  const copy = element("div", null, "card-copy");
  copy.append(button(m.title, () => openDetail(m.movieId), "movie-title"),
    element("div", movieMeta(m), "meta"));
  const actions = element("div", null, "card-actions");
  const fav = owned(state.favorites, m.movieId);
  const watch = owned(state.watchlist, m.movieId);
  const review = owned(state.reviews, m.movieId);
  if (state.view === "admin") {
    actions.append(button("Düzenle", () => editMovie(m), "outline"),
      button("Sil", () => deleteMovie(m), "danger"));
  } else if (state.view === "watchlist" && watch) {
    copy.append(element("span", watch.isWatched ? "✓ İzlendi" : "İzlenecek", "card-status"));
    actions.append(button(watch.isWatched ? "İzlenmedi" : "İzlendi işaretle", () => toggleWatched(m.movieId)),
      button("Kaldır", () => toggleWatch(m.movieId)));
  } else if (state.view === "reviews" && review) {
    copy.append(element("span", "Puanın: " + review.rating + "/10", "card-status"));
    if (review.comment) copy.append(element("div", String(review.comment).slice(0,100), "meta"));
    actions.append(button("Yorumu düzenle", () => openDetail(m.movieId)),
      button("Sil", () => deleteReview(m.movieId), "danger"));
  } else {
    actions.append(button(fav ? "♥ Favoride" : "♡ Favori", () => toggleFavorite(m.movieId)),
      button(watch ? "✓ Listede" : "+ Listeme", () => toggleWatch(m.movieId)));
  }
  copy.append(actions);
  card.append(imageButton, copy);
  return card;
}

function requireLogin(movieId) {
  if (state.user) return true;
  state.pendingMovie = movieId || null;
  if ($("detailDialog").open) $("detailDialog").close();
  showAuth("login");
  return false;
}

async function changePersonal(path, method, body, message, movieId) {
  if (locked) return;
  locked = true;
  try {
    await api(path, { method, body });
    notify(message);
    await Promise.all([loadPersonal(), loadMovies()]);
    render();
    if ($("detailDialog").open && movieId) await openDetail(movieId);
  } finally { locked = false; }
}
async function toggleFavorite(id) {
  if (!requireLogin(id)) return;
  const record = owned(state.favorites, id);
  await changePersonal(record ? "/api/favorites/" + record.favoriteId : "/api/favorites",
    record ? "DELETE" : "POST", record ? undefined : {movieId: id},
    record ? "Favorilerden kaldırıldı." : "Favorilere eklendi.", id);
}
async function toggleWatch(id) {
  if (!requireLogin(id)) return;
  const record = owned(state.watchlist, id);
  await changePersonal(record ? "/api/watchlists/" + record.watchlistId : "/api/watchlists",
    record ? "DELETE" : "POST", record ? undefined : {movieId: id, isWatched: false},
    record ? "İzleme listesinden kaldırıldı." : "İzleme listene eklendi.", id);
}
async function toggleWatched(id) {
  if (!requireLogin(id)) return;
  const record = owned(state.watchlist, id);
  if (!record) return;
  await changePersonal("/api/watchlists/" + record.watchlistId, "PUT", {isWatched: !record.isWatched},
    "İzleme durumu güncellendi.", id);
}
async function deleteReview(id) {
  const review = owned(state.reviews, id);
  if (!review || !confirm("Değerlendirmeyi silmek istiyor musun?")) return;
  await changePersonal("/api/reviews/" + review.reviewId, "DELETE", undefined, "Değerlendirme silindi.", id);
}

async function renderMovieRelations(id, root) {
  root.replaceChildren(element("p", "Türler ve oyuncular yükleniyor…", "muted"));
  try {
    const [relations] = await Promise.all([
      api("/api/movies/catalog/movie/" + id, {anonymous:true}),
      loadDirectory()
    ]);
    if (!sameId(state.detailId, id) || !root.isConnected) return;
    root.replaceChildren();
    for (const [title, kind, entries] of [
      ["Türler", "genre", items(relations.genreIds).map(genreId => ({genreId}))],
      ["Oyuncular", "actor", items(relations.cast)]
    ]) {
      const group = element("div", null, "relation-group");
      group.append(element("h3", title));
      const tags = element("div", null, "relation-tags");
      for (const item of entries) {
        const key = directoryId(item, kind);
        const source = (kind === "genre" ? state.genres : state.actors).find(x => sameId(directoryId(x, kind), key));
        const name = source ? directoryLabel(source, kind) : (kind === "genre" ? "Tür #" : "Oyuncu #") + key;
        const caption = kind === "actor" && item.characterName ? name + " · " + item.characterName : name;
        const tag = button(caption, async () => {
          if (await showCatalogMovies(kind, key, name)) $("detailDialog").close();
        }, "outline relation-tag");
        tags.append(tag);
      }
      if (!entries.length) tags.append(element("span", "Henüz kayıt yok.", "muted"));
      group.append(tags); root.append(group);
    }
  } catch (error) {
    if (root.isConnected && sameId(state.detailId, id)) {
      root.replaceChildren(element("p", "Tür ve oyuncu bilgileri alınamadı: " + error.message, "error"),
        button("Tekrar dene", () => renderMovieRelations(id, root), "outline"));
    }
  }
}

async function openDetail(id) {
  state.detailId = id;
  const m = await api("/api/movies/" + id, {anonymous: true});
  if (state.detailId !== id) return;
  const dialog = $("detailDialog");
  const root = $("detailContent");
  root.replaceChildren();
  const top = element("div", null, "detail-top");
  const info = element("div");
  info.append(element("h2", m.title, "detail-title"), element("p", movieMeta(m), "meta"),
    element("p", "★ " + movieRating(m) + " / 10  ·  " + (m.ratingCount || 0) + " değerlendirme", "detail-rating"),
    element("p", m.description || "Film açıklaması bulunmuyor.", "detail-desc"));
  const actions = element("div", null, "detail-actions");
  actions.append(button(owned(state.favorites,id) ? "♥ Favoriden çıkar" : "♡ Favoriye ekle", () => toggleFavorite(id), "primary"),
    button(owned(state.watchlist,id) ? "Listeden çıkar" : "+ İzleme listem", () => toggleWatch(id)));
  if (owned(state.watchlist,id)) actions.append(button(owned(state.watchlist,id).isWatched ? "İzlenmedi" : "İzlendi", () => toggleWatched(id)));
  const trailer = safeUrl(m.trailerUrl);
  if (trailer) {
    const link = element("a", "Fragmanı aç ↗", "outline");
    link.href = trailer; link.target = "_blank"; link.rel = "noopener noreferrer";
    actions.append(link);
  }
  info.append(actions);
  top.append(poster(m), info);
  root.append(top);
  const relationPanel = element("section", null, "movie-relations");
  relationPanel.setAttribute("aria-label", "Film türleri ve oyuncuları");
  root.append(relationPanel);
  const section = element("section", null, "review-section");
  section.append(element("h3", "Değerlendirmeler"));
  root.append(section);
  if (!dialog.open) dialog.showModal();
  void renderMovieRelations(id, relationPanel);
  if (!state.user) {
    section.append(element("p", "Yorumları görmek ve puan vermek için giriş yap.", "muted"),
      button("Giriş yap", () => { requireLogin(id); }, "primary"));
    return;
  }
  const own = owned(state.reviews, id);
  const form = element("form", null, "form");
  const rateLabel = element("label", "Puanın (1–10)");
  const select = element("select");
  select.required = true;
  select.setAttribute("aria-label", "Film puanın");
  for (let i=1; i<=10; i++) select.add(new Option(i + " / 10", i));
  select.value = own?.rating || 8;
  rateLabel.append(select);
  const commentLabel = element("label", "Yorumun");
  const comment = element("textarea");
  comment.rows = 3; comment.value = own?.comment || ""; comment.placeholder = "Film hakkında ne düşünüyorsun?";
  commentLabel.append(comment);
  const submit = element("button", own ? "Değerlendirmeyi güncelle" : "Değerlendirme gönder", "primary");
  submit.type = "submit";
  const err = element("p", "", "error");
  err.setAttribute("role", "alert");
  form.append(rateLabel, commentLabel, err, submit);
  if (own) form.append(button("Değerlendirmemi sil", () => deleteReview(id), "danger"));
  form.addEventListener("submit", async event => {
    event.preventDefault(); submit.disabled = true; err.textContent = "";
    try {
      const body = {rating: Number(select.value), comment: comment.value.trim()};
      if (!own) body.movieId = id;
      await changePersonal(own ? "/api/reviews/" + own.reviewId : "/api/reviews", own ? "PUT" : "POST", body,
        own ? "Değerlendirmen güncellendi." : "Değerlendirmen eklendi.", id);
    } catch(e) { err.textContent = e.message; }
    finally { submit.disabled = false; }
  });
  section.append(form);
  const list = element("div");
  section.append(list);
  try {
    const reviews = items(await api("/api/reviews/movie/" + id));
    if (!reviews.length) list.append(element("p", "Henüz değerlendirme yok.", "muted"));
    reviews.forEach(r => {
      const row = element("article", null, "review-item");
      row.append(element("span", (sameId(r.userId, state.user?.userId) ? "Sen" : "Kullanıcı #" + r.userId) + "  ·  ★ " + r.rating + "/10", "review-score"));
      if (r.comment) row.append(element("p", r.comment));
      list.append(row);
    });
  } catch (e) { list.append(element("p", e.message, "error")); }
}

function showAuth(mode, reset = true) {
  state.authMode = mode;
  const register = mode === "register";
  if (reset) $("authForm").reset();
  $("authTitle").textContent = register ? "Hesap oluştur" : "Giriş yap";
  $("authSubmit").textContent = register ? "Kayıt ol" : "Giriş yap";
  $("authSwitch").textContent = register ? "Zaten hesabın var mı? Giriş yap" : "Hesabın yok mu? Kayıt ol";
  $("fullNameField").hidden = !register;
  $("emailField").hidden = !register;
  $("authForm").elements.fullName.required = register;
  $("authForm").elements.email.required = register;
  $("authForm").elements.password.autocomplete = register ? "new-password" : "current-password";
  $("authError").textContent = "";
  if (!$("authDialog").open) $("authDialog").showModal();
}

$("authForm").addEventListener("submit", async event => {
  event.preventDefault();
  const submit = $("authSubmit");
  submit.disabled = true; $("authError").textContent = "";
  const f = event.currentTarget.elements;
  const username = f.username.value.trim(), password = f.password.value;
  try {
    if (state.authMode === "register") {
      await api("/api/auth/register", {method: "POST", anonymous: true, body: {
        username, password, fullName: f.fullName.value.trim(), email: f.email.value.trim()
      }});
      showAuth("login", false);
    }
    const user = await api("/api/auth/login", {method: "POST", anonymous: true, body: {username, password}});
    if (!user || !user.userId) throw new Error("Giriş yanıtında kullanıcı bilgisi bulunamadı.");
    state.user = user;
    state.authorization = basicAuth(user.username || username, password);
    state.csrf = null;
    try { await loadPersonal(); }
    catch (error) {
      state.user = null; state.authorization = null; state.csrf = null;
      state.favorites = []; state.watchlist = []; state.reviews = [];
      throw error;
    }
    $("authForm").reset();
    $("authDialog").close();
    render();
    notify("Hoş geldin, " + (user.fullName || user.username || username) + "!");
    const movie = state.pendingMovie; state.pendingMovie = null;
    if (movie) await openDetail(movie);
  } catch (e) { $("authError").textContent = e.message; }
  finally { submit.disabled = false; }
});

function logout() {
  ++navigationVersion;
  state.catalogSelection = null;
  state.user = null; state.authorization = null; state.csrf = null;
  state.favorites = []; state.watchlist = []; state.reviews = []; state.users = [];
  state.pendingMovie = null; state.detailId = null; state.view = "discover";
  $("search").value = ""; $("yearFilter").value = ""; $("sortFilter").value = "default";
  if ($("detailDialog").open) $("detailDialog").close();
  if ($("movieDialog").open) $("movieDialog").close();
  render(); notify("Çıkış yapıldı.");
}

function editMovie(movie = null) {
  if (!isAdmin()) return;
  state.editingId = movie?.movieId || null;
  $("movieForm").reset();
  $("movieFormTitle").textContent = movie ? "Filmi düzenle" : "Yeni film ekle";
  $("movieError").textContent = "";
  if (movie) {
    const fields = $("movieForm").elements;
    ["title","director","releaseYear","duration","description","posterUrl","trailerUrl"].forEach(k => { fields[k].value = movie[k] ?? ""; });
  }
  $("movieDialog").showModal();
}
$("movieForm").addEventListener("submit", async event => {
  event.preventDefault();
  if (!isAdmin()) return;
  const f = event.currentTarget.elements;
  const submit = event.currentTarget.querySelector("[type=submit]");
  submit.disabled = true; $("movieError").textContent = "";
  const body = {
    title: f.title.value.trim(), director: f.director.value.trim(),
    releaseYear: Number(f.releaseYear.value), duration: Number(f.duration.value),
    description: f.description.value.trim(),
    posterUrl: f.posterUrl.value.trim() || null, trailerUrl: f.trailerUrl.value.trim() || null
  };
  try {
    await api(state.editingId ? "/api/movies/" + state.editingId : "/api/movies",
      {method: state.editingId ? "PUT" : "POST", body});
    $("movieDialog").close();
    notify(state.editingId ? "Film güncellendi." : "Film eklendi.");
    await loadMovies(); render();
  } catch(e) { $("movieError").textContent = e.message; }
  finally { submit.disabled = false; }
});
async function deleteMovie(m) {
  if (!isAdmin() || !confirm(m.title + " filmini silmek istediğine emin misin?")) return;
  await api("/api/movies/" + m.movieId, {method: "DELETE"});
  notify("Film silindi.");
  await Promise.all([loadMovies(), loadPersonal()]); render();
}

document.querySelectorAll("[data-view]").forEach(b => b.addEventListener("click", () => runAction(() => navigate(b.dataset.view), b)));
document.querySelectorAll("[data-watch]").forEach(b => b.addEventListener("click", () => { state.watchFilter = b.dataset.watch; render(); }));
document.querySelectorAll("[data-close]").forEach(b => b.addEventListener("click", () => $(b.dataset.close).close()));
$("detailDialog").addEventListener("close", () => { state.detailId = null; });
$("loginBtn").addEventListener("click", () => {state.pendingMovie = null; showAuth("login");});
$("registerBtn").addEventListener("click", () => {state.pendingMovie = null; showAuth("register");});
$("logoutBtn").addEventListener("click", logout);
$("authSwitch").addEventListener("click", () => showAuth(state.authMode === "login" ? "register" : "login", false));
$("catalogBackBtn").addEventListener("click", () => runAction(() => navigate("library"), $("catalogBackBtn")));
$("newMovieBtn").addEventListener("click", () => editMovie());
$("heroOpen").addEventListener("click", () => runAction(() => openDetail(state.heroId), $("heroOpen")));
$("search").addEventListener("input", renderCards);
$("yearFilter").addEventListener("change", renderCards);
$("sortFilter").addEventListener("change", renderCards);
(async function init() {
  $("resultCount").textContent = "Filmler yükleniyor…";
  try { await loadMovies(); render(); }
  catch (e) {
    $("resultCount").textContent = "";
    $("empty").hidden = false;
    $("empty").replaceChildren(element("p", "Film arşivi yüklenemedi. Backend çalışıyor mu?"),
      element("p", e.message), button("Tekrar dene", () => location.reload(), "primary"));
  }
})();
