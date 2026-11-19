import { TEXT } from './constants';

export type ClassificationLevel = (typeof TEXT.classificationLevels)[number];

/** Pre-selected on every new SOP. */
export const DEFAULT_CLASSIFICATION: ClassificationLevel = 'C0 (Public)';

/** Shield colour per level (CSS class in components.css): green → blue → amber → orange → red. */
export const CLASSIFICATION_ICON_CLASS: Record<ClassificationLevel, string> = {
  'C0 (Public)': 'classification-icon classification-icon--c0',
  'C1 (Internal)': 'classification-icon classification-icon--c1',
  'C2 (Restricted)': 'classification-icon classification-icon--c2',
  'C3 (Secret)': 'classification-icon classification-icon--c3',
  'C4 (Top Secret)': 'classification-icon classification-icon--c4',
};

export const isClassificationLevel = (value: string): value is ClassificationLevel =>
  (TEXT.classificationLevels as readonly string[]).includes(value);
