package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.utils.ApplicationConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Slf4j
public class XDPBaseBatchSaver {

    @FunctionalInterface
    public interface PreparedSetter<T> {
        void setValues(PreparedStatement ps, RequestContext context, T entity) throws SQLException;
    }

    @FunctionalInterface
    interface BatchConsumer<T> {
        void accept(PreparedStatement ps, T record) throws SQLException;
    }

    private static <T> void executeBatch(
            Connection connection,
            String sql,
            List<T> records,
            int batchSize,
            String label,
            BatchConsumer<T> consumer
    ) throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int count = 0;

            for (T record : records) {
                consumer.accept(ps, record);
                ps.addBatch();
                count++;

                if (count % batchSize == 0) {
                    ps.executeBatch();
                    ps.clearBatch();
                }
            }

            if (count % batchSize != 0) {
                ps.executeBatch();
                ps.clearBatch();
            }
        }
    }

    public static <ID> void processDeleteBatch(
            Connection connection,
            RequestContext context,
            Collection<ID> ids,
            String label,
            String sql,
            int batchSize,
            PreparedSetter<ID> deleteSetter,
            boolean throwIfEmpty
    ) {
        if (ObjectUtils.isEmpty(ids)) {
            log.info("---> {}.processDeleteBatch() ---> no data", label);
            if (throwIfEmpty) {
                throw new BusinessException(ApplicationConstants.ValidationCode.not_found_data_delete);
            }
            return;
        }

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            int count = 0;

            for (ID id : ids) {
                deleteSetter.setValues(ps, context, id);
                ps.addBatch();
                count++;

                if (count % batchSize == 0) {
                    ps.executeBatch();
                    ps.clearBatch();
                }
            }

            if (count % batchSize != 0) {
                ps.executeBatch();
                ps.clearBatch();
            }

            log.info("---> {}.processDeleteBatch() ---> Count: {}", label, count);

        } catch (SQLException e) {
            handleDeleteException(e, label);
        }
    }

    public static <T> void processSaveAll(
            Connection connection,
            RequestContext context,
            List<T> records,
            String label,
            XDPBaseSqlProvider sqlProvider,
            PreparedSetter<T> insertSetter,
            PreparedSetter<T> updateSetter,
            Predicate<T> isNewPredicate,
            Consumer<T> beforeInsert
    ) {
        if (ObjectUtils.isEmpty(records)) {
            log.error("---> {}.processSaveAll() ---> not_found_data_save", label);
            throw new BusinessException(ApplicationConstants.ValidationCode.not_found_data_save_with.getMsg(), label);
        }

        int batchSize = sqlProvider.getBatchSize();

        List<T> inserts = new ArrayList<>();
        List<T> updates = new ArrayList<>();

        for (T record : records) {
            if (isNewPredicate.test(record)) {
                inserts.add(record);
            } else {
                updates.add(record);
            }
        }

        try {
            if (!inserts.isEmpty()) {
                executeBatch(
                        connection,
                        sqlProvider.getInsertSql().toString(),
                        inserts,
                        batchSize,
                        label,
                        (ps, record) -> {
                            if (beforeInsert != null) {
                                beforeInsert.accept(record);
                            }
                            insertSetter.setValues(ps, context, record);
                        }
                );
            }

            if (!updates.isEmpty()) {
                executeBatch(
                        connection,
                        sqlProvider.getUpdateSql().toString(),
                        updates,
                        batchSize,
                        label,
                        (ps, record) ->
                                updateSetter.setValues(ps, context, record)
                );
            }

            log.info(
                    "---> {}.processSaveAll() ---> Insert: {}, Update: {}",
                    label, inserts.size(), updates.size()
            );

        } catch (SQLException e) {
            handleSaveException(e, label);
        }
    }

    public static <ID> void processDeleteAll(
            Connection connection,
            RequestContext context,
            Set<ID> ids,
            String label,
            XDPBaseSqlProvider sqlProvider,
            PreparedSetter<ID> deleteSetter
    ) {
        processDeleteBatch(
                connection,
                context,
                ids,
                label,
                sqlProvider.getDeleteSql().toString(),
                sqlProvider.getBatchSize(),
                deleteSetter,
                true
        );
    }

    public static <ID> void processDeleteAllOther(
            Connection connection,
            RequestContext context,
            Set<ID> ids,
            String label,
            XDPBaseSqlProvider sqlProvider,
            PreparedSetter<ID> deleteSetter,
            boolean throwIfEmpty
    ) {
        processDeleteBatch(
                connection,
                context,
                ids,
                label,
                sqlProvider.getDeleteOtherSql().toString(),
                sqlProvider.getBatchSize(),
                deleteSetter,
                throwIfEmpty
        );
    }

    private static void handleSaveException(SQLException e, String label) {
        String rootMessage = Optional.ofNullable(e.getNextException())
                .map(SQLException::getMessage)
                .orElse(e.getMessage());

        log.error("---> {}.processSaveAll() ---> SQL Error: {}", label, rootMessage, e);

        throw new BusinessException(ApplicationConstants.ValidationCode.data_save_error_when_save.getMsg(), rootMessage);
    }

    private static void handleDeleteException(SQLException e, String label) {
        String rootMessage = Optional.ofNullable(e.getNextException())
                .map(SQLException::getMessage)
                .orElse(e.getMessage());

        log.error("---> {}.processDeleteBatch() ---> Error: {}", label, rootMessage, e);

        throw new BusinessException(ApplicationConstants.ValidationCode.data_save_error_when_delete.getMsg(), rootMessage);
    }

}
