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
public class NotificationService {

    private static final String COLLECTION = "Notifications";

    public void create(int customerId, String message) {
        MongoCollection<Document> notifications = collection();
        Document last = notifications.find().sort(Sorts.descending("id")).first();
        int id = last == null ? 1 : ((Number) last.get("id")).intValue() + 1;

        notifications.insertOne(new Document("id", id)
                .append("customerId", customerId)
                .append("message", message)
                .append("sentDate", new Date())
                .append("read", false));
    }

    public List<Document> findByCustomer() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        return collection().find(Filters.eq("customerId", customerId))
                .sort(Sorts.descending("id"))
                .into(new ArrayList<>());
    }

    public long countUnread() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        return collection().countDocuments(Filters.and(
                Filters.eq("customerId", customerId),
                Filters.eq("read", false)));
    }

    public void markAsRead(int notificationId) {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        collection().updateOne(
                Filters.and(Filters.eq("id", notificationId), Filters.eq("customerId", customerId)),
                Updates.set("read", true));
    }

    public void markAllAsRead() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        collection().updateMany(
                Filters.and(Filters.eq("customerId", customerId), Filters.eq("read", false)),
                Updates.set("read", true));
    }

    public void delete(int notificationId) {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        collection().deleteOne(Filters.and(
                Filters.eq("id", notificationId),
                Filters.eq("customerId", customerId)));
    }

    public void deleteRead() {
        int customerId = Integer.parseInt(UserLogin.getIdUser());
        collection().deleteMany(Filters.and(
                Filters.eq("customerId", customerId),
                Filters.eq("read", true)));
    }
    
    private MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}
