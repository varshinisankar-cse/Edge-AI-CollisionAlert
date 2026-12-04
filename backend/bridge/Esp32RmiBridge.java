import com.fazecast.jSerialComm.SerialPort;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.atomic.AtomicReference;

public class Esp32RmiBridge {

    private static final String POWERSHELL =
            "C:\\Windows\\System32\\WindowsPowerShell\\v1.0\\powershell.exe";

    private static final AtomicReference<String> pendingSpeech =
            new AtomicReference<>(null);

    private static volatile String spokenLevel = "";

    private static void startSpeechService() {
        Thread speechThread = new Thread(() -> {
            try {
                String command =
                        "Add-Type -AssemblyName System.Speech; " +
                        "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                        "while ($true) { " +
                        "$m = [Console]::In.ReadLine(); " +
                        "if ($null -eq $m) { break }; " +
                        "$s.SpeakAsyncCancelAll(); " +
                        "$s.SpeakAsync($m); " +
                        "}";

                Process process = new ProcessBuilder(
                        POWERSHELL, "-NoProfile", "-Command", command)
                        .redirectErrorStream(true)
                        .start();

                Thread outputReader = new Thread(() -> {
                    try (BufferedReader r = new BufferedReader(
                            new InputStreamReader(
                                    process.getInputStream(),
                                    StandardCharsets.UTF_8))) {
                        while (r.readLine() != null) {
                            // Drain PowerShell output to prevent process blocking.
                        }
                    } catch (Exception ignored) {
                    }
                });
                outputReader.setDaemon(true);
                outputReader.start();

                try (BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(
                                process.getOutputStream(),
                                StandardCharsets.UTF_8))) {

                    while (!Thread.currentThread().isInterrupted()) {
                        String message = pendingSpeech.getAndSet(null);

                        if (message == null) {
                            Thread.sleep(50);
                            continue;
                        }

                        writer.write(message);
                        writer.newLine();
                        writer.flush();
                    }
                }
            } catch (Exception e) {
                System.out.println("Voice service unavailable: " + e.getMessage());
            }
        }, "voice-alert-thread");

        speechThread.setDaemon(true);
        speechThread.start();
    }

    private static void updateVoice(String serverResponse) {
        String level;

        if (serverResponse.contains("Status=DANGER")) {
            level = "DANGER";
        } else if (serverResponse.contains("Status=SAFE")) {
            level = "SAFE";
        } else {
            return;
        }

        // Speak only when the state changes; there are only two voice states.
        if (!level.equals(spokenLevel)) {
            spokenLevel = level;

            if ("DANGER".equals(level)) {
                pendingSpeech.set("Danger. Object detected nearby. Please stop.");
            } else {
                pendingSpeech.set("Safe. No nearby obstacle detected.");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Registry registry =
                LocateRegistry.getRegistry("localhost", 1099);

        CollisionAlertService service =
                (CollisionAlertService) registry.lookup(
                        "CollisionAlertService");

        System.out.println("Connected to CollisionAlert RMI Server.");

        SerialPort port = SerialPort.getCommPort("COM3");
        port.setComPortParameters(
                115200, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        port.setComPortTimeouts(
                SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 1000, 0);

        if (!port.openPort()) {
            System.out.println("Could not open COM3. Check that Arduino Serial Monitor is closed.");
            return;
        }

        startSpeechService();

        System.out.println("ESP32 connected on COM3.");
        System.out.println("Waiting for sensor readings...");

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        port.getInputStream(), StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                String[] values = line.split(",");

                if (values.length != 3) {
                    System.out.println("Invalid serial line: " + line);
                    continue;
                }

                try {
                    String deviceId = values[0].trim();
                    double distanceCm = Double.parseDouble(values[1].trim());
                    double accelG = Double.parseDouble(values[2].trim());

                    String response = service.reportTelemetry(
                            deviceId, distanceCm, accelG);

                    // Terminal retains all three pieces of telemetry.
                    System.out.println(response);

                    // Voice follows the exact state returned by the server.
                    updateVoice(response);

                } catch (NumberFormatException e) {
                    System.out.println("Invalid sensor data: " + line);
                } catch (Exception e) {
                    System.out.println("Processing error: " + e.getMessage());
                }
            }
        } finally {
            port.closePort();
            System.out.println("ESP32 connection closed.");
        }
    }
}
