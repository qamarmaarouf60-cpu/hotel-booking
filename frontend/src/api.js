// All requests go through Vite's /api proxy to Django.
let access = null;
let refreshToken = null;
let refreshing = null;

export function clearSession() {
  access = null;
  refreshToken = null;
}

async function fetchApi(path, options = {}, retried = false) {
  const headers = { Accept: "application/json", ...options.headers };
  if (options.body) headers["Content-Type"] = "application/json";
  if (access) headers.Authorization = "Bearer " + access;
  const response = await fetch("/api/" + path, {
    ...options, headers,
    signal: options.signal || AbortSignal.timeout(120000)
  });
  if (response.status === 401 && refreshToken && !retried && !path.startsWith("auth/")) {
    if (!refreshing) {
      refreshing = fetch("/api/auth/refresh/", {
        method: "POST", headers: {"Content-Type": "application/json"},
        body: JSON.stringify({refresh: refreshToken}),
        signal: AbortSignal.timeout(15000)
      }).then(async r => {
        if (!r.ok) throw new Error("Session expirée. Reconnectez-vous.");
        const next = await r.json();
        access = next.access;
        if (next.refresh) refreshToken = next.refresh;
      }).catch(e => { clearSession(); throw e; }).finally(() => { refreshing = null; });
    }
    await refreshing;
    return fetchApi(path, options, true);
  }
  if (!response.ok) {
    const data = await response.json().catch(() => ({}));
    throw new Error(typeof data.detail === "string" ? data.detail :
      Object.keys(data).length ? JSON.stringify(data) : "Erreur HTTP " + response.status);
  }
  return response;
}

export async function api(path, method = "GET", body) {
  const res = await fetchApi(path, {method, ...(body === undefined ? {} : {body: JSON.stringify(body)})});
  if (res.status === 204) return null;
  return res.json();
}
export async function image(path) {
  return (await fetchApi(path)).blob();
}
export async function login(username, password) {
  clearSession();
  const data = await api("auth/login/", "POST", {username, password});
  if (data.user?.role !== "manager") throw new Error("Un compte gestionnaire est requis.");
  access = data.access;
  refreshToken = data.refresh;
  return data.user;
}
// The existing list views can be either unpaginated or paginated.
export async function list(path) {
  let data = await api(path);
  if (Array.isArray(data)) return data;
  const rows = [...(data.results || [])];
  while (data.next) {
    const u = new URL(data.next, window.location.origin);
    if (!u.pathname.startsWith("/api/")) throw new Error("Pagination API invalide.");
    data = await api(u.pathname.slice(5) + u.search);
    rows.push(...(data.results || []));
  }
  return rows;
}
