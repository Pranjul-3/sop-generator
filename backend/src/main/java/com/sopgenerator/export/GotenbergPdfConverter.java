package com.sopgenerator.export;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.ExportProperties;
import com.sopgenerator.config.HttpClientFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Converts DOCX to PDF with Gotenberg (LibreOffice in Docker), so the PDF matches the DOCX
 * exactly. Gotenberg also refreshes the table of contents.
 */
@Component
public class GotenbergPdfConverter implements PdfConverter {

    private static final Logger log = LoggerFactory.getLogger(GotenbergPdfConverter.class);

    private static final String CONVERT_PATH = "/forms/libreoffice/convert";
    private static final String UPLOAD_NAME = "sop.docx";

    private final RestClient restClient;

    public GotenbergPdfConverter(ExportProperties properties, RestClient.Builder builder) {
        this.restClient = HttpClientFactory.create(builder, properties.gotenbergUrl(), properties.timeout());
    }

    @Override
    public byte[] toPdf(byte[] docx) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("files", new ByteArrayResource(docx) {
            @Override
            public String getFilename() {
                return UPLOAD_NAME;
            }
        });
        form.add("updateIndexes", "true");
        long started = System.nanoTime();
        try {
            byte[] pdf = restClient.post()
                    .uri(CONVERT_PATH)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(byte[].class);
            log.info("PDF converted: {} KB DOCX -> {} KB PDF in {} ms", docx.length / 1024,
                    pdf == null ? 0 : pdf.length / 1024, (System.nanoTime() - started) / 1_000_000);
            return pdf;
        } catch (ResourceAccessException ex) {
            throw new AppException(ErrorCode.PDF_CONVERTER_UNAVAILABLE, "Gotenberg not reachable: " + ex.getMessage(), ex);
        } catch (RestClientException ex) {
            throw new AppException(ErrorCode.EXPORT_FAILED, "Gotenberg conversion failed: " + ex.getMessage(), ex);
        }
    }
}
