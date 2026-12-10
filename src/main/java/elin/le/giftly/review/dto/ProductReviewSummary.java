package elin.le.giftly.review.dto;

import java.util.UUID;

public record ProductReviewSummary(UUID productId, double averageRating, long reviewCount) {
}