import { useCallback, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { BadgeCheck, CircleX, FilePlus2, FileText, Hourglass, Layers, PencilLine, Trash2, Users, type LucideIcon } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { ROUTES, sopPath } from '../../../shared/config/routes.config';
import { APPROVER_STATUS_FILTERS, OWNER_STATUS_FILTERS, type StatusFilter } from '../../../shared/config/workflow.config';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { errorMessage } from '../../../shared/lib/errors';
import { Button, Chip, IconBadge, ListBoard, Page, Pagination, SearchInput, SegmentedControl, SkeletonCards, TitleBar, useConfirm, type SegmentedItem } from '../../../shared/ui';
import { useToast } from '../../../shared/ui/toast/useToast';
import type { SavedSopSummary } from '../../../shared/types/sop';
import { useSavedSopList, type LibraryScope } from '../hooks/useSavedSopList';
import { useSopExport } from '../hooks/useSopExport';
import { CloneModal } from './CloneModal';
import { SopDetailsPanel } from './library/SopDetailsPanel';
import { SopRow } from './library/SopRow';

const SCOPE_ID = 'sop-scope';
const FILTER_ID = 'sop-status';
const FILTER_ICON: Record<StatusFilter, LucideIcon> = { DRAFT: PencilLine, SUBMITTED: Hourglass, REJECTED: CircleX, APPROVED: BadgeCheck, ALL: Layers };

interface Props {
  /** The approver reviews others' SOPs and creates none. */
  isApprover: boolean;
}

/**
 * Saved SOPs as a list: search, whose SOPs and status filters on top; one line per SOP with a
 * status-coloured edge; clicking a line shows its details (review decision, comments, actions) beside it.
 */
export function SopListPage({ isApprover }: Props) {
  const L = TEXT.library;
  const W = TEXT.workflow;
  const navigate = useNavigate();
  const confirm = useConfirm();
  const toast = useToast();
  const list = useSavedSopList(isApprover);
  const { remove, scope, deletingId } = list;
  const { exporting, exportAs } = useSopExport();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [cloneSource, setCloneSource] = useState<SavedSopSummary | null>(null);
  const [cloning, setCloning] = useState(false);
  const selected = list.rows.find((row) => row.id === selectedId) ?? null;
  const showOwner = isApprover || scope === 'everyone';
  const canCreate = !isApprover;
  // Other people's SOPs are always approved: no status filter there.
  const filters = isApprover ? APPROVER_STATUS_FILTERS : scope === 'mine' ? OWNER_STATUS_FILTERS : null;

  const open = useCallback((sop: SavedSopSummary) => void navigate(sopPath(sop.id)), [navigate]);

  const handleDelete = useCallback(
    async (sop: SavedSopSummary) => {
      const ok = await confirm({ title: L.deleteConfirmTitle, message: L.deleteConfirmBody(sop.sopName), confirmLabel: L.delete, tone: 'danger', icon: Trash2 });
      if (ok) {
        setSelectedId(null);
        await remove(sop);
      }
    },
    [confirm, remove, L],
  );

  const handleClone = async (name: string) => {
    if (!cloneSource) {
      return;
    }
    setCloning(true);
    try {
      const copy = await savedSopApi.clone(cloneSource.id, name.trim());
      toast.success(W.cloned(copy.document.metadata.sopName));
      void navigate(sopPath(copy.id));
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setCloning(false);
    }
  };

  const scopeItems: readonly SegmentedItem<LibraryScope>[] = [
    { value: 'mine', label: L.scopeMine, icon: FileText },
    { value: 'everyone', label: L.scopeEveryone, icon: Users },
  ];
  const filterItems: readonly SegmentedItem<StatusFilter>[] = (filters ?? []).map((value) => ({
    value,
    label: value === 'ALL' ? W.filterAll : W.status[value],
    icon: FILTER_ICON[value],
  }));

  const body =
    list.isLoading && list.rows.length === 0 ? (
      <SkeletonCards />
    ) : list.rows.length === 0 ? (
      <div className="library__empty">
        <IconBadge icon={FileText} tone="neutral" size="lg" />
        <span>{list.hasSearch ? L.noMatches : isApprover ? L.emptyForApproval : scope === 'everyone' ? L.emptyShared : L.empty}</span>
        {!list.hasSearch && canCreate && scope === 'mine' && (
          <Button icon={FilePlus2} onClick={() => void navigate(ROUTES.generate)}>
            {L.newSop}
          </Button>
        )}
      </div>
    ) : (
      <ul className={`sop-list ${list.isLoading ? 'sop-list--busy' : ''}`}>
        {list.rows.map((sop) => (
          <SopRow
            key={sop.id}
            sop={sop}
            selected={sop.id === selectedId}
            showOwner={showOwner}
            isApprover={isApprover}
            onSelect={() => setSelectedId((current) => (current === sop.id ? null : sop.id))}
          />
        ))}
      </ul>
    );

  return (
    <Page
      bodyScroll={false}
      header={
        <TitleBar
          title={isApprover ? L.approverTitle : L.title}
          subtitle={isApprover ? L.approverSubtitle : L.subtitle}
          actions={
            canCreate ? (
              <Button icon={FilePlus2} onClick={() => void navigate(ROUTES.generate)}>
                {L.newSop}
              </Button>
            ) : undefined
          }
        />
      }
    >
      <ListBoard
        head={
          <>
            <div className="library__search">
              <SearchInput value={list.query} onChange={list.setQuery} placeholder={L.search} />
            </div>
            {!isApprover && (
              <SegmentedControl items={scopeItems} value={scope} onChange={list.setScope} ariaLabel={L.scopeLabel} idPrefix={SCOPE_ID} />
            )}
            {filters && (
              <SegmentedControl items={filterItems} value={list.statusFilter} onChange={list.setStatusFilter} ariaLabel={W.filterLabel} idPrefix={FILTER_ID} />
            )}
            <span className="library__count" aria-live="polite">
              <Chip tone="neutral">{L.count(list.total)}</Chip>
            </span>
          </>
        }
        aside={
          selected ? (
            <SopDetailsPanel
              sop={selected}
              exporting={exporting?.id === selected.id ? exporting.format : null}
              deleting={deletingId === selected.id}
              onOpen={() => open(selected)}
              onExport={(format) => void exportAs(selected.id, format)}
              onClone={() => setCloneSource(selected)}
              onDelete={() => void handleDelete(selected)}
              onClose={() => setSelectedId(null)}
            />
          ) : undefined
        }
        footer={
          list.total > 0 ? (
            <Pagination
              page={list.page}
              pageSize={list.pageSize}
              total={list.total}
              onPageChange={list.setPage}
              onPageSizeChange={list.setPageSize}
              pageSizeOptions={LIBRARY_CONFIG.pageSizeOptions}
            />
          ) : undefined
        }
      >
        {body}
      </ListBoard>
      <CloneModal
        open={cloneSource !== null}
        sourceName={cloneSource?.sopName ?? ''}
        busy={cloning}
        onClone={(name) => void handleClone(name)}
        onClose={() => setCloneSource(null)}
      />
    </Page>
  );
}
