export function SectionCount({ count }: { count?: number }) {
  if (count === undefined) {
    return null;
  }
  return <span className={`count-pill ${count === 0 ? 'count-pill--empty' : ''}`}>{count}</span>;
}
