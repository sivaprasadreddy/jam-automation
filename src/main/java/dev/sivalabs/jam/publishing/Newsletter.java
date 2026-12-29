package dev.sivalabs.jam.publishing;

/** The Markdown text of an edition. The version changes with every save. */
record Newsletter(String content, long version) {}
