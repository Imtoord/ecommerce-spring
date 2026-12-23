package com.tarek.ecommerce.util;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of the Node ApiFeatures helper: pagination, sorting, field selection,
 * equality/range filtering (price[gte]=100) and keyword search over one entity.
 *
 * Query parameters used by the Node API keep working here:
 *   ?page=2&limit=10&sort=-createdAt,price&fields=title,price&keyword=backpack
 *   ?price[gte]=100&price[lte]=200&category=3&quantity[gt]=0
 */
public final class ApiFeatures {

    private static final Set<String> RESERVED = Set.of("page", "limit", "sort", "fields", "keyword");
    private static final Pattern BRACKET = Pattern.compile("^(.+)\\[(gte|gt|lte|lt|ne|eq|like|regex)\\]$");
    private static final Pattern DOTTED = Pattern.compile("^(.+)\\.(gte|gt|lte|lt|ne|eq|like|regex)$");

    private final Map<String, String[]> params;
    private final String defaultSort;

    /** Spring hands request parameters over as a MultiValueMap; the filters want arrays. */
    public static Map<String, String[]> from(org.springframework.util.MultiValueMap<String, String> params) {
        Map<String, String[]> result = new java.util.LinkedHashMap<>();
        if (params != null) {
            params.forEach((key, values) -> result.put(key, values.toArray(new String[0])));
        }
        return result;
    }

    public ApiFeatures(Map<String, String[]> params) {
        this(params, "createdAt");
    }

    /** @param defaultSortField column used when ?sort= is absent; entities without createdAt pass "id" */
    public ApiFeatures(Map<String, String[]> params, String defaultSortField) {
        this.params = params == null ? Map.of() : params;
        this.defaultSort = defaultSortField;
    }

    public int page() {
        return intParam("page", 1);
    }

    /** The Node default is 100 documents per page. */
    public int limit() {
        return intParam("limit", 100);
    }

    public Pageable pageable() {
        return PageRequest.of(Math.max(page() - 1, 0), Math.max(limit(), 1), sort());
    }

