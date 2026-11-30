import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { useRealtime } from '../realtime/RealtimeProvider';

export function Logo() {
  return (
    <Link to="/" className="logo" aria-label="CampusRide">
      <svg width="30" height="30" viewBox="0 0 32 32" aria-hidden="true">
        <rect width="32" height="32" rx="9" fill="var(--mint)" />
        <path d="M10 22c0-6 12-6 12-12" stroke="#fff" strokeWidth="2.5" fill="none" strokeLinecap="round" />
        <circle cx="10" cy="22" r="3.6" fill="#fff" />
        <circle cx="22" cy="10" r="3.6" fill="var(--amber)" />
      </svg>
      <span>CampusRide</span>
    </Link>
  );
}

function LanguageSwitch() {
  const { lang, setLang, langs } = useI18n();
  return (
    <div className="lang" role="group" aria-label="Language">
      {langs.map((code) => (
        <button
          key={code}
          type="button"
          className="lang__btn"
          aria-pressed={lang === code}
          onClick={() => setLang(code)}
        >
          {code === 'kk' ? 'Қаз' : 'Рус'}
        </button>
      ))}
    </div>
  );
}

export function Header() {
  const { user, logout } = useAuth();
  const { t } = useI18n();
  const { unread } = useRealtime();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const close = () => setOpen(false);

  return (
    <header className="header">
      <div className="header__inner">
        <Logo />
        <button
          type="button"
          className="header__toggle btn btn--ghost btn--small"
          aria-expanded={open}
          aria-controls="main-nav"
          onClick={() => setOpen((v) => !v)}
        >
          {t('nav.menu')}
        </button>
        <nav id="main-nav" className={`nav ${open ? 'nav--open' : ''}`} onClick={close}>
          {user ? (
            <>
              <NavLink to="/trips" end>{t('nav.search')}</NavLink>
              {user.role === 'DRIVER' && <NavLink to="/trips/new">{t('nav.create')}</NavLink>}
              <NavLink to="/my">{t('nav.my')}</NavLink>
              {user.role === 'ADMIN' && <NavLink to="/admin">{t('nav.admin')}</NavLink>}
              <NavLink to="/notifications" className="nav__bell">
                {t('nav.notifications')}
                {unread > 0 && <span className="bell-count">{unread}</span>}
              </NavLink>
              <NavLink to="/profile">{user.fullName.split(' ')[0]}</NavLink>
              <button
                type="button"
                className="nav__logout"
                onClick={() => {
                  logout();
                  navigate('/');
                }}
              >
                {t('nav.logout')}
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login">{t('nav.login')}</NavLink>
              <Link to="/register" className="btn btn--primary btn--small">
                {t('nav.register')}
              </Link>
            </>
          )}
          <LanguageSwitch />
        </nav>
      </div>
    </header>
  );
}
