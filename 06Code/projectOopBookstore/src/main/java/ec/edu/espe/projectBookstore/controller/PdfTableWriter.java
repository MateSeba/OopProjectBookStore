package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.controller.CustomerReportService.Report;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public final class PdfTableWriter {

    private static final float PAGE_W = 842f;
    private static final float PAGE_H = 595f;
    private static final float MARGIN = 36f;
    private static final float ROW_H = 16f;
    private static final float FONT = 9f;
    private static final float TITLE_FONT = 16f;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private PdfTableWriter() { }

    public static void write(Report report, Path file) throws IOException {
        float usable = PAGE_W - 2 * MARGIN;
        float[] widths = columnWidths(report, usable);

        float tableTop = PAGE_H - MARGIN - 44f;
        int rowsPerPage = Math.max(1, (int) ((tableTop - MARGIN - 20f) / ROW_H) - 1);
        int total = report.rows().size();
        int pageCount = Math.max(1, (total + rowsPerPage - 1) / rowsPerPage);

        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        List<byte[]> contents = new ArrayList<>();
        for (int p = 0; p < pageCount; p++) {
            StringBuilder sb = new StringBuilder();
            text(sb, "F2", TITLE_FONT, MARGIN, PAGE_H - MARGIN - 14f, report.title());
            text(sb, "F1", FONT, MARGIN, PAGE_H - MARGIN - 30f, "Generado: " + date + "   |   Total de filas: " + total);

            float y = tableTop;
            drawRow(sb, report.columns(), widths, y, true);
            y -= ROW_H;
            int from = p * rowsPerPage;
            int to = Math.min(total, from + rowsPerPage);
            for (int r = from; r < to; r++) {
                drawRow(sb, report.rows().get(r), widths, y, false);
                y -= ROW_H;
            }
            text(sb, "F1", 8f, PAGE_W - MARGIN - 70f, MARGIN - 16f, "Página " + (p + 1) + " de " + pageCount);
            contents.add(sb.toString().getBytes(WIN_ANSI));
        }
        Files.write(file, assemble(contents));
    }

    private static void drawRow(StringBuilder sb, Object[] values, float[] widths, float yTop, boolean header) {
        float yBottom = yTop - ROW_H;
        if (header) {
            sb.append("0.85 g ").append(f(MARGIN)).append(' ').append(f(yBottom)).append(' ')
                    .append(f(sum(widths))).append(' ').append(f(ROW_H)).append(" re f 0 g\n");
        }
        sb.append("0.6 G 0.5 w ").append(f(MARGIN)).append(' ').append(f(yBottom)).append(" m ")
                .append(f(MARGIN + sum(widths))).append(' ').append(f(yBottom)).append(" l S\n");
        float x = MARGIN;
        for (int c = 0; c < widths.length; c++) {
            String value = c < values.length && values[c] != null ? String.valueOf(values[c]) : "";
            text(sb, header ? "F2" : "F1", FONT, x + 4f, yBottom + 5f, fit(value, widths[c] - 8f));
            x += widths[c];
        }
    }

    private static void text(StringBuilder sb, String font, float size, float x, float y, String value) {
        sb.append("BT /").append(font).append(' ').append(f(size)).append(" Tf ")
                .append(f(x)).append(' ').append(f(y)).append(" Td (")
                .append(escape(value)).append(") Tj ET\n");
    }

    /** Cuts the text (adding "...") so it fits in the given width. */
    private static String fit(String value, float width) {
        int max = Math.max(1, (int) (width / (FONT * 0.55f)));
        if (value.length() <= max) {
            return value;
        }
        return max <= 3 ? value.substring(0, max) : value.substring(0, max - 3) + "...";
    }

    private static String escape(String value) {
        StringBuilder sb = new StringBuilder();
        for (char ch : value.toCharArray()) {
            if (ch == '\\' || ch == '(' || ch == ')') {
                sb.append('\\').append(ch);
            } else if (ch < 32) {
                sb.append(' ');
            } else if (WIN_ANSI.newEncoder().canEncode(ch)) {
                sb.append(ch);
            } else {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    private static float[] columnWidths(Report report, float usable) {
        int cols = report.columns().length;
        float[] weights = new float[cols];
        float total = 0;
        for (int c = 0; c < cols; c++) {
            int longest = report.columns()[c].length();
            for (Object[] row : report.rows()) {
                if (c < row.length && row[c] != null) {
                    longest = Math.max(longest, String.valueOf(row[c]).length());
                }
            }
            weights[c] = Math.min(45, Math.max(6, longest));
            total += weights[c];
        }
        float[] widths = new float[cols];
        for (int c = 0; c < cols; c++) {
            widths[c] = usable * weights[c] / total;
        }
        return widths;
    }

    private static byte[] assemble(List<byte[]> contents) throws IOException {
        int pages = contents.size();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0); // object 0 (free)

        raw(out, "%PDF-1.4\n");

        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < pages; p++) {
            kids.append(5 + 2 * p).append(" 0 R ");
        }
        object(out, offsets, "<< /Type /Catalog /Pages 2 0 R >>");
        object(out, offsets, "<< /Type /Pages /Kids [" + kids + "] /Count " + pages + " >>");
        object(out, offsets, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        object(out, offsets, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        for (int p = 0; p < pages; p++) {
            object(out, offsets, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) PAGE_W + " " + (int) PAGE_H
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + (6 + 2 * p) + " 0 R >>");
            byte[] data = contents.get(p);
            offsets.add(out.size());
            raw(out, (offsets.size() - 1) + " 0 obj\n<< /Length " + data.length + " >>\nstream\n");
            out.write(data);
            raw(out, "\nendstream\nendobj\n");
        }

        int xref = out.size();
        raw(out, "xref\n0 " + offsets.size() + "\n0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            raw(out, String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }
        raw(out, "trailer\n<< /Size " + offsets.size() + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void object(ByteArrayOutputStream out, List<Integer> offsets, String body) throws IOException {
        offsets.add(out.size());
        raw(out, (offsets.size() - 1) + " 0 obj\n" + body + "\nendobj\n");
    }

    private static void raw(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static float sum(float[] values) {
        float s = 0;
        for (float v : values) {
            s += v;
        }
        return s;
    }

    private static String f(float value) {
        return String.format(Locale.US, "%.2f", value);
    }
}
