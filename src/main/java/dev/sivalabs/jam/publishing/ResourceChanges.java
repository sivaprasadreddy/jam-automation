package dev.sivalabs.jam.publishing;

import java.util.List;

/** The URLs of the resources added to and removed from an edition since its draft was generated. */
record ResourceChanges(List<String> added, List<String> removed) {
    public boolean isEmpty() {
        return added.isEmpty() && removed.isEmpty();
    }
}
