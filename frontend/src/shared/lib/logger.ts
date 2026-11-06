/** Development-only logger. Nothing is logged in production builds. */
const isDev = import.meta.env.DEV;

export const logger = {
  error: (message: string, detail?: unknown): void => {
    if (isDev) {
      // eslint-disable-next-line no-console
      console.error(`[sop-generator] ${message}`, detail);
    }
  },
};
