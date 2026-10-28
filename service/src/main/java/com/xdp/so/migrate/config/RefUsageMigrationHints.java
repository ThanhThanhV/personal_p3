package com.xdp.so.migrate.config;

import com.xdp.so.migrate.dto.RefUsageMigrationIssue;
import com.xdp.so.migrate.dto.RefUsageMigrationRow;
import com.xdp.so.migrate.dto.request.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResponse;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResult;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

/** Toàn bộ binding/resource phục vụ native image nằm trong package migrate có thể gỡ độc lập. */
@Configuration(proxyBeanMethods = false)
@RegisterReflectionForBinding({RefUsageMigrationRequest.class, RefUsageMigrationResult.class,
        RefUsageMigrationResponse.class, RefUsageMigrationIssue.class, RefUsageMigrationRow.class})
@ImportRuntimeHints(RefUsageMigrationHints.Resources.class)
public class RefUsageMigrationHints {
    static class Resources implements RuntimeHintsRegistrar {
        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            hints.resources().registerResourceBundle("migrate/ref-usage");
        }
    }
}
