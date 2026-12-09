package util;

import datastructures.MyArrayList;

/**
 * Json - a tiny helper for building JSON text by hand, so the project needs no libraries.
 *
 * Example:
 *   new Json().put("name", "Hoodie").put("price", 6400).build()
 *   -> {"name":"Hoodie","price":6400}
 */
public class Json {

    private final StringBuilder text = new StringBuilder("{");
    private boolean first = true;

    private void key(String key) {
        if (!first) {
            text.append(',');
        }
        first = false;
        text.append(quote(key)).append(':');
    }

    public Json put(String key, String value) {
        key(key);
        text.append(value == null ? "null" : quote(value));
        return this;
    }

    public Json put(String key, int value) {
        key(key);
        text.append(value);
        return this;
    }

    public Json put(String key, long value) {
        key(key);
        text.append(value);
        return this;
    }

    public Json put(String key, double value) {
        key(key);
        text.append(value);
        return this;
    }

    public Json put(String key, boolean value) {
        key(key);
        text.append(value);
        return this;
    }

    /** Puts JSON that is already built (an object or array) under a key. */
    public Json putRaw(String key, String rawJson) {
        key(key);
        text.append(rawJson == null ? "null" : rawJson);
        return this;
    }

    public Json putStrings(String key, String[] values) {
        key(key);
        text.append('[');
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                text.append(',');
            }
            text.append(quote(values[i]));
        }
        text.append(']');
        return this;
    }

    public String build() {
        return text + "}";
    }

    /** Joins already-built JSON pieces into a JSON array: [a,b,c] */
    public static String array(MyArrayList<String> rawItems) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rawItems.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(rawItems.get(i));
        }
        return sb.append(']').toString();
    }

    /** Turns a list of plain strings into a JSON array of strings. */
    public static String stringArray(MyArrayList<String> values) {
        MyArrayList<String> quoted = new MyArrayList<>();
        for (String value : values) {
            quoted.add(quote(value));
        }
        return array(quoted);
    }

    /** The same for a plain Java array. */
    public static String stringArray(String[] values) {
        MyArrayList<String> quoted = new MyArrayList<>();
        for (String value : values) {
            quoted.add(quote(value));
        }
        return array(quoted);
    }

    /** Wraps text in quotes and escapes special characters. */
    public static String quote(String value) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }
}
