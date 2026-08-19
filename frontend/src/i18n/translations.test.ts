import { describe, expect, it } from 'vitest';
import { en, fr, LANGUAGES, translations } from './translations';

/**
 * Guards the bilingual contract on the frontend, the way `LocalisationTest` does on
 * the backend: a key that exists in one language and not the other is a missing
 * translation a user would meet as a raw key on screen.
 */
describe('translations', () => {
  it('ships exactly the two supported languages', () => {
    expect(LANGUAGES).toEqual(['fr', 'en']);
    expect(Object.keys(translations).sort()).toEqual(['en', 'fr']);
  });

  it('defines the same keys in French and in English', () => {
    const english = Object.keys(en).sort();
    const french = Object.keys(fr).sort();

    expect(french).toEqual(english);
  });

  it('leaves no translation empty', () => {
    for (const [key, value] of Object.entries(fr)) {
      expect(value.trim(), `French translation for ${key} is empty`).not.toBe('');
    }
    for (const [key, value] of Object.entries(en)) {
      expect(value.trim(), `English translation for ${key} is empty`).not.toBe('');
    }
  });

  it('keeps the same placeholders on both sides', () => {
    const placeholders = (text: string) => (text.match(/\{\d+\}/g) ?? []).sort();

    for (const key of Object.keys(en) as (keyof typeof en)[]) {
      expect(placeholders(fr[key]), `placeholders differ for ${key}`).toEqual(
        placeholders(en[key]),
      );
    }
  });

  it('translates every domain enum the API can return', () => {
    // A missing label would render the raw enum name, which is English-only and
    // reads as a leak of the data contract into the interface.
    const prefixes = {
      role: ['SUPER_ADMIN', 'CITIZEN', 'POLICE_OFFICER', 'INVESTIGATOR', 'JUDGE', 'PROSECUTOR', 'PRISON_ADMIN', 'PRISON_OFFICER'],
      reportStatus: ['SUBMITTED', 'UNDER_REVIEW', 'ACCEPTED', 'REJECTED', 'IN_INVESTIGATION', 'CLOSED'],
      investigationStatus: ['OPEN', 'IN_PROGRESS', 'PENDING_REVIEW', 'SUSPENDED', 'TRANSFERRED', 'CLOSED'],
      caseStatus: ['FILED', 'UNDER_REVIEW', 'SCHEDULED', 'IN_TRIAL', 'DECIDED', 'APPEALED', 'DISMISSED', 'CLOSED'],
      prisonerStatus: ['INCARCERATED', 'ON_PAROLE', 'TRANSFERRED', 'RELEASED', 'DECEASED', 'ESCAPED'],
      sentenceType: ['ACQUITTAL', 'DISMISSAL', 'FINE', 'PROBATION', 'COMMUNITY_SERVICE', 'SUSPENDED_SENTENCE', 'IMPRISONMENT', 'LIFE_IMPRISONMENT'],
      movementType: ['ADMISSION', 'TRANSFER', 'COURT_APPEARANCE', 'MEDICAL', 'PAROLE', 'RELEASE', 'RETURN'],
    };

    for (const [prefix, values] of Object.entries(prefixes)) {
      for (const value of values) {
        const key = `${prefix}.${value}` as keyof typeof en;
        expect(en[key], `missing English label for ${key}`).toBeDefined();
        expect(fr[key], `missing French label for ${key}`).toBeDefined();
      }
    }
  });
});
