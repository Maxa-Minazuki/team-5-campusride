import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthProvider';
import { useI18n } from '../i18n/I18nProvider';

/** Guards a route: unauthenticated users go to login, wrong roles go to the search page. */
export function RequireAuth({ roles, children }) {
  const { user, ready, signedOut } = useAuth();
  const { t } = useI18n();
  const location = useLocation();

  if (!ready) return <p className="page muted">{t('common.loading')}</p>;
  if (!user && signedOut) return <Navigate to="/" replace />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/trips" replace />;
  return children;
}
