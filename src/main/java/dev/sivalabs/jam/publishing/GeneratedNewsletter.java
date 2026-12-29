package dev.sivalabs.jam.publishing;

import java.util.List;

/** The texts written by AI. The application itself adds the links and the structure. */
record GeneratedNewsletter(String introduction, List<Entry> entries, String closingNote) {
    record Entry(long resourceId, String title, String summary) {}
}
