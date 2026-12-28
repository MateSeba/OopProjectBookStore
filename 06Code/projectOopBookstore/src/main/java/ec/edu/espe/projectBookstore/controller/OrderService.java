package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import ec.edu.espe.projectBookstore.model.Address;
import ec.edu.espe.projectBookstore.model.Book;
import ec.edu.espe.projectBookstore.model.Customer;
import ec.edu.espe.projectBookstore.model.OrderDetail;
import ec.edu.espe.projectBookstore.model.ShoppingCart;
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

    public static final List<String> PAYMENT_METHODS = List.of("Efectivo", "Tarjeta", "Transferencia");
    public static final List<String> STATUSES
            = List.of("Confirmado", "Asignado", "En camino", "Entregado", "Fallido", "Cancelado");

    private static final String COLLECTION = "Orders";

    private final PricingService pricing = new PricingService();
    private final CustomerService customerService = new CustomerService();
    private final BookService bookService = new BookService();
    private final NotificationService notifications = new NotificationService();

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

    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            "Confirmado", List.of("Asignado", "Cancelado"),
            "Asignado", List.of("En camino", "Cancelado"),
            "En camino", List.of("Entregado", "Fallido", "Cancelado"),
            "Fallido", List.of("Asignado", "Cancelado"));

    public void updateStatus(int orderId, String newStatus) {
        if (!"Cancelado".equals(newStatus)) {
            throw new IllegalArgumentException("El administrador solo puede cancelar. "
                    + "Para marcar Asignado usa la asignación de repartidor.");
        }
        changeStatus(orderId, newStatus);
    }

    void changeStatus(int orderId, String newStatus) {
        if (!STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException("Estado no válido.");
        }
        Document order = collection().find(Filters.eq("id", orderId)).first();
        if (order == null) {
            throw new IllegalArgumentException("El pedido no existe.");
        }
        String current = order.getString("status");
        if (!TRANSITIONS.getOrDefault(current, List.of()).contains(newStatus)) {
            throw new IllegalArgumentException(
                    "No se puede cambiar un pedido de " + current + " a " + newStatus + ".");
        }
        if (collection().updateOne(
                Filters.and(Filters.eq("id", orderId), Filters.eq("status", current)),
                Updates.set("status", newStatus)).getModifiedCount() == 0) {
            throw new IllegalArgumentException("El pedido cambió. Actualiza la lista e intenta de nuevo.");
        }
        if ("Cancelado".equals(newStatus)) {
            restoreStockOf(order);
            closeRelatedRecords(orderId);
        }
        if ("Entregado".equals(newStatus)) {
            collectCashPayment(orderId);
        }
        notifications.create(((Number) order.get("customerId")).intValue(),
                statusMessage(orderId, newStatus));
    }

    public void refreshPrices(ShoppingCart cart) {
        for (OrderDetail item : cart.getItems()) {
            Book book = bookService.findById(item.getBook().getId());
            if (book == null) {
                throw new IllegalArgumentException(
                        "Ya no está disponible: " + item.getBook().getTitle());
            }
            item.setUnitPrice(book.getPrice());
        }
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
        if (value instanceof Date date) {
            return date;
        }
        if (value instanceof Number millis) {
            return new Date(millis.longValue());
        }
        return null;
    }

    private String bookTitle(int bookId) {
        Book book = bookService.findById(bookId);
        return book == null ? "Libro #" + bookId : book.getTitle();
    }

    public int placeOrder(ShoppingCart cart, String paymentMethod) {
        if (UserLogin.getIdUser() == null) {
            throw new IllegalStateException("Inicia sesión para comprar.");
        }
        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("La orden está vacía.");
        }
        if (!PAYMENT_METHODS.contains(paymentMethod)) {
            throw new IllegalArgumentException("Elige un método de pago.");
        }
        Customer customer = customerService.findLoggedCustomer();
        if (customer == null) {
            throw new IllegalStateException("El cliente no existe.");
        }
        PricingService.PriceBreakdown price = pricing.calculate(cart.getItems());

        List<OrderDetail> reserved = new ArrayList<>();
        for (OrderDetail item : cart.getItems()) {
            try {
                bookService.changeStock(item.getBook().getId(), -item.getQuantity());
            } catch (IllegalArgumentException e) {
                restoreStock(reserved);
                throw new IllegalArgumentException(
                        "No hay stock suficiente de: " + item.getBook().getTitle());
            }
            reserved.add(item);
        }

        try {
            MongoCollection<Document> orders = collection();
            int id = nextId(orders);

            List<Document> details = new ArrayList<>();
            int detailId = 1;
            for (OrderDetail item : cart.getItems()) {
                details.add(new Document("id", detailId++)
                        .append("bookId", item.getBook().getId())
                        .append("quantity", item.getQuantity())
                        .append("unitPrice", Double.valueOf(Float.toString(item.getUnitPrice()))));
            }
            Address a = customer.getAddress();
            orders.insertOne(new Document("id", id)
                    .append("date", new Date())
                    .append("subtotal", price.subtotal().doubleValue())
                    .append("discount", price.discount().doubleValue())
                    .append("iva", price.iva().doubleValue())
                    .append("shipping", price.shipping().doubleValue())
                    .append("total", price.total().doubleValue())
                    .append("status", STATUSES.get(0))
                    .append("paymentMethod", paymentMethod)
                    .append("customerId", customer.getId())
                    .append("shippingAddress", new Document("mainStreet", a.getMainStreet())
                            .append("secondaryStreet", a.getSecondaryStreet())
                            .append("sector", a.getSector())
                            .append("reference", a.getReference()))
                    .append("details", details));
            try {
                registerPayment(id, price.total().doubleValue(), paymentMethod);
            } catch (RuntimeException e) {
                orders.deleteOne(Filters.eq("id", id));
                throw e;
            }
            try {
                notifications.create(customer.getId(), "Tu pedido #" + id + " fue confirmado.");
            } catch (RuntimeException ignored) {
            }
            return id;
        } catch (RuntimeException e) {
            restoreStock(reserved);
            throw e;
        }
    }

    private void restoreStock(List<OrderDetail> reserved) {
        for (OrderDetail item : reserved) {
            bookService.changeStock(item.getBook().getId(), item.getQuantity());
        }
    }
    
    private void restoreStockOf(Document order) {
        List<Document> details = order.getList("details", Document.class, new ArrayList<>());
        for (Document d : details) {
            bookService.changeStock(((Number) d.get("bookId")).intValue(),
                    ((Number) d.get("quantity")).intValue());
        }
    }
    
    private void closeRelatedRecords(int orderId) {
        MongoCollection<Document> payments
                = MongoConnection.getDataBase().getCollection("Payments");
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
            case "Asignado" ->
                "Tu pedido #" + orderId + " fue asignado a un repartidor.";
            case "En camino" ->
                "Tu pedido #" + orderId + " está en camino.";
            case "Entregado" ->
                "Tu pedido #" + orderId + " fue entregado. ¡Ya puedes reseñar tus libros!";
            case "Fallido" ->
                "No pudimos entregar tu pedido #" + orderId
                + ". Lo reprogramaremos o te avisaremos si se cancela.";
            case "Cancelado" ->
                "Tu pedido #" + orderId + " fue cancelado.";
            default ->
                "Tu pedido #" + orderId + " cambió a: " + status + ".";
        };
    }

    private int nextId(MongoCollection<Document> orders) {
        Document last = orders.find().sort(Sorts.descending("id")).first();
        return last == null ? 1 : ((Number) last.get("id")).intValue() + 1;
    }

    private void registerPayment(int orderId, double amount, String method) {
        MongoCollection<Document> payments
                = MongoConnection.getDataBase().getCollection("Payments");

        Document last = payments.find().sort(Sorts.descending("id")).first();
        int id = last == null ? 1 : ((Number) last.get("id")).intValue() + 1;

        payments.insertOne(new Document("id", id)
                .append("orderId", orderId)
                .append("amount", amount)
                .append("date", new Date())
                .append("paymentMethod", method)
                .append("status", "Efectivo".equals(method) ? "Pending" : "Completed")
                .append("referenceNumber", "REF-" + id));
    }

    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}