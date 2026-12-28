package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.model.Filters;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
final class UserNames {

    private UserNames() { }

    static void checkFree(String name, String ownCollection, String ownKey, Object ownValue) {
        Pattern exact = Pattern.compile("^" + Pattern.quote(name.trim()) + "$",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        for (String collection : new String[]{"Admins", "Customers", "Drivers"}) {
            var filter = Filters.regex("name", exact);
            if (collection.equals(ownCollection) && ownValue != null) {
                filter = Filters.and(filter, Filters.ne(ownKey, ownValue));
            }
            Document found = MongoConnection.getDataBase().getCollection(collection).find(filter).first();
            if (found != null) {
                throw new IllegalArgumentException("Ya existe un usuario con ese nombre.");
            }
        }
    }
}
