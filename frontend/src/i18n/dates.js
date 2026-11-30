// Date formatting in Almaty time with our own month/day names. Browsers ship different
// ICU data and some have no Kazakh locale, so Intl is used only to get numeric parts.

const ZONE = 'Asia/Almaty';

const NAMES = {
  kk: {
    months: ['қаң', 'ақп', 'нау', 'сәу', 'мам', 'мау', 'шіл', 'там', 'қыр', 'қаз', 'қар', 'жел'],
    weekdays: ['жс', 'дс', 'сс', 'ср', 'бс', 'жм', 'сб'],
  },
  ru: {
    months: ['янв', 'фев', 'мар', 'апр', 'мая', 'июн', 'июл', 'авг', 'сен', 'окт', 'ноя', 'дек'],
    weekdays: ['вс', 'пн', 'вт', 'ср', 'чт', 'пт', 'сб'],
  },
};

const WEEKDAY_INDEX = { Sun: 0, Mon: 1, Tue: 2, Wed: 3, Thu: 4, Fri: 5, Sat: 6 };

const partsFormatter = new Intl.DateTimeFormat('en-GB', {
  timeZone: ZONE,
  year: 'numeric',
  month: 'numeric',
  day: 'numeric',
  weekday: 'short',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

export function almatyParts(iso) {
  const parts = Object.fromEntries(partsFormatter.formatToParts(new Date(iso)).map((p) => [p.type, p.value]));
  return {
    day: Number(parts.day),
    month: Number(parts.month) - 1,
    weekday: WEEKDAY_INDEX[parts.weekday],
    time: `${parts.hour}:${parts.minute}`,
  };
}

export function formatTime(iso) {
  return almatyParts(iso).time;
}

export function formatDay(lang, iso) {
  const p = almatyParts(iso);
  const names = NAMES[lang] ?? NAMES.kk;
  return `${names.weekdays[p.weekday]}, ${p.day} ${names.months[p.month]}`;
}

export function formatDateTime(lang, iso) {
  const p = almatyParts(iso);
  const names = NAMES[lang] ?? NAMES.kk;
  return `${p.day} ${names.months[p.month]}, ${p.time}`;
}
