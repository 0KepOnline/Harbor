package net.scenariopla.harbor.util;

import org.json.simple.parser.ContentHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;

public final class WorldsListReader implements ContentHandler {
    final Map<String, String> result = new LinkedHashMap<>();
    private int depth;
    private String currentKey;
    private List<String> idDamagePairItems;


    public Map<String, String> getResult() {
        return Collections.unmodifiableMap(result);
    }

    @Override
    public void startJSON() {
    }

    @Override
    public void endJSON() {
    }

    @Override
    public boolean startObject() throws IOException {
        if (++depth > 1) {
            throw new IOException("Nested objects instead of  are not allowed (" + currentKey + ")");
        }
        return true;
    }

    @Override
    public boolean endObject() {
        depth--;
        return true;
    }

    @Override
    public boolean startObjectEntry(String key) {
        currentKey = key;
        return true;
    }

    @Override
    public boolean endObjectEntry() {
        currentKey = null;
        return true;
    }

    @Override
    public boolean startArray() throws IOException {
        if (depth != 1 || currentKey == null) {
            throw new IOException("Worlds list must be a dictionary of directory names and id:damage pairs");
        }
        if (idDamagePairItems != null) {
            throw new IOException("Nested arrays are not allowed (" + currentKey + ")");
        }
        idDamagePairItems = new ArrayList<>(2);
        return true;
    }

    @Override
    public boolean endArray() throws IOException {
        if (idDamagePairItems == null) {
            return true;
        }
        int size = idDamagePairItems.size();
        if (size < 1 || size > 2) {
            throw new IOException("Value list must contain 1 or 2 elements: [id] or [id, damage], got "
                    + size + " (" + currentKey + ")");
        }
        String value = String.join(":", idDamagePairItems);
        idDamagePairItems = null;
        put(currentKey, value);
        return true;
    }

    @Override
    public boolean primitive(Object value) throws IOException {
        if (depth != 1 || currentKey == null) {
            throw new IOException("Worlds list must be a dictionary of directory names and id:damage pairs");
        }
        if (value == null) {
            throw new IOException("Missing id:damage pair for " + currentKey);
        }
        if (idDamagePairItems != null) {
            if (idDamagePairItems.size() >= 2) {
                throw new IOException("Value list must contain 1 or 2 elements (" + currentKey + ")");
            }
            idDamagePairItems.add(toNumberString(value));
        } else {
            put(currentKey, String.valueOf(value));
        }
        return true;
    }

    private String toNumberString(Object value) throws IOException {
        String text = String.valueOf(value);
        boolean valid = (value instanceof Long || value instanceof String)
                && !text.isEmpty()
                && text.chars().allMatch(c -> c >= '0' && c <= '9');
        if (!valid) {
            throw new IOException("List elements must be uints, got "
                    + text + " (" + currentKey + ")");
        }
        return text;
    }

    private void put(String key, String value) throws IOException {
        if (result.containsKey(key)) {
            throw new IOException("Duplicate found in worlds list: " + key);
        }
        result.put(key, value);
    }
}
