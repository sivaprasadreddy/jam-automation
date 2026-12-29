package dev.sivalabs.jam.curation;

public enum Category {
    JAVA_NEWS("Java news"),
    JAVA_TUTORIALS_AND_TIPS("Java tutorials and tips"),
    KOTLIN_CORNER("Kotlin corner"),
    AI("AI"),
    LANGUAGES_FRAMEWORKS_LIBRARIES_AND_TECHNOLOGIES("Languages, frameworks, libraries and technologies"),
    CONFERENCES_AND_EVENTS("Conferences and events"),
    CULTURE_AND_COMMUNITY("Culture and community");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
