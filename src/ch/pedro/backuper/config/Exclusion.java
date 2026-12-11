package ch.pedro.backuper.config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class Exclusion {
    private final String wildcard;
    private final Pattern pattern;

    public Exclusion(String wildcard) {
        this.wildcard = wildcard;
        List<String> parts = new ArrayList<>();
        for (String literal : wildcard.split("\\*", -1)) {
            parts.add(literal.isEmpty() ? "" : Pattern.quote(literal));
        }
        pattern = Pattern.compile(String.join(".*", parts));
    }

    public boolean matches(String filename) {
        return pattern.matcher(filename).matches();
    }

    public String getWildcard() {
        return wildcard;
    }
}
