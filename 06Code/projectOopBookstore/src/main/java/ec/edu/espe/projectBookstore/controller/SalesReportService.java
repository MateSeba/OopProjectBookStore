package ec.edu.espe.projectBookstore.controller;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class SalesReportService implements ReportProvider {

    public static final String BY_ORDER = "Ventas por pedido";
    public static final String BY_BOOK = "Ventas por libro";
    public static final String BY_METHOD = "Ventas por método de pago";

    private final OrderService orderService = new OrderService();

    @Override
    public String[] reportNames() {
        return new String[]{BY_ORDER, BY_BOOK, BY_METHOD};
    }

    @Override
    public Report generate(String reportName) {
        List<Document> sales = orderService.findAll().stream()
                .filter(order -> "Entregado".equals(order.getString("status")))
                .toList();
        return switch (reportName) {
            case BY_ORDER -> byOrder(sales);
            case BY_BOOK -> byBook(sales);
            case BY_METHOD -> byMethod(sales);
            default -> throw new IllegalArgumentException("Reporte desconocido: " + reportName);
        };
    }

    private Report byOrder(List<Document> sales) {
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy");
        Map<Integer, String> names = orderService.customerNames();
        List<Object[]> rows = new ArrayList<>();
        double total = 0;
        for (Document order : sales) {
            Date date = orderService.dateOf(order);
            double amount = number(order, "total");
            total += amount;
            rows.add(new Object[]{order.get("id"), date == null ? "-" : format.format(date),
                names.getOrDefault(((Number) order.get("customerId")).intValue(), "-"),
                order.getString("paymentMethod"), money(amount)});
        }
        rows.add(new Object[]{"", "", "", "TOTAL", money(total)});
        return new Report(BY_ORDER,
                new String[]{"Pedido", "Fecha", "Cliente", "Pago", "Total"}, rows);
    }

    private Report byBook(List<Document> sales) {
        Map<Object, double[]> totals = new LinkedHashMap<>();
        for (Document order : sales) {
            for (Object[] line : orderService.detailRows(order)) {
                double[] sum = totals.computeIfAbsent(line[0], key -> new double[2]);
                sum[0] += (Integer) line[1];
                sum[1] += (Double) line[3];
            }
        }
        List<Object[]> rows = new ArrayList<>();
        totals.forEach((title, sum) -> rows.add(new Object[]{title, (int) sum[0], money(sum[1])}));
        return new Report(BY_BOOK,
                new String[]{"Libro", "Unidades", "Importe (sin IVA ni descuento)"}, rows);
    }

    private Report byMethod(List<Document> sales) {
        Map<String, double[]> totals = new LinkedHashMap<>();
        for (Document order : sales) {
            double[] sum = totals.computeIfAbsent(order.getString("paymentMethod"), key -> new double[2]);
            sum[0]++;
            sum[1] += number(order, "total");
        }
        List<Object[]> rows = new ArrayList<>();
        totals.forEach((method, sum) -> rows.add(new Object[]{method, (int) sum[0], money(sum[1])}));
        return new Report(BY_METHOD, new String[]{"Método", "Pedidos", "Total"}, rows);
    }

    private double number(Document order, String key) {
        return ((Number) order.get(key)).doubleValue();
    }

    private String money(double value) {
        return String.format("$ %.2f", value);
    }
}
