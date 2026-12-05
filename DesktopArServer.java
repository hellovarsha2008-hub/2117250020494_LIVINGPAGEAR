import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Pure Java local web server for Living Page AR.
 * Serves the docs/ 3D AR Anatomy website on http://localhost:8080
 * so the laptop webcam opens automatically in a secure browser context.
 *
 * Run with: java DesktopArServer.java
 */
public class DesktopArServer {
    private static final int PORT = 8080;

    public static void main(String[] args) throws Exception {
        Path docsDir = Paths.get("docs").toAbsolutePath().normalize();
        if (!Files.isDirectory(docsDir)) {
            System.err.println("Error: docs/ folder not found at " + docsDir);
            System.exit(1);
        }

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", exchange -> handleRequest(exchange, docsDir));
        server.setExecutor(null);
        server.start();

        String url = "http://localhost:" + PORT + "/";
        System.out.println("Living Page AR server running at: " + url);
        System.out.println("Press Ctrl+C to stop.");

        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(new URI(url));
        }
    }

    private static void handleRequest(HttpExchange exchange, Path docsDir) throws IOException {
        String rawPath = exchange.getRequestURI().getPath();
        if ("/".equals(rawPath) || rawPath.isEmpty()) {
            rawPath = "/index.html";
        }
        Path file = docsDir.resolve(rawPath.substring(1)).normalize();
        if (!file.startsWith(docsDir) || !Files.isRegularFile(file)) {
            byte[] msg = "404 Not Found".getBytes();
            exchange.sendResponseHeaders(404, msg.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(msg);
            }
            return;
        }

        String contentType = getMimeType(file.getFileName().toString());
        byte[] bytes = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String getMimeType(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=UTF-8";
        if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
        if (lower.endsWith(".glb")) return "model/gltf-binary";
        if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
        return "application/octet-stream";
    }
}
