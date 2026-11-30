package monlimar;

import java.util.ArrayList;
import java.util.Scanner;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;
import com.sun.net.httpserver.*;

// SimpleLostAndFound.java - SPLIT VERSION
// Original PDF logic kept: login, console menu, 2 seed items, startWebsite, /add, /claim, search.
// WHAT CHANGED: loginPage() and buildPage() that built HTML with StringBuilder are REMOVED.
// HTML is now in WebContent/index.html, CSS in WebContent/css/style.css, JS in WebContent/js/app.js.
// Java now only serves static files + JSON API: GET /api/items, POST /api/add, POST /api/claim
// Run: Right-click SimpleLostAndFound.java > Run As > Java Application, then open http://localhost:5000
public class SimpleLostAndFound {
    static ArrayList<Item> sharedItems;
    static String currentRole = "";
    static String currentName = "";
    static String currentId = "";

    static void login(Scanner sc) {
        System.out.println("--- Monlimar Login ---");
        System.out.println("1. Student");
        System.out.println("2. Employee");
        System.out.print("Are you a Student or an Employee? Choose 1 or 2: ");
        String c = sc.nextLine().trim();
        if (c.equals("2")) currentRole = "Employee";
        else currentRole = "Student";
        System.out.print("Enter Name: ");
        currentName = sc.nextLine();
        System.out.print("Enter School ID / Employee ID: ");
        currentId = sc.nextLine();
        System.out.println("Logged in as " + currentRole + " - " + currentName + " (" + currentId + ")");
    }

    public static void main(String[] args) {
        ArrayList<Item> items = new ArrayList<>();
        Scanner sc = new Scanner(System.in);
        login(sc);

        // Seed items - EXACTLY as in PDF
        items.add(new Item("Aquaflask", "Personal Belongings", "Blue bottle with name tag Mike", "2026-11-18"));
        items.add(new Item("Scientific Calculator", "Electronics", "Black Casio near JHS building", "2026-11-19"));
        sharedItems = items;
        startWebsite();

        while (true) {
            System.out.println("\n--- Monlimar Lost & Found ---");
            System.out.println("Logged in as: " + currentRole + " - " + currentName + " (" + currentId + ")");
            System.out.println("1. Search Item by Keyword");
            if (currentRole.equals("Employee")) {
                System.out.println("2. Add Found Item (Office)");
            }
            System.out.println("3. View All Items");
            if (currentRole.equals("Employee")) {
                System.out.println("4. Mark Item as Claimed");
            }
            System.out.println("5. Exit");
            System.out.print("Choose: ");
            String line = sc.nextLine().trim();
            if (line.isEmpty()) continue;
            int choice;
            try { choice = Integer.parseInt(line); } catch (Exception e) { System.out.println("Invalid choice."); continue; }

            if (choice == 1) {
                System.out.print("Enter keyword (e.g., blue, Mike, calculator): ");
                String key = sc.nextLine().toLowerCase();
                boolean foundAny = false;
                for (int i = 0; i < items.size(); i++) {
                    Item it = items.get(i);
                    if (it.name.toLowerCase().contains(key)
                            || it.category.toLowerCase().contains(key)
                            || it.description.toLowerCase().contains(key)) {
                        it.display(i + 1);
                        foundAny = true;
                    }
                }
                if (!foundAny) System.out.println("No matching items found.");
            } else if (choice == 2) {
                if (!currentRole.equals("Employee")) {
                    System.out.println("Only Employee can add items.");
                    continue;
                }
                System.out.print("Item name: ");
                String name = sc.nextLine();
                System.out.print("Category (Electronics / Personal Belongings / School Supplies): ");
                String category = sc.nextLine();
                System.out.print("Description (color, brand, name tag): ");
                String desc = sc.nextLine();
                System.out.print("Date found (YYYY-MM-DD): ");
                String date = sc.nextLine();
                while (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
                    System.out.print("Invalid date. Use YYYY-MM-DD: ");
                    date = sc.nextLine();
                }
                items.add(new Item(name, category, desc, date));
                System.out.println("Item added!");
            } else if (choice == 3) {
                for (int i = 0; i < items.size(); i++) {
                    items.get(i).display(i + 1);
                }
            } else if (choice == 4) {
                if (!currentRole.equals("Employee")) {
                    System.out.println("Only Employee can mark as claimed.");
                    continue;
                }
                System.out.print("Enter item number to mark as claimed: ");
                int num = Integer.parseInt(sc.nextLine()) - 1;
                if (num >= 0 && num < items.size()) {
                    items.get(num).claimed = true;
                    System.out.println("Marked as claimed.");
                } else {
                    System.out.println("Invalid item number.");
                }
            } else if (choice == 5) {
                System.out.println("Goodbye!");
                break;
            }
        }
        sc.close();
    }

    static void startWebsite() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(5000), 0);
            server.createContext("/", new WebHandler());
            server.setExecutor(null);
            server.start();
            System.out.println("Website running at http://localhost:5000");
        } catch (Exception e) {
            System.out.println("Website failed: " + e);
        }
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

            // --- JSON API (used by WebContent/js/app.js) ---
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
                // JS expects JSON, old form expects redirect - handle both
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

            // --- Static files: WebContent/index.html, css/style.css, js/app.js ---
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
            String loc = "/?role=" + URLEncoder.encode(p.getOrDefault("role",""), "UTF-8")
                    + "&name=" + URLEncoder.encode(p.getOrDefault("name",""), "UTF-8")
                    + "&id=" + URLEncoder.encode(p.getOrDefault("id",""), "UTF-8");
            ex.getResponseHeaders().set("Location", loc);
            ex.sendResponseHeaders(302, -1);
            ex.close();
        }
        private void serveStatic(HttpExchange ex, String path) throws IOException {
            if (path.equals("/")) path = "/index.html";
            // Try WebContent/ first (Eclipse project root), then fallback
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
