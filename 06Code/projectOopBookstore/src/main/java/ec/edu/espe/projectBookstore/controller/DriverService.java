package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class DriverService {

    public static final List<String> STATUSES = List.of("Disponible", "No disponible");

    private static final String COLLECTION = "Drivers";

    public List<Document> findAll() {
        return collection().find().sort(Sorts.ascending("id")).into(new ArrayList<>());
    }

    public List<Document> search(String text) {
        return collection()
                .find(SearchFilter.matching(text, "name", "vehiclePlate", "phone", "status"))
                .sort(Sorts.ascending("id"))
                .into(new ArrayList<>());
    }

    public Document findById(int id) {
        return collection().find(Filters.eq("id", id)).first();
    }

    public void create(String name, String plate, String phone, String status, String password) {
        validate(name, plate, phone, status);
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía.");
        }
        checkNameFree(name, -1);
        MongoCollection<Document> drivers = collection();
        drivers.insertOne(new Document("id", nextId(drivers))
                .append("name", name)
                .append("vehiclePlate", plate)
                .append("phone", phone)
                .append("status", status)
                .append("password", PasswordCipher.encrypt(password)));
    }

    public void update(int id, String name, String plate, String phone, String status, String password) {
        validate(name, plate, phone, status);
        Document current = findById(id);
        if (current == null) {
            throw new IllegalArgumentException("El repartidor no existe.");
        }
        checkNameFree(name, id);
        String storedPassword = (password == null || password.isEmpty())
                ? current.getString("password")
                : PasswordCipher.encrypt(password);
        collection().replaceOne(Filters.eq("id", id), new Document("id", id)
                .append("name", name)
                .append("vehiclePlate", plate)
                .append("phone", phone)
                .append("status", status)
                .append("password", storedPassword));
    }

    public void delete(int id) {
        long open = MongoConnection.getDataBase().getCollection("DeliveryAssignments")
                .countDocuments(Filters.and(
                        Filters.eq("driverId", id),
                        Filters.in("status", "Asignado", "En camino")));
        if (open > 0) {
            throw new IllegalArgumentException(
                    "No se puede eliminar: el repartidor tiene " + open + " entrega(s) pendiente(s).");
        }
        if (collection().deleteOne(Filters.eq("id", id)).getDeletedCount() == 0) {
            throw new IllegalArgumentException("El repartidor no existe.");
        }
    }

    private void validate(String name, String plate, String phone, String status) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (plate == null || plate.isBlank()) {
            throw new IllegalArgumentException("La placa no puede estar vacía.");
        }
        if (phone == null || !phone.matches("\\d{7,10}")) {
            throw new IllegalArgumentException("El teléfono debe tener entre 7 y 10 dígitos.");
        }
        if (!STATUSES.contains(status)) {
            throw new IllegalArgumentException("Estado no válido.");
        }
        if (status == null || !STATUSES.contains(status)) {
            throw new IllegalArgumentException("Estado no válido.");
        }
    }

    private void checkNameFree(String name, int ownId) {
        for (String collectionName : new String[]{"Admins", "Customers", "Drivers"}) {
            Document found = MongoConnection.getDataBase().getCollection(collectionName)
                    .find(Filters.eq("name", name)).first();
            boolean isSelf = "Drivers".equals(collectionName) && found != null
                    && found.get("id") instanceof Number
                    && ((Number) found.get("id")).intValue() == ownId;
            if (found != null && !isSelf) {
                throw new IllegalArgumentException("Ya existe un usuario con ese nombre.");
            }
        }
    }
    
    public Document findLogged() {
        return DriverSession.isActive() ? findById(DriverSession.getDriverId()) : null;
    }

    public void updateLogged(String name, String plate, String phone, String password) {
        Document current = findLogged();
        if (current == null) {
            throw new IllegalArgumentException("No hay un repartidor con sesión iniciada.");
        }
        int id = ((Number) current.get("id")).intValue();
        String status = current.getString("status");
        if (!STATUSES.contains(status == null ? "" : status)) {
            status = STATUSES.get(0);
        }
        update(id, name, plate, phone, status, password);
        DriverSession.start(id, name);
    }

    private int nextId(MongoCollection<Document> drivers) {
        Document last = drivers.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : ((Number) last.get("id")).intValue() + 1;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}