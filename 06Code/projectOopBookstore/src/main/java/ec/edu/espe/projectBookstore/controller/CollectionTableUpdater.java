/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;
import com.mongodb.client.MongoChangeStreamCursor;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import ec.edu.espe.projectBookstore.GraphicalUserInterface.MongoConnection;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.bson.Document;

/**
 *
 * @author Michael
 */

public class CollectionTableUpdater {

    private final String collectionName;
    private final String[] fields;     
    private final DefaultTableModel model;
    private volatile boolean running = false;
    private volatile MongoChangeStreamCursor<ChangeStreamDocument<Document>> openStream;

    public CollectionTableUpdater(JTable table, String collectionName,
                                  String[] fields, String[] headers) {
        this.collectionName = collectionName;
        this.fields = fields;
        this.model = new DefaultTableModel(headers, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; 
            }
        };
        table.setModel(model);
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        Thread watcher = new Thread(this::watch, "mongo-watcher-" + collectionName);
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
                reload();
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
                    e.printStackTrace();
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
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        for (Document document : getCollection().find()) {
            Object[] row = new Object[fields.length];
            for (int i = 0; i < fields.length; i++) {
                row[i] = document.get(fields[i]);
            }
            rows.add(row);
        }
        SwingUtilities.invokeLater(() -> {
            model.setRowCount(0);
            for (Object[] row : rows) {
                model.addRow(row);
            }
        });
    }
}