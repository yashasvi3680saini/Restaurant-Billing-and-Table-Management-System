import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Main.java
 * Launches an embedded Java HTTP server on port 8080 that serves the frontend
 * files from ./public (or ./index.html) and exposes REST API endpoints backed
 * by RestaurantService.
 */
public class Main {
    private static final RestaurantService service = new RestaurantService();

    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/state", Main::handleState);
        server.createContext("/api/reset", Main::handleReset);
        server.createContext("/api/menu", Main::handleMenu);
        server.createContext("/api/tables", Main::handleTables);
        server.createContext("/api/orders", Main::handleOrders);
        server.createContext("/api/kds", Main::handleKds);
        server.createContext("/api/bills", Main::handleBills);
        server.createContext("/api/reports/csv", Main::handleCsvExport);

        server.createContext("/", Main::handleStaticFiles);

        server.setExecutor(null);
        server.start();
        System.out.println("====================================================");
        System.out.println(" DineFlow POS Java Server running at:");
        System.out.println(" http://localhost:" + port);
        System.out.println("====================================================");
    }

    private static void handleState(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        sendJson(ex, 200, service.getFullStateJson());
    }

    private static void handleReset(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        service.seedInitialData();
        sendJson(ex, 200, service.getFullStateJson());
    }

    private static void handleMenu(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        try {
            Map<String, String> params = parseParams(ex);
            String action = params.getOrDefault("action", "create");
            if ("delete".equalsIgnoreCase(action)) {
                service.deleteMenuItem(params.get("id"));
            } else if ("update".equalsIgnoreCase(action)) {
                service.updateMenuItem(
                    params.get("id"),
                    params.get("name"),
                    params.get("category"),
                    Double.parseDouble(params.get("price")),
                    Boolean.parseBoolean(params.getOrDefault("veg", "true")),
                    Integer.parseInt(params.getOrDefault("stock", "20")),
                    Boolean.parseBoolean(params.getOrDefault("available", "true"))
                );
            } else {
                service.addMenuItem(
                    params.get("name"),
                    params.get("category"),
                    Double.parseDouble(params.get("price")),
                    Boolean.parseBoolean(params.getOrDefault("veg", "true")),
                    Integer.parseInt(params.getOrDefault("stock", "20"))
                );
            }
            sendJson(ex, 200, service.getFullStateJson());
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"" + MenuItem.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleTables(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        try {
            Map<String, String> params = parseParams(ex);
            String action = params.getOrDefault("action", "add");
            switch (action.toLowerCase()) {
                case "reserve":
                    service.reserveTable(
                        params.get("tableId"),
                        params.get("customerName"),
                        params.getOrDefault("phone", ""),
                        Integer.parseInt(params.getOrDefault("guests", "2")),
                        params.getOrDefault("time", "20:00"),
                        params.getOrDefault("notes", "")
                    );
                    break;
                case "cancel":
                    service.cancelReservation(params.get("tableId"));
                    break;
                case "transfer":
                    service.transferOrMergeTable(params.get("sourceTableId"), params.get("targetTableId"));
                    break;
                default:
                    service.addTable(
                        params.get("name"),
                        Integer.parseInt(params.getOrDefault("capacity", "4")),
                        params.getOrDefault("zone", "Main Hall")
                    );
            }
            sendJson(ex, 200, service.getFullStateJson());
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"" + MenuItem.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleOrders(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        try {
            Map<String, String> params = parseParams(ex);
            service.createOrUpdateOrder(
                params.get("tableId"),
                params.get("customerName"),
                params.get("menuItemId"),
                Integer.parseInt(params.getOrDefault("qty", "1")),
                params.getOrDefault("notes", "")
            );
            sendJson(ex, 200, service.getFullStateJson());
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"" + MenuItem.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleKds(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        try {
            Map<String, String> params = parseParams(ex);
            service.updateKdsStatus(params.get("orderId"), params.get("status"));
            sendJson(ex, 200, service.getFullStateJson());
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"" + MenuItem.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleBills(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        try {
            Map<String, String> params = parseParams(ex);
            Bill bill = service.settleBill(
                params.get("orderId"),
                params.getOrDefault("discountCode", "NONE"),
                Double.parseDouble(params.getOrDefault("customDiscountVal", "0")),
                Double.parseDouble(params.getOrDefault("taxRatePercent", "5")),
                Boolean.parseBoolean(params.getOrDefault("includeServiceCharge", "false")),
                Integer.parseInt(params.getOrDefault("splitWays", "1")),
                params.getOrDefault("paymentMethod", "CASH")
            );
            sendJson(ex, 200, "{\"bill\":" + bill.toJson() + ",\"state\":" + service.getFullStateJson() + "}");
        } catch (Exception e) {
            sendJson(ex, 400, "{\"error\":\"" + MenuItem.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleCsvExport(HttpExchange ex) throws IOException {
        if (handleCorsPreflight(ex)) return;
        byte[] bytes = service.exportSalesCsv().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/csv; charset=UTF-8");
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"dineflow-sales-report.csv\"");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleStaticFiles(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if ("/".equals(reqPath)) reqPath = "/index.html";

        Path candidate = Paths.get("public" + reqPath);
        if (!Files.exists(candidate)) {
            candidate = Paths.get("." + reqPath);
        }

        if (Files.exists(candidate) && !Files.isDirectory(candidate)) {
            String mime = reqPath.endsWith(".css") ? "text/css"
                        : reqPath.endsWith(".js") ? "application/javascript"
                        : "text/html; charset=UTF-8";
            byte[] data = Files.readAllBytes(candidate);
            ex.getResponseHeaders().set("Content-Type", mime);
            ex.sendResponseHeaders(200, data.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(data);
            }
        } else {
            String msg = "404 Not Found — Place index.html in ./public/index.html or ./index.html";
            ex.sendResponseHeaders(404, msg.length());
            try (OutputStream os = ex.getResponseBody()) {
                os.write(msg.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private static boolean handleCorsPreflight(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private static Map<String, String> parseParams(HttpExchange ex) throws IOException {
        Map<String, String> map = new HashMap<>();
        String query = ex.getRequestURI().getRawQuery();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        parseFormEncoded(query, map);
        parseFormEncoded(body, map);
        return map;
    }

    private static void parseFormEncoded(String raw, Map<String, String> map) {
        if (raw == null || raw.isBlank()) return;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                map.put(
                    URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(kv[1], StandardCharsets.UTF_8)
                );
            }
        }
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
