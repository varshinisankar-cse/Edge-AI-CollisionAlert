
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class CollisionTestClient {
    public static void main(String[] args) {
        try {
            Registry registry =
                LocateRegistry.getRegistry("192.168.0.4", 1099);

            CollisionAlertService service =
                (CollisionAlertService) registry.lookup("CollisionAlertService");

            String result =
                service.reportTelemetry("TEST_DEVICE", 25.0, 1.02);

            System.out.println("Server response: " + result);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
