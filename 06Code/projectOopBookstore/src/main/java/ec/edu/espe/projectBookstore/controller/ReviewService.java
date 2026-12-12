package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Book;
import ec.edu.espe.projectBookstore.model.Customer;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class ReviewService {

    private static final String COLLECTION = "Reviews";
    private final BookService bookService = new BookService();
    private final CustomerService customerService = new CustomerService();

    public List<Book> findPurchasedBooks() {
        int customerId = loggedCustomerId();
        Set<Integer> bookIds = new LinkedHashSet<>();
        for (Document order : orders().find(Filters.and(
                Filters.eq("customerId", customerId),
                Filters.eq("status", "Entregado"))).sort(Sorts.descending("id"))) {
            for (Document d : order.getList("details", Document.class, new ArrayList<>())) {
                bookIds.add(((Number) d.get("bookId")).intValue());
            }
        }
        List<Book> books = new ArrayList<>();
        for (int bookId : bookIds) {
            Book book = bookService.findById(bookId);
            if (book != null) {
                books.add(book);
            }
        }
        return books;
    }

    public boolean hasReviewed(int bookId) {
        return collection().find(Filters.and(
                Filters.eq("bookId", bookId),
                Filters.eq("customerId", loggedCustomerId()))).first() != null;
    }

    public void post(int bookId, int score, String comment) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("El puntaje debe estar entre 1 y 5.");
        }
        if (comment == null || comment.trim().isEmpty()) {
            throw new IllegalArgumentException("El comentario no puede estar vacío.");
        }
        int customerId = loggedCustomerId();
        if (!hasReceived(customerId, bookId)) {
            throw new IllegalArgumentException("Solo puedes reseñar libros de pedidos que ya recibiste.");
        }
        if (hasReviewed(bookId)) {
            throw new IllegalArgumentException("Ya reseñaste este libro.");
        }
        Customer customer = customerService.findLoggedCustomer();
        if (customer == null) {
            throw new IllegalStateException("El cliente no existe.");
        }
        MongoCollection<Document> reviews = collection();
        Document last = reviews.find().sort(Sorts.descending("id")).first();
        int id = last == null ? 1 : ((Number) last.get("id")).intValue() + 1;

        reviews.insertOne(new Document("id", id)
                .append("bookId", bookId)
                .append("customerId", customerId)
                .append("customerName", customer.getName())
                .append("score", score)
                .append("comment", comment.trim())
                .append("date", new Date()));
    }

    public List<Document> findByBook(int bookId) {
        return collection().find(Filters.eq("bookId", bookId))
                .sort(Sorts.descending("id"))
                .into(new ArrayList<>());
    }

    public double average(int bookId) {
        List<Document> reviews = findByBook(bookId);
        if (reviews.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (Document review : reviews) {
            sum += ((Number) review.get("score")).doubleValue();
        }
        return sum / reviews.size();
    }

    private boolean hasReceived(int customerId, int bookId) {
        return orders().find(Filters.and(
                Filters.eq("customerId", customerId),
                Filters.eq("status", "Entregado"),
                Filters.elemMatch("details", Filters.eq("bookId", bookId)))).first() != null;
    }

    private int loggedCustomerId() {
        if (UserLogin.getIdUser() == null) {
            throw new IllegalStateException("Inicia sesión para reseñar.");
        }
        return Integer.parseInt(UserLogin.getIdUser());
    }

    private MongoCollection<Document> orders() {
        return MongoConnection.getDataBase().getCollection("Orders");
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
