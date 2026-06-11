package data;

public enum DataDistribution {
    RANDOM("Random"),
    NEARLY_SORTED("NearlySorted"),
    REVERSED("Reversed");

    private final String displayName;

    DataDistribution(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
