import { useState, type FormEvent } from 'react';
import { BadgeCheck, ClipboardList, FileBadge, SlidersHorizontal, Sparkles, UserCheck } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { Accordion, Button, Chip, Page, PageFooter, TextArea, TextInput, TitleBar, TwoColumn } from '../../../shared/ui';
import { ExamplePicker } from './ExamplePicker';
import { isBlank, missingFields } from '../../../shared/lib/validators';
import type { GenerateSopRequest, SopMetadataInput, Visibility } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';
import { createEmptyMetadataInput } from '../model/defaults';
import { dateErrors, dateLimits, effectiveLocked } from '../model/dateRules';
import { useSuggestName } from '../hooks/useSuggestName';
import { CategoryFields } from './CategoryFields';
import { ClassificationSelect } from './ClassificationSelect';
import { GenerationProgress } from './GenerationProgress';
import { VisibilityField } from './VisibilityField';
import { HowItWorks } from './HowItWorks';

interface Props {
  /** The signed-in user is an admin (changes who a public SOP is shared with). */
  isAdmin: boolean;
  isGenerating: boolean;
  elapsedSeconds: number;
  onGenerate: (request: GenerateSopRequest) => void;
}

export function GeneratePage({ isAdmin, isGenerating, elapsedSeconds, onGenerate }: Props) {
  const toast = useToast();
  const { suggest, isSuggesting } = useSuggestName();
  const [context, setContext] = useState('');
  const [metadata, setMetadata] = useState<SopMetadataInput>(createEmptyMetadataInput);
  const [submitted, setSubmitted] = useState(false);
  const [visibility, setVisibility] = useState<Visibility>('PRIVATE');
  const P = TEXT.generatePage;

  const filled = (...values: readonly string[]) => values.filter((value) => !isBlank(value)).length;
  const taskDone = !isBlank(context);
  const detailsFilled = filled(metadata.sopNumber, metadata.clientName, metadata.sopName);
  const ownerFilled = filled(metadata.ownerName, metadata.ownerTitle, metadata.ownerDate ?? '');
  const approverFilled = filled(metadata.approverName, metadata.approverTitle, metadata.approverDate ?? '');
  /** Empty date box = no date (null), so the backend never gets an empty string. */
  const setDate = (key: 'ownerDate' | 'approverDate' | 'effectiveDate') => (value: string) =>
    setMetadata((m) => ({
      ...m,
      [key]: value || null,
      // No approval date = not effective either.
      ...(key === 'approverDate' && !value ? { effectiveDate: null } : {}),
    }));
  const status = (done: number, total: number, required: boolean) =>
    done === total ? (
      <Chip tone="success">{P.statusComplete}</Chip>
    ) : done > 0 ? (
      <Chip tone="neutral">{P.statusFilled(done, total)}</Chip>
    ) : (
      <Chip tone={required ? 'brand' : 'neutral'}>{required ? P.statusRequired : P.statusOptional}</Chip>
    );

  const dates = { owner: metadata.ownerDate, approval: metadata.approverDate, effective: metadata.effectiveDate };
  const limits = dateLimits(dates);
  // Order problems show at once; "past date" can only come from typing, so it shows after submit too.
  const dateProblems = dateErrors(dates);

  const set = (key: keyof SopMetadataInput) => (value: string) => setMetadata((m) => ({ ...m, [key]: value }));
  const missing = (value: string) => (submitted && isBlank(value) ? TEXT.ui.required : undefined);

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();
    setSubmitted(true);
    const missing = missingFields([
      { label: P.taskTitle, value: context },
      { label: TEXT.generate.sopNumber, value: metadata.sopNumber },
      { label: TEXT.generate.clientName, value: metadata.clientName },
      { label: TEXT.generate.sopName, value: metadata.sopName },
    ]);
    if (missing.length > 0) {
      toast.error(TEXT.errors.missingFields(missing));
      return;
    }
    if (Object.keys(dateProblems).length > 0) {
      toast.error(TEXT.dates.fixDates);
      return;
    }
    onGenerate({ context: context.trim(), metadata, sourceUrls: [], visibility });
  };

  return (
    <Page
      onSubmit={handleSubmit}
      header={<TitleBar title={P.title} subtitle={P.subtitle} />}
      footer={
        <PageFooter>
          <Button type="submit" icon={Sparkles} loading={isGenerating} loadingText={TEXT.generate.generating}>
            {TEXT.generate.submit}
          </Button>
        </PageFooter>
      }
    >
      <TwoColumn side={isGenerating ? <GenerationProgress elapsedSeconds={elapsedSeconds} /> : <HowItWorks />}>
        {/* While generating, every field, picker and section toggle is locked. */}
        <fieldset className="form-lock stack" disabled={isGenerating} aria-busy={isGenerating}>
          <Accordion
            title={P.taskTitle}
            icon={ClipboardList}
            description={P.taskDescription}
            complete={taskDone}
            aside={status(taskDone ? 1 : 0, 1, true)}
            defaultOpen
            highlight
          >
            <TextArea
              label={TEXT.generate.contextLabel}
              labelPosition="hidden"
              size="lg"
              rows={4}
              value={context}
              maxLength={APP_CONFIG.contextMaxLength}
              showCount
              required
              error={missing(context)}
              placeholder={TEXT.generate.contextPlaceholder}
              disabled={isGenerating}
              onChange={setContext}
            />
            <ExamplePicker disabled={isGenerating} onPick={setContext} />
          </Accordion>

          <Accordion
            title={P.detailsTitle}
            icon={FileBadge}
            description={P.detailsDescription}
            complete={detailsFilled === 3}
            aside={status(detailsFilled, 3, true)}
            defaultOpen
          >
            <div className="grid">
              <TextInput label={TEXT.generate.sopNumber} allow="digits" maxLength={10} value={metadata.sopNumber} onChange={set('sopNumber')} error={missing(metadata.sopNumber)} required />
              <TextInput label={TEXT.generate.clientName} allow="text" value={metadata.clientName} onChange={set('clientName')} error={missing(metadata.clientName)} required />
              <TextInput
                label={TEXT.generate.sopName}
                allow="text"
                maxLength={200}
                value={metadata.sopName}
                onChange={set('sopName')}
                error={missing(metadata.sopName)}
                required
                action={{
                  icon: Sparkles,
                  label: TEXT.generate.suggestName,
                  loading: isSuggesting,
                  onClick: () => {
                    void suggest(context).then((name) => name && set('sopName')(name));
                  },
                }}
              />
            </div>
            <VisibilityField value={visibility} onChange={setVisibility} ownerIsAdmin={isAdmin} disabled={isGenerating} />
          </Accordion>

          <Accordion
            title={P.ownerTitleSection}
            icon={UserCheck}
            description={P.ownerDescription}
            complete={ownerFilled === 3}
            aside={status(ownerFilled, 3, false)}
          >
            <div className="grid">
              <TextInput label={TEXT.generate.ownerName} allow="personName" value={metadata.ownerName} onChange={set('ownerName')} />
              <TextInput label={TEXT.generate.ownerTitle} allow="text" value={metadata.ownerTitle} onChange={set('ownerTitle')} />
              <TextInput
                label={TEXT.generate.ownerDate}
                type="date"
                value={metadata.ownerDate ?? ''}
                min={limits.owner.min}
                max={limits.owner.max}
                hint={TEXT.dates.ownerEmptyHint}
                error={dateProblems.owner}
                onChange={setDate('ownerDate')}
              />
            </div>
          </Accordion>

          <Accordion
            title={P.approvalTitle}
            icon={BadgeCheck}
            description={P.approvalDescription}
            complete={approverFilled === 3}
            aside={status(approverFilled, 3, false)}
          >
            <div className="grid">
              <TextInput label={TEXT.generate.approverName} allow="personName" value={metadata.approverName} onChange={set('approverName')} />
              <TextInput label={TEXT.generate.approverTitle} allow="text" value={metadata.approverTitle} onChange={set('approverTitle')} />
              <TextInput
                label={TEXT.generate.approverDate}
                type="date"
                value={metadata.approverDate ?? ''}
                min={limits.approval.min}
                error={dateProblems.approval}
                onChange={setDate('approverDate')}
              />
            </div>
          </Accordion>

          <Accordion title={P.settingsTitle} icon={SlidersHorizontal} description={P.settingsDescription} aside={<Chip tone="neutral">{P.statusOptional}</Chip>}>
            <div className="grid">
              <TextInput label={TEXT.generate.issue} allow="version" value={metadata.issue} onChange={set('issue')} />
              <TextInput
                label={TEXT.generate.effectiveDate}
                type="date"
                value={metadata.effectiveDate ?? ''}
                min={limits.effective.min}
                disabled={effectiveLocked(dates)}
                hint={effectiveLocked(dates) ? TEXT.dates.effectiveLockedHint : TEXT.dates.effectiveEmptyHint}
                error={dateProblems.effective}
                onChange={setDate('effectiveDate')}
              />
              <TextInput label={TEXT.generate.author} tooltip={TEXT.generate.authorTooltip} allow="personName" value={metadata.author} onChange={set('author')} />
              <ClassificationSelect value={metadata.classification} onChange={set('classification')} />
              <CategoryFields
                category={metadata.category}
                subcategory={metadata.subcategory}
                onChange={({ category, subcategory }) => setMetadata((m) => ({ ...m, category, subcategory }))}
              />
            </div>
          </Accordion>
        </fieldset>
      </TwoColumn>
    </Page>
  );
}
