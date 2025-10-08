import java.io.*;
import java.net.*;
import java.util.*;

// ---------- OBSERVER PATTERN ----------
interface RideObserver {
    void update(String status);
}

class Rider implements RideObserver {
    private String name;

    public Rider(String name) {
        this.name = name;
    }

    public void update(String status) {
        System.out.println("Notification for " + name + ": " + status);
    }
}

// ---------- STRATEGY PATTERN ----------
interface FareStrategy {
    double calculateFare(double distance, double time);
}

class NormalFare implements FareStrategy {
    public double calculateFare(double distance, double time) {
        return distance * 10 + time * 2;
    }
}

class SurgeFare implements FareStrategy {
    public double calculateFare(double distance, double time) {
        return (distance * 15 + time * 3);
    }
}

class DiscountedFare implements FareStrategy {
    public double calculateFare(double distance, double time) {
        return (distance * 8 + time * 1.5);
    }
}

// ---------- COMMAND PATTERN ----------
interface Command {
    String execute();
}

class BookRideCommand implements Command {
    private RideManager manager;
    private FareStrategy strategy;
    private double distance;
    private double time;

    public BookRideCommand(RideManager manager, FareStrategy strategy, double distance, double time) {
        this.manager = manager;
        this.strategy = strategy;
        this.distance = distance;
        this.time = time;
    }

    public String execute() {
        return manager.bookRide(strategy, distance, time);
    }
}

class CancelRideCommand implements Command {
    private RideManager manager;

    public CancelRideCommand(RideManager manager) {
        this.manager = manager;
    }

    public String execute() {
        return manager.cancelRide();
    }
}

// ---------- RECEIVER CLASS ----------
class RideManager {
    private List<RideObserver> observers = new ArrayList<>();
    private boolean isRideActive = false;

    public void addObserver(RideObserver observer) {
        observers.add(observer);
    }

    private void notifyObservers(String status) {
        for (RideObserver o : observers) {
            o.update(status);
        }
    }

    public String bookRide(FareStrategy strategy, double distance, double time) {
        double fare = strategy.calculateFare(distance, time);
        isRideActive = true;
        notifyObservers("Ride Booked! Estimated Fare: ₹" + fare);
        return "✅ Ride booked successfully!\nFare: ₹" + fare;
    }

    public String cancelRide() {
        if (!isRideActive) return "❌ No active ride to cancel.";
        isRideActive = false;
        notifyObservers("Ride Cancelled!");
        return "🚫 Ride has been cancelled!";
    }
}

// ---------- SIMPLE BACKEND SERVER ----------
public class RideApp {
    public static void main(String[] args) throws IOException {
        RideManager manager = new RideManager();
        Rider rider1 = new Rider("Pavan");
        manager.addObserver(rider1);

        // Create basic HTTP server
        ServerSocket serverSocket = new ServerSocket(8080);
        System.out.println("✅ Ride Server running at http://localhost:8080");

        while (true) {
            Socket socket = serverSocket.accept();
            new Thread(() -> handleRequest(socket, manager)).start();
        }
    }

    private static void handleRequest(Socket socket, RideManager manager) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))) {

            String requestLine = in.readLine();
            if (requestLine == null) return;
            String response = "";

            if (requestLine.contains("/book")) {
                Map<String, String> params = parseParams(requestLine);
                String type = params.get("fareType");
                double distance = Double.parseDouble(params.get("distance"));
                double time = Double.parseDouble(params.get("time"));

                FareStrategy strategy;
                if ("surge".equals(type)) strategy = new SurgeFare();
                else if ("discounted".equals(type)) strategy = new DiscountedFare();
                else strategy = new NormalFare();

                Command bookCmd = new BookRideCommand(manager, strategy, distance, time);
                response = bookCmd.execute();

            } else if (requestLine.contains("/cancel")) {
                Command cancelCmd = new CancelRideCommand(manager);
                response = cancelCmd.execute();
            } else {
                response = "Invalid endpoint.";
            }

            out.write("HTTP/1.1 200 OK\r\n");
            out.write("Content-Type: text/plain\r\n\r\n");
            out.write(response);
            out.flush();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Map<String, String> parseParams(String line) {
        Map<String, String> params = new HashMap<>();
        if (!line.contains("?")) return params;

        String query = line.substring(line.indexOf("?") + 1, line.indexOf("HTTP") - 1);
        for (String param : query.split("&")) {
            String[] pair = param.split("=");
            if (pair.length == 2) params.put(pair[0], pair[1]);
        }
        return params;
    }
}
