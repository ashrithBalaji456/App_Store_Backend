package com.ashrithlabs.appstore.common.validation;

import com.ashrithlabs.appstore.config.AppProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PaginationUtils {

    private final AppProperties appProperties;

    public PaginationUtils(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public Pageable createPageable(Integer page, Integer size, String sortBy, String sortDir, Set<String> allowedSortFields, String defaultSortField) {
        int safePage = page != null && page >= 0 ? page : 0;
        int defaultSize = appProperties.getPagination().getDefaultPageSize();
        int maxSize = appProperties.getPagination().getMaxPageSize();
        int safeSize = (size != null && size > 0) ? Math.min(size, maxSize) : defaultSize;

        String effectiveSort = (sortBy != null && allowedSortFields.contains(sortBy)) ? sortBy : defaultSortField;
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(safePage, safeSize, Sort.by(direction, effectiveSort));
    }
}
