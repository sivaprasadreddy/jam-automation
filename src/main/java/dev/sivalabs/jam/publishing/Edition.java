package dev.sivalabs.jam.publishing;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The edition month is stored as the first day of that month. */
record Edition(long id, LocalDate editionMonth, String status, long resourceCount, LocalDateTime createdAt) {
    private static final DateTimeFormatter MONTH_AND_YEAR = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);

    public String title() {
        return "Java Annotated Monthly – " + MONTH_AND_YEAR.format(editionMonth);
    }
}
