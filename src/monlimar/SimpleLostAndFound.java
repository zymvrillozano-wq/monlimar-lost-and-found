package monlimar;

import java.util.ArrayList;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;
import com.sun.net.httpserver.*;

// Web-only Monlimar Lost & Found server.
// HTML, CSS, and JavaScript are served from WebContent; this class provides the JSON API.
public class SimpleLostAndFound {
    static ArrayList<Item> sharedItems;

    public static void main(String[] args) throws IOException {
        sharedItems = new ArrayList<>();
        sharedItems.add(new Item("Aquaflask", "Personal Belongings", "Blue bottle with name tag Mike", "2026-11-18"));
        sharedItems.add(new Item("Scientific Calculator", "Electronics", "Black Casio near JHS building", "2026-11-19"));

        // Render provides PORT; 10000 is a convenient local/default fallback.
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "10000"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new WebHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Website running on port " + port);
    }

    static class WebHandler implements HttpHandler {
        public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            String query = ex.getRequestURI().getRawQuery();
            if (query == null) query = "";
            String method = ex.getRequestMethod();
            if (method.equalsIgnoreCase("POST")) {
                try {
                    String body = new String(ex.getRequestBody().readAllBytes(), "UTF-8");
                    if (body != null && !body.isEmpty()) query = body;
                } catch (Exception e) {}
            }
            Map<String, String> params = getParams(query);

            // JSON API (used by WebContent/js/app.js)
            if (path.equals("/api/items")) {
                String key = params.getOrDefault("search", "").toLowerCase();
                StringBuilder sb = new StringBuilder();
                sb.append("[");
                boolean first = true;
                for (int i = 0; i < sharedItems.size(); i++) {
                    Item it = sharedItems.get(i);
                    if (!key.isEmpty()) {
                        String all = (it.name + " " + it.category + " " + it.description).toLowerCase();
                        if (!all.contains(key)) continue;
                    }
                    if (!first) sb.append(",");
                    sb.append(it.toJson(i + 1));
                    first = false;
                }
                sb.append("]");
                sendJson(ex, sb.toString());
                return;
            }

            if (path.equals("/api/add") || path.equals("/add")) {
                String role = params.getOrDefault("role", "");
                if (!role.equals("Employee")) { sendText(ex, 403, "Only Employee can add items."); return; }
                String name2 = params.get("name2");
                if (name2 != null && !name2.isEmpty()) {
                    String img = params.getOrDefault("image", "");
                    if (img.startsWith("data:image")) img = img.replace(" ", "+");
                    sharedItems.add(new Item(name2, params.get("category"), params.get("description"), params.get("date"), img));
                }
                if (path.equals("/api/add")) { sendJson(ex, "{\"ok\":true}"); }
                else { redirect(ex, params); }
                return;
            }

            if (path.equals("/api/claim") || path.equals("/claim")) {
                String role = params.getOrDefault("role", "");
                if (!role.equals("Employee")) { sendText(ex, 403, "Only Employee can mark as claimed."); return; }
                try {
                    int num = Integer.parseInt(params.get("num")) - 1;
                    if (num >= 0 && num < sharedItems.size()) sharedItems.get(num).claimed = true;
                } catch (Exception e) {}
                if (path.equals("/api/claim")) { sendJson(ex, "{\"ok\":true}"); }
                else { redirect(ex, params); }
                return;
            }

            // Static files: WebContent/index.html, css/style.css, and js/app.js
            serveStatic(ex, path);
        }

        private void sendJson(HttpExchange ex, String json) throws IOException {
            byte[] b = json.getBytes("UTF-8");
            ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            ex.sendResponseHeaders(200, b.length);
            OutputStream os = ex.getResponseBody();
            os.write(b); os.close();
        }
        private void sendText(HttpExchange ex, int code, String msg) throws IOException {
            byte[] b = msg.getBytes("UTF-8");
            ex.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            ex.sendResponseHeaders(code, b.length);
            OutputStream os = ex.getResponseBody();
            os.write(b); os.close();
        }
        private void redirect(HttpExchange ex, Map<String, String> p) throws IOException {
            String loc = "/?role=" + URLEncoder.encode(p.getOrDefault("role", ""), "UTF-8")
                    + "&name=" + URLEncoder.encode(p.getOrDefault("name", ""), "UTF-8")
                    + "&id=" + URLEncoder.encode(p.getOrDefault("id", ""), "UTF-8");
            ex.getResponseHeaders().set("Location", loc);
            ex.sendResponseHeaders(302, -1);
            ex.close();
        }
        private void serveStatic(HttpExchange ex, String path) throws IOException {
            if (path.equals("/")) path = "/index.html";
            Path[] tries = { Paths.get("WebContent" + path), Paths.get("WebContent/index.html") };
            Path file = tries[0];
            if (!Files.exists(file)) file = tries[1];
            byte[] bytes = Files.readAllBytes(file);
            String ct = "text/html; charset=UTF-8";
            if (path.endsWith(".css")) ct = "text/css; charset=UTF-8";
            if (path.endsWith(".js")) ct = "application/javascript; charset=UTF-8";
            ex.getResponseHeaders().set("Content-Type", ct);
            ex.sendResponseHeaders(200, bytes.length);
            OutputStream os = ex.getResponseBody();
            os.write(bytes); os.close();
        }
    }

    static Map<String, String> getParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query.equals("")) return map;
        String[] pairs = query.split("&");
        for (String p : pairs) {
            String[] kv = p.split("=", 2);
            try {
                String k = URLDecoder.decode(kv[0], "UTF-8");
                String v = kv.length > 1 ? URLDecoder.decode(kv[1], "UTF-8") : "";
                map.put(k, v);
            } catch (Exception e) {}
        }
        return map;
    }
}
