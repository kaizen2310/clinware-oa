// Thin wrapper around the backend API. See README for the full contract.

const BASE = '/api/stack';

async function request(path, options = {}) {
  const headers = options.body
    ? { 'Content-Type': 'application/json', ...options.headers }
    : { ...options.headers };

  const res = await fetch(BASE + path, {
    ...options,
    headers,
  });

  const text = await res.text();
  let body = null;
  if (text) {
    try {
      body = JSON.parse(text);
    } catch {
      body = null;
    }
  }

  if (!res.ok) {
    const err = new Error(body?.message || `Request failed (${res.status})`);
    err.code = body?.error || 'HTTP_ERROR';
    err.status = res.status;
    throw err;
  }

  return body;
}

export function getState() {
  return request('');
}

export function push(value) {
  return request('/push', {
    method: 'POST',
    body: JSON.stringify({ value: String(value) }),
  });
}

export function pop() {
  return request('/pop', { method: 'POST' });
}

export function peek() {
  return request('/peek');
}

export function min() {
  return request('/min');
}

export function clear() {
  return request('', { method: 'DELETE' });
}
