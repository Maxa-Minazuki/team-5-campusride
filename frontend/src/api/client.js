import { storage } from '../lib/storage';

const TOKEN_KEY = 'campusride.token';

/** Error returned by the API in its unified format ({ code, message, violations }). */
export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message || `HTTP ${status}`);
    this.status = status;
    this.code = body?.code;
    this.violations = body?.violations ?? [];
  }

  fieldErrors() {
    return Object.fromEntries(this.violations.map((v) => [v.field, v.message]));
  }
}

let unauthorizedHandler = () => {};

export const tokenStore = {
  get: () => storage.get(TOKEN_KEY),
  set: (token) => storage.set(TOKEN_KEY, token),
  clear: () => storage.set(TOKEN_KEY, null),
};

/** Called when the server says the token is no longer valid (expired or account blocked). */
export function onUnauthorized(handler) {
  unauthorizedHandler = handler;
}

export async function request(method, path, body) {
  const headers = { Accept: 'application/json' };
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let response;
  try {
    response = await fetch(`/api/v1${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, { code: 'NETWORK' });
  }

  const data = await parseBody(response);
  if (!response.ok) {
    if (response.status === 401 && token) unauthorizedHandler();
    throw new ApiError(response.status, data);
  }
  return data;
}

/** Proxies may answer with HTML (e.g. 502 while the backend starts); never crash on that. */
async function parseBody(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return { message: `HTTP ${response.status}` };
  }
}

export const api = {
  get: (path) => request('GET', path),
  post: (path, body) => request('POST', path, body),
  put: (path, body) => request('PUT', path, body),
  patch: (path, body) => request('PATCH', path, body),
  delete: (path) => request('DELETE', path),
};

/** Builds a query string, skipping empty values. */
export function query(params) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, value);
  });
  const text = search.toString();
  return text ? `?${text}` : '';
}
