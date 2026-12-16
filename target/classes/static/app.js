const state = {
  access: sessionStorage.getItem("access"),
  refresh: localStorage.getItem("refresh"),
  user: null,
  page: 0,
  query: "",
  selected: new Set(),
  events: [],
  users: [],
  clients: [],
  references: [],
  statuses: []
};
const el = id => document.getElementById(id);

async function request(path, options = {}) {
  const send = () => fetch(path, {
    ...options,
    headers: { ...(options.headers || {}), Authorization: `Bearer ${state.access}` }
  });
  let response = await send();
  if (response.status === 401 && state.refresh) {
    const renewed = await fetch("/api/auth/refresh", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken: state.refresh })
    });
    if (!renewed.ok) {
      clearSession();
      throw new Error("Сеанс завершился. Войдите снова.");
    }
    const tokens = await renewed.json();
    saveTokens(tokens);
    response = await send();
  }
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Ошибка ${response.status}`);
  }
  if (response.status === 204) return null;
  const body = await response.text();
  if (!body) return null;
  try { return JSON.parse(body); }
  catch { return body; }
}

function saveTokens(tokens) {
  state.access = tokens.accessToken;
  state.refresh = tokens.refreshToken;
  sessionStorage.setItem("access", state.access);
  localStorage.setItem("refresh", state.refresh);
}

function clearSession() {
  state.access = null;
  state.refresh = null;
  state.user = null;
  sessionStorage.removeItem("access");
  localStorage.removeItem("refresh");
  el("app").classList.add("hidden");
  el("login").classList.remove("hidden");
  el("logout").classList.add("hidden");
}

async function login(event) {
  event.preventDefault();
  el("login-error").textContent = "";
  try {
    const response = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: el("email").value, password: el("password").value })
    });
    if (!response.ok) throw new Error((await response.text()) || "Неверный email или пароль");
    saveTokens(await response.json());
    await openApp();
  } catch (error) {
    el("login-error").textContent = error.message;
  }
}

async function openApp() {
  try {
    state.user = await request("/api/auth/me");
    el("login").classList.add("hidden");
    el("app").classList.remove("hidden");
    el("logout").classList.remove("hidden");
    el("account").textContent = `${state.user.name} · ${(state.user.roles || []).join(", ")}`;
    if (state.user.temporaryPassword) return showPasswordForm(true);
    renderNavigation();
    await showEvents();
  } catch (error) {
    el("login-error").textContent = error.message;
  }
}

function renderNavigation() {
  const admin = state.user.roles.includes("ROLE_ADMIN");
  const pages = ["Мероприятия", "Аналитика", "Типы мероприятий"];
  if (admin) pages.push("Пользователи", "Журнал аудита");
  pages.push("Сменить пароль");
  el("navigation").innerHTML = pages.map(name =>
    `<button class="secondary" onclick="navigate('${name}')">${name}</button>`).join("");
}

function navigate(name) {
  if (name === "Мероприятия") return showEvents();
  if (name === "Аналитика") return showAnalytics();
  if (name === "Типы мероприятий") return showReferences();
  if (name === "Пользователи") return showUsers();
  if (name === "Журнал аудита") return showAudit();
  if (name === "Сменить пароль") return showPasswordForm(false);
}

function editor() {
  return state.user.roles.includes("ROLE_EDITOR") || state.user.roles.includes("ROLE_ADMIN");
}

async function showEvents() {
  state.page = 0;
  el("page").innerHTML = `
    <section class="card">
      <h1>Мероприятия</h1>
      <div class="toolbar">
        <input id="event-query" placeholder="Поиск по названию или коду" value="${escapeHtml(state.query)}">
        <select id="event-status"><option value="">Любой статус</option></select>
        <select id="event-archived"><option value="false">Активные</option><option value="true">Архив</option><option value="">Все</option></select>
        <button onclick="searchEvents()">Найти</button>
        ${editor() ? '<button onclick="editEvent()">Новое мероприятие</button><button class="secondary" onclick="bulkDialog()">Массовая операция</button><button class="secondary" onclick="pickImport()">Импорт CSV</button><button class="secondary" onclick="exportCsv()">Экспорт CSV</button>' : ""}
      </div>
      <div class="table-wrap"><table><thead><tr><th></th><th>Код</th><th>Название</th><th>Тип</th><th>Статус</th><th>Бюджет</th><th>Действия</th></tr></thead><tbody id="event-rows"></tbody></table></div>
      <div class="pager"><button class="secondary" onclick="changePage(-1)">Назад</button><span id="page-label"></span><button class="secondary" onclick="changePage(1)">Далее</button></div>
    </section><div id="dialog"></div>`;
  try {
    [state.references, state.statuses] = await Promise.all([
      request("/api/references"), request("/api/references/statuses")
    ]);
    el("event-status").innerHTML += state.statuses.filter(x => x.active)
      .map(x => `<option value="${escapeHtml(x.code)}">${escapeHtml(x.name)}</option>`).join("");
    await loadEvents();
  } catch (error) { notify(error.message); }
}

async function loadEvents() {
  state.query = el("event-query").value;
  const params = new URLSearchParams({ q: state.query, page: state.page, size: 20 });
  if (el("event-status").value) params.set("status", el("event-status").value);
  if (el("event-archived").value) params.set("archived", el("event-archived").value);
  try {
    const result = await request(`/api/items?${params}`);
    state.events = result.content;
    el("event-rows").innerHTML = result.content.map(event => `
      <tr><td><input type="checkbox" onchange="toggleSelected('${event.id}', this.checked)"></td>
      <td>${escapeHtml(event.externalCode)}</td><td>${escapeHtml(event.title)}</td>
      <td>${escapeHtml(event.eventType)}</td><td>${escapeHtml(event.eventStatus)}</td>
      <td>${event.budget}</td><td>
      <button class="secondary" onclick="showDetails('${event.id}')">Открыть</button>
      ${editor() ? `<button class="secondary" onclick="editEvent('${event.id}')">Изменить</button><button onclick="archiveEvent('${event.id}', ${event.archived})">${event.archived ? "Восстановить" : "В архив"}</button>` : ""}
      </td></tr>`).join("");
    el("page-label").textContent = `Страница ${result.number + 1} из ${Math.max(result.totalPages, 1)}`;
  } catch (error) { notify(error.message); }
}

function searchEvents() { state.page = 0; loadEvents(); }
function changePage(amount) {
  state.page = Math.max(0, state.page + amount);
  loadEvents();
}
function toggleSelected(id, checked) {
  checked ? state.selected.add(id) : state.selected.delete(id);
}

async function editEvent(id = null) {
  const event = id ? state.events.find(item => item.id === id) : null;
  state.clients = await request("/api/clients");
  const types = state.references.filter(type => type.active);
  const statuses = state.statuses.filter(status => status.active);
  el("dialog").innerHTML = `<section class="card"><h2>${event ? "Изменить мероприятие" : "Новое мероприятие"}</h2>
    <form class="grid" onsubmit="saveEvent(event, '${id || ""}')">
      <label>Код<input id="f-code" required value="${escapeHtml(event?.externalCode || "")}"></label>
      <label>Клиент<select id="f-client">${state.clients.map(c => `<option value="${c.id}" ${event?.clientId === c.id ? "selected" : ""}>${escapeHtml(c.name)}</option>`).join("")}</select></label>
      <label>Название<input id="f-title" required value="${escapeHtml(event?.title || "")}"></label>
      <label>Тип<select id="f-type">${types.map(x => `<option value="${escapeHtml(x.code)}" ${event?.eventType === x.code ? "selected" : ""}>${escapeHtml(x.name)}</option>`).join("")}</select></label>
      <label>Статус<select id="f-status">${statuses.map(x => `<option value="${escapeHtml(x.code)}" ${event?.eventStatus === x.code ? "selected" : ""}>${escapeHtml(x.name)}</option>`).join("")}</select></label>
      <label>Дата<input id="f-date" type="date" required value="${event?.eventDate || ""}"></label>
      <label>Бюджет<input id="f-budget" type="number" min="0.01" step="0.01" required value="${event?.budget || ""}"></label>
      <label>Гостей<input id="f-guests" type="number" min="0" value="${event?.guestCount ?? 0}"></label>
      <label>Оплачено<input id="f-paid" type="checkbox" ${event?.paid ? "checked" : ""}></label>
      <label>Описание<textarea id="f-description">${escapeHtml(event?.description || "")}</textarea></label>
      <button type="submit">Сохранить</button><button type="button" class="secondary" onclick="el('dialog').innerHTML=''">Отмена</button>
    </form></section>`;
}

async function saveEvent(formEvent, id) {
  formEvent.preventDefault();
  const body = {
    externalCode: el("f-code").value, clientId: Number(el("f-client").value),
    title: el("f-title").value, eventType: el("f-type").value,
    eventStatus: el("f-status").value, eventDate: el("f-date").value,
    budget: Number(el("f-budget").value), guestCount: Number(el("f-guests").value),
    paid: el("f-paid").checked, description: el("f-description").value,
    version: id ? state.events.find(item => item.id === id).version : null, tags: null
  };
  await request(id ? `/api/items/${id}` : "/api/items", {
    method: id ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body)
  });
  el("dialog").innerHTML = "";
  await loadEvents();
}

async function archiveEvent(id, archived) {
  await request(archived ? `/api/items/${id}/restore` : `/api/items/${id}`, { method: archived ? "POST" : "DELETE" });
  await loadEvents();
}

async function showDetails(id) {
  const [event, notes] = await Promise.all([request(`/api/items/${id}`), request(`/api/items/${id}/notes`)]);
  el("dialog").innerHTML = `<section class="card"><h2>${escapeHtml(event.title)}</h2>
    <p>${escapeHtml(event.eventDate)} · ${event.budget} ₽ · ${escapeHtml(event.eventStatus)}</p>
    <h3>Заметки</h3>${notes.map(note => `<p>${escapeHtml(note.content)} <span class="muted">${escapeHtml(note.author || "")} · ${escapeHtml(note.createdAt || "")}</span>${note.pinned ? " 📌" : ""}</p>`).join("")}
    ${editor() ? `<form onsubmit="addNote(event, '${id}')"><input id="note-text" placeholder="Новая заметка" required><button>Добавить</button></form>` : ""}
    <button class="secondary" onclick="el('dialog').innerHTML=''">Закрыть</button></section>`;
}
async function addNote(event, id) {
  event.preventDefault();
  await request(`/api/items/${id}/notes`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ content: el("note-text").value, pinned: false }) });
  await showDetails(id);
}

async function showAnalytics() {
  const data = await request("/api/analytics/summary");
  el("page").innerHTML = `<section class="card"><h1>Аналитика</h1><div class="metric-grid">${[["Всего",data.total],["Активные",data.active],["В архиве",data.archived],["Оплачено",data.paid],["Средний бюджет",data.averageBudget]].map(([name,value]) => `<div class="metric">${name}<b>${value}</b></div>`).join("")}</div><h3>По типам</h3><pre>${escapeHtml(JSON.stringify(data.byType,null,2))}</pre><h3>По статусам</h3><pre>${escapeHtml(JSON.stringify(data.byStatus,null,2))}</pre><h3>По приоритету</h3><pre>${escapeHtml(JSON.stringify(data.byPriority,null,2))}</pre></section>`;
}

async function showReferences() {
  state.references = await request("/api/references");
  el("page").innerHTML = `<section class="card"><h1>Типы мероприятий</h1>${state.references.map(ref => `<p>${escapeHtml(ref.name)} (${escapeHtml(ref.code)}) — ${ref.active ? "активен" : "отключён"} ${state.user.roles.includes("ROLE_ADMIN") ? `<button class="secondary" onclick="editReference(${ref.id})">Изменить</button>` : ""}</p>`).join("")}${state.user.roles.includes("ROLE_ADMIN") ? '<button onclick="editReference()">Добавить тип</button>' : ""}</section>`;
}
async function editReference(id = null) {
  const reference = state.references.find(item => item.id === id);
  const nextCode = prompt("Код типа", reference?.code || ""); if (nextCode === null) return;
  const nextName = prompt("Название типа", reference?.name || ""); if (nextName === null) return;
  const nextActive = confirm("Нажмите ОК, чтобы тип был активен.");
  await request(id ? `/api/references/${id}` : "/api/references", { method: id ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ code: nextCode, name: nextName, active: nextActive }) });
  await showReferences();
}

async function showUsers() {
  const result = await request("/api/admin/users?page=0&size=100");
  state.users = result.content;
  el("page").innerHTML = `<section class="card"><h1>Пользователи</h1><button onclick="createUser()">Создать пользователя</button><div class="table-wrap"><table><tbody>${state.users.map(user => `<tr><td>${escapeHtml(user.name)}</td><td>${escapeHtml(user.email)}</td><td>${escapeHtml((user.roles || []).join(", "))}</td><td>${user.active ? "Активен" : "Отключён"}</td><td><button class="secondary" onclick="changeUser('${user.id}')">Изменить</button><button onclick="resetPassword('${user.id}')">Сбросить пароль</button></td></tr>`).join("")}</tbody></table></div></section>`;
}
async function createUser() {
  const email = prompt("Email"); if (!email) return;
  const name = prompt("Имя"); if (!name) return;
  const password = prompt("Временный пароль (не менее 12 символов)"); if (!password) return;
  const role = prompt("Роль: ROLE_VIEWER, ROLE_EDITOR или ROLE_ADMIN", "ROLE_VIEWER");
  await request("/api/admin/users", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email, name, password, roles: [role], active: true }) });
  await showUsers();
}
async function changeUser(id) {
  const user = state.users.find(item => item.id === id);
  if (!user) return;
  const nextName = prompt("Имя", user.name); if (nextName === null) return;
  const nextRole = prompt("Роль", (user.roles || ["ROLE_VIEWER"])[0]); if (nextRole === null) return;
  const active = confirm("Нажмите ОК, чтобы учётная запись была активна.");
  await request(`/api/admin/users/${id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email: user.email, name: nextName, roles: [nextRole], active }) });
  await showUsers();
}
async function resetPassword(id) {
  const result = await request(`/api/admin/users/${id}/reset-password`, { method: "POST" });
  alert(`Временный пароль: ${result.temporaryPassword}`);
}
async function showAudit() {
  const result = await request("/api/admin/audit?page=0");
  el("page").innerHTML = `<section class="card"><h1>Журнал аудита</h1><input id="audit-query" placeholder="Поиск"><button onclick="searchAudit()">Найти</button><div class="table-wrap"><table><tbody>${result.content.map(row => `<tr><td>${escapeHtml(row.createdAt)}</td><td>${escapeHtml(row.eventType)}</td><td>${escapeHtml(row.description)}</td></tr>`).join("")}</tbody></table></div></section>`;
}
async function searchAudit() {
  const q = encodeURIComponent(el("audit-query").value);
  const result = await request(`/api/admin/audit?q=${q}&page=0`);
  el("page").innerHTML = `<section class="card"><h1>Журнал аудита</h1><input id="audit-query" value="${escapeHtml(decodeURIComponent(q))}" placeholder="Поиск"><button onclick="searchAudit()">Найти</button><div class="table-wrap"><table><tbody>${result.content.map(row => `<tr><td>${escapeHtml(row.createdAt)}</td><td>${escapeHtml(row.eventType)}</td><td>${escapeHtml(row.description)}</td></tr>`).join("")}</tbody></table></div></section>`;
}

