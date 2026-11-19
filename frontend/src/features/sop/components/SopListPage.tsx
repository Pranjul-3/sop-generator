import { useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Building2, Clock, Download, FileDown, FilePlus2, FileText, Globe, Lock, Trash2, Users, type LucideIcon } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { ROUTES, sopPath } from '../../../shared/config/routes.config';
import { formatDateTime, formatRelative } from '../../../shared/lib/time';
import {
  Avatar,
  Button,
  CardGrid,
  Chip,
  DropdownMenu,
  IconBadge,
  IconButton,
  ItemCard,
  ListBoard,
  Page,
  Pagination,
  SearchInput,
  SegmentedControl,
  SkeletonCards,
  TitleBar,
  Tooltip,
  TruncatedText,
  useConfirm,
  type SegmentedItem,
} from '../../../shared/ui';
import type { SavedSopSummary } from '../../../shared/types/sop';
import { useSavedSopList, type LibraryScope } from '../hooks/useSavedSopList';

const SCOPE_ID = 'sop-scope';

/**
 * Saved SOPs as one board: search and scope on top, a grid of small cards, paging at the bottom.
 * Clicking a card opens the SOP in the editor; each card can also be downloaded or deleted.
 */
/** isAdmin: the signed-in user is an admin (only used to explain who can see your public SOPs). */
export function SopListPage({ isAdmin }: { isAdmin: boolean }) {
  const L = TEXT.library;
  const navigate = useNavigate();
  const confirm = useConfirm();
  const list = useSavedSopList();
  const { remove, scope, download, downloadingId, deletingId } = list;
  // Everyone = other people's shared SOPs, so the owner is worth showing there.
  const showOwner = scope === 'everyone';

  const open = useCallback((sop: SavedSopSummary) => void navigate(sopPath(sop.id)), [navigate]);

  const handleDelete = useCallback(
    async (sop: SavedSopSummary) => {
      const ok = await confirm({ title: L.deleteConfirmTitle, message: L.deleteConfirmBody(sop.sopName), confirmLabel: L.delete, tone: 'danger', icon: Trash2 });
      if (ok) {
        await remove(sop);
      }
    },
    [confirm, remove, L],
  );

  const scopeItems: readonly SegmentedItem<LibraryScope>[] = [
    { value: 'mine', label: L.scopeMine, icon: FileText },
    { value: 'everyone', label: L.scopeEveryone, icon: Users },
  ];

  const body = list.isLoading && list.rows.length === 0 ? (
    <SkeletonCards />
  ) : list.rows.length === 0 ? (
    <div className="library__empty">
      <IconBadge icon={FileText} tone="neutral" size="lg" />
      <span>{list.hasSearch ? L.noMatches : scope === 'everyone' ? L.emptyShared : L.empty}</span>
      {!list.hasSearch && scope === 'mine' && (
        <Button icon={FilePlus2} onClick={() => void navigate(ROUTES.generate)}>
          {L.newSop}
        </Button>
      )}
    </div>
  ) : (
    <CardGrid busy={list.isLoading}>
      {list.rows.map((sop) => (
        <ItemCard
          key={sop.id}
          icon={<IconBadge icon={FileText} />}
          actions={
            <>
              <DropdownMenu
                align="end"
                trigger={({ buttonProps }) => (
                  <IconButton icon={Download} label={L.downloadSop(sop.sopName)} showTooltip size="sm" loading={downloadingId === sop.id} {...buttonProps} />
                )}
                items={[
                  { label: L.downloadPdf, description: L.downloadPdfHint, icon: FileDown, onSelect: () => void download(sop, 'pdf') },
                  { label: L.downloadDocx, description: L.downloadDocxHint, icon: FileText, onSelect: () => void download(sop, 'docx') },
                ]}
              />
              {sop.mine && (
                <IconButton
                  icon={Trash2}
                  label={L.deleteSop(sop.sopName)}
                  variant="danger"
                  showTooltip
                  size="sm"
                  loading={deletingId === sop.id}
                  onClick={() => void handleDelete(sop)}
                />
              )}
            </>
          }
          title={
            <button type="button" className="sop-card__name" aria-label={L.openSop(sop.sopName)} onClick={() => open(sop)}>
              <TruncatedText text={sop.sopName} lines={2} />
            </button>
          }
          description={sop.task ? <TruncatedText text={sop.task} placement="bottom" /> : undefined}
          onOpen={() => open(sop)}
          footerStart={
            <>
              <Tooltip text={L.numberTip} interactive={false} compact>
                <span className="sop-card__number">{L.number(sop.sopNumber)}</span>
              </Tooltip>
              {sop.clientName && (
                <>
                  <span className="sop-card__sep" aria-hidden="true">·</span>
                  <Fact icon={Building2} tip={L.client(sop.clientName)}>
                    {sop.clientName}
                  </Fact>
                </>
              )}
            </>
          }
          footerEnd={
            <>
              <Fact
                icon={sop.visibility === 'PUBLIC' ? Globe : Lock}
                tip={sop.mine ? TEXT.visibility.explain(sop.visibility, isAdmin) : TEXT.visibility.viewOnlyTip(sop.ownerEmail)}
              >
                {sop.visibility === 'PUBLIC' ? TEXT.visibility.public : TEXT.visibility.private}
              </Fact>
              {showOwner && (
                <Tooltip text={L.owner(sop.ownerEmail)} interactive={false} compact>
                  <span className="sop-card__owner">
                    <Avatar name={sop.ownerEmail} size={20} tone="soft" />
                    <span className="sr-only">{L.owner(sop.ownerEmail)}</span>
                  </span>
                </Tooltip>
              )}
              <Fact icon={Clock} tip={L.editedTip(formatDateTime(sop.updatedAt))}>
                {formatRelative(sop.updatedAt)}
              </Fact>
            </>
          }
        />
      ))}
    </CardGrid>
  );

  return (
    <Page
      bodyScroll={false}
      header={
        <TitleBar
          title={L.title}
          subtitle={L.subtitle}
          actions={
            <Button icon={FilePlus2} onClick={() => void navigate(ROUTES.generate)}>
              {L.newSop}
            </Button>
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
            <SegmentedControl items={scopeItems} value={scope} onChange={list.setScope} ariaLabel={L.scopeLabel} idPrefix={SCOPE_ID} />
            <span className="library__count" aria-live="polite">
              <Chip tone="neutral">{L.count(list.total)}</Chip>
            </span>
          </>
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
        <div id={`${SCOPE_ID}-panel-${scope}`} role="tabpanel">
          {body}
        </div>
      </ListBoard>
    </Page>
  );
}

/** One fact in a card footer: icon + short value; the tooltip says what it is. */
function Fact({ icon: Icon, tip, children }: { icon: LucideIcon; tip: string; children: string }) {
  return (
    <Tooltip text={tip} interactive={false} compact>
      <span className="sop-card__fact">
        <Icon size={13} aria-hidden="true" />
        <span className="sr-only">{tip}: </span>
        <span>{children}</span>
      </span>
    </Tooltip>
  );
}
