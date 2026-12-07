package com.xdp.so.service;

import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoHeaderRepo;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class DoGiReferenceQueryTest {
    @Test
    void inventorySourceLockAndRemainingQueriesMatchRealHibernateMappings() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                .applySetting("hibernate.hbm2ddl.auto", "none").build();
        try {
            MetadataSources metadata = new MetadataSources(registry);
            for (Class<?> entity : List.of(DoHeader.class, DoTransaction.class, RefUsage.class, SoTransaction.class)) {
                metadata.addAnnotatedClass(entity);
            }
            try (SessionFactory factory = metadata.buildMetadata().buildSessionFactory();
                 Session session = factory.openSession()) {
                for (Class<?> repository : List.of(DoHeaderRepo.class, DoTransactionRepo.class, RefUsageRepo.class)) {
                    for (Method method : repository.getDeclaredMethods()) {
                        if (Set.of("lockApprovedDoSources", "streamApprovedDoSources", "searchForRef",
                                        "sumDoGiUsage", "streamDoGiUsagesBySources", "streamDoGiUsagesByTargets", "search", "getByIds", "getByCodes",
                                        "getListDataByHeaderIds", "getListDataByTransactionIds")
                                .contains(method.getName())) {
                            Query query = method.getAnnotation(Query.class);
                            if (query != null && !query.nativeQuery()) {
                                assertDoesNotThrow(() -> session.createQuery(query.value()), method.getName());
                            }
                        }
                    }
                }
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
