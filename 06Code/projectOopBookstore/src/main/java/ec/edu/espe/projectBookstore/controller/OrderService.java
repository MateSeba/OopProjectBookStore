package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ec.edu.espe.projectBookstore.model.Book;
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
public class OrderService {

    private static final String COLLECTION = "Orders";
    public static final List<String> STATUSES =
            List.of("Confirmado", "Asignado", "Entregado", "Cancelado");

    private final BookService bookService = new BookService();

    public List<Document> findLoggedCustomerOrders() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        return collection().find(Filters.eq("customerId", customerId))
                .sort(Sorts.descending("id"))
                .into(new ArrayList<>());
    }

    public List<Document> findAll() {
        return collection().find().sort(Sorts.descending("id")).into(new ArrayList<>());
    }

    public Map<Integer, String> customerNames() {
        Map<Integer, String> names = new HashMap<>();
        for (Document customer : MongoConnection.getDataBase().getCollection("Customers").find()) {
            names.put(((Number) customer.get("id")).intValue(), customer.getString("name"));
        }
        return names;
    }

    public List<Document> search(String text, Map<Integer, String> names) {
        String wanted = text == null ? "" : text.trim().toLowerCase();
        List<Document> result = new ArrayList<>();
        for (Document order : findAll()) {
            int customerId = ((Number) order.get("customerId")).intValue();
            String customer = names.getOrDefault(customerId, "").toLowerCase();
            if (wanted.isEmpty()
                    || String.valueOf(order.get("id")).equals(wanted)
                    || customer.contains(wanted)) {
                result.add(order);
            }
        }
        return result;
    }

    public void updateStatus(int orderId, String newStatus) {
        if (!STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException("Estado no válido.");
        }
        Document order = collection().find(Filters.eq("id", orderId)).first();
        if (order == null) {
            throw new IllegalArgumentException("El pedido no existe.");
        }
        String current = order.getString("status");
        if ("Cancelado".equals(current)) {
            throw new IllegalArgumentException("Un pedido cancelado no se puede modificar.");
        }
        if ("Entregado".equals(current) && "Cancelado".equals(newStatus)) {
            throw new IllegalArgumentException("Un pedido entregado no se puede cancelar.");
        }
        collection().updateOne(Filters.eq("id", orderId), Updates.set("status", newStatus));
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