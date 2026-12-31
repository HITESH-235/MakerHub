package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

final class RequestNormalization {
    private RequestNormalization() { }

    static String trim(String value) {
        return value == null ? null : value.trim();
    }

    static List<String> trimTags(List<String> values) {
        return values == null ? null : values.stream().map(RequestNormalization::trim).toList();
    }
}
