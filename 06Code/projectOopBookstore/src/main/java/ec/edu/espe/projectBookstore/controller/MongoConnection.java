/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 *
 * @author Michael
 */
public class MongoConnection {

    private static final String CONFIG_FILE = System.getProperty("bookstore.config", "config.properties");    private static final MongoClient client = MongoClients.create(loadUri());
    private static String loadUri() {
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se encontró " + CONFIG_FILE + " en la raíz del proyecto", e);
        }

        String uri = props.getProperty("mongo.uri");
        if (uri == null || uri.isBlank()) {
            throw new IllegalStateException(
                    "Falta la propiedad mongo.uri en " + CONFIG_FILE);
        }
        return uri;
    }

    public static MongoDatabase getDataBase() {
        return client.getDatabase("BrainTrainingBookStore");
    }
}

