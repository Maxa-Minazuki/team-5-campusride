import { useI18n } from '../../i18n/I18nProvider';

// Road from the dormitory (bottom left) to the university (right). The car follows it.
const ROAD = 'M70 392 C 150 380, 170 330, 230 318 S 330 300, 360 262 S 420 205, 478 196';

function prefersReducedMotion() {
  return typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
}

function Mountains() {
  return (
    <g>
      <path className="scene__ridge scene__ridge--far"
        d="M0 210 L60 150 L105 182 L170 96 L235 170 L285 120 L345 176 L410 88 L470 150 L520 118 L560 150 L560 260 L0 260Z" />
      <path className="scene__snow" d="M170 96 L152 120 L166 116 L176 126 L188 112Z" />
      <path className="scene__snow" d="M410 88 L392 112 L405 108 L416 119 L428 105Z" />
      <path className="scene__snow" d="M285 120 L272 137 L284 134 L296 140Z" />
      <path className="scene__ridge scene__ridge--near"
        d="M0 250 L70 205 L130 236 L200 190 L270 232 L330 200 L400 240 L470 204 L560 236 L560 290 L0 290Z" />
    </g>
  );
}

function Skyline() {
  const blocks = [
    [20, 262, 34, 40], [58, 250, 26, 52], [88, 268, 40, 34], [300, 256, 30, 46], [334, 244, 22, 58],
    [420, 236, 44, 66], [468, 250, 28, 52], [500, 258, 40, 44], [150, 270, 30, 32], [250, 266, 36, 36],
  ];
  return (
    <g className="scene__city">
      {blocks.map(([x, y, w, h]) => (
        <rect key={`${x}-${y}`} x={x} y={y} width={w} height={h} rx="3" />
      ))}
    </g>
  );
}

function Car({ animate }) {
  const body = (
    <g className="scene__car">
      <rect x="-15" y="-8" width="30" height="16" rx="6" />
      <rect className="scene__car-glass" x="-6" y="-6" width="12" height="12" rx="3" />
    </g>
  );
  if (!animate) return <g transform="translate(300 290)">{body}</g>;
  return (
    <g>
      {body}
      <animateMotion dur="7s" repeatCount="indefinite" rotate="auto" path={ROAD} keyPoints="0;1" keyTimes="0;1"
        calcMode="spline" keySplines="0.45 0 0.55 1" />
    </g>
  );
}

/** Almaty at the foot of the Alatau: the route a student takes from the dorm to campus. */
export function CityScene() {
  const { t } = useI18n();
  const animate = !prefersReducedMotion();

  return (
    <svg className="scene" viewBox="0 0 560 460" role="img" aria-label={t('landing.sceneLabel')}>
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#d9f6ea" />
          <stop offset="1" stopColor="#f7fdfa" />
        </linearGradient>
      </defs>
      <rect width="560" height="460" fill="url(#sky)" />
      <circle className="scene__sun" cx="470" cy="62" r="30" />
      <Mountains />
      <rect className="scene__ground" y="284" width="560" height="176" />
      <Skyline />
      <g className="scene__streets">
        <path d="M0 340 L560 300" />
        <path d="M0 420 L560 380" />
        <path d="M140 460 L230 284" />
        <path d="M380 460 L420 284" />
      </g>
      <path className="scene__road" d={ROAD} />
      <path className="scene__route" d={ROAD} />
      <Car animate={animate} />
      <g transform="translate(70 392)">
        <circle className="scene__pin scene__pin--from" r="11" />
        <text className="scene__label" x="18" y="22">{t('landing.dorm')}</text>
      </g>
      <g transform="translate(478 196)">
        <circle className="scene__pin scene__pin--to" r="11" />
        <text className="scene__label" x="-14" y="-20" textAnchor="end">{t('landing.campus')}</text>
      </g>
    </svg>
  );
}
