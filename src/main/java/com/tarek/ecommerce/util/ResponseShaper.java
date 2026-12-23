package com.tarek.ecommerce.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies the ?fields=... projection to response DTOs by serializing them and keeping
 * the requested keys, which is what Mongoose's .select("title price") does.
 */
@Component
public class ResponseShaper {

    private final ObjectMapper objectMapper;

    public ResponseShaper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Object shape(Object dto, List<String> fields) {
        if (fields == null || fields.isEmpty() || dto == null) {
            return dto;
        }
        Map<String, Object> asMap = toMap(dto);
        Map<String, Object> filtered = new LinkedHashMap<>();
        for (String field : fields) {
            if (asMap.containsKey(field)) {
                filtered.put(field, asMap.get(field));
            }
        }
        return filtered;
    }

    public List<Object> shape(List<?> dtos, List<String> fields) {
        return dtos.stream().map(dto -> shape(dto, fields)).toList();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toMap(Object dto) {
        return objectMapper.convertValue(dto, Map.class);
    }
}
