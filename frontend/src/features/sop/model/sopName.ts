/** SOP names are unique per user, ignoring case, outer spaces and repeated spaces (same rule as the server). */
export const sopNameKey = (name: string): string => name.trim().replace(/\s+/g, ' ').toLowerCase();
