
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class CollisionHttpServer {

    public static void start(CollisionAlertService service)
            throws Exception {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("0.0.0.0", 8081), 0);

        server.createContext("/api/status", exchange -> {
            String status = service.getLatestStatus();
            send(exchange, status);
        });

        server.createContext("/api/history", exchange -> {

            CollisionEvent[] events =
                    service.getTelemetryHistory();

            StringBuilder json = new StringBuilder("[");

            for (int i = 0; i < events.length; i++) {

                CollisionEvent e = events[i];

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                    .append("\"deviceId\":\"").append(e.deviceId).append("\",")
                    .append("\"distanceCm\":").append(e.distanceCm).append(",")
                    .append("\"accelG\":").append(e.accelG).append(",")
                    .append("\"riskLevel\":\"").append(e.riskLevel).append("\",")
                    .append("\"timestampMs\":").append(e.timestampMs)
                    .append("}");
            }

            json.append("]");

            send(exchange, json.toString());
        });

        server.start();

        System.out.println("HTTP API running on port 8081");
    }

    private static void send(
            HttpExchange exchange, String response)
            throws java.io.IOException {

        byte[] data =
                response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*");

        exchange.sendResponseHeaders(200, data.length);

        try (OutputStream output =
                     exchange.getResponseBody()) {
            output.write(data);
        }
    }
}
