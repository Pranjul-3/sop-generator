import { useCallback, useState } from 'react';
import { sopApi } from '../../../shared/api/sopApi';
import { TEXT } from '../../../shared/config/constants';
import { saveBlob } from '../../../shared/lib/download';
import { errorMessage } from '../../../shared/lib/errors';
import type { ExportFormat, SopDocument } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';

export function useSopExport() {
  const toast = useToast();
  const [exporting, setExporting] = useState<ExportFormat | null>(null);

  const exportAs = useCallback(
    async (document: SopDocument, format: ExportFormat) => {
      setExporting(format);
      try {
        const file = await sopApi.export(document, format);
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
