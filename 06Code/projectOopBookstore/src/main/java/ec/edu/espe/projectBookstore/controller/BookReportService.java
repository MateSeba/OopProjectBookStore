package ec.edu.espe.projectBookstore.controller;

import ec.edu.espe.projectBookstore.model.Book;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class BookReportService implements ReportProvider {

    public static final String INVENTORY = "Inventario completo";
    public static final String LOW_STOCK = "Stock bajo";
    public static final String BY_CATEGORY = "Libros por categoría";
    public static final String BY_AUTHOR = "Libros por autor";
    public static final String SUMMARY = "Resumen del inventario";

    public static final int LOW_STOCK_LEVEL = 3;

    private static final String[] REPORT_NAMES = {INVENTORY, LOW_STOCK, BY_CATEGORY, BY_AUTHOR, SUMMARY};

    private final BookService bookService = new BookService();

    @Override
    public String[] reportNames() {
        return REPORT_NAMES.clone();
    }

    @Override
    public Report generate(String reportName) {
        return build(reportName, bookService.findAll());
    }

    public Report build(String reportName, List<Book> books) {
        return switch (reportName) {
            case INVENTORY -> inventory(books);
            case LOW_STOCK -> lowStock(books);
            case BY_CATEGORY -> grouped(BY_CATEGORY, "Categoría", books, this::categoryName);
            case BY_AUTHOR -> grouped(BY_AUTHOR, "Autor", books, this::authorName);
            case SUMMARY -> summary(books);
            default -> throw new IllegalArgumentException("Reporte desconocido: " + reportName);
        };
    }

    public Report inventory(List<Book> books) {
        List<Object[]> rows = new ArrayList<>();
        for (Book b : books) {
            rows.add(new Object[]{b.getId(), b.getTitle(), b.getIsbn(), authorName(b),
                publisherName(b), categoryName(b), money(price(b)), b.getStock(), money(value(b))});
        }
        return new Report(INVENTORY, new String[]{"ID", "Título", "ISBN", "Autor", "Editorial",
            "Categoría", "Precio", "Stock", "Valor en stock"}, rows);
    }

    public Report lowStock(List<Book> books) {
        List<Book> low = new ArrayList<>();
        for (Book b : books) {
            if (b.getStock() <= LOW_STOCK_LEVEL) {
                low.add(b);
            }
        }
        low.sort(Comparator.comparingInt(Book::getStock).thenComparing(Book::getTitle));
        List<Object[]> rows = new ArrayList<>();
        for (Book b : low) {
            rows.add(new Object[]{b.getId(), b.getTitle(), authorName(b), b.getStock(),
                b.getStock() == 0 ? "Agotado" : "Stock bajo"});
        }
        return new Report(LOW_STOCK + " (" + LOW_STOCK_LEVEL + " o menos)",
                new String[]{"ID", "Título", "Autor", "Stock", "Estado"}, rows);
    }

    private Report grouped(String title, String firstColumn, List<Book> books,
            Function<Book, String> groupOf) {
        Map<String, Totals> groups = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Totals all = new Totals();
        for (Book b : books) {
            groups.computeIfAbsent(groupOf.apply(b), key -> new Totals()).add(b);
            all.add(b);
        }
        List<Object[]> rows = new ArrayList<>();
        groups.forEach((name, totals) -> rows.add(totals.toRow(name)));
        rows.add(all.toRow("TOTAL"));
        return new Report(title, new String[]{firstColumn, "Títulos", "Unidades en stock",
            "Valor del inventario"}, rows);
    }

    public Report summary(List<Book> books) {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Total de títulos", books.size()});
        if (!books.isEmpty()) {
            Totals all = new Totals();
            BigDecimal priceSum = BigDecimal.ZERO;
            Book mostExpensive = books.get(0);
            int soldOut = 0;
            int low = 0;
            for (Book b : books) {
                all.add(b);
                priceSum = priceSum.add(price(b));
                if (price(b).compareTo(price(mostExpensive)) > 0) {
                    mostExpensive = b;
                }
                soldOut += b.getStock() == 0 ? 1 : 0;
                low += b.getStock() > 0 && b.getStock() <= LOW_STOCK_LEVEL ? 1 : 0;
            }
            rows.add(new Object[]{"Unidades en stock", all.units});
            rows.add(new Object[]{"Valor del inventario", money(all.value)});
            rows.add(new Object[]{"Precio promedio",
                money(priceSum.divide(BigDecimal.valueOf(books.size()), 2, RoundingMode.HALF_UP))});
            rows.add(new Object[]{"Libro más caro",
                mostExpensive.getTitle() + " (" + money(price(mostExpensive)) + ")"});
            rows.add(new Object[]{"Títulos agotados", soldOut});
            rows.add(new Object[]{"Títulos con stock bajo (1 a " + LOW_STOCK_LEVEL + ")", low});
        }
        return new Report(SUMMARY, new String[]{"Indicador", "Valor"}, rows);
    }

    private static final class Totals {
        private int titles;
        private int units;
        private BigDecimal value = BigDecimal.ZERO;

        void add(Book book) {
            titles++;
            units += book.getStock();
            value = value.add(value(book));
        }

        Object[] toRow(String name) {
            return new Object[]{name, titles, units, money(value)};
        }
    }

    private static BigDecimal price(Book book) {
        return new BigDecimal(Float.toString(book.getPrice()));
    }

    private static BigDecimal value(Book book) {
        return price(book).multiply(BigDecimal.valueOf(book.getStock()));
    }

    private static String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String authorName(Book b) {
        return b.getAuthor() == null ? "(Sin autor)" : b.getAuthor().getName();
    }

    private String publisherName(Book b) {
        return b.getPublisher() == null ? "(Sin editorial)" : b.getPublisher().getName();
    }

    private String categoryName(Book b) {
        return b.getCategory() == null ? "(Sin categoría)" : b.getCategory().getName();
    }
}
