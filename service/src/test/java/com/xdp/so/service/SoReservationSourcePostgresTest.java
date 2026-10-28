package com.xdp.so.service;

import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.SoTransactionRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "DO_GI_TEST_PG_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/scm_do_gi_test")
class SoReservationSourcePostgresTest {
    @Test
    void workflowProjectionRetainsSourceLocationAndDoesNotJoinAnotherTenantHeader() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport()) {
            db.inTransaction(em -> {
                em.persist(SoHeader.builder().id(100L).companyId(137L).code("SO-001").exchangeRate(BigDecimal.ONE).currency("VND").status(5).build());
                em.persist(SoHeader.builder().id(100L).companyId(138L).code("OTHER-SO").exchangeRate(BigDecimal.ONE).currency("VND").status(5).build());
                em.persist(SoTransaction.builder().id(200L).companyId(137L).headerId(100L).headerCode("SO-001")
                        .code("SO-001-1").itemId(10L).siteId(20L).warehouseId(30L).locationId(40L)
                        .unit("PCS").quantity(BigDecimal.TEN).status(1).build());
                return null;
            });
            String hql = SoTransactionRepo.class.getMethod("getSoTransactionDTOsBy", Long.class, Long.class)
                    .getAnnotation(Query.class).value();
            List<SoTransactionDTO> rows = db.inTransaction(em -> em.createQuery(hql, SoTransactionDTO.class)
                    .setParameter("cid", 137L).setParameter("headerId", 100L).getResultList());

            assertEquals(1, rows.size());
            assertEquals("SO-001", rows.getFirst().getHeaderCode());
            assertEquals(40L, rows.getFirst().getLocationId());
            assertEquals(137L, rows.getFirst().getCompanyId());
        }
    }
}
