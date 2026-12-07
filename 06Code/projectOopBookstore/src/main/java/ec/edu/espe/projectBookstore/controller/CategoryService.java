package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Category;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class CategoryService {

    private static final String COLLECTION = "Categories";

    public List<Category> findAll() {
        return toCategories(collection().find().sort(Sorts.ascending("id")));
    }

    public List<Category> findByName(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toCategories(collection().find(Filters.regex("name", pattern))
                .sort(Sorts.ascending("id")));
    }

    public List<Category> search(String text) {
        return toCategories(collection().find(SearchFilter.matching(text, "name", "description"))
                .sort(Sorts.ascending("id")));
    }

    public Category findById(int id) {
        Document document = collection().find(Filters.eq("id", id)).first();
        return document == null ? null : fromDocument(document);
    }

    public void create(Category category) {
        validate(category);
        MongoCollection<Document> categories = collection();
        if (categories.countDocuments(Filters.eq("name", category.getName())) > 0) {
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre.");
        }
        category.setId(nextId(categories));
        categories.insertOne(toDocument(category));
    }

    public void update(Category category) {
        validate(category);
        MongoCollection<Document> categories = collection();
        if (categories.countDocuments(Filters.and(
                Filters.eq("name", category.getName()),
                Filters.ne("id", category.getId()))) > 0) {
            throw new IllegalArgumentException("Otra categoría ya tiene ese nombre.");
        }
        if (categories.replaceOne(Filters.eq("id", category.getId()), toDocument(category))
                .getMatchedCount() == 0) {
            throw new IllegalArgumentException("La categoría no existe.");
        }
    }

    public void delete(int id) {
        long books = MongoConnection.getDataBase().getCollection("Books")
                .countDocuments(Filters.eq("categoryId", id));
        if (books > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: la categoría tiene " + books + " libro(s) registrado(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("La categoría no existe.");
        }
    }

    private List<Category> toCategories(Iterable<Document> documents) {
        List<Category> categories = new ArrayList<>();
        for (Document document : documents) {
            categories.add(fromDocument(document));
        }
        return categories;
    }

    private Category fromDocument(Document d) {
        return new Category(intOf(d, "id"), d.getString("name"), d.getString("description"));
    }

    private Document toDocument(Category category) {
        return new Document("id", category.getId())
                .append("name", category.getName())
                .append("description", category.getDescription());
    }

    private void validate(Category category) {
        if (category.getName() == null || category.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
    }

    private int intOf(Document document, String key) {
        Number value = (Number) document.get(key);
        return value == null ? 0 : value.intValue();
    }

    private int nextId(MongoCollection<Document> categories) {
        Document last = categories.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : intOf(last, "id") + 1;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
