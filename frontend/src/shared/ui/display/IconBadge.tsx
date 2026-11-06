import type { LucideIcon } from 'lucide-react';

export type IconBadgeTone = 'brand' | 'success' | 'neutral';
export type IconBadgeSize = 'sm' | 'md' | 'lg';

interface IconBadgeProps {
  icon: LucideIcon;
  tone?: IconBadgeTone;
  size?: IconBadgeSize;
  /** Soft animated rings, e.g. while something is running. */
  pulse?: boolean;
}

const ICON_SIZE: Record<IconBadgeSize, number> = { sm: 14, md: 16, lg: 22 };

/** Rounded-square tile holding an icon. Decorative: describe the meaning in nearby text. */
export function IconBadge({ icon: Icon, tone = 'brand', size = 'md', pulse = false }: IconBadgeProps) {
  return (
    <span className={`icon-badge icon-badge--${tone} icon-badge--${size} ${pulse ? 'icon-badge--pulse' : ''}`} aria-hidden="true">
      <Icon size={ICON_SIZE[size]} strokeWidth={1.75} />
    </span>
  );
}
