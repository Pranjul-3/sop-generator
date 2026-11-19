/** Mirrors the backend's SopDocument contract (see the Swagger /v3/api-docs schema). */

export interface Signatory {
  name: string;
  title: string;
  date: string | null;
}

export interface Revision {
  version: string;
  date: string | null;
  description: string;
  author: string;
}

export interface SopMetadata {
  sopName: string;
  sopNumber: string;
  clientName: string;
  issue: string;
  /** Empty (null) until approved; then the approval date. */
  effectiveDate: string | null;
  classification: string;
  owner: Signatory;
  /** Filled in by the server when the approver approves (name, designation, date). */
  approver: Signatory;
  revisions: Revision[];
  /** Optional; empty when not set. */
  category: string;
  /** Optional; only set together with a category. */
  subcategory: string;
}

export interface Definition {
  term: string;
  definition: string;
}

export interface Responsibility {
  role: string;
  tasks: string[];
}

export interface ProcedureStep {
  text: string;
  substeps: string[];
  caution: string | null;
}

export interface ProcedureSection {
  title: string;
  steps: ProcedureStep[];
}

export interface Metric {
  kpi: string;
  frequency: string;
}

export interface Reference {
  title: string;
  url: string;
}

export interface SopContent {
  purpose: string[];
  scope: { appliesTo: string[]; doesNotApplyTo: string[] };
  definitions: Definition[];
  responsibilities: Responsibility[];
  healthSafety: string[];
  equipment: string[];
  training: string[];
  access: string[];
  timeframe: string[];
  procedure: ProcedureSection[];
  qualityControl: string[];
  deviations: string[];
  metrics: Metric[];
  forms: string[];
  references: Reference[];
}

export interface SopDocument {
  metadata: SopMetadata;
  content: SopContent;
}

export interface LearnSearchHit {
  title: string;
  url: string;
  excerpt: string;
}

export interface SopMetadataInput {
  sopName: string;
  sopNumber: string;
  clientName: string;
  issue: string;
  classification: string;
  ownerName: string;
  ownerTitle: string;
  author: string;
  /** yyyy-mm-dd, or null for today. Approval details are set when the SOP is approved. */
  ownerDate: string | null;
  category: string;
  /** Only sent when category is set. */
  subcategory: string;
}

/**
 * Who else sees an APPROVED SOP (drafts and SOPs under review are only seen by the owner and the approver).
 * PRIVATE: nobody else. PUBLIC: everyone for an author's SOP, admins for an admin's.
 */
export type Visibility = 'PUBLIC' | 'PRIVATE';

export interface GenerateSopRequest {
  context: string;
  metadata: SopMetadataInput;
  visibility: Visibility;
  sourceUrls: string[];
}

export interface GenerateSopResponse {
  /** ID of the saved draft (the SOP is saved as soon as it is generated). */
  id: string;
  version: number;
  document: SopDocument;
  sources: LearnSearchHit[];
  warnings: string[];
  visibility: Visibility;
}

export type ExportFormat = 'docx' | 'pdf';

/** Keys of SopContent whose value is a plain list of strings. */
export type StringListKey = {
  [K in keyof SopContent]: SopContent[K] extends string[] ? K : never;
}[keyof SopContent];

/** DRAFT -> SUBMITTED -> APPROVED, or SUBMITTED -> REJECTED -> (edited) -> SUBMITTED. */
export type SopStatus = 'DRAFT' | 'SUBMITTED' | 'REJECTED' | 'APPROVED';

/** The approver's latest decision: approval note (may be empty) or rejection reason. */
export interface SopReview {
  note: string;
  reviewedBy: string;
  reviewedAt: string;
}

/** What the current user may do with an SOP (decided by the server). */
export interface SopPermissions {
  edit: boolean;
  submit: boolean;
  /** Approve or reject (the approver, while submitted). */
  review: boolean;
  /** Only once approved. */
  download: boolean;
  cloneSop: boolean;
  /** Delete and change visibility (the owner). */
  manage: boolean;
  /** Review comments are between the owner and the approver. */
  seeComments: boolean;
  /** Comment on a line (the approver, while submitted). */
  startThread: boolean;
  /** Reply in a thread (owner or approver, while submitted or rejected). */
  reply: boolean;
}

/** One review comment. */
export interface SopComment {
  id: string;
  authorName: string;
  /** Written by the SOP's owner (otherwise by the approver). */
  fromOwner: boolean;
  body: string;
  createdAt: string;
}

/** A review comment thread on one line, oldest comment first. */
export interface CommentThread {
  id: string;
  /** The line: a section key, optionally with item indexes, e.g. "procedure:0:2" (see model/sopLines). */
  anchor: string;
  /** The line's text when the thread was started. */
  quote: string;
  resolved: boolean;
  /** The owner has not replied to the newest comment yet. */
  awaitingOwner: boolean;
  createdAt: string;
  comments: SopComment[];
}

/** AI summary of an SOP's whole review discussion (all threads). */
export interface CommentsSummary {
  /** The stored summary, or null. */
  summary: string | null;
  /** It covers every comment (false after new comments). */
  current: boolean;
  /** Comments on the SOP now (all threads). */
  commentCount: number;
  /** More comments than the server's review.summary-after-comments. */
  offered: boolean;
}

/** A saved SOP, as opened on the review page. */
export interface SavedSop {
  id: string;
  /** Send back when saving; a newer saved version is rejected (409). */
  version: number;
  task: string;
  document: SopDocument;
  sources: LearnSearchHit[];
  warnings: string[];
  ownerEmail: string;
  visibility: Visibility;
  /** The current user owns it. */
  mine: boolean;
  status: SopStatus;
  /** Null before the first review. */
  review: SopReview | null;
  submittedAt: string | null;
  permissions: SopPermissions;
  /** Open threads still waiting for the owner's reply (submit again only at 0). */
  unansweredComments: number;
  createdAt: string;
  updatedAt: string;
}

/** Review comment threads on an SOP: all, still open, and open ones waiting for the owner's reply. */
export interface CommentCounts {
  total: number;
  open: number;
  awaitingOwner: number;
}

/** One row of the saved SOP list. */
export interface SavedSopSummary {
  id: string;
  sopNumber: string;
  sopName: string;
  clientName: string;
  /** The task description, shortened (shown when hovering the name). */
  task: string;
  ownerEmail: string;
  visibility: Visibility;
  status: SopStatus;
  mine: boolean;
  /** The approver's latest decision, or null. */
  review: SopReview | null;
  submittedAt: string | null;
  /** Null when the user does not see comments (only the owner and the approver do). */
  comments: CommentCounts | null;
  permissions: SopPermissions;
  createdAt: string;
  updatedAt: string;
}

export interface SavedSopPage {
  items: SavedSopSummary[];
  total: number;
  /** Zero-based. */
  page: number;
  size: number;
}

export interface SavedVersion {
  version: number;
  updatedAt: string;
  /** May be submitted now (a rejected SOP only once it was changed). */
  canSubmit: boolean;
}

/** Approval settings from the server (GET /api/v1/settings/review). */
export interface ReviewSettings {
  rejectionReasonMinChars: number;
  rejectionReasonMaxChars: number;
  approvalNoteMaxChars: number;
  commentMaxChars: number;
  summaryAfterComments: number;
}
