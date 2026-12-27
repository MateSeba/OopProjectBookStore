/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.espe.projectBookstore.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JFrame;

/**
 *
 * @author Michael
 */
public class WindowManager {
    private static final Map<Class<?>, JFrame> OPEN = new HashMap<>();
    public static <T extends JFrame> T open(Class<T> type, Supplier<T> factory) {
        JFrame current = OPEN.get(type);
        if (current != null && current.isDisplayable()) {
            current.setExtendedState(current.getExtendedState() & ~JFrame.ICONIFIED);
            current.toFront();
            current.requestFocus();
            return type.cast(current);
        }
        OPEN.values().forEach(JFrame::dispose);
        OPEN.clear();
        T created = factory.get();
        OPEN.put(type, created);
        created.setVisible(true);
        return created;
    }
}
