import { useCallback, useState } from 'react';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { TEXT } from '../../../shared/config/constants';
import { saveBlob } from '../../../shared/lib/download';
import { errorMessage } from '../../../shared/lib/errors';
import type { ExportFormat } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';

/** Downloads a saved SOP in the company template (approved SOPs only; the server refuses others). */
export function useSopExport() {
  const toast = useToast();
  const [exporting, setExporting] = useState<{ id: string; format: ExportFormat } | null>(null);

  const exportAs = useCallback(
    async (id: string, format: ExportFormat) => {
      setExporting({ id, format });
      try {
        const file = await savedSopApi.download(id, format);
        saveBlob(file.blob, file.fileName);
        toast.success(TEXT.toast.exported(file.fileName));
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setExporting(null);
      }
    },
    [toast],
  );

  return { exporting, exportAs };
}
