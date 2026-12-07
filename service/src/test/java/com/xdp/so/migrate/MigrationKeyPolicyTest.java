package com.xdp.so.migrate;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRequest;
import com.xdp.so.migrate.policy.MigrationKeyPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MigrationKeyPolicyTest {

    private final MigrationKeyPolicy policy = new MigrationKeyPolicy("test-maintenance-key");

    @Test
    void bodyKeyHasPriorityOverQueryAndLegacyHeader() {
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);
        request.setKey("test-maintenance-key");

        assertDoesNotThrow(() -> policy.validate(request, "wrong-query", "wrong-header"));
    }

    @Test
    void queryKeyWorksWhenBodyHasNoKeyAndLegacyHeaderRemainsCompatible() {
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);

        assertDoesNotThrow(() -> policy.validate(request, "test-maintenance-key", "wrong-header"));
        assertDoesNotThrow(() -> policy.validate(request, null, "test-maintenance-key"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "wrong-key"})
    void explicitInvalidBodyOrQueryCannotFallBackToAnotherValidKey(String invalid) {
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);
        request.setKey(invalid);

        assertEquals("9514", assertThrows(BusinessException.class,
                () -> policy.validate(request, "test-maintenance-key", "test-maintenance-key")).getCode());
        request.setKey(null);
        assertEquals("9514", assertThrows(BusinessException.class,
                () -> policy.validate(request, invalid, "test-maintenance-key")).getCode());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void unconfiguredMigrationIsAlwaysDisabled(String configuredKey) {
        MigrationKeyPolicy disabled = new MigrationKeyPolicy(configuredKey);

        assertThrows(BusinessException.class, () -> disabled.validate(null, "test-maintenance-key", null));
    }

    @Test
    void missingKeyIsRejectedEvenWhenServerIsConfigured() {
        assertThrows(BusinessException.class, () -> policy.validate(null, null, null));
    }

    @Test
    void sharedConfigurationOverridesLegacyConfigurationAndBothEnvironmentNamesRemainSupported() {
        String expression = MigrationKeyPolicy.class.getConstructors()[0].getParameters()[0]
                .getAnnotation(Value.class).value();

        assertEquals("", resolve(expression, Map.of()));
        assertEquals("legacy-env", resolve(expression, Map.of("SCM_SO_REF_USAGE_MIGRATION_KEY", "legacy-env")));
        assertEquals("shared-env", resolve(expression, Map.of("SCM_SO_MIGRATION_KEY", "shared-env")));
        assertEquals("legacy-config", resolve(expression, Map.of("migration.ref-usage.key", "legacy-config")));
        assertEquals("shared-config", resolve(expression,
                Map.of("migration.key", "shared-config", "migration.ref-usage.key", "legacy-config")));
    }

    private static String resolve(String expression, Map<String, Object> values) {
        MutablePropertySources sources = new MutablePropertySources();
        sources.addFirst(new MapPropertySource("test", values));
        return new PropertySourcesPropertyResolver(sources).resolveRequiredPlaceholders(expression);
    }
}
