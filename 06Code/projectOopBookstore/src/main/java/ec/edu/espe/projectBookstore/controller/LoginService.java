package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class LoginService {

    public enum Role { ADMIN, CUSTOMER, INVALID }

    private static final String ADMINS = "Admins";
    private static final String CUSTOMERS = "Customers";

    public Role authenticate(String userName, String password) {
        if (matches(ADMINS, userName, password)) {
            return Role.ADMIN;
        }
        if (matches(CUSTOMERS, userName, password)) {
            return Role.CUSTOMER;
        }
        return Role.INVALID;
    }

    private boolean matches(String collectionName, String userName, String password) {
        Document user = MongoConnection.getDataBase().getCollection(collectionName)
                .find(Filters.eq("name", userName)).first();
        return user != null
                && password.equals(PasswordCipher.decrypt(user.getString("password")));
    }
}
