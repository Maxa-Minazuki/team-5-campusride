import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';
import { I18nProvider } from '../i18n/I18nProvider';
import { RequireAuth } from './RequireAuth';

const auth = vi.hoisted(() => ({ value: {} }));
vi.mock('./AuthProvider', () => ({ useAuth: () => auth.value }));

function Where() {
  const location = useLocation();
  return <p>at {location.pathname} from {location.state?.from ?? 'nowhere'}</p>;
}

function renderGuarded() {
  return render(
    <MemoryRouter initialEntries={['/trips/6']}>
      <I18nProvider>
        <Routes>
          <Route path="/trips/6" element={<RequireAuth><p>secret trip</p></RequireAuth>} />
          <Route path="*" element={<Where />} />
        </Routes>
      </I18nProvider>
    </MemoryRouter>,
  );
}

describe('RequireAuth', () => {
  it('shows the page to a logged-in user', () => {
    auth.value = { user: { role: 'PASSENGER' }, ready: true, signedOut: false };
    renderGuarded();
    expect(screen.getByText('secret trip')).toBeInTheDocument();
  });

  it('sends a visitor with an expired session to login and remembers the page', () => {
    auth.value = { user: null, ready: true, signedOut: false };
    renderGuarded();
    expect(screen.getByText('at /login from /trips/6')).toBeInTheDocument();
  });

  it('after "log out" goes home without remembering the previous user\'s page', () => {
    auth.value = { user: null, ready: true, signedOut: true };
    renderGuarded();
    expect(screen.getByText('at / from nowhere')).toBeInTheDocument();
  });
});
