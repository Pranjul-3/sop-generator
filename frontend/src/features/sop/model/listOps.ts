/** Immutable list helpers used by the section editors. */
export const replaceAt = <T,>(items: readonly T[], index: number, value: T): T[] =>
  items.map((item, i) => (i === index ? value : item));

export const removeAt = <T,>(items: readonly T[], index: number): T[] => items.filter((_, i) => i !== index);
