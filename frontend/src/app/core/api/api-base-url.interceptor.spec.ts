import { API_ORIGIN, apiUrl } from './api-base-url.interceptor';

describe('apiUrl', () => {
  it('sends API requests to the backend in production', () => {
    expect(apiUrl('/api/portfolios', false)).toBe(`${API_ORIGIN}/api/portfolios`);
  });

  it('keeps relative URLs in development and for static files', () => {
    expect(apiUrl('/api/portfolios', true)).toBe('/api/portfolios');
    expect(apiUrl('i18n/es.json', false)).toBe('i18n/es.json');
  });
});
