/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.GraphicalUserInterface;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import ec.edu.espe.projectBookstore.GraphicalUserInterface.MongoConnection;

/**
 *
 * @author Michael
 */
public class MainTest {
         public static void main(String[] args) {
   
        try {

            MongoDatabase dataBase = MongoConnection.getDataBase();

            if (dataBase != null) {
                System.out.println("Succeful Connection");
                System.out.println("Data Base: " + dataBase.getName());
                BrainTrainingBookStoreSplash splash = new BrainTrainingBookStoreSplash();
                splash.setVisible(true);
            } else {
                System.out.println("No se pudo conectar a MongoDB");
            }

        } catch (Exception e) {

            System.out.println("No se pudo conectar a MongoDB");
            System.out.println("Error: " + e.getMessage());
        }
    }
}