function showPasswordForm(force) {
  el("page").innerHTML = `<section class="card"><h1>${force ? "Смените временный пароль" : "Смена пароля"}</h1><form onsubmit="changePassword(event, ${force})"><label>Текущий пароль<input id="old-password" type="password" required></label><label>Новый пароль<input id="new-password" type="password" minlength="12" required></label><button type="submit">Сохранить пароль</button><p id="password-error" class="error"></p></form></section>`;
}
async function changePassword(event, force) {
  event.preventDefault();
  const message = el("password-error");
  message.textContent = "";
  try {
    await request("/api/auth/password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ oldPassword: el("old-password").value, newPassword: el("new-password").value })
    });
    alert("Пароль изменён. Войдите снова.");
    logout();
  } catch (error) {
    message.textContent = error.message || "Не удалось изменить пароль.";
  }
}

async function bulkDialog() {
  if (!state.selected.size) return notify("Сначала отметьте мероприятия в списке.");
  const action = prompt("Операция: archive, restore, addTag, removeTag или setStatus");
  if (!action) return;
  const body = { ids: [...state.selected], action };
  if (["addTag", "removeTag"].includes(action)) body.tag = prompt("Тег");
  if (action === "setStatus") body.status = prompt("Код статуса");
  const result = await request("/api/items/bulk", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
  notify(`Выполнено: ${result.succeeded}; ошибок: ${result.errors.length}`);
  state.selected.clear();
  await loadEvents();
}
function pickImport() {
  const input = document.createElement("input"); input.type = "file"; input.accept = ".csv,text/csv";
  input.onchange = async () => {
    const file = input.files[0]; if (!file) return;
    const form = new FormData(); form.append("file", file);
    const preview = await request("/api/items/import/preview?mode=create", { method: "POST", body: form });
    if (preview.errorRows) return notify(`Корректных строк: ${preview.validRows}; ошибок: ${preview.errorRows}. Исправьте файл и повторите.`);
    if (!confirm(`Импортировать строк: ${preview.validRows}?`)) return;
    const result = await request("/api/items/import/apply?mode=create", { method: "POST", body: form });
    notify(`Импортировано: ${result.appliedRows}`); await loadEvents();
  };
  input.click();
}
async function exportCsv() {
  const params = new URLSearchParams({ q: state.query, page: state.page, size: 100 });
  const response = await fetch(`/api/items/export?${params}`, { headers: { Authorization: `Bearer ${state.access}` } });
  if (!response.ok) return notify("Не удалось экспортировать CSV");
  const blob = await response.blob(); const link = document.createElement("a");
  link.href = URL.createObjectURL(blob); link.download = "events.csv"; link.click(); URL.revokeObjectURL(link.href);
}

function logout() {
  const refresh = state.refresh;
  if (refresh) fetch("/api/auth/logout", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ refreshToken: refresh }) }).finally(clearSession);
  else clearSession();
}
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, char => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char]));
}
function notify(message) { alert(message); }

if (state.access || state.refresh) {
  if (!state.access && state.refresh) {
    fetch("/api/auth/refresh", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ refreshToken: state.refresh }) })
      .then(response => response.ok ? response.json() : Promise.reject())
      .then(tokens => { saveTokens(tokens); return openApp(); })
      .catch(clearSession);
  } else openApp();
}
