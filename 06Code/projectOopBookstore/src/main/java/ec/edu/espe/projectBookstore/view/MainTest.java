package ec.edu.espe.projectBookstore.view;

import ec.edu.espe.projectBookstore.controller.MongoConnection;

/**
 *
 * @author Michael
 */
public class MainTest {
    public static void main(String[] args) {
        try {
            MongoConnection.getDataBase().runCommand(new org.bson.Document("ping", 1));
        } catch (Exception e) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "No se pudo conectar a MongoDB:\n" + e.getMessage());
            return;
        }
        java.awt.EventQueue.invokeLater(() -> new BrainTrainingBookStoreSplash().setVisible(true));
    }
}