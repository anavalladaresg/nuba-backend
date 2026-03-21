package com.nuba.nuba_backend.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import org.springframework.stereotype.Component;

/**
 * Minimal PDF builder used to generate lightweight tabular exports without extra runtime dependencies.
 */
@Component
public class SimplePdfReportBuilder {

    private static final int LINES_PER_PAGE = 42;

    /**
     * Builds a simple multi-page PDF document from already prepared text lines.
     */
    public byte[] buildDocument(List<String> lines) {
        List<List<String>> pages = paginate(lines);
        StringBuilder pdf = new StringBuilder();
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        pdf.append("%PDF-1.4\n");

        appendObject(pdf, offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");

        StringJoiner kidsJoiner = new StringJoiner(" ");
        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            kidsJoiner.add((4 + (pageIndex * 2)) + " 0 R");
        }
        appendObject(pdf, offsets, 2, "<< /Type /Pages /Count " + pages.size() + " /Kids [" + kidsJoiner + "] >>");
        appendObject(pdf, offsets, 3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");

        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            int pageObjectNumber = 4 + (pageIndex * 2);
            int contentObjectNumber = 5 + (pageIndex * 2);

            appendObject(
                    pdf,
                    offsets,
                    pageObjectNumber,
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                            + "/Resources << /Font << /F1 3 0 R >> >> "
                            + "/Contents " + contentObjectNumber + " 0 R >>"
            );

            String contentStream = buildContentStream(pages.get(pageIndex));
            appendStreamObject(pdf, offsets, contentObjectNumber, contentStream);
        }

        int xrefStart = pdf.length();
        pdf.append("xref\n");
        pdf.append("0 ").append(offsets.size()).append('\n');
        pdf.append("0000000000 65535 f \n");
        for (int index = 1; index < offsets.size(); index++) {
            pdf.append(String.format("%010d 00000 n %n", offsets.get(index)));
        }
        pdf.append("trailer\n");
        pdf.append("<< /Size ").append(offsets.size()).append(" /Root 1 0 R >>\n");
        pdf.append("startxref\n");
        pdf.append(xrefStart).append('\n');
        pdf.append("%%EOF");

        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }

    private List<List<String>> paginate(List<String> lines) {
        List<List<String>> pages = new ArrayList<>();
        List<String> currentPage = new ArrayList<>();

        for (String line : lines) {
            if (currentPage.size() == LINES_PER_PAGE) {
                pages.add(currentPage);
                currentPage = new ArrayList<>();
            }
            currentPage.add(line);
        }

        if (currentPage.isEmpty()) {
            currentPage.add(" ");
        }
        pages.add(currentPage);
        return pages;
    }

    private void appendObject(StringBuilder pdf, List<Integer> offsets, int objectNumber, String body) {
        offsets.add(pdf.length());
        pdf.append(objectNumber).append(" 0 obj\n");
        pdf.append(body).append("\nendobj\n");
    }

    private void appendStreamObject(StringBuilder pdf, List<Integer> offsets, int objectNumber, String streamBody) {
        byte[] bytes = streamBody.getBytes(StandardCharsets.US_ASCII);
        offsets.add(pdf.length());
        pdf.append(objectNumber).append(" 0 obj\n");
        pdf.append("<< /Length ").append(bytes.length).append(" >>\n");
        pdf.append("stream\n");
        pdf.append(streamBody);
        pdf.append("\nendstream\nendobj\n");
    }

    private String buildContentStream(List<String> lines) {
        StringBuilder content = new StringBuilder();
        content.append("BT\n");
        content.append("/F1 11 Tf\n");
        content.append("50 790 Td\n");

        boolean firstLine = true;
        for (String line : lines) {
            if (!firstLine) {
                content.append("0 -16 Td\n");
            }
            content.append("(").append(escape(line)).append(") Tj\n");
            firstLine = false;
        }

        content.append("ET");
        return content.toString();
    }

    private String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }
}
