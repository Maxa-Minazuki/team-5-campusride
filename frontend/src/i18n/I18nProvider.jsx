import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { dictionaries } from './dictionaries';
import { storage } from '../lib/storage';
import * as dates from './dates';

const I18nContext = createContext(null);
const LANGS = ['kk', 'ru'];

export function translate(lang, key, params = {}) {
  const template = dictionaries[lang]?.[key] ?? dictionaries.kk[key] ?? key;
  return template.replace(/\{(\w+)\}/g, (_, name) => (params[name] ?? `{${name}}`));
}

export function I18nProvider({ children }) {
  const [lang, setLang] = useState(() => {
    const saved = storage.get('lang');
    return LANGS.includes(saved) ? saved : 'kk';
  });

  useEffect(() => {
    document.documentElement.lang = lang;
    storage.set('lang', lang);
  }, [lang]);

  const t = useCallback((key, params) => translate(lang, key, params), [lang]);

  const formatDateTime = useCallback((iso) => dates.formatDateTime(lang, iso), [lang]);
  const formatDay = useCallback((iso) => dates.formatDay(lang, iso), [lang]);
  const formatTime = dates.formatTime;

  const errorText = useCallback(
    (error) => {
      const key = `error.${error?.code}`;
      if (error?.code && dictionaries[lang][key]) return dictionaries[lang][key];
      return error?.message || translate(lang, 'common.error');
    },
    [lang],
  );

  const value = useMemo(
    () => ({ lang, setLang, langs: LANGS, t, formatDateTime, formatTime, formatDay, errorText }),
    [lang, t, formatDateTime, formatTime, formatDay, errorText],
  );
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() {
  const context = useContext(I18nContext);
  if (!context) throw new Error('useI18n must be used inside I18nProvider');
  return context;
}
