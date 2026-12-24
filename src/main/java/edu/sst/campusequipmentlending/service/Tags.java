package edu.sst.campusequipmentlending.service;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** One normal form for tags, shared by writes and searches. */
final class Tags {

    private Tags() {
    }

    static String normalize(String tag) {
        return tag.strip().toLowerCase(Locale.ROOT);
    }

    static List<String> normalize(Collection<String> tags) {
        return tags.stream().map(Tags::normalize).distinct().toList();
    }

    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted().toList();
    }
}
