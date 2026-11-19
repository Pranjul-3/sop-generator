import { MessageSquare, MessageSquarePlus } from 'lucide-react';
import { TEXT } from '../../../../shared/config/constants';
import { IconButton } from '../../../../shared/ui';
import { SectionCount } from '../SectionCount';
import { useCommentsControl } from './commentsContext';

/** A section header's right side: item count, open comments (click to show) and the comment button. */
export function SectionAside({ sectionKey, title, count }: { sectionKey: string; title: string; count?: number }) {
  const comments = useCommentsControl();
  const open = comments?.openCount(sectionKey) ?? 0;
  const C = TEXT.comments;
  return (
    <span className="section-aside">
      {count !== undefined && <SectionCount count={count} />}
      {comments && open > 0 && (
        <button type="button" className="section-aside__comments" aria-label={`${C.showComments}: ${C.openCount(open)}`} onClick={(e) => {
          e.stopPropagation();
          comments.show(sectionKey);
        }}>
          <MessageSquare size={13} aria-hidden="true" /> {open}
        </button>
      )}
      {comments?.canStart && (
        <IconButton
          icon={MessageSquarePlus}
          label={C.addFor(title)}
          size="sm"
          showTooltip
          onClick={(e) => {
            e.stopPropagation();
            comments.start(sectionKey);
          }}
        />
      )}
    </span>
  );
}
