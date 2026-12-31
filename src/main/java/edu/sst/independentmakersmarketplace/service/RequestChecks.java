package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class RequestChecks {
    private RequestChecks() { }

    static String text(String value, String field, int min, int max) {
        if (value == null || value.trim().length() < min || value.trim().length() > max) {
            throw new InvalidRequestException(field, field + " must contain " + min + " to " + max + " characters");
        }
        return value.trim();
    }

    static String email(String value) {
        String email = text(value, "email", 3, 254).toLowerCase(Locale.ROOT);
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new InvalidRequestException("email", "email must be valid");
        }
        return email;
    }

    static List<String> tags(List<String> values) {
        if (values == null || values.size() > 10) {
            throw new InvalidRequestException("tags", "tags must contain 0 to 10 entries");
        }
        List<String> tags = new ArrayList<>();
        for (String value : values) {
            tags.add(text(value, "tags[" + tags.size() + "]", 1, 40));
        }
        return tags;
    }

    static Long positiveId(Long value, String field) {
        if (value == null || value <= 0) {
            throw new InvalidRequestException(field, field + " must be positive");
        }
        return value;
    }

    static String searchTag(String value) {
        return text(value, "tag", 1, 40);
    }

    static Pageable pageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page", "page must be nonnegative");
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("size", "size must be 1 to 100");
        }
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }
}
