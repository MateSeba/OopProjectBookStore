package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ec.edu.espe.projectBookstore.model.Author;
import ec.edu.espe.projectBookstore.model.Book;
import ec.edu.espe.projectBookstore.model.Category;
import ec.edu.espe.projectBookstore.model.Publisher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class BookService {

    private static final String COLLECTION = "Books";

    private final AuthorService authorService = new AuthorService();
    private final PublisherService publisherService = new PublisherService();
    private final CategoryService categoryService = new CategoryService();

    public List<Book> findAll() {
        return toBooks(collection().find().sort(Sorts.ascending("id")));
    }

    public List<Book> findByTitle(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toBooks(collection().find(Filters.regex("title", pattern))
                .sort(Sorts.ascending("id")));
    }

    public List<Book> findByIsbn(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toBooks(collection().find(Filters.regex("isbn", pattern))
                .sort(Sorts.ascending("id")));
    }

    public List<Book> search(String text) {
        return filter(findAll(), text);
    }

    static List<Book> filter(List<Book> books, String text) {
        String needle = text.toLowerCase();
        List<Book> found = new ArrayList<>();
        for (Book book : books) {
            if (matches(book, needle)) {
                found.add(book);
            }
        }
        return found;
    }

    private static boolean matches(Book b, String needle) {
        return String.valueOf(b.getId()).equals(needle)
                || contains(b.getTitle(), needle)
                || contains(b.getIsbn(), needle)
                || (b.getAuthor() != null && contains(b.getAuthor().getName(), needle))
                || (b.getPublisher() != null && contains(b.getPublisher().getName(), needle))
                || (b.getCategory() != null && contains(b.getCategory().getName(), needle));
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    public List<Book> findLowStock(int level) {
        return toBooks(collection().find(Filters.lte("stock", level))
                .sort(Sorts.ascending("stock")));
    }

    public Book findById(int id) {
        Document document = collection().find(Filters.eq("id", id)).first();
        if (document == null) {
            return null;
        }
        return fromDocument(document, loadAuthors(), loadPublishers(), loadCategories());
    }

    public void create(Book book) {
        validate(book);
        MongoCollection<Document> books = collection();
        if (books.countDocuments(Filters.eq("isbn", book.getIsbn())) > 0) {
            throw new IllegalArgumentException("Ya existe un libro con ese ISBN.");
        }
        book.setId(nextId(books));
        books.insertOne(toDocument(book));
    }

    public void update(Book book, int originalStock) {
        validate(book);
        MongoCollection<Document> books = collection();
        if (books.countDocuments(Filters.and(
                Filters.eq("isbn", book.getIsbn()),
                Filters.ne("id", book.getId()))) > 0) {
            throw new IllegalArgumentException("Otro libro ya usa ese ISBN.");
        }
        Document fields = toDocument(book);
        fields.remove("id");
        Bson filter = Filters.eq("id", book.getId());
        if (book.getStock() == originalStock) {
            fields.remove("stock");  
        } else {
            filter = Filters.and(filter, Filters.eq("stock", originalStock));
        }
        if (books.updateOne(filter, new Document("$set", fields)).getMatchedCount() == 0) {
            throw new IllegalArgumentException(
                    "El libro no existe o su stock cambió. Cierra y vuelve a abrirlo.");
        }
    }

    public void delete(int id) {
        long active = table("Orders").countDocuments(Filters.and(
                Filters.eq("details.bookId", id),
                Filters.in("status", "Confirmado", "Asignado", "En camino", "Fallido")));
        if (active > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: el libro está en " + active + " pedido(s) activo(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("El libro no existe.");
        }
    }
    
    public void changeStock(int id, int quantity) {
        var filter = quantity < 0
                ? Filters.and(Filters.eq("id", id), Filters.gte("stock", -quantity))
                : Filters.eq("id", id);
        if (collection().updateOne(filter, Updates.inc("stock", quantity)).getModifiedCount() == 0) {
            throw new IllegalArgumentException("El libro no existe o no hay stock suficiente.");
        }
    }

    private List<Book> toBooks(Iterable<Document> documents) {
        Map<Integer, Author> authors = loadAuthors();
        Map<Integer, Publisher> publishers = loadPublishers();
        Map<Integer, Category> categories = loadCategories();
        List<Book> books = new ArrayList<>();
        for (Document document : documents) {
            books.add(fromDocument(document, authors, publishers, categories));
        }
        return books;
    }

    private Book fromDocument(Document d, Map<Integer, Author> authors,
            Map<Integer, Publisher> publishers, Map<Integer, Category> categories) {
        Number price = (Number) d.get("price");
        return new Book(
                intOf(d, "id"),
                d.getString("title"),
                d.getString("isbn"),
                price == null ? 0f : price.floatValue(),
                intOf(d, "stock"),
                d.getString("description"),
                authors.get(intOf(d, "authorId")),
                publishers.get(intOf(d, "publisherId")),
                categories.get(intOf(d, "categoryId")));
    }

    private Document toDocument(Book book) {
        return new Document("id", book.getId())
                .append("title", book.getTitle())
                .append("isbn", book.getIsbn())
                .append("price", Double.valueOf(Float.toString(book.getPrice())))
                .append("stock", book.getStock())
                .append("description", book.getDescription())
                .append("authorId", book.getAuthor().getId())
                .append("publisherId", book.getPublisher().getId())
                .append("categoryId", book.getCategory().getId());
    }

    private Map<Integer, Author> loadAuthors() {
        Map<Integer, Author> map = new HashMap<>();
        for (Author author : authorService.findAll()) {
            map.put(author.getId(), author);
        }
        return map;
    }

    private Map<Integer, Publisher> loadPublishers() {
        Map<Integer, Publisher> map = new HashMap<>();
        for (Publisher publisher : publisherService.findAll()) {
            map.put(publisher.getId(), publisher);
        }
        return map;
    }

    private Map<Integer, Category> loadCategories() {
        Map<Integer, Category> map = new HashMap<>();
        for (Category category : categoryService.findAll()) {
            map.put(category.getId(), category);
        }
        return map;
    }

    private void validate(Book book) {
        if (book.getTitle() == null || book.getTitle().isBlank()) {
            throw new IllegalArgumentException("El título no puede estar vacío.");
        }
        if (book.getIsbn() == null || book.getIsbn().isBlank()) {
            throw new IllegalArgumentException("El ISBN no puede estar vacío.");
        }
        if (book.getPrice() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que 0.");
        }
        if (book.getStock() < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
        if (book.getAuthor() == null || book.getPublisher() == null || book.getCategory() == null) {
            throw new IllegalArgumentException("Elige autor, editorial y categoría.");
        }
    }

    private int intOf(Document document, String key) {
        Number value = (Number) document.get(key);
        return value == null ? 0 : value.intValue();
    }

    private int nextId(MongoCollection<Document> books) {
        Document last = books.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : intOf(last, "id") + 1;
    }

    private MongoCollection<Document> collection() {
        return table(COLLECTION);
    }

    private MongoCollection<Document> table(String name) {
        return MongoConnection.getDataBase().getCollection(name);
    }
}
