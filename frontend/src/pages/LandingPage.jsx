import { Link, Navigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { SeatDots } from '../components/SeatDots';

/** Stylised city grid with one route drawn from the dormitory (mint) to the campus (amber). */
function RouteIllustration() {
  return (
    <svg className="hero__art" viewBox="0 0 420 360" role="img" aria-label="Route from dormitory to campus">
      <g className="hero__grid">
        {[60, 130, 200, 270, 340].map((x) => (
          <line key={`v${x}`} x1={x} y1="0" x2={x - 30} y2="360" />
        ))}
        {[50, 120, 190, 260, 330].map((y) => (
          <line key={`h${y}`} x1="0" y1={y} x2="420" y2={y - 20} />
        ))}
      </g>
      <path className="hero__route" d="M78 292 C 120 250, 150 250, 175 200 S 250 120, 330 78" />
      <circle cx="78" cy="292" r="13" fill="var(--mint)" stroke="#fff" strokeWidth="4" />
      <circle cx="330" cy="78" r="13" fill="var(--amber)" stroke="#fff" strokeWidth="4" />
    </svg>
  );
}

function SampleTicket() {
  const { lang } = useI18n();
  return (
    <div className="ticket ticket--sample" aria-hidden="true">
      <div className="ticket__time">
        <span className="ticket__clock">08:10</span>
        <span className="ticket__day">{lang === 'ru' ? 'пн, 7 дек.' : 'дс, 7 жел.'}</span>
      </div>
      <ol className="route">
        <li className="route__stop route__stop--from">мкр. Орбита-1</li>
        <li className="route__stop route__stop--to">Главный корпус</li>
      </ol>
      <div className="ticket__price">
        <span className="price">400 ₸</span>
      </div>
      <div className="ticket__foot">
        <span className="ticket__driver">
          Айдар <span className="stars-inline">★ 4.9</span>
        </span>
        <span className="ticket__seats">
          <SeatDots total={4} free={2} />
        </span>
      </div>
    </div>
  );
}

export default function LandingPage() {
  const { user } = useAuth();
  const { t } = useI18n();
  if (user) return <Navigate to="/trips" replace />;

  const steps = ['landing.step1', 'landing.step2', 'landing.step3', 'landing.step4'];
  const safety = ['landing.safety1', 'landing.safety2', 'landing.safety3'];

  return (
    <main>
      <section className="hero">
        <div className="hero__text">
          <h1 className="hero__title">{t('landing.title')}</h1>
          <p className="hero__lead">{t('landing.lead')}</p>
          <div className="row">
            <Link to="/register" className="btn btn--primary">
              {t('landing.cta')}
            </Link>
            <Link to="/register?role=DRIVER" className="btn btn--ghost">
              {t('landing.ctaDriver')}
            </Link>
          </div>
        </div>
        <div className="hero__visual">
          <RouteIllustration />
          <SampleTicket />
        </div>
      </section>

      <section className="page landing-section">
        <h2>{t('landing.how')}</h2>
        <ol className="steps">
          {steps.map((key) => (
            <li key={key}>{t(key)}</li>
          ))}
        </ol>
      </section>

      <section className="page landing-section">
        <h2>{t('landing.safety')}</h2>
        <ul className="safety">
          {safety.map((key) => (
            <li key={key}>{t(key)}</li>
          ))}
        </ul>
        <p className="notice">{t('landing.demo')}</p>
      </section>
    </main>
  );
}
