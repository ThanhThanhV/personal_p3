package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_so.sdk.dto.DoHeaderDTO;
import com.xdp.so.utils.ApplicationConstants.EntityType;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.util.Map;


@Service
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoHeaderCustomRepo extends BaseHeaderCustomRepo<DoHeaderDTO> {

    @Override
    protected String getName() {
        return DoHeaderCustomRepo.class.getSimpleName();
    }

    @Override
    protected String getTableName() {
        return EntityType.do_header.getValue();
    }

    @Override
    public StringBuilder getInsertSql() {
        return null;
    }

    @Override
    public StringBuilder getUpdateSql() {
        return null;
    }

    @Override
    public StringBuilder getDeleteSql() {
        return null;
    }

    @Override
    public StringBuilder getDeleteOtherSql() {
        return null;
    }

    public void updateAmount(Connection connection, RequestContext context, DoHeaderDTO record) {
        updateFields(connection, context, record,
                Map.of("total_amount", record.getTotalAmount()));
    }

    public void updateStatus(Connection connection, RequestContext context, DoHeaderDTO record) {
        updateFields(connection, context, record,
                Map.of("status", record.getStatus()));
    }

}
