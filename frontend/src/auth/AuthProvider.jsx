import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, onUnauthorized, tokenStore } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(() => tokenStore.get());
  const [ready, setReady] = useState(() => !tokenStore.get());

  const logout = useCallback(() => {
    tokenStore.clear();
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    onUnauthorized(logout);
  }, [logout]);

  // Restores the session on page reload.
  useEffect(() => {
    if (!token || user) return;
    let cancelled = false;
    api
      .get('/users/me')
      .then((me) => !cancelled && setUser(me))
      .catch(() => !cancelled && logout())
      .finally(() => !cancelled && setReady(true));
    return () => {
      cancelled = true;
    };
  }, [token, user, logout]);

  const acceptAuth = useCallback((response) => {
    tokenStore.set(response.token);
    setToken(response.token);
    setUser(response.user);
    setReady(true);
    return response.user;
  }, []);

  const login = useCallback(
    (email, password) => api.post('/auth/login', { email, password }).then(acceptAuth),
    [acceptAuth],
  );
  const register = useCallback((form) => api.post('/auth/register', form).then(acceptAuth), [acceptAuth]);
  const refresh = useCallback(() => api.get('/users/me').then(setUser), []);

  const value = useMemo(
    () => ({ user, token, ready, login, register, logout, refresh, setUser }),
    [user, token, ready, login, register, logout, refresh],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
