package com.crunchy.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Hand-written CSV encoder/decoder for Item. Format: name,quantity,price (no header). */
public final class CsvCodec {
    private static final Pattern PRICE = Pattern.compile("\\d{1,9}(\\.\\d{1,2})?");
    private static final Pattern QTY = Pattern.compile("\\d{1,7}");

    private CsvCodec() {}

    public static String encode(Item item) {
        return quote(item.name()) + "," + item.quantity() + "," + item.price();
    }

    private static String quote(String s) {
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0
                || s.startsWith(" ") || s.endsWith(" ")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static Item decode(String line, int lineNo) throws CorruptDataException {
        List<String> f = split(line, lineNo);
        if (f.size() != 3) {
            throw new CorruptDataException("Line " + lineNo + ": expected 3 fields but found " + f.size());
        }
        String name = f.get(0);
        if (name.isBlank()) {
            throw new CorruptDataException("Line " + lineNo + ": item name is empty");
        }
        String qty = f.get(1).trim();
        if (!QTY.matcher(qty).matches()) {
            throw new CorruptDataException("Line " + lineNo + ": quantity is not a valid whole number");
        }
        String price = f.get(2).trim();
        if (!PRICE.matcher(price).matches()) {
            throw new CorruptDataException("Line " + lineNo + ": price is not a valid amount");
        }
        return new Item(name, Integer.parseInt(qty), price);
    }

    /** RFC-4180 style splitter: quoted fields, "" is an escaped quote. */
    private static List<String> split(String line, int lineNo) throws CorruptDataException {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        boolean wasQuoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                if (cur.length() > 0 || wasQuoted) {
                    throw new CorruptDataException("Line " + lineNo + ": stray quote inside a field");
                }
                inQuotes = true;
                wasQuoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
                wasQuoted = false;
            } else {
                if (wasQuoted) {
                    throw new CorruptDataException("Line " + lineNo + ": text after closing quote");
                }
                cur.append(c);
            }
        }
        if (inQuotes) {
            throw new CorruptDataException("Line " + lineNo + ": unterminated quote");
        }
        out.add(cur.toString());
        return out;
    }
}
