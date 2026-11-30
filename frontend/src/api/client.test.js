import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, onUnauthorized, query, request, tokenStore } from './client';
import { buildQuery } from '../pages/SearchPage';

afterEach(() => {
  vi.restoreAllMocks();
  tokenStore.clear();
});

function mockFetch(status, body) {
  return vi.spyOn(globalThis, 'fetch').mockResolvedValue({
    ok: status >= 200 && status < 300,
    status,
    text: () => Promise.resolve(typeof body === 'string' ? body : JSON.stringify(body)),
  });
}

describe('API client', () => {
  it('sends the bearer token and JSON body', async () => {
    tokenStore.set('abc');
    const fetchMock = mockFetch(201, { id: 1 });

    await expect(request('POST', '/trips/1/bookings', { seats: 1 })).resolves.toEqual({ id: 1 });

    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/v1/trips/1/bookings');
    expect(options.headers.Authorization).toBe('Bearer abc');
    expect(options.body).toBe('{"seats":1}');
  });

  it('turns the unified error format into ApiError with field errors', async () => {
    mockFetch(400, { code: 'VALIDATION_FAILED', message: 'x', violations: [{ field: 'seats', message: 'bad' }] });

    const error = await request('POST', '/trips', {}).catch((e) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error.code).toBe('VALIDATION_FAILED');
    expect(error.fieldErrors()).toEqual({ seats: 'bad' });
  });

  it('logs the user out when the server rejects the token', async () => {
    tokenStore.set('expired');
    const handler = vi.fn();
    onUnauthorized(handler);
    mockFetch(401, { code: 'UNAUTHORIZED' });

    await request('GET', '/users/me').catch(() => {});

    expect(handler).toHaveBeenCalledOnce();
  });

  it('survives HTML error pages from the proxy', async () => {
    mockFetch(502, '<html>Bad gateway</html>');

    const error = await request('GET', '/trips').catch((e) => e);

    expect(error.status).toBe(502);
  });

  it('reports network failures with a translatable code', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('offline'));

    await expect(request('GET', '/trips')).rejects.toMatchObject({ code: 'NETWORK' });
  });
});

describe('query strings', () => {
  it('skips empty values', () => {
    expect(query({ a: 1, b: '', c: null, d: undefined })).toBe('?a=1');
    expect(query({})).toBe('');
  });

  it('falls back to "earliest" when "nearest" has no pickup point', () => {
    const filters = { from: null, to: null, radiusKm: 3, date: '', strategy: 'nearest' };
    expect(buildQuery(filters, 0)).toBe('?strategy=earliest&page=0&size=10');
  });

  it('sends coordinates and radius when a point is chosen', () => {
    const filters = { from: { lat: 43.2, lng: 76.9 }, to: null, radiusKm: 5, date: '2026-12-02', strategy: 'nearest' };
    expect(buildQuery(filters, 1)).toBe(
      '?originLat=43.2&originLng=76.9&radiusKm=5&date=2026-12-02&strategy=nearest&page=1&size=10',
    );
  });
});
