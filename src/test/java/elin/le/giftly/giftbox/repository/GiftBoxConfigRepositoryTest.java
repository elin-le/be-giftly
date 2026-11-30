package elin.le.giftly.giftbox.repository;

import elin.le.giftly.common.enums.GiftBoxReviewStatus;
import elin.le.giftly.giftbox.entity.GiftBoxConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:giftbox_enum_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.datasource.hikari.connection-init-sql=CREATE DOMAIN IF NOT EXISTS \"TEXT\" AS CLOB"
})
@ActiveProfiles("test")
@Transactional
class GiftBoxConfigRepositoryTest {

    @Autowired
    private GiftBoxConfigRepository giftBoxConfigRepository;

    @Test
    void filtersGiftBoxConfigsByNativeEnumReviewStatus() {
        GiftBoxConfig config = giftBoxConfigRepository.saveAndFlush(GiftBoxConfig.builder()
                .userId(UUID.randomUUID())
                .reviewStatus(GiftBoxReviewStatus.APPROVED)
                .build());

        var result = giftBoxConfigRepository.findByReviewStatus(
                GiftBoxReviewStatus.APPROVED, PageRequest.of(0, 20));

        assertEquals(1, result.getTotalElements());
        assertEquals(config.getId(), result.getContent().getFirst().getId());
    }
}