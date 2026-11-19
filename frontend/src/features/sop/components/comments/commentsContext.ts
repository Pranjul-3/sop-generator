import { createContext, useContext } from 'react';

/** Lets each editor section show its open comments and a comment button, without passing props down. */
export interface CommentsControl {
  /** Open threads in a section. */
  openCount: (sectionKey: string) => number;
  /** The current user may start threads (the approver, while submitted). */
  canStart: boolean;
  start: (sectionKey: string) => void;
  /** Shows the comments of a section in the side panel. */
  show: (sectionKey: string) => void;
}

export const CommentsContext = createContext<CommentsControl | null>(null);

/** Null when the current user does not see comments. */
export const useCommentsControl = (): CommentsControl | null => useContext(CommentsContext);
