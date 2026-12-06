package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.Address;
import ec.edu.espe.projectBookstore.model.Customer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class CustomerReportService {

    /** A report is a table: column names + rows. */
    public record Report(String title, String[] columns, List<Object[]> rows) { }

    public static final String SUMMARY = "Resumen general";
    public static final String BY_SECTOR = "Clientes por sector";
    public static final String BY_AGE = "Clientes por rango de edad";
    public static final String INCOMPLETE = "Datos incompletos";
    public static final String FULL_LIST = "Listado completo";

    public static final String[] REPORT_NAMES = {SUMMARY, BY_SECTOR, BY_AGE, INCOMPLETE, FULL_LIST};

    private static final String[] AGE_RANGES = {"18 - 25", "26 - 35", "36 - 50", "51 - 65", "66 o más"};

    private final CustomerService customerService = new CustomerService();

    /** Loads the customers from the database and builds the chosen report. */
    public Report generate(String reportName) {
        return build(reportName, customerService.findAll());
    }

    public Report build(String reportName, List<Customer> customers) {
        return switch (reportName) {
            case SUMMARY -> summary(customers);
            case BY_SECTOR -> bySector(customers);
            case BY_AGE -> byAge(customers);
            case INCOMPLETE -> incomplete(customers);
            case FULL_LIST -> fullList(customers);
            default -> throw new IllegalArgumentException("Reporte desconocido: " + reportName);
        };
    }

    public Report summary(List<Customer> customers) {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Total de clientes", customers.size()});
        if (!customers.isEmpty()) {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            long sum = 0;
            int withoutPhone = 0;
            for (Customer c : customers) {
                min = Math.min(min, c.getAge());
                max = Math.max(max, c.getAge());
                sum += c.getAge();
                if (isBlank(c.getPhone())) {
                    withoutPhone++;
                }
            }
            rows.add(new Object[]{"Edad promedio", String.format(Locale.US, "%.1f", (double) sum / customers.size())});
            rows.add(new Object[]{"Cliente más joven (años)", min});
            rows.add(new Object[]{"Cliente de mayor edad (años)", max});
            rows.add(new Object[]{"Sectores distintos", countBySector(customers).size()});
            rows.add(new Object[]{"Clientes sin teléfono", withoutPhone});
            rows.add(new Object[]{"Clientes con datos incompletos", incomplete(customers).rows().size()});
        }
        return new Report(SUMMARY, new String[]{"Indicador", "Valor"}, rows);
    }

    public Report bySector(List<Customer> customers) {
        List<Object[]> rows = new ArrayList<>();
        Map<String, Integer> counts = countBySector(customers);
        counts.entrySet().stream()
                .sorted((a, b) -> b.getValue() != a.getValue().intValue()
                        ? Integer.compare(b.getValue(), a.getValue())
                        : a.getKey().compareToIgnoreCase(b.getKey()))
                .forEach(e -> rows.add(new Object[]{e.getKey(), e.getValue(), percent(e.getValue(), customers.size())}));
        return new Report(BY_SECTOR, new String[]{"Sector", "Clientes", "Porcentaje"}, rows);
    }

    public Report byAge(List<Customer> customers) {
        int[] counts = new int[AGE_RANGES.length];
        for (Customer c : customers) {
            counts[ageRangeIndex(c.getAge())]++;
        }
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < AGE_RANGES.length; i++) {
            rows.add(new Object[]{AGE_RANGES[i], counts[i], percent(counts[i], customers.size())});
        }
        return new Report(BY_AGE, new String[]{"Rango de edad", "Clientes", "Porcentaje"}, rows);
    }

    public Report incomplete(List<Customer> customers) {
        List<Object[]> rows = new ArrayList<>();
        for (Customer c : customers) {
            List<String> missing = new ArrayList<>();
            if (isBlank(c.getPhone())) {
                missing.add("teléfono");
            }
            if (isBlank(c.getEmail())) {
                missing.add("correo");
            }
            Address a = c.getAddress();
            if (a == null || isBlank(a.getMainStreet())) {
                missing.add("calle principal");
            }
            if (a == null || isBlank(a.getSector())) {
                missing.add("sector");
            }
            if (a == null || isBlank(a.getReference())) {
                missing.add("referencia");
            }
            if (!missing.isEmpty()) {
                rows.add(new Object[]{c.getId(), c.getName(), String.join(", ", missing)});
            }
        }
        return new Report(INCOMPLETE, new String[]{"ID", "Nombre", "Falta"}, rows);
    }

    public Report fullList(List<Customer> customers) {
        List<Object[]> rows = new ArrayList<>();
        for (Customer c : customers) {
            rows.add(new Object[]{c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getAge(),
                c.getAddress() == null ? "" : c.getAddress().getFormattedAddress()});
        }
        return new Report(FULL_LIST, new String[]{"ID", "Nombre", "Correo", "Teléfono", "Edad", "Dirección"}, rows);
    }

    /** Exports a report to CSV (UTF-8 with BOM so Excel shows the accents). */
    public void exportCsv(Report report, Path file) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(csvRow(report.columns())).append("\r\n");
        for (Object[] row : report.rows()) {
            sb.append(csvRow(row)).append("\r\n");
        }
        Files.write(file, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private Map<String, Integer> countBySector(List<Customer> customers) {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Customer c : customers) {
            String sector = c.getAddress() == null || isBlank(c.getAddress().getSector())
                    ? "(Sin sector)" : c.getAddress().getSector().trim();
            counts.merge(sector, 1, Integer::sum);
        }
        return counts;
    }

    private int ageRangeIndex(int age) {
        if (age <= 25) {
            return 0;
        }
        if (age <= 35) {
            return 1;
        }
        if (age <= 50) {
            return 2;
        }
        return age <= 65 ? 3 : 4;
    }

    private String percent(int part, int total) {
        return total == 0 ? "0.0%" : String.format(Locale.US, "%.1f%%", part * 100.0 / total);
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private String csvRow(Object[] values) {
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