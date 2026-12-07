package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Publisher;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class PublisherService {

    private static final String COLLECTION = "Publishers";

    public List<Publisher> findAll() {
        return toPublishers(collection().find().sort(Sorts.ascending("id")));
    }

    public List<Publisher> findByName(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toPublishers(collection().find(Filters.regex("name", pattern))
                .sort(Sorts.ascending("id")));
    }

    public List<Publisher> search(String text) {
        return toPublishers(collection().find(SearchFilter.matching(text, "name", "description"))
                .sort(Sorts.ascending("id")));
    }

    public Publisher findById(int id) {
        Document document = collection().find(Filters.eq("id", id)).first();
        return document == null ? null : fromDocument(document);
    }

    public void create(Publisher publisher) {
        validate(publisher);
        MongoCollection<Document> publishers = collection();
        if (publishers.countDocuments(Filters.eq("name", publisher.getName())) > 0) {
            throw new IllegalArgumentException("Ya existe una editorial con ese nombre.");
        }
        publisher.setId(nextId(publishers));
        publishers.insertOne(toDocument(publisher));
    }

    public void update(Publisher publisher) {
        validate(publisher);
        MongoCollection<Document> publishers = collection();
        if (publishers.countDocuments(Filters.and(
                Filters.eq("name", publisher.getName()),
                Filters.ne("id", publisher.getId()))) > 0) {
            throw new IllegalArgumentException("Otra editorial ya tiene ese nombre.");
        }
        if (publishers.replaceOne(Filters.eq("id", publisher.getId()), toDocument(publisher))
                .getMatchedCount() == 0) {
            throw new IllegalArgumentException("La editorial no existe.");
        }
    }

    public void delete(int id) {
        long books = MongoConnection.getDataBase().getCollection("Books")
                .countDocuments(Filters.eq("publisherId", id));
        if (books > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: la editorial tiene " + books + " libro(s) registrado(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("La editorial no existe.");
        }
    }

    private List<Publisher> toPublishers(Iterable<Document> documents) {
        List<Publisher> publishers = new ArrayList<>();
        for (Document document : documents) {
            publishers.add(fromDocument(document));
        }
        return publishers;
    }

    private Publisher fromDocument(Document d) {
        return new Publisher(intOf(d, "id"), d.getString("name"), d.getString("description"));
    }

    private Document toDocument(Publisher publisher) {
        return new Document("id", publisher.getId())
                .append("name", publisher.getName())
                .append("description", publisher.getDescription());
    }

    private void validate(Publisher publisher) {
        if (publisher.getName() == null || publisher.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
    }

    private int intOf(Document document, String key) {
        Number value = (Number) document.get(key);
        return value == null ? 0 : value.intValue();
    }

    private int nextId(MongoCollection<Document> publishers) {
        Document last = publishers.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : intOf(last, "id") + 1;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
