const initialsOf = (name: string): string =>
  name
    .split(/[\s@._-]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('');

interface AvatarProps {
  name: string;
  size?: number;
  /** "solid": dark (default, e.g. the account button). "soft": light grey, for small marks inside cards. */
  tone?: 'solid' | 'soft';
}

/** Round initial. Decorative: show the name nearby or in a tooltip. */
export function Avatar({ name, size = 32, tone = 'solid' }: AvatarProps) {
  return (
    <span
      className={`avatar ${tone === 'soft' ? 'avatar--soft' : ''}`}
      style={{ width: size, height: size, fontSize: Math.round(size * 0.42) }}
      aria-hidden="true"
    >
      {initialsOf(name).charAt(0) || '?'}
    </span>
  );
}
