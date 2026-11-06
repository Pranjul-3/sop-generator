package com.sopgenerator.export;

/** Converts a DOCX file to PDF. */
public interface PdfConverter {

    byte[] toPdf(byte[] docx);
}
