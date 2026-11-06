interface SegmentedProgressProps {
  /** Number of segments (usually one per step). */
  total: number;
  /** Segments before this are full; this one is filling. Use `total` when everything is done. */
  activeIndex: number;
  label: string;
}

/** Progress bar split into steps: done segments are full, the active one shimmers. */
export function SegmentedProgress({ total, activeIndex, label }: SegmentedProgressProps) {
  return (
    <div className="seg-progress" role="progressbar" aria-label={label} aria-valuemin={0} aria-valuemax={total} aria-valuenow={Math.min(activeIndex, total)}>
      {Array.from({ length: total }, (_, index) => (
        <span
          key={index}
          className={`seg-progress__segment ${index < activeIndex ? 'seg-progress__segment--done' : index === activeIndex ? 'seg-progress__segment--active' : ''}`}
        />
      ))}
    </div>
  );
}
