import { useState, type FormEvent } from 'react';
import { ClipboardList, FileBadge, SlidersHorizontal, Sparkles, UserCheck } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { Accordion, Button, Chip, Page, PageFooter, TextArea, TextInput, TitleBar, Tooltip, TwoColumn } from '../../../shared/ui';
import { ExamplePicker } from './ExamplePicker';
import { isBlank, missingFields } from '../../../shared/lib/validators';
import type { GenerateSopRequest, SopMetadataInput, Visibility } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';
import { createEmptyMetadataInput } from '../model/defaults';
import { ownerDateError, todayIso } from '../model/dateRules';
import { useNameCheck } from '../hooks/useNameCheck';
import { useSuggestName } from '../hooks/useSuggestName';
import { CategoryFields } from './CategoryFields';
import { ClassificationSelect } from './ClassificationSelect';
import { GenerationProgress } from './GenerationProgress';
import { SopNameField } from './SopNameField';
import { VisibilityField } from './VisibilityField';
import { HowItWorks } from './HowItWorks';

interface Props {
  /** The signed-in user is an admin (changes who a public SOP is shared with). */
  isAdmin: boolean;
  isGenerating: boolean;
  elapsedSeconds: number;
  onGenerate: (request: GenerateSopRequest) => void;
}

/**
 * The form for a new SOP. Generate stays disabled until every required field is filled, the
 * owner date is valid and the SOP name was checked and is free (the server checks all of it again).
 */
export function GeneratePage({ isAdmin, isGenerating, elapsedSeconds, onGenerate }: Props) {
  const toast = useToast();
  const { suggest, isSuggesting } = useSuggestName();
  const [context, setContext] = useState('');
  const [metadata, setMetadata] = useState<SopMetadataInput>(createEmptyMetadataInput);
  const [submitted, setSubmitted] = useState(false);
  const [visibility, setVisibility] = useState<Visibility>('PRIVATE');
  const nameCheck = useNameCheck(metadata.sopName);
  const P = TEXT.generatePage;
  const G = TEXT.generate;

  const filled = (...values: readonly string[]) => values.filter((value) => !isBlank(value)).length;
  const taskDone = !isBlank(context);
  const detailsFilled = filled(metadata.sopNumber, metadata.clientName, metadata.sopName);
  const ownerFilled = filled(metadata.ownerName, metadata.ownerTitle, metadata.ownerDate ?? '');
  const status = (done: number, total: number, required: boolean) =>
    done === total ? (
      <Chip tone="success">{P.statusComplete}</Chip>
    ) : done > 0 ? (
      <Chip tone="neutral">{P.statusFilled(done, total)}</Chip>
    ) : (
      <Chip tone={required ? 'brand' : 'neutral'}>{required ? P.statusRequired : P.statusOptional}</Chip>
    );

  const ownerDateProblem = ownerDateError(metadata.ownerDate);
  const set = (key: keyof SopMetadataInput) => (value: string) => setMetadata((m) => ({ ...m, [key]: value }));
  const missing = (value: string) => (submitted && isBlank(value) ? TEXT.ui.required : undefined);

  const missingRequired = missingFields([
    { label: P.taskTitle, value: context },
    { label: G.sopNumber, value: metadata.sopNumber },
    { label: G.clientName, value: metadata.clientName },
    { label: G.sopName, value: metadata.sopName },
  ]);
  /** Why Generate is disabled; null when the form is ready. */
  const blocker =
    missingRequired.length > 0
      ? TEXT.errors.missingFields(missingRequired)
      : ownerDateProblem
        ? ownerDateProblem
        : nameCheck.status === 'taken'
          ? TEXT.nameCheck.taken
          : !nameCheck.isAvailable
            ? TEXT.nameCheck.generateNeedsCheck
            : null;

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault();
    setSubmitted(true);
    if (blocker) {
      toast.error(blocker);
      return;
    }
    onGenerate({ context: context.trim(), metadata: { ...metadata, sopName: metadata.sopName.trim() }, sourceUrls: [], visibility });
  };

  const generateButton = (
    <Button type="submit" icon={Sparkles} loading={isGenerating} loadingText={G.generating} disabled={blocker !== null}>
      {G.submit}
    </Button>
  );

  return (
    <Page
      onSubmit={handleSubmit}
      header={<TitleBar title={P.title} subtitle={P.subtitle} />}
      footer={
        <PageFooter>
          {blocker && !isGenerating ? (
            <Tooltip text={blocker} interactive={false}>
              {generateButton}
            </Tooltip>
          ) : (
            generateButton
          )}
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
              label={G.contextLabel}
              labelPosition="hidden"
              size="lg"
              rows={4}
              value={context}
              maxLength={APP_CONFIG.contextMaxLength}
              showCount
              required
              error={missing(context)}
              placeholder={G.contextPlaceholder}
              disabled={isGenerating}
              onChange={setContext}
            />
            <ExamplePicker disabled={isGenerating} onPick={setContext} />
          </Accordion>

          <Accordion
            title={P.detailsTitle}
            icon={FileBadge}
            description={P.detailsDescription}
            complete={detailsFilled === 3 && nameCheck.isAvailable}
            aside={status(detailsFilled, 3, true)}
            defaultOpen
          >
            <div className="grid">
              <TextInput label={G.sopNumber} allow="digits" maxLength={10} value={metadata.sopNumber} onChange={set('sopNumber')} error={missing(metadata.sopNumber)} required />
              <TextInput label={G.clientName} allow="text" value={metadata.clientName} onChange={set('clientName')} error={missing(metadata.clientName)} required />
              <SopNameField
                label={G.sopName}
                value={metadata.sopName}
                onChange={set('sopName')}
                status={nameCheck.status}
                onCheck={() => void nameCheck.check()}
                error={missing(metadata.sopName)}
                actions={[
                  {
                    key: 'suggest',
                    icon: Sparkles,
                    label: G.suggestName,
                    loading: isSuggesting,
                    onClick: () => {
                      void suggest(context).then((name) => name && set('sopName')(name));
                    },
                  },
                ]}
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
              <TextInput label={G.ownerName} allow="personName" value={metadata.ownerName} onChange={set('ownerName')} />
              <TextInput label={G.ownerTitle} allow="text" value={metadata.ownerTitle} onChange={set('ownerTitle')} />
              <TextInput
                label={G.ownerDate}
                type="date"
                value={metadata.ownerDate ?? ''}
                min={todayIso()}
                hint={TEXT.dates.ownerEmptyHint}
                error={ownerDateProblem}
                onChange={(value) => setMetadata((m) => ({ ...m, ownerDate: value || null }))}
              />
            </div>
            <p className="muted">{P.approvalNote}</p>
          </Accordion>

          <Accordion title={P.settingsTitle} icon={SlidersHorizontal} description={P.settingsDescription} aside={<Chip tone="neutral">{P.statusOptional}</Chip>}>
            <div className="grid">
              <TextInput label={G.issue} allow="version" value={metadata.issue} onChange={set('issue')} />
              <TextInput label={G.author} tooltip={G.authorTooltip} allow="personName" value={metadata.author} onChange={set('author')} />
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
