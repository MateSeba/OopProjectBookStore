package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.Book;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class ReviewReportService implements ReportProvider {

    public static final String TOP_RATED = "Libros mejor calificados";
    public static final String ALL_REVIEWS = "Todas las reseñas";

    private static final String[] REPORT_NAMES = {TOP_RATED, ALL_REVIEWS};

    private final BookService bookService = new BookService();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    @Override
    public String[] reportNames() {
        return REPORT_NAMES.clone();
    }

    @Override
    public Report generate(String reportName) {
        List<Document> reviews = MongoConnection.getDataBase()
                .getCollection("Reviews").find().into(new ArrayList<>());
        return build(reportName, reviews);
    }

    public Report build(String reportName, List<Document> reviews) {
        return switch (reportName) {
            case TOP_RATED -> topRated(reviews);
            case ALL_REVIEWS -> allReviews(reviews);
            default -> throw new IllegalArgumentException("Reporte desconocido: " + reportName);
        };
    }

    public Report topRated(List<Document> reviews) {
        Map<Integer, int[]> totals = new HashMap<>();   // bookId -> {suma de puntajes, cantidad}
        for (Document review : reviews) {
            int bookId = ((Number) review.get("bookId")).intValue();
            int[] total = totals.computeIfAbsent(bookId, key -> new int[2]);
            total[0] += ((Number) review.get("score")).intValue();
            total[1]++;
        }
        List<Map.Entry<Integer, int[]>> ranking = new ArrayList<>(totals.entrySet());
        ranking.sort((a, b) -> {
            int byAverage = Double.compare(average(b.getValue()), average(a.getValue()));
            return byAverage != 0 ? byAverage : Integer.compare(b.getValue()[1], a.getValue()[1]);
        });

        List<Object[]> rows = new ArrayList<>();
        int position = 1;
        for (Map.Entry<Integer, int[]> entry : ranking) {
            int[] total = entry.getValue();
            rows.add(new Object[]{position++, bookTitle(entry.getKey()),
                BigDecimal.valueOf(average(total)).setScale(1, RoundingMode.HALF_UP).toPlainString(),
                total[1]});
        }
        return new Report(TOP_RATED, new String[]{"Posición", "Libro", "Promedio", "Reseñas"}, rows);
    }

    public Report allReviews(List<Document> reviews) {
        List<Document> sorted = new ArrayList<>(reviews);
        sorted.sort((a, b) -> Integer.compare(((Number) b.get("id")).intValue(),
                ((Number) a.get("id")).intValue()));

        List<Object[]> rows = new ArrayList<>();
        for (Document review : sorted) {
            Date date = review.getDate("date");
            rows.add(new Object[]{review.get("id"),
                bookTitle(((Number) review.get("bookId")).intValue()),
                review.getString("customerName"),
                review.get("score") + " / 5",
                review.getString("comment"),
                date == null ? "-" : dateFormat.format(date)});
        }
        return new Report(ALL_REVIEWS, new String[]{"ID", "Libro", "Cliente", "Puntaje",
            "Comentario", "Fecha"}, rows);
    }

    private double average(int[] total) {
        return (double) total[0] / total[1];
    }

    private String bookTitle(int bookId) {
        Book book = bookService.findById(bookId);
        return book == null ? "Libro #" + bookId : book.getTitle();
    }
}
