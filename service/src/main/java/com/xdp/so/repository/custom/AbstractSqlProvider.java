package com.xdp.so.repository.custom;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.tenant.TenantManager;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.lib.utils.StaticContextAccessor;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.datasource.DataSourceUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Set;

@Slf4j
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class AbstractSqlProvider implements XDPBaseSqlProvider {

    final SnowflakeId snowflakeId = SnowflakeId.getInstance();
    final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Value("${DB_SCHEMA:scm_so_service}")
    private String dbSchema;

    public String getDBSchema() {
        return dbSchema;
    }

    protected abstract String getName();

    protected abstract String getTableName();

    public DataSource getDataSource(RequestContext context) {
        try {
            TenantManager tenantManager = StaticContextAccessor.getBean(TenantManager.class);
            tenantManager.setCurrentTenant(context.getCompanyId().toString());
            return tenantManager.getCurrentDataSource();
        } catch (Exception e) {
            log.error("---> AbstractSqlProvider.getDataSource() ---> Error: {}", e.getMessage(), e);
        }
        return null;
    }

    public void deleteByIds(RequestContext context, Set<Long> ids) {
        Connection connection = null;
        DataSource dataSource = getDataSource(context);
        try {
            connection = DataSourceUtils.getConnection(dataSource);
            XDPBaseBatchSaver.processDeleteAll(
                    connection,
                    context,
                    ids,
                    getName(),
                    this,
                    this::deletePrepared
            );
        } finally {
            DataSourceUtils.releaseConnection(connection, dataSource);
        }
    }

    public void deleteByTransactionIds(Connection connection, RequestContext context, Set<Long> transactionIds) {
        XDPBaseBatchSaver.processDeleteAllOther(
                connection,
                context,
                transactionIds,
                getName(),
                this,
                this::deletePrepared,
                false
        );
    }

    public void deleteByIds(Connection connection, RequestContext context, Set<Long> ids) {
        XDPBaseBatchSaver.processDeleteAll(
                connection,
                context,
                ids,
                getName(),
                this,
                this::deletePrepared
        );
    }

    protected void deletePrepared(PreparedStatement ps, RequestContext context, Long id) throws SQLException {
        ps.setLong(1, context.getCompanyId());
        ps.setLong(2, id);
    }

    protected void setJson(
            PreparedStatement preparedStatement,
            int index,
            Object value
    ) throws SQLException {
        if (value == null) {
            preparedStatement.setNull(index, Types.VARCHAR);
            return;
        }

        try {
            preparedStatement.setString(
                    index,
                    OBJECT_MAPPER.writeValueAsString(value)
            );
        } catch (Exception e) {
            preparedStatement.setNull(index, Types.VARCHAR);
        }
    }

}