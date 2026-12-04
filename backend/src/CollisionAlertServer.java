
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CollisionAlertServer extends UnicastRemoteObject
        implements CollisionAlertService {

    private static final String DB_URL =
            "jdbc:mysql://database:3306/collision_db";

    private static final String DB_USER =
            System.getenv().getOrDefault("DB_USER", "root");

    private static final String DB_PASS =
            System.getenv().getOrDefault("DB_PASSWORD", "");

    private final CircularTelemetryBuffer history =
            new CircularTelemetryBuffer(50);

    private final ExecutorService databaseWriter =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "collision-database-writer");
                t.setDaemon(true);
                return t;
            });

    private String currentRiskLevel = "SAFE";

    protected CollisionAlertServer() throws RemoteException {
        super(1100);
    }

    private synchronized String classifyRisk(double distanceCm) {
        if (!Double.isFinite(distanceCm)
                || distanceCm <= 0 || distanceCm >= 999) {
            return currentRiskLevel;
        }

        if ("SAFE".equals(currentRiskLevel)) {
            if (distanceCm <= 100.0) {
                currentRiskLevel = "DANGER";
            }
        } else if (distanceCm > 110.0) {
            currentRiskLevel = "SAFE";
        }

        return currentRiskLevel;
    }

    @Override
    public synchronized String reportTelemetry(
            String deviceId, double distanceCm, double accelG)
            throws RemoteException {

        String riskLevel = classifyRisk(distanceCm);

        if (!Double.isFinite(distanceCm) || distanceCm <= 0
                || distanceCm >= 999 || !Double.isFinite(accelG)) {
            return formatStatus(riskLevel, distanceCm, accelG);
        }

        CollisionEvent event = new CollisionEvent(
                deviceId, distanceCm, accelG,
                riskLevel, System.currentTimeMillis()
        );

        history.add(event);
        databaseWriter.submit(() -> saveToMySQL(event));

        return formatStatus(riskLevel, distanceCm, accelG);
    }

    private String formatStatus(
            String riskLevel, double distanceCm, double accelG) {
        return "Status=" + riskLevel
                + " | Distance=" + String.format("%.2f", distanceCm) + "cm"
                + " | Accel=" + String.format("%.3f", accelG) + "g";
    }

    private void saveToMySQL(CollisionEvent event) {
        String sql = "INSERT INTO collision_events "
                + "(device_id, distance_cm, accel_g, risk_level, alert_sent) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(
                    DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, event.deviceId);
            ps.setDouble(2, event.distanceCm);
            ps.setDouble(3, event.accelG);
            ps.setString(4, event.riskLevel);
            ps.setBoolean(5, "DANGER".equals(event.riskLevel));
            ps.executeUpdate();

        } catch (Exception e) {
            System.err.println("DB insert error: " + e.getMessage());
        }
    }

    @Override
    public synchronized String getLatestStatus()
            throws RemoteException {

        CollisionEvent latest = history.latest();

        if (latest == null) {
            return "No telemetry received yet.";
        }

        return formatStatus(
                latest.riskLevel, latest.distanceCm, latest.accelG);
    }

    @Override
    public synchronized CollisionEvent[] getTelemetryHistory()
            throws RemoteException {
        return history.getAll();
    }

    public static void main(String[] args) throws Exception {

        System.setProperty(
                "java.rmi.server.hostname",
                System.getenv().getOrDefault("RMI_HOST", "localhost")
        );

        Registry registry = LocateRegistry.createRegistry(1099);

        CollisionAlertServer server = new CollisionAlertServer();

        registry.rebind("CollisionAlertService", server);

        // Start the HTTP API
        CollisionHttpServer.start(server);

        System.out.println("CollisionAlert RMI Server running.");
        System.out.println("Registry port: 1099");
        System.out.println("Service port: 1100");
        System.out.println("HTTP API port: 8081");
        System.out.println("Detection states: SAFE and DANGER");
    }
}
