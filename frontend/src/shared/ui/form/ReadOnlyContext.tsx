import { createContext, useContext, type ReactNode } from 'react';

const ReadOnlyContext = createContext(false);

/**
 * Makes every form field inside read-only (text can be selected and copied, not changed), and
 * lets editors hide their add/remove buttons via useReadOnly(). Section toggles keep working,
 * unlike a disabled <fieldset>.
 */
export function ReadOnlyProvider({ readOnly, children }: { readOnly: boolean; children: ReactNode }) {
  return <ReadOnlyContext.Provider value={readOnly}>{children}</ReadOnlyContext.Provider>;
}

export const useReadOnly = (): boolean => useContext(ReadOnlyContext);
