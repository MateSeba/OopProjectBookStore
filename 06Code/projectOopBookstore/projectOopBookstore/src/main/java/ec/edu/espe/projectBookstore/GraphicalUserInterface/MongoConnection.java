/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.GraphicalUserInterface;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

/**
 *
 * @author Michael
 */
public class MongoConnection {
        private static final String url = "mongodb+srv://ADMINDB:ADMINdb123@cluster0.blhmfm6.mongodb.net/";
    private static final MongoClient client = MongoClients.create(url);
    
    public static MongoDatabase getDataBase(){
        return client.getDatabase("BrsinTraiinungBookStore");   
            
        }    
}

