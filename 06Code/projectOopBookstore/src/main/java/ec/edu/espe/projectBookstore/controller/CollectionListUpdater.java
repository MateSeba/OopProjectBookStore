/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.MongoChangeStreamCursor;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import ec.edu.espe.projectBookstore.GraphicalUserInterface.MongoConnection;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import org.bson.Document;

/**
 *
 * @author Michael
 */
public class CollectionListUpdater {
     private final String collectionName;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private volatile boolean running = false;
    private volatile MongoChangeStreamCursor<ChangeStreamDocument<Document>> openStream;
    private Thread watcher;

    public CollectionListUpdater(JList<String> list, String collectionName) {
        this.collectionName = collectionName;
        list.setModel(model);
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        watcher = new Thread(this::watch, "mongo-watcher-" + collectionName);
        watcher.setDaemon(true); 
        watcher.start();
    }

    public void stop() {
        running = false;
        if (openStream != null) {
            openStream.close(); 
        }
    }

    private MongoCollection<Document> getCollection() {
        return MongoConnection.getDataBase().getCollection(collectionName);
    }

   private void watch() {
    while (running) {
        try {
            reload(); // carga inicial siempre
            try (MongoChangeStreamCursor<ChangeStreamDocument<Document>> stream =
                         getCollection().watch().cursor()) {
                openStream = stream;
                while (running && stream.hasNext()) {
                    stream.next();
                    reload();
                }
            }
        } catch (Exception e) {
            if (running) {
                e.printStackTrace(); // el error aparece en la pestaña Output
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ex) {
                    return;
                }
            }
        }
    }
}
    

    private void reload() {
        List<String> rows = new ArrayList<>();
        for (Document document : getCollection().find()) {
            rows.add(document.toJson());
        }
        SwingUtilities.invokeLater(() -> {
            model.clear();
            model.addAll(rows);
        });
    }
}
