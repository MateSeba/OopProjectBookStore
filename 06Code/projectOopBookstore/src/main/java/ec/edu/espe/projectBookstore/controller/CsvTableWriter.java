package ec.edu.espe.projectBookstore.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public final class CsvTableWriter {

    private CsvTableWriter() { }

    public static void write(Report report, Path file) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(row(report.columns())).append("\r\n");
        for (Object[] values : report.rows()) {
            sb.append(row(values)).append("\r\n");
        }
        Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String row(Object[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String text = values[i] == null ? "" : String.valueOf(values[i]);
            sb.append('"').append(text.replace("\"", "\"\"")).append('"');
        }
        return sb.toString();
    }
}
