import { ApiError } from '../api/httpClient';
import { TEXT } from '../config/constants';

const SERVER_ERROR = 500;

/**
 * User-facing message for an error. Server errors (5xx) also show the request ID, so the
 * user can report it and the matching lines can be found in the backend logs.
 */
export const errorMessage = (error: unknown): string => {
  if (!(error instanceof ApiError)) {
    return TEXT.errors.unexpected;
  }
  return error.status >= SERVER_ERROR && error.requestId ? TEXT.errors.withReference(error.message, error.requestId) : error.message;
};
