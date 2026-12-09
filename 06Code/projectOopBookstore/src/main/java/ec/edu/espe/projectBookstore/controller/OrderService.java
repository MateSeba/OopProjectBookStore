package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Book;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class OrderService {

    private static final String COLLECTION = "Orders";
    private final BookService bookService = new BookService();

    public List<Document> findLoggedCustomerOrders() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        return collection().find(Filters.eq("customerId", customerId))
                .sort(Sorts.descending("id"))
                .into(new ArrayList<>());
    }

    public List<Object[]> detailRows(Document order) {
        List<Object[]> rows = new ArrayList<>();
        List<Document> details = order.getList("details", Document.class, new ArrayList<>());
        for (Document d : details) {
            int quantity = ((Number) d.get("quantity")).intValue();
            double unitPrice = ((Number) d.get("unitPrice")).doubleValue();
            rows.add(new Object[]{bookTitle(((Number) d.get("bookId")).intValue()),
                quantity, unitPrice, quantity * unitPrice});
        }
        return rows;
    }

    public Date dateOf(Document order) {
        Object value = order.get("date");
        if (value instanceof Date date) return date;
        if (value instanceof Number millis) return new Date(millis.longValue());
        return null;
    }

    private String bookTitle(int bookId) {
        Book book = bookService.findById(bookId);
        return book == null ? "Libro #" + bookId : book.getTitle();
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}