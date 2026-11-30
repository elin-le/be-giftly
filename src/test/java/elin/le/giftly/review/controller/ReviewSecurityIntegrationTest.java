package elin.le.giftly.review.controller;

import elin.le.giftly.review.dto.ReviewResponse;
import elin.le.giftly.review.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @Test
    @WithAnonymousUser
    void productReviewsArePublic() throws Exception {
        UUID productId = UUID.randomUUID();
        when(reviewService.getReviewsByProduct(eq(productId), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/reviews/product/{productId}", productId))
                .andExpect(status().isOk());
    }

    @Test
    @WithAnonymousUser
    void reviewByIdIsPublic() throws Exception {
        UUID reviewId = UUID.randomUUID();
        when(reviewService.getReviewById(reviewId)).thenReturn(new ReviewResponse(
                reviewId, UUID.randomUUID(), "customer@example.test", null, UUID.randomUUID(),
                5, "Great", "Lovely gift", List.of(), null, null));

        mockMvc.perform(get("/api/reviews/{reviewId}", reviewId))
                .andExpect(status().isOk());
    }

    @Test
    @WithAnonymousUser
    void ownReviewsStillRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/reviews/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithAnonymousUser
    void creatingReviewStillRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}