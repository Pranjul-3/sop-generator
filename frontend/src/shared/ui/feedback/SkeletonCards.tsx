/** Placeholder cards while a CardGrid loads. */
export function SkeletonCards({ count = 6 }: { count?: number }) {
  return (
    <ul className="card-grid" aria-hidden="true">
      {Array.from({ length: count }, (_, index) => (
        <li key={index} className="item-card item-card--skeleton">
          <span className="skeleton skeleton-cards__icon" />
          <span className="skeleton skeleton-cards__line" />
          <span className="skeleton skeleton-cards__line skeleton-cards__line--short" />
          <span className="skeleton skeleton-cards__line skeleton-cards__line--tiny" />
        </li>
      ))}
    </ul>
  );
}
