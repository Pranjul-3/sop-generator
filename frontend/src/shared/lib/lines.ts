/** Converts between a list and multi-line textarea text (one item per line). */
export const toLines = (items: readonly string[]): string => items.join('\n');

export const fromLines = (text: string): string[] =>
  text
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0);
