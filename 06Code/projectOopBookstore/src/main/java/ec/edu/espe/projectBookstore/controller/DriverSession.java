package ec.edu.espe.projectBookstore.controller;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public class DriverSession {

    private static Integer driverId;
    private static String driverName;

    private DriverSession() {
    }

    public static void start(int id, String name) {
        driverId = id;
        driverName = name;
    }

    public static int getDriverId() {
        return driverId;
    }

    public static String getDriverName() {
        return driverName;
    }

    public static boolean isActive() {
        return driverId != null;
    }

    public static void clear() {
        driverId = null;
        driverName = null;
    }
}