    public Sort sort() {
        String raw = first("sort");
        if (raw == null || raw.isBlank()) {
            return Sort.by(Sort.Direction.DESC, defaultSort);
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (String token : raw.split(",")) {
            String field = token.trim();
            if (field.isEmpty()) {
                continue;
            }
            Sort.Direction direction = Sort.Direction.ASC;
            if (field.startsWith("-")) {
                direction = Sort.Direction.DESC;
                field = field.substring(1);
            } else if (field.contains(":")) {
                String[] parts = field.split(":", 2);
                field = parts[0];
                direction = "desc".equalsIgnoreCase(parts[1]) ? Sort.Direction.DESC : Sort.Direction.ASC;
            }
            orders.add(new Sort.Order(direction, field));
        }
        return orders.isEmpty() ? Sort.by(Sort.Direction.DESC, defaultSort) : Sort.by(orders);
    }

    public String keyword() {
        return first("keyword");
    }

    /** Comma separated list from ?fields=title,price, or empty when the parameter is absent. */
    public List<String> fields() {
        String raw = first("fields");
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public <T> Specification<T> specification() {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            params.forEach((rawKey, values) -> {
                if (RESERVED.contains(rawKey) || values == null || values.length == 0) {
                    return;
                }
                String field = rawKey;
                String operator = "eq";
                Matcher bracket = BRACKET.matcher(rawKey);
                Matcher dotted = DOTTED.matcher(rawKey);
                if (bracket.matches()) {
                    field = bracket.group(1);
                    operator = bracket.group(2);
                } else if (dotted.matches()) {
                    field = dotted.group(1);
                    operator = dotted.group(2);
                }
                for (String value : values) {
                    Predicate predicate = predicateFor(root, cb, field, operator, value);
                    if (predicate != null) {
                        predicates.add(predicate);
                    }
                }
            });
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private <T> Predicate predicateFor(Root<T> root, CriteriaBuilder cb, String field, String operator, String value) {
        Path<?> path = resolve(root, field);
        if (path == null || value == null) {
            return null;
        }
        Class<?> type = path.getJavaType();

        if ("like".equals(operator) || "regex".equals(operator)) {
            Expression<String> expression = path.as(String.class);
            return cb.like(cb.lower(expression), "%" + value.toLowerCase(Locale.ROOT) + "%");
        }

        if (type.equals(String.class)) {
            return "ne".equals(operator)
                    ? cb.notEqual(path, value)
                    : cb.equal(cb.lower(path.as(String.class)), value.toLowerCase(Locale.ROOT));
        }

        if (type.equals(Boolean.class) || type.equals(boolean.class)) {
            return cb.equal(path, Boolean.parseBoolean(value));
        }

        if (Number.class.isAssignableFrom(box(type))) {
            BigDecimal number;
            try {
                number = new BigDecimal(value);
            } catch (NumberFormatException ex) {
                return null;
            }
            Expression<BigDecimal> expression = path.as(BigDecimal.class);
            return switch (operator) {
                case "gte" -> cb.greaterThanOrEqualTo(expression, number);
                case "gt" -> cb.greaterThan(expression, number);
                case "lte" -> cb.lessThanOrEqualTo(expression, number);
                case "lt" -> cb.lessThan(expression, number);
                case "ne" -> cb.notEqual(path, convert(path.getJavaType(), value));
                default -> cb.equal(path, convert(path.getJavaType(), value));
            };
        }

        if (type.equals(Instant.class)) {
            try {
                Instant instant = Instant.parse(value);
                return switch (operator) {
                    case "gte" -> cb.greaterThanOrEqualTo(path.as(Instant.class), instant);
                    case "gt" -> cb.greaterThan(path.as(Instant.class), instant);
                    case "lte" -> cb.lessThanOrEqualTo(path.as(Instant.class), instant);
                    case "lt" -> cb.lessThan(path.as(Instant.class), instant);
                    case "ne" -> cb.notEqual(path, instant);
                    default -> cb.equal(path, instant);
                };
            } catch (RuntimeException ex) {
                return null;
            }
        }

        Object converted = convert(type, value);
        return converted == null ? null : ("ne".equals(operator) ? cb.notEqual(path, converted) : cb.equal(path, converted));
    }

    /**
     * Resolves "category" (an association) to category.id, so the Node-style
     * ?category=<id> filter keeps working, and supports dotted paths too.
     */
    private Path<?> resolve(Root<?> root, String field) {
        try {
            Path<?> path = root;
            for (String part : field.split("\\.")) {
                path = path.get(part);
            }
            if (!path.getJavaType().isPrimitive() && !isScalar(path.getJavaType())) {
                // association: compare on its id, like the ObjectId reference in Mongo
                path = path.get("id");
            }
            return path;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return null;
        }
    }

    private boolean isScalar(Class<?> type) {
        return type.equals(String.class) || type.equals(Instant.class) || Number.class.isAssignableFrom(box(type))
                || type.equals(Boolean.class) || type.isEnum();
    }

    private Object convert(Class<?> type, String value) {
        Class<?> boxed = box(type);
        try {
            if (boxed.equals(Long.class)) {
                return Long.valueOf(value);
            }
            if (boxed.equals(Integer.class)) {
                return Integer.valueOf(value);
            }
            if (boxed.equals(BigDecimal.class)) {
                return new BigDecimal(value);
            }
            if (boxed.equals(Boolean.class)) {
                return Boolean.valueOf(value);
            }
            if (type.isEnum()) {
                for (Object constant : type.getEnumConstants()) {
                    if (constant.toString().equalsIgnoreCase(value)) {
                        return constant;
                    }
                }
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type.equals(long.class)) return Long.class;
        if (type.equals(int.class)) return Integer.class;
        if (type.equals(boolean.class)) return Boolean.class;
        if (type.equals(double.class)) return Double.class;
        return type;
    }

    private int intParam(String name, int fallback) {
        String raw = first(name);
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String first(String name) {
        String[] values = params.get(name);
        return values == null || values.length == 0 ? null : values[0];
    }

    /** Keeps only the requested keys, the way Mongoose's .select() trims the document. */
    public static Set<String> requestedFields(List<String> fields) {
        return new LinkedHashSet<>(fields);
    }
}
