import { useCallback, useMemo, useRef, useState, type CSSProperties, type ReactNode } from 'react';
import { CircleAlert, CircleCheck, X } from 'lucide-react';
import { IconButton } from '../button/IconButton';
import { APP_CONFIG } from '../../config/app.config';
import { TEXT } from '../../config/constants';
import { ToastContext, type ToastApi, type ToastKind } from './toastContext';

interface Toast {
  id: number;
  kind: ToastKind;
  message: string;
  duration: number;
  /** Bumped when the same message is shown again, to restart the countdown line. */
  version: number;
  paused: boolean;
}

interface Countdown {
  timer: number;
  /** When the toast will close (ms since epoch), while running. */
  deadline: number;
  /** Time left, while paused. */
  remaining: number;
}

/**
 * Toasts with a countdown line. Hovering pauses the countdown; repeating a visible message
 * restarts it instead of stacking a copy.
 */
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const nextId = useRef(0);
  const countdowns = useRef(new Map<number, Countdown>());
  /** Visible toasts by "kind|message". */
  const visible = useRef(new Map<string, number>());

  const dismiss = useCallback((id: number) => {
    window.clearTimeout(countdowns.current.get(id)?.timer);
    countdowns.current.delete(id);
    for (const [key, value] of visible.current) {
      if (value === id) {
        visible.current.delete(key);
      }
    }
    setToasts((current) => current.filter((toast) => toast.id !== id));
  }, []);

  const startCountdown = useCallback(
    (id: number, ms: number) => {
      window.clearTimeout(countdowns.current.get(id)?.timer);
      countdowns.current.set(id, { timer: window.setTimeout(() => dismiss(id), ms), deadline: Date.now() + ms, remaining: ms });
    },
    [dismiss],
  );

  const show = useCallback(
    (kind: ToastKind, message: string) => {
      const duration = kind === 'error' ? APP_CONFIG.errorToastDurationMs : APP_CONFIG.toastDurationMs;
      const key = `${kind}|${message}`;
      const existing = visible.current.get(key);
      if (existing !== undefined) {
        setToasts((current) => current.map((t) => (t.id === existing ? { ...t, version: t.version + 1, paused: false } : t)));
        startCountdown(existing, duration);
        return;
      }
      const id = nextId.current++;
      visible.current.set(key, id);
      setToasts((current) => [...current, { id, kind, message, duration, version: 0, paused: false }]);
      startCountdown(id, duration);
    },
    [startCountdown],
  );

  const pause = useCallback((id: number) => {
    const countdown = countdowns.current.get(id);
    if (!countdown) {
      return;
    }
    window.clearTimeout(countdown.timer);
    countdowns.current.set(id, { ...countdown, remaining: Math.max(0, countdown.deadline - Date.now()) });
    setToasts((current) => current.map((t) => (t.id === id ? { ...t, paused: true } : t)));
  }, []);

  const resume = useCallback(
    (id: number) => {
      const countdown = countdowns.current.get(id);
      if (!countdown) {
        return;
      }
      startCountdown(id, countdown.remaining);
      setToasts((current) => current.map((t) => (t.id === id ? { ...t, paused: false } : t)));
    },
    [startCountdown],
  );

  const api = useMemo<ToastApi>(() => ({ success: (m) => show('success', m), error: (m) => show('error', m) }), [show]);

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="toast-stack" role="status" aria-live="polite">
        {toasts.map((toast) => (
          <div
            key={toast.id}
            className={`toast toast--${toast.kind} ${toast.paused ? 'toast--paused' : ''}`}
            onMouseEnter={() => pause(toast.id)}
            onMouseLeave={() => resume(toast.id)}
          >
            {toast.kind === 'error' ? <CircleAlert size={18} /> : <CircleCheck size={18} />}
            <span>{toast.message}</span>
            <IconButton icon={X} label={TEXT.toast.dismiss} size="sm" onClick={() => dismiss(toast.id)} />
            <span
              key={toast.version}
              className="toast__timer"
              aria-hidden="true"
              style={{ '--toast-duration': `${toast.duration}ms` } as CSSProperties}
            />
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}
