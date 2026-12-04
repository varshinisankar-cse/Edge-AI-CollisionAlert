import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class CollisionDashboard extends JFrame {

    private final JLabel statusValue = new JLabel("WAITING", SwingConstants.CENTER);
    private final JLabel distanceValue = new JLabel("-- cm", SwingConstants.CENTER);
    private final JLabel accelValue = new JLabel("-- g", SwingConstants.CENTER);
    private final JLabel connectionValue = new JLabel("Connecting...", SwingConstants.CENTER);
    private final JLabel deviceValue = new JLabel("Device: Waiting for data", SwingConstants.CENTER);

    private CollisionAlertService service;
    private final Timer timer;
    private boolean requestRunning = false;
    private long lastTimestamp = -1;

    private static final Color GREEN = new Color(22, 140, 65);
    private static final Color RED = new Color(190, 35, 35);
    private static final Color DARK = new Color(245, 247, 250);

    public CollisionDashboard() {
        setTitle("Edge Collision Alert");
        setSize(650, 430);
        setMinimumSize(new Dimension(520, 350));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        main.setBackground(DARK);

        JLabel title = new JLabel("EDGE COLLISION ALERT", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 25));
        main.add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(3, 1, 8, 8));
        center.setBackground(DARK);

        statusValue.setOpaque(true);
        statusValue.setBackground(new Color(225, 235, 225));
        statusValue.setForeground(GREEN);
        statusValue.setFont(new Font("Arial", Font.BOLD, 48));
        center.add(statusValue);

        distanceValue.setFont(new Font("Arial", Font.BOLD, 25));
        center.add(distanceValue);

        accelValue.setFont(new Font("Arial", Font.PLAIN, 20));
        center.add(accelValue);

        main.add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(2, 1, 4, 4));
        bottom.setBackground(DARK);
        connectionValue.setFont(new Font("Arial", Font.BOLD, 14));
        deviceValue.setFont(new Font("Arial", Font.PLAIN, 14));
        bottom.add(connectionValue);
        bottom.add(deviceValue);
        main.add(bottom, BorderLayout.SOUTH);

        setContentPane(main);

        timer = new Timer(500, e -> refreshData());
        timer.start();
    }

    private void refreshData() {
        if (requestRunning) {
            return;
        }

        requestRunning = true;

        new SwingWorker<CollisionEvent[], Void>() {
            @Override
            protected CollisionEvent[] doInBackground() throws Exception {
                if (service == null) {
                    Registry registry =
                            LocateRegistry.getRegistry("localhost", 1099);
                    service = (CollisionAlertService)
                            registry.lookup("CollisionAlertService");
                }
                return service.getTelemetryHistory();
            }

            @Override
            protected void done() {
                try {
                    CollisionEvent[] events = get();
                    connectionValue.setText("RMI: Connected");

                    if (events != null && events.length > 0) {
                        CollisionEvent latest = events[events.length - 1];

                        if (latest.timestampMs != lastTimestamp) {
                            lastTimestamp = latest.timestampMs;
                            updateDisplay(latest);
                        }
                    }
                } catch (Exception e) {
                    service = null;
                    connectionValue.setText("RMI: Disconnected");
                } finally {
                    requestRunning = false;
                }
            }
        }.execute();
    }

    private void updateDisplay(CollisionEvent event) {
        distanceValue.setText(String.format("Distance: %.2f cm", event.distanceCm));
        accelValue.setText(String.format("Acceleration: %.3f g", event.accelG));
        deviceValue.setText("Device: " + event.deviceId);

        if ("DANGER".equals(event.riskLevel)) {
            statusValue.setText("DANGER");
            statusValue.setForeground(RED);
            statusValue.setBackground(new Color(250, 225, 225));
        } else {
            statusValue.setText("SAFE");
            statusValue.setForeground(GREEN);
            statusValue.setBackground(new Color(225, 240, 225));
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                new CollisionDashboard().setVisible(true));
    }
}
