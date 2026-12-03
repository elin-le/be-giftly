package elin.le.giftly.admin.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AdminRevenueByCategoryResponse(
        UUID categoryId,
        String categoryName,
        BigDecimal revenue,
        long unitsSold
) {}