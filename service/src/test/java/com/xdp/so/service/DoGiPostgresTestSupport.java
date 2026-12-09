package com.xdp.so.service;

import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.model.RefUsage;
import com.xdp.so.model.SoHeader;
import com.xdp.so.model.SoTransaction;
import com.xdp.so.repository.DoHeaderRepo;
import com.xdp.so.repository.DoTransactionRepo;
import com.xdp.so.repository.RefUsageRepo;
import com.xdp.so.repository.SoHeaderRepo;
import com.xdp.so.repository.SoTransactionRepo;
import com.xdp.workflow.sdk.model.WorkflowGroup;
import com.xdp.workflow.sdk.model.WorkflowTask;
import com.xdp.workflow.sdk.model.WorkflowTaskInvolve;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.UUID;
import java.util.function.Function;

import static org.mockito.Mockito.mock;

/** PostgreSQL thật, schema riêng; URL/role cố định cho DB test, không đọc cấu hình datasource runtime. */
final class DoGiPostgresTestSupport implements AutoCloseable {
    final String url;
    final String schema = "do_gi_test_" + UUID.randomUUID().toString().replace("-", "");
    final SessionFactory factory;
    final EntityManager entityManager;
    final JpaTransactionManager transactionManager;
    final TransactionTemplate transaction;
    final DoHeaderRepo headers;
    final DoTransactionRepo lines;
    final RefUsageRepo usages;
    private final StandardServiceRegistry registry;

    DoGiPostgresTestSupport() throws Exception {
        url = System.getenv("DO_GI_TEST_PG_URL");
        if (url == null || !url.matches("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/scm_do_gi_test")) {
            throw new IllegalArgumentException("Only an isolated loopback scm_do_gi_test database is allowed");
        }
        try (Connection connection = connection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE SCHEMA " + schema);
        }
        registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.connection.url", url)
                .applySetting("hibernate.connection.username", "scm_do_gi_test")
                .applySetting("hibernate.connection.password", "")
                .applySetting("hibernate.connection.pool_size", 8)
                .applySetting("hibernate.default_schema", schema)
                .applySetting("hibernate.physical_naming_strategy", CamelCaseToUnderscoresNamingStrategy.class)
                .applySetting("hibernate.hbm2ddl.auto", "create-only")
                .applySetting("hibernate.hbm2ddl.halt_on_error", true)
                .applySetting("hibernate.jdbc.time_zone", "UTC")
                .build();
        factory = new MetadataSources(registry).addAnnotatedClass(DoHeader.class)
                .addAnnotatedClass(DoTransaction.class).addAnnotatedClass(RefUsage.class)
                .addAnnotatedClass(SoTransaction.class).addAnnotatedClass(SoHeader.class)
                .addAnnotatedClass(WorkflowTask.class).addAnnotatedClass(WorkflowTaskInvolve.class)
                .addAnnotatedClass(WorkflowGroup.class)
                .buildMetadata().buildSessionFactory();
        entityManager = SharedEntityManagerCreator.createSharedEntityManager(factory);
        transactionManager = new JpaTransactionManager(factory);
        transaction = new TransactionTemplate(transactionManager);
        transaction.setTimeout(20);
        JpaRepositoryFactory repositories = new JpaRepositoryFactory(entityManager);
        headers = repositories.getRepository(DoHeaderRepo.class);
        lines = repositories.getRepository(DoTransactionRepo.class);
        usages = repositories.getRepository(RefUsageRepo.class);
    }

    Connection connection() throws Exception {
        return DriverManager.getConnection(url, "scm_do_gi_test", "");
    }

    <T> T inTransaction(Function<EntityManager, T> action) {
        return transaction.execute(status -> action.apply(entityManager));
    }

    DoGiRefUsageService usageService(MdItemCatalog items) {
        DoGiRefUsageService target = new DoGiRefUsageService(lines, usages, items,
                mock(SoTransactionRepo.class), mock(SoHeaderRepo.class));
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.setProxyTargetClass(true);
        proxy.addAdvice(new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource()));
        return (DoGiRefUsageService) proxy.getProxy();
    }

    @Override
    public void close() throws Exception {
        factory.close();
        StandardServiceRegistryBuilder.destroy(registry);
        try (Connection connection = connection(); Statement sql = connection.createStatement()) {
            // Chỉ schema UUID do fixture vừa tạo trong DB test đã qua guard URL ở constructor.
            sql.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }
}
