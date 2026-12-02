import { Link, Route, Routes } from 'react-router-dom';
import { Header } from './components/Header';
import { RequireAuth } from './auth/RequireAuth';
import { useI18n } from './i18n/I18nProvider';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import SearchPage from './pages/SearchPage';
import TripPage from './pages/TripPage';
import CreateTripPage from './pages/CreateTripPage';
import MyTripsPage from './pages/MyTripsPage';
import ProfilePage from './pages/ProfilePage';
import NotificationsPage from './pages/NotificationsPage';
import AdminPage from './pages/AdminPage';
import SharePage from './pages/SharePage';

function NotFound() {
  const { t } = useI18n();
  return (
    <main className="page page--narrow empty">
      <h1>{t('common.notFound')}</h1>
      <Link to="/" className="btn btn--primary">
        {t('common.home')}
      </Link>
    </main>
  );
}

export default function App() {
  return (
    <>
      <Header />
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/s/:token" element={<SharePage />} />
        <Route path="/trips" element={<RequireAuth><SearchPage /></RequireAuth>} />
        <Route
          path="/trips/new"
          element={<RequireAuth roles={['DRIVER']}><CreateTripPage /></RequireAuth>}
        />
        <Route path="/trips/:id" element={<RequireAuth><TripPage /></RequireAuth>} />
        <Route path="/my" element={<RequireAuth><MyTripsPage /></RequireAuth>} />
        <Route path="/profile" element={<RequireAuth><ProfilePage /></RequireAuth>} />
        <Route path="/notifications" element={<RequireAuth><NotificationsPage /></RequireAuth>} />
        <Route path="/admin" element={<RequireAuth roles={['ADMIN']}><AdminPage /></RequireAuth>} />
        <Route path="*" element={<NotFound />} />
      </Routes>
    </>
  );
}
