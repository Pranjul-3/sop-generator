import { Avatar } from './Avatar';
import { RevealChip } from './RevealChip';

/** A person as a round initial that slides open on hover or focus to show the full name. */
export function PersonChip({ name, expanded = false }: { name: string; expanded?: boolean }) {
  return <RevealChip lead={<Avatar name={name} size={22} tone="soft" />} text={name} expanded={expanded} />;
}
