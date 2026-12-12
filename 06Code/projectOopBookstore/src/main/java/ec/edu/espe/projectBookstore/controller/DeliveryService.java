package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.bson.Document;
/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class DeliveryService {
    public static final List<String> DRIVER_STATUSES = List.of("En camino", "Entregado", "Fallido");

    private static final String DRIVERS = "Drivers";
    private static final String ASSIGNMENTS = "DeliveryAssignments";
    private static final String ORDERS = "Orders";
    private static final String CONFIRMED = "Confirmado";
    private static final String ASSIGNED = "Asignado";
    private static final String IN_TRANSIT = "En camino";
    private static final String DELIVERED = "Entregado";
    private static final String FAILED = "Fallido";
    private static final String AVAILABLE = "Disponible";

    private final OrderService orderService = new OrderService();

    public List<Document> findDrivers() {
        return collection().find().sort(Sorts.ascending("name")).into(new ArrayList<>());
    }
    
    public List<Document> findAvailableDrivers() {
        return collection().find(Filters.eq("status", AVAILABLE))
                .sort(Sorts.ascending("name"))
                .into(new ArrayList<>());
    }

    public void assign(int orderId, int driverId) {
        Document order = collection().find(Filters.eq("id", orderId)).first();
        if (order == null) {
            throw new IllegalArgumentException("El pedido no existe.");
        }
        String current = order.getString("status");
        if (!CONFIRMED.equals(current) && !ASSIGNED.equals(current) && !FAILED.equals(current)) {
            throw new IllegalArgumentException(
                    "Solo se puede asignar un pedido Confirmado, Asignado o Fallido.");
        }
        Document driver = collection().find(Filters.eq("id", driverId)).first();
        if (driver == null) {
            throw new IllegalArgumentException("El repartidor no existe.");
        }
        if (!AVAILABLE.equals(driver.getString("status"))) {
            throw new IllegalArgumentException("El repartidor no está disponible.");
        }

        MongoCollection<Document> assignments = collection();
        assignments.deleteMany(Filters.eq("orderId", orderId));
        assignments.insertOne(new Document("id", nextId(assignments))
                .append("orderId", orderId)
                .append("driverId", driverId)
                .append("dispatchTime", new Date())
                .append("status", ASSIGNED));

        if (!ASSIGNED.equals(current)) {
            orderService.updateStatus(orderId, ASSIGNED);
        }
    }

    public List<Document> findLoggedDriverDeliveries() {
        List<Integer> orderIds = new ArrayList<>();
        for (Document assignment : collection()
                .find(Filters.eq("driverId", loggedDriverId()))) {
            orderIds.add(((Number) assignment.get("orderId")).intValue());
        }
        return collection().find(Filters.in("id", orderIds))
                .sort(Sorts.descending("id"))
                .into(new ArrayList<>());
    }

    public void updateStatus(int orderId, String newStatus) {
        if (!DRIVER_STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException("Estado no válido para un repartidor.");
        }
        Document assignment = collection().find(Filters.and(
                Filters.eq("orderId", orderId),
                Filters.eq("driverId", loggedDriverId()))).first();
        if (assignment == null) {
            throw new IllegalArgumentException("Ese pedido no está asignado a ti.");
        }

        checkTransition(assignment.getString("status"), newStatus);
        checkTransition(assignment.getString("status"), newStatus);
        orderService.updateStatus(orderId, newStatus);
            collection(ASSIGNMENTS).updateOne(
                    Filters.eq("id", assignment.get("id")),
                    Updates.set("status", newStatus));
        }
    

    private void closeRelatedRecords(int orderId) {
        MongoCollection<Document> payments =
                MongoConnection.getDataBase().getCollection("Payments");
        payments.updateMany(
                Filters.and(Filters.eq("orderId", orderId), Filters.eq("status", "Completed")),
                Updates.set("status", "Refunded"));
        payments.updateMany(
                Filters.and(Filters.eq("orderId", orderId), Filters.eq("status", "Pending")),
                Updates.set("status", "Cancelled"));
        MongoConnection.getDataBase().getCollection("DeliveryAssignments")
                .updateMany(Filters.eq("orderId", orderId), Updates.set("status", "Cancelado"));
    }

    private void collectCashPayment(int orderId) {
        MongoConnection.getDataBase().getCollection("Payments").updateMany(
                Filters.and(Filters.eq("orderId", orderId), Filters.eq("status", "Pending")),
                Updates.set("status", "Completed"));
    }

    private String statusMessage(int orderId, String status) {
        return switch (status) {
            case "Asignado" -> "Tu pedido #" + orderId + " fue asignado a un repartidor.";
            case "En camino" -> "Tu pedido #" + orderId + " está en camino.";
            case "Entregado" -> "Tu pedido #" + orderId + " fue entregado. ¡Ya puedes reseñar tus libros!";
            case "Fallido" -> "No pudimos entregar tu pedido #" + orderId
                    + ". Lo reprogramaremos o te avisaremos si se cancela.";
            case "Cancelado" -> "Tu pedido #" + orderId + " fue cancelado.";
            default -> "Tu pedido #" + orderId + " cambió a: " + status + ".";
        };
    }

    public Document findDriverOfOrder(int orderId) {
        Document assignment = collection().find(Filters.eq("orderId", orderId)).first();
        if (assignment == null) {
            return null;
        }
        return collection().find(Filters.eq("id", assignment.get("driverId"))).first();
    }

    public String describeAddress(Document order) {
        Document address = order.get("shippingAddress", Document.class);
        if (address == null) {
            return "";
        }
        return address.getString("mainStreet") + " y " + address.getString("secondaryStreet")
                + ", " + address.getString("sector")
                + " (Ref: " + address.getString("reference") + ")";
    }

    private void checkTransition(String current, String next) {
        boolean valid = (ASSIGNED.equals(current) && IN_TRANSIT.equals(next))
                || (IN_TRANSIT.equals(current) && (DELIVERED.equals(next) || FAILED.equals(next)));
        if (!valid) {
            throw new IllegalArgumentException("No puedes cambiar de " + current + " a " + next + ".");
        }
    }

    private int loggedDriverId() {
        if (!DriverSession.isActive()) {
            throw new IllegalStateException("No hay un repartidor con sesión iniciada.");
        }
        return DriverSession.getDriverId();
    }

    private int nextId(MongoCollection<Document> collection) {
        Document last = collection.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : ((Number) last.get("id")).intValue() + 1;
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(name);
    }
}
