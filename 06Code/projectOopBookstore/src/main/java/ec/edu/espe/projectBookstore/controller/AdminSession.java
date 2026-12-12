package ec.edu.espe.projectBookstore.controller;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class AdminSession {

    private static Object adminId;
    private static String adminName;

    private AdminSession() { }

    public static void start(Object id, String name) {
        adminId = id;
        adminName = name;
    }

    public static Object getAdminId() { return adminId; }

    public static String getAdminName() { return adminName; }

    public static boolean isActive() { return adminId != null; }

    public static void clear() {
        adminId = null;
        adminName = null;
    }
}
