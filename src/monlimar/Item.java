package monlimar;

// Item.java - SPLIT from SimpleLostAndFound.java in the PDF
// Original fields + logic kept 1:1. Only added toJson() for the JS front-end.
public class Item {
    public String name, category, description, dateFound;
    public String imageData;
    public boolean claimed = false;

    public Item(String name, String category, String description, String dateFound) {
        this(name, category, description, dateFound, "");
    }

    public Item(String name, String category, String description, String dateFound, String imageData) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.dateFound = dateFound;
        this.imageData = (imageData == null) ? "" : imageData;
    }

    // Original console display - kept exactly
    public void display(int index) {
        String status = claimed ? "[CLAIMED]" : "[UNCLAIMED]";
        System.out.println(index + ". " + status + " " + name + " (" + category + ") - "
                + description + " | Found: " + dateFound);
    }

    // JSON for JS - escapes quotes / backslash / newline so imageData (data:image/...) stays valid
    public String toJson(int index) {
        return "{\"index\":" + index
                + ",\"name\":\"" + esc(name) + "\""
                + ",\"category\":\"" + esc(category) + "\""
                + ",\"description\":\"" + esc(description) + "\""
                + ",\"dateFound\":\"" + esc(dateFound) + "\""
                + ",\"claimed\":" + claimed
                + ",\"imageData\":\"" + esc(imageData) + "\"}";
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
