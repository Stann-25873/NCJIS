import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { LANGUAGES, translations } from './translations';
import type { Language, TranslationKey } from './translations';

const STORAGE_KEY = 'ncjis.language';

interface LanguageContextValue {
  language: Language;
  setLanguage: (language: Language) => void;
  /** Translates a key, substituting `{0}`, `{1}`, … with the given arguments. */
  t: (key: TranslationKey, ...args: (string | number)[]) => string;
  /** Translates a backend enum value, e.g. `label('reportStatus', 'SUBMITTED')`. */
  label: (prefix: string, value?: string | null) => string;
}

const LanguageContext = createContext<LanguageContextValue | undefined>(undefined);

/** The saved choice, else the browser's preference, else French. */
function initialLanguage(): Language {
  const stored = localStorage.getItem(STORAGE_KEY);
  if (stored && LANGUAGES.includes(stored as Language)) {
    return stored as Language;
  }
  const browser = navigator.language?.slice(0, 2).toLowerCase();
  return browser === 'en' ? 'en' : 'fr';
}

export function LanguageProvider({ children }: { children: ReactNode }) {
  const [language, setLanguageState] = useState<Language>(initialLanguage);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, language);
    document.documentElement.lang = language;
  }, [language]);

  const setLanguage = useCallback((next: Language) => setLanguageState(next), []);

  const t = useCallback(
    (key: TranslationKey, ...args: (string | number)[]) => {
      const template = translations[language][key] ?? key;
      return args.reduce<string>(
        (text, arg, index) => text.replaceAll(`{${index}}`, String(arg)),
        template,
      );
    },
    [language],
  );

  /**
   * Enum values arrive from the API in English (`SUBMITTED`) because they are part
   * of the data contract. This turns one into a display label, falling back to the
   * raw value so an enum added on the backend shows up as itself rather than as a
   * blank cell.
   */
  const label = useCallback(
    (prefix: string, value?: string | null) => {
      if (!value) {
        return '—';
      }
      const key = `${prefix}.${value}` as TranslationKey;
      const translated = translations[language][key];
      return translated ?? value;
    },
    [language],
  );

  const value = useMemo(
    () => ({ language, setLanguage, t, label }),
    [language, setLanguage, t, label],
  );

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}

export function useI18n(): LanguageContextValue {
  const context = useContext(LanguageContext);
  if (!context) {
    throw new Error('useI18n must be used inside a LanguageProvider');
  }
  return context;
}
