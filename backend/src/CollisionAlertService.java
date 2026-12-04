
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface CollisionAlertService extends Remote {

    String reportTelemetry(String deviceId,
                           double distanceCm,
                           double accelG) throws RemoteException;

    String getLatestStatus() throws RemoteException;

    CollisionEvent[] getTelemetryHistory() throws RemoteException;
}
