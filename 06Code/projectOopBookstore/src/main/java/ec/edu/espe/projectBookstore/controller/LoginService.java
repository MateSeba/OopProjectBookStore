package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import ec.edu.espe.projectBookstore.model.Customer;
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
        if (findUser(ADMINS, userName, password) != null) {
            return Role.ADMIN;
        }

        Document customer = findUser(CUSTOMERS, userName, password);
        if (customer != null) {
            new UserLogin(String.valueOf(customer.get("id")), customer.getString("name"));
            return Role.CUSTOMER;
        }

        return Role.INVALID;
    }

    private Document findUser(String collectionName, String userName, String password) {
        Document user = MongoConnection.getDataBase()
                .getCollection(collectionName)
                .find(Filters.eq("name", userName))
                .first();

        if (user != null
                && password.equals(PasswordCipher.decrypt(user.getString("password")))) {
            return user;
        }
        return null;
    }
    
}