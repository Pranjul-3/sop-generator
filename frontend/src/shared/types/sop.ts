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
  effectiveDate: string;
  classification: string;
  owner: Signatory;
  approver: Signatory;
  revisions: Revision[];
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
  effectiveDate: string;
  classification: string;
  ownerName: string;
  ownerTitle: string;
  approverName: string;
  approverTitle: string;
  author: string;
}

export interface GenerateSopRequest {
  context: string;
  metadata: SopMetadataInput;
  sourceUrls: string[];
}

export interface GenerateSopResponse {
  /** ID of the saved draft (the SOP is saved as soon as it is generated). */
  id: string;
  version: number;
  document: SopDocument;
  sources: LearnSearchHit[];
  warnings: string[];
}

export type ExportFormat = 'docx' | 'pdf';

/** Keys of SopContent whose value is a plain list of strings. */
export type StringListKey = {
  [K in keyof SopContent]: SopContent[K] extends string[] ? K : never;
}[keyof SopContent];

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
  createdAt: string;
  updatedAt: string;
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
}
