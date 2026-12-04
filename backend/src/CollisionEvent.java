
import java.io.Serializable;

public class CollisionEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    public String deviceId;
    public double distanceCm;
    public double accelG;
    public String riskLevel;
    public long timestampMs;

    public CollisionEvent(String deviceId, double distanceCm,
                          double accelG, String riskLevel,
                          long timestampMs) {

        this.deviceId = deviceId;
        this.distanceCm = distanceCm;
        this.accelG = accelG;
        this.riskLevel = riskLevel;
        this.timestampMs = timestampMs;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public double getDistanceCm() {
        return distanceCm;
    }

    public double getAccelG() {
        return accelG;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public long getTimestampMs() {
        return timestampMs;
    }
}
