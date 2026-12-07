package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Author;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class AuthorService {

    private static final String COLLECTION = "Authors";

    public List<Author> findAll() {
        return toAuthors(collection().find().sort(Sorts.ascending("id")));
    }

    public List<Author> findByName(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toAuthors(collection().find(Filters.regex("name", pattern))
                .sort(Sorts.ascending("id")));
    }

    public List<Author> search(String text) {
        return toAuthors(collection().find(SearchFilter.matching(text, "name", "nationality"))
                .sort(Sorts.ascending("id")));
    }

    public Author findById(int id) {
        Document document = collection().find(Filters.eq("id", id)).first();
        return document == null ? null : fromDocument(document);
    }

    public void create(Author author) {
        validate(author);
        MongoCollection<Document> authors = collection();
        if (authors.countDocuments(Filters.eq("name", author.getName())) > 0) {
            throw new IllegalArgumentException("Ya existe un autor con ese nombre.");
        }
        author.setId(nextId(authors));
        authors.insertOne(toDocument(author));
    }

    public void update(Author author) {
        validate(author);
        MongoCollection<Document> authors = collection();
        if (authors.countDocuments(Filters.and(
                Filters.eq("name", author.getName()),
                Filters.ne("id", author.getId()))) > 0) {
            throw new IllegalArgumentException("Otro autor ya tiene ese nombre.");
        }
        if (authors.replaceOne(Filters.eq("id", author.getId()), toDocument(author))
                .getMatchedCount() == 0) {
            throw new IllegalArgumentException("El autor no existe.");
        }
    }

    public void delete(int id) {
        long books = MongoConnection.getDataBase().getCollection("Books")
                .countDocuments(Filters.eq("authorId", id));
        if (books > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: el autor tiene " + books + " libro(s) registrado(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("El autor no existe.");
        }
    }

    private List<Author> toAuthors(Iterable<Document> documents) {
        List<Author> authors = new ArrayList<>();
        for (Document document : documents) {
            authors.add(fromDocument(document));
        }
        return authors;
    }

    private Author fromDocument(Document d) {
        return new Author(intOf(d, "id"), d.getString("name"),
                d.getString("nationality"), d.getString("biography"));
    }

    private Document toDocument(Author author) {
        return new Document("id", author.getId())
                .append("name", author.getName())
                .append("nationality", author.getNationality())
                .append("biography", author.getBiography());
    }

    private void validate(Author author) {
        if (author.getName() == null || author.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
    }

    private int intOf(Document document, String key) {
        Number value = (Number) document.get(key);
        return value == null ? 0 : value.intValue();
    }

    private int nextId(MongoCollection<Document> authors) {
        Document last = authors.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : intOf(last, "id") + 1;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
