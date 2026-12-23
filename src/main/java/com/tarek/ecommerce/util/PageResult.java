package com.tarek.ecommerce.util;

import java.util.List;

public record PageResult<T>(List<T> content, Pagination pagination) {
}
