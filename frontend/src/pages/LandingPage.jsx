import { Link, Navigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthProvider';
import { useI18n } from '../i18n/I18nProvider';
import { SeatDots } from '../components/SeatDots';
import { Avatar } from '../components/Avatar';
import { Icon } from '../components/Icon';
import { Logo } from '../components/Header';
import { CityScene } from './landing/CityScene';

const TAXI_PRICE = 1600;
const RIDERS = 4;

function HeroTicket() {
  const { t, lang } = useI18n();
  return (
    <div className="hero-card hero-card--ticket ticket" aria-hidden="true">
      <div className="ticket__time">
        <span className="ticket__clock">08:10</span>
        <span className="ticket__day">{lang === 'ru' ? 'пн, 7 дек' : 'дс, 7 жел'}</span>
      </div>
      <ol className="route">
        <li className="route__stop route__stop--from">{t('landing.dorm')}</li>
        <li className="route__stop route__stop--to">{t('landing.campus')}</li>
      </ol>
      <div className="ticket__price">
        <span className="price">400 ₸</span>
      </div>
      <div className="ticket__foot">
        <span className="ticket__driver driver-chip">
          <Avatar name="Айдар Сейітов" size="sm" />
          Айдар <span className="stars-inline">★ 4.9</span>
        </span>
        <span className="ticket__seats">
          <SeatDots total={4} free={2} />
        </span>
      </div>
    </div>
  );
}

function HeroChat() {
  const { t } = useI18n();
  return (
    <div className="hero-card hero-card--chat" aria-hidden="true">
      <Avatar name="Айдар Сейітов" size="sm" />
      <p>{t('landing.chatSample')}</p>
    </div>
  );
}

function Hero() {
  const { t } = useI18n();
  return (
    <section className="lp-hero">
      <div className="lp-hero__text">
        <h1 className="lp-hero__title">{t('landing.title')}</h1>
        <p className="lp-hero__lead">{t('landing.lead')}</p>
        <div className="lp-hero__actions">
          <Link to="/register" className="btn btn--primary btn--large">
            <Icon name="search" size={20} /> {t('landing.cta')}
          </Link>
          <Link to="/register?role=DRIVER" className="btn btn--ghost btn--large">
            <Icon name="car" size={20} /> {t('landing.ctaDriver')}
          </Link>
        </div>
        <ul className="lp-hero__facts">
          <li><Icon name="mail" size={18} /> {t('landing.fact1')}</li>
          <li><Icon name="chat" size={18} /> {t('landing.fact2')}</li>
          <li><Icon name="star" size={18} /> {t('landing.fact3')}</li>
        </ul>
      </div>
      <div className="lp-hero__visual">
        <div className="lp-hero__frame">
          <CityScene />
        </div>
        <HeroChat />
        <HeroTicket />
      </div>
    </section>
  );
}

function CostSplit() {
  const { t } = useI18n();
  const share = TAXI_PRICE / RIDERS;
  return (
    <section className="lp-section lp-split">
      <div className="lp-split__text">
        <h2>{t('landing.splitTitle')}</h2>
        <p className="muted">{t('landing.splitText', { taxi: TAXI_PRICE.toLocaleString('ru-RU'), share, riders: RIDERS })}</p>
      </div>
      <div className="lp-split__math" aria-label={t('landing.splitExample')}>
        <div className="lp-split__total">
          <span className="small muted">{t('landing.splitExample')}</span>
          <span className="lp-split__price">{TAXI_PRICE.toLocaleString('ru-RU')} ₸</span>
        </div>
        <span className="lp-split__op" aria-hidden="true">÷</span>
        <div className="lp-split__seats">
          {Array.from({ length: RIDERS }, (_, i) => (
            <span key={i} className="lp-split__seat">
              <Icon name="users" size={20} />
              <strong>{share} ₸</strong>
            </span>
          ))}
        </div>
      </div>
    </section>
  );
}

const STEPS = [
  { icon: 'route', key: 'landing.step1' },
  { icon: 'search', key: 'landing.step2' },
  { icon: 'chat', key: 'landing.step3' },
  { icon: 'star', key: 'landing.step4' },
];

function HowItWorks() {
  const { t } = useI18n();
  return (
    <section className="lp-section">
      <h2>{t('landing.how')}</h2>
      <ol className="lp-steps">
        {STEPS.map((step, index) => (
          <li key={step.key} className="lp-step">
            <span className="lp-step__marker">
              <Icon name={step.icon} size={22} />
            </span>
            <span className="lp-step__num">{index + 1}</span>
            <p>{t(step.key)}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}

const SAFETY = [
  { icon: 'mail', title: 'landing.safety1', text: 'landing.safety1Text' },
  { icon: 'star', title: 'landing.safety2', text: 'landing.safety2Text' },
  { icon: 'shield', title: 'landing.safety3', text: 'landing.safety3Text' },
];

function Safety() {
  const { t } = useI18n();
  return (
    <section className="lp-section">
      <h2>{t('landing.safety')}</h2>
      <div className="lp-safety">
        {SAFETY.map((item) => (
          <article key={item.title} className="lp-safety__card">
            <span className="lp-safety__icon"><Icon name={item.icon} size={24} /></span>
            <h3>{t(item.title)}</h3>
            <p className="muted">{t(item.text)}</p>
          </article>
        ))}
      </div>
    </section>
  );
}

function Roles() {
  const { t } = useI18n();
  return (
    <section className="lp-section lp-roles">
      <article className="lp-role lp-role--passenger">
        <Icon name="users" size={30} />
        <h2>{t('landing.forPassengers')}</h2>
        <p>{t('landing.forPassengersText')}</p>
        <Link to="/register" className="btn btn--dark">{t('landing.cta')}</Link>
      </article>
      <article className="lp-role lp-role--driver">
        <Icon name="car" size={30} />
        <h2>{t('landing.forDrivers')}</h2>
        <p>{t('landing.forDriversText')}</p>
        <Link to="/register?role=DRIVER" className="btn btn--light">{t('landing.ctaDriver')}</Link>
      </article>
    </section>
  );
}

function Footer() {
  const { t } = useI18n();
  return (
    <footer className="lp-footer">
      <div className="lp-footer__inner">
        <Logo />
        <p className="small muted">{t('landing.footer')}</p>
        <p className="small lp-footer__demo">{t('landing.demo')}</p>
      </div>
    </footer>
  );
}

export default function LandingPage() {
  const { user } = useAuth();
  if (user) return <Navigate to="/trips" replace />;
  return (
    <main className="landing">
      <Hero />
      <CostSplit />
      <HowItWorks />
      <Safety />
      <Roles />
      <Footer />
    </main>
  );
}
