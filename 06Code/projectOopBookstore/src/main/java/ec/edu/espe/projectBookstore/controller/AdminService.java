package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.bson.conversions.Bson;
/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class AdminService {

    private static final String COLLECTION = "Admins";

    public Document findLogged() {
        if (!AdminSession.isActive()) {
            return null;
        }
        return collection().find(Filters.eq("_id", AdminSession.getAdminId())).first();
    }

    public void updateLogged(String name, String email, String password) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío.");
        }
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("El correo no es válido.");
        }
        checkNameFree(name);
        if (password != null && !password.isEmpty()) {
            CustomerValidator.checkPassword(password);
        }

        List<Bson> changes = new ArrayList<>();
        changes.add(Updates.set("name", name));
        changes.add(Updates.set("email", email));
        if (password != null && !password.isEmpty()) {
            changes.add(Updates.set("password", PasswordCipher.encrypt(password)));
        }
        if (collection().updateOne(Filters.eq("_id", AdminSession.getAdminId()),
                Updates.combine(changes)).getMatchedCount() == 0) {
            throw new IllegalArgumentException("El administrador no existe.");
        }
        AdminSession.start(AdminSession.getAdminId(), name);
    }

    private void checkNameFree(String name) {
        UserNames.checkFree(name, COLLECTION, "_id", AdminSession.getAdminId());
    }

    private com.mongodb.client.MongoCollection<Document> collection() {
        return MongoConnection.getDataBase().getCollection(COLLECTION);
    }
}