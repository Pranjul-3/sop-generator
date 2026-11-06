import { useState, type FormEvent } from 'react';
import { ClipboardList, FileBadge, SlidersHorizontal, Sparkles, UserCheck } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { Accordion, Button, Chip, Page, PageFooter, TextArea, TextInput, TitleBar, TwoColumn } from '../../../shared/ui';
import { ExamplePicker } from './ExamplePicker';
import { isBlank, missingFields } from '../../../shared/lib/validators';
import type { GenerateSopRequest, SopMetadataInput } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';
import { createEmptyMetadataInput } from '../model/defaults';
import { useSuggestName } from '../hooks/useSuggestName';
import { GenerationProgress } from './GenerationProgress';
import { HowItWorks } from './HowItWorks';

interface Props {
  isGenerating: boolean;
  elapsedSeconds: number;
  onGenerate: (request: GenerateSopRequest) => void;
}

export function GeneratePage({ isGenerating, elapsedSeconds, onGenerate }: Props) {
  const toast = useToast();
  const { suggest, isSuggesting } = useSuggestName();
  const [context, setContext] = useState('');
  const [metadata, setMetadata] = useState<SopMetadataInput>(createEmptyMetadataInput);
  const [submitted, setSubmitted] = useState(false);
  const P = TEXT.generatePage;

  const filled = (...values: readonly string[]) => values.filter((value) => !isBlank(value)).length;
  const taskDone = !isBlank(context);
  const detailsFilled = filled(metadata.sopNumber, metadata.clientName, metadata.sopName);
  const ownershipFilled = filled(metadata.ownerName, metadata.ownerTitle, metadata.approverName, metadata.approverTitle, metadata.author);
  const status = (done: number, total: number, required: boolean) =>
    done === total ? (
      <Chip tone="success">{P.statusComplete}</Chip>
    ) : done > 0 ? (
      <Chip tone="neutral">{P.statusFilled(done, total)}</Chip>
    ) : (
      <Chip tone={required ? 'brand' : 'neutral'}>{required ? P.statusRequired : P.statusOptional}</Chip>
    );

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
    onGenerate({ context: context.trim(), metadata, sourceUrls: [] });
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
          </Accordion>

          <Accordion
            title={P.ownershipTitle}
            icon={UserCheck}
            description={P.ownershipDescription}
            complete={ownershipFilled === 5}
            aside={status(ownershipFilled, 5, false)}
          >
            <div className="grid">
              <TextInput label={TEXT.generate.ownerName} allow="personName" value={metadata.ownerName} onChange={set('ownerName')} />
              <TextInput label={TEXT.generate.ownerTitle} allow="text" value={metadata.ownerTitle} onChange={set('ownerTitle')} />
              <TextInput label={TEXT.generate.approverName} allow="personName" value={metadata.approverName} onChange={set('approverName')} />
              <TextInput label={TEXT.generate.approverTitle} allow="text" value={metadata.approverTitle} onChange={set('approverTitle')} />
              <TextInput label={TEXT.generate.author} allow="personName" value={metadata.author} onChange={set('author')} />
            </div>
          </Accordion>

          <Accordion title={P.settingsTitle} icon={SlidersHorizontal} description={P.settingsDescription} aside={<Chip tone="neutral">{P.statusOptional}</Chip>}>
            <div className="grid">
              <TextInput label={TEXT.generate.issue} allow="version" value={metadata.issue} onChange={set('issue')} />
              <TextInput label={TEXT.generate.effectiveDate} type="date" value={metadata.effectiveDate} onChange={set('effectiveDate')} />
              <TextInput label={TEXT.generate.classification} allow="text" value={metadata.classification} onChange={set('classification')} />
            </div>
          </Accordion>
        </fieldset>
      </TwoColumn>
    </Page>
  );
}
