package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ec.edu.espe.projectBookstore.model.Address;
import ec.edu.espe.projectBookstore.model.Customer;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.Document;
import org.bson.conversions.Bson;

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

    /** Customers whose id is the text, or whose name, email or phone contain it. */
    public List<Customer> search(String text) {
        return toCustomers(collection().find(SearchFilter.matching(text, "name", "email", "phone"))
                .sort(Sorts.ascending("id")));
    }

    /** @return the customer, or null if there is none with that id. */
    public Customer findById(int id) {
        Document document = collection().find(Filters.eq("id", id)).first();
        return document == null ? null : fromDocument(document);
    }
    
    public Customer findLoggedCustomer() {
    return findById(Integer.parseInt(UserLogin.getIdUser()));
    }

    /**
     * Saves the changes of a customer. The password inside the customer is the NEW
     * password in plain text: if it is blank, the stored password is not touched.
     */
    public void update(Customer customer) {
        boolean changePassword = customer.getPassword() != null && !customer.getPassword().isBlank();
        CustomerValidator.validate(customer, changePassword);
        MongoCollection<Document> customers = collection();
        ensureUnique(customers, customer);

        List<Bson> changes = new ArrayList<>(List.of(
                Updates.set("name", customer.getName()),
                Updates.set("email", customer.getEmail()),
                Updates.set("phone", customer.getPhone()),
                Updates.set("birthDate", toDate(customer.getBirthDate())),
                Updates.set("address", addressDocument(customer.getAddress()))));
        // Customers saved before the birth date existed still have the old "age" field
        changes.add(Updates.unset("age"));
        if (changePassword) {
            changes.add(Updates.set("password", PasswordCipher.encrypt(customer.getPassword())));
        }
        if (customers.updateOne(Filters.eq("id", customer.getId()), Updates.combine(changes))
                .getMatchedCount() == 0) {
            throw new IllegalArgumentException("El cliente no existe.");
        }
    }

    public void delete(int id) {
        long orders = MongoConnection.getDataBase().getCollection("Orders")
                .countDocuments(Filters.eq("customerId", id));
        if (orders > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: el cliente tiene " + orders + " pedido(s) registrado(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("El cliente no existe.");
        }
    }

    /** The name and the email (used to log in) cannot belong to another customer. */
    private void ensureUnique(MongoCollection<Document> customers, Customer customer) {
        Bson anotherCustomer = Filters.ne("id", customer.getId());
        if (customers.countDocuments(Filters.and(Filters.eq("name", customer.getName()), anotherCustomer)) > 0) {
            throw new IllegalArgumentException("Otro cliente ya tiene ese nombre.");
        }
        if (customers.countDocuments(Filters.and(Filters.eq("email", customer.getEmail()), anotherCustomer)) > 0) {
            throw new IllegalArgumentException("Otro cliente ya usa ese correo.");
        }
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
        // The password stays encrypted: it is never needed (nor shown) when listing.
        return new Customer(
                id == null ? 0 : id.intValue(),
                document.getString("name"),
                document.getString("email"),
                document.getString("phone"),
                readBirthDate(document),
                document.getString("password"),
                address);
    }

    /** Birth date stored in Atlas as a BSON date (midnight UTC, so it never shifts a day). */
    private LocalDate readBirthDate(Document document) {
        Date stored = document.getDate("birthDate");
        if (stored != null) {
            return stored.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        }
        // Old customers only have "age": an approximate date is used until they are edited.
        Number age = (Number) document.get("age");
        return age == null ? null : LocalDate.now().minusYears(age.intValue());
    }

    private Date toDate(LocalDate birthDate) {
        return Date.from(birthDate.atStartOfDay(ZoneOffset.UTC).toInstant());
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
        return new Document("id", customer.getId())
                .append("name", customer.getName())
                .append("email", customer.getEmail())
                .append("phone", customer.getPhone())
                .append("birthDate", toDate(customer.getBirthDate()))
                .append("password", PasswordCipher.encrypt(customer.getPassword()))
                .append("address", addressDocument(customer.getAddress()));
    }

    private Document addressDocument(Address address) {
        return new Document("mainStreet", address.getMainStreet())
                .append("secondaryStreet", address.getSecondaryStreet())
                .append("sector", address.getSector())
                .append("reference", address.getReference());
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
