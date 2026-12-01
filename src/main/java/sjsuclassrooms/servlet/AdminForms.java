package sjsuclassrooms.servlet;

public final class AdminForms {
    private AdminForms() {}

    static int id(String value) {
        try {
            int id = Integer.parseInt(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {}
        throw new IllegalArgumentException("Enter a positive whole number.");
    }

    static String text(String value, int max, boolean required) {
        String text = value == null ? "" : value.replaceAll("^[\\p{Z}\\s]+|[\\p{Z}\\s]+$", "");
        if (required && text.isEmpty()) throw new IllegalArgumentException("Complete the required fields.");
        for (int i = 0; i < text.length(); i++) {
            char letter = text.charAt(i);
            if (Character.isISOControl(letter) && letter != '\n' && letter != '\r' && letter != '\t') {
                throw new IllegalArgumentException("Text contains an invalid character.");
            }
        }
        if (text.length() > max) throw new IllegalArgumentException("Text is limited to " + max + " characters.");
        return text;
    }

    public static String html(Object value) {
        return value == null ? "" : value.toString().replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
