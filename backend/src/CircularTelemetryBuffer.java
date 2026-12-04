
public class CircularTelemetryBuffer {
    private final CollisionEvent[] buffer;
    private int head = 0, count = 0;

    public CircularTelemetryBuffer(int capacity) {
        buffer = new CollisionEvent[capacity];
    }

    public synchronized void add(CollisionEvent event) {
        buffer[head] = event;
        head = (head + 1) % buffer.length;
        if (count < buffer.length) count++;
    }

    public synchronized CollisionEvent latest() {
        if (count == 0) return null;
        return buffer[(head - 1 + buffer.length) % buffer.length];
    }

    public synchronized CollisionEvent[] getAll() {
        CollisionEvent[] events = new CollisionEvent[count];

        for (int i = 0; i < count; i++) {
            events[i] = buffer[(head - count + i + buffer.length)
                    % buffer.length];
        }

        return events;
    }
}
