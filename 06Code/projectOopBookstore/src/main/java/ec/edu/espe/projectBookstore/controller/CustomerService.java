package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.espe.projectBookstore.model.Address;
import ec.edu.espe.projectBookstore.model.Customer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class CustomerService {

    private static final String COLLECTION = "Customers";

    public void create(Customer customer) {
        validate(customer);
        MongoCollection<Document> customers = collection();

        if (customers.countDocuments(Filters.eq("name", customer.getName())) > 0) {
            throw new IllegalArgumentException("Ya existe un cliente con ese nombre.");
        }
        customer.setId(nextId(customers));
        customers.insertOne(toDocument(customer));
    }

    public List<Customer> findAll() {
        return toCustomers(collection().find().sort(Sorts.ascending("id")));
    }

    public List<Customer> findByName(String text) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        return toCustomers(collection().find(Filters.regex("name", pattern))
                .sort(Sorts.ascending("id")));
    }

    private List<Customer> toCustomers(Iterable<Document> documents) {
        List<Customer> customers = new ArrayList<>();
        for (Document document : documents) {
            try {
                customers.add(fromDocument(document));
            } catch (IllegalArgumentException e) {
            }
        }
        return customers;
    }

    private Customer fromDocument(Document document) {
        Document a = document.get("address", Document.class);
        Address address = new Address(
                a == null ? "" : a.getString("mainStreet"),
                a == null ? "" : a.getString("secondaryStreet"),
                a == null ? "" : a.getString("sector"),
                a == null ? "" : a.getString("reference"));
        Number id = (Number) document.get("id");
        Number age = (Number) document.get("age");
        // The password stays encrypted: it is never needed (nor shown) when listing.
        return new Customer(
                id == null ? 0 : id.intValue(),
                document.getString("name"),
                document.getString("email"),
                document.getString("phone"),
                age == null ? 0 : age.intValue(),
                document.getString("password"),
                address);
    }

    private void validate(Customer customer) {
        if (customer.getName() == null || customer.getName().isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (customer.getEmail() == null || !customer.getEmail().contains("@")) {
            throw new IllegalArgumentException("El correo no es válido.");
        }
    }

    private int nextId(MongoCollection<Document> customers) {
        Document last = customers.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : ((Number) last.get("id")).intValue() + 1;
    }

    private Document toDocument(Customer customer) {
        Address address = customer.getAddress();
        return new Document("id", customer.getId())
                .append("name", customer.getName())
                .append("email", customer.getEmail())
                .append("phone", customer.getPhone())
                .append("age", customer.getAge())
                .append("password", PasswordCipher.encrypt(customer.getPassword()))
                .append("address", new Document("mainStreet", address.getMainStreet())
                        .append("secondaryStreet", address.getSecondaryStreet())
                        .append("sector", address.getSector())
                        .append("reference", address.getReference()));
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
