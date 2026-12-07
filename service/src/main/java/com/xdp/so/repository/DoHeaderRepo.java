package com.xdp.so.repository;

import com.xdp.lib.repo.BaseRepo;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.dto.projection.DoHeaderProjection;
import com.xdp.so.dto.projection.TaskCountResponse;
import com.xdp.so.model.DoHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Repository
public interface DoHeaderRepo extends BaseRepo<DoHeader, Long> {

    @Query(value = """
            SELECT
                doh.id                          AS id,
                doh.code                        AS code,
                doh.name                        AS name,
                doh.type                        AS type,
                doh.ref_code                    AS refCode,
                doh.related_ref                 AS relatedRef,
                doh.sale_group_id               AS saleGroupId,
                doh.sale_org_id                 AS saleOrgId,
                doh.sales_style                 AS salesStyle,
                doh.trans_code                  AS transCode,
                doh.trans_type                  AS transType,
                doh.trans_date                  AS transDate,
                doh.transaction                 AS transaction,
                doh.period                      AS period,
                doh.customer_code               AS customerCode,
                doh.contract_no                 AS contractNo,
                doh.document_no                 AS documentNo,
                doh.document_date               AS documentDate,
                doh.currency                    AS currency,
                doh.exchange_type               AS exchangeType,
                doh.exchange_rate_effect_date   AS exchangeRateEffectDate,
                doh.exchange_rate               AS exchangeRate,
                doh.total_amount                AS totalAmount,
                doh.requester                   AS requester,
                doh.delivery_status             AS deliveryStatus,
                doh.responsible_id              AS responsibleId,
                doh.is_keep_stock               AS isKeepStock,
                doh.company_id                  AS companyId,
                doh.create_date                 AS createDate,
                doh.create_by                   AS createBy,
                doh.modified_date               AS modifiedDate,
                doh.update_by                   AS updateBy,
                doh.version                     AS version,
                doh.status                      AS status
            FROM {h-schema}do_header doh
            WHERE doh.company_id = :cid
              AND (
                    LOWER(
                        COALESCE(doh.code, '') ||
                        COALESCE(doh.name, '') ||
                        COALESCE(doh.customer_code, '') ||
                        COALESCE(doh.document_no, '')
                    ) LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
              )
              AND ('#' IN (:transCodes) OR doh.trans_code IN (:transCodes))
              AND ('#' IN (:customerCodes) OR doh.customer_code IN (:customerCodes))
              AND (doh.create_date >= COALESCE(:fromDate, doh.create_date))
              AND (doh.create_date <= COALESCE(:toDate, doh.create_date))
              AND (doh.document_date >= COALESCE(:fromDocumentDate, doh.document_date))
              AND (doh.document_date <= COALESCE(:toDocumentDate, doh.document_date))
              AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR doh.total_amount >= :fromTotalAmount)
              AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR doh.total_amount <= :toTotalAmount)
              AND ('#' IN (:creators) OR doh.create_by IN (:creators))
              AND (-1 IN (:statuses) OR doh.status IN (:statuses))
              AND (
                    doh.id IN (
                        SELECT dot.header_id
                        FROM {h-schema}do_transaction dot
                        WHERE dot.company_id = :cid
                          AND dot.ref_header_code IN (
                                SELECT soh.code
                                FROM {h-schema}so_header soh
                                WHERE soh.company_id = :cid
                                  AND (
                                        soh.sale_group_id IN (
                                            SELECT i.entity_id
                                            FROM {h-schema}involve i
                                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                                            WHERE i.company_id = :cid
                                                AND i.entity = 'SoGroup'
                                                AND i.involve_id = :uid
                                                AND (
                                                    i.role = 'admin'
                                                    OR (
                                                        i.role = 'member'
                                                        AND (
                                                            (sg.permission = 'READ_ONLY' AND soh.create_by = :uid)
                                                            OR (sg.permission = 'READ_GROUP')
                                                        )
                                                   )
                                                )
                                        )
                                        OR doh.create_by = :uid
                                  )
                          )
                    )
                    OR (doh.transaction = 'ODOO' 
                        AND EXISTS (
                            SELECT 1
                            FROM {h-schema}involve i
                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                            WHERE i.company_id = :cid
                                AND i.involve_id = :uid
                                AND i.entity = 'SoGroup'
                                AND (
                                    i.role = 'admin'
                                    OR (
                                        i.role = 'member'
                                        AND (
                                            (sg.permission = 'READ_ONLY' AND (doh.create_by = :uid OR doh.create_by = 'system'))
                                            OR (sg.permission = 'READ_GROUP')
                                        )
                                   )
                                )
                                AND doh.sale_group_id = sg.id
                                AND doh.sale_org_id = ANY (sg.orgs)
                        )
                    )
                    OR doh.create_by = :uid
                    OR doh.requester = :uid
                    OR (EXISTS (
                         SELECT 1
                         FROM {h-schema}workflow_task wt
                         INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                         WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'user'
                            AND wi.role = 'responsible'
                            AND wi.involve_id = :uid
                    ))
                    OR (EXISTS (
                         SELECT 1
                         FROM {h-schema}workflow_task wt
                         INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                         INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                         WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'group'
                            AND wi.role = 'responsible'
                            AND array_position(wg.involve_ids, :uid) IS NOT NULL
                    ))
              )
            ORDER BY doh.create_date DESC
            """,
            nativeQuery = true
    )
    Page<DoHeaderProjection> searchAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromDocumentDate") Instant fromDocumentDate,
            @Param("toDocumentDate") Instant toDocumentDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            Pageable pageable
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            WHERE doh.companyId = :cid
                 AND (
                        LOWER(CONCAT(
                                COALESCE(doh.code, ''),
                                COALESCE(doh.name, ''),
                                COALESCE(doh.customerCode, ''),
                                COALESCE(doh.documentNo, ''))
                            )
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR doh.transCode IN :transCodes)
                 AND ('#' IN :customerCodes OR doh.customerCode IN :customerCodes)
                 AND (doh.createDate >= COALESCE(:fromDate, doh.createDate))
                 AND (doh.createDate <= COALESCE(:toDate, doh.createDate))
                 AND (doh.documentDate >= COALESCE(:fromDocumentDate, doh.documentDate))
                 AND (doh.documentDate <= COALESCE(:toDocumentDate, doh.documentDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR doh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR doh.totalAmount <= :toTotalAmount)
                 AND ('#' IN :creators OR doh.createBy IN :creators)
                 AND (-1 IN :statuses OR doh.status IN :statuses)
                 AND (
                    :statusWork = -1
                    OR (:statusWork = 0 AND doh.createBy = :uid)
                    OR (
                      :statusWork IN (1, 2)
                        AND (
                            EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                WHERE wt.rootId = doh.id
                                    AND wi.involveType = 'user'
                                    AND wi.role = 'responsible'
                                    AND wi.involveId = :uid
                                    AND (
                                      (:statusWork = 1 AND wt.status = 0)
                                      OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                            OR EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                                WHERE wt.rootId = doh.id
                                    AND wi.involveType = 'group'
                                    AND wi.role = 'responsible'
                                    AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                                    AND (
                                      (:statusWork = 1 AND wt.status = 0)
                                      OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                        )
                    )
                 )
            ORDER BY doh.createDate DESC
            """)
    Page<DoHeaderDTO> searchWithTask(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromDocumentDate") Instant fromDocumentDate,
            @Param("toDocumentDate") Instant toDocumentDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            @Param("statusWork") Integer statusWork,
            Pageable pageable
    );

    /**
     * Native/interface để copy kiểm SQL và alias trực tiếp. EXISTS tránh nhân header theo usage.
     * SUM chỉ tra đúng company/type/code/transaction, dùng prefix index nguồn thay vì GROUP BY cả tenant.
     * Count dùng cùng bộ lọc; thêm id vào thứ tự để phân trang ổn định khi create_date bằng nhau.
     */
    @Query(value = """
            SELECT
                doh.id AS "id",
                doh.code AS "code",
                doh.name AS "name",
                doh.type AS "type",
                doh.ref_code AS "refCode",
                doh.related_ref AS "relatedRef",
                doh.sale_group_id AS "saleGroupId",
                doh.sale_org_id AS "saleOrgId",
                doh.sales_style AS "salesStyle",
                doh.trans_code AS "transCode",
                doh.trans_type AS "transType",
                doh.trans_date AS "transDate",
                doh.transaction AS "transaction",
                doh.period AS "period",
                doh.customer_code AS "customerCode",
                doh.contract_no AS "contractNo",
                doh.document_no AS "documentNo",
                doh.document_date AS "documentDate",
                doh.currency AS "currency",
                doh.exchange_type AS "exchangeType",
                doh.exchange_rate_effect_date AS "exchangeRateEffectDate",
                doh.exchange_rate AS "exchangeRate",
                doh.total_amount AS "totalAmount",
                doh.requester AS "requester",
                doh.delivery_status AS "deliveryStatus",
                doh.responsible_id AS "responsibleId",
                doh.company_id AS "companyId",
                doh.create_date AS "createDate",
                doh.create_by AS "createBy",
                doh.modified_date AS "modifiedDate",
                doh.update_by AS "updateBy",
                doh.version AS "version",
                doh.status AS "status"
            FROM {h-schema}do_header doh
            WHERE doh.company_id = :cid AND doh.status = 1
              AND (:keyword = '#' OR LOWER(CONCAT(COALESCE(doh.code, ''), COALESCE(doh.name, ''),
                  COALESCE(doh.trans_type, ''))) LIKE CONCAT('%', LOWER(:keyword), '%'))
              AND EXISTS (
                  SELECT 1 FROM {h-schema}do_transaction dot
                  WHERE dot.company_id = doh.company_id AND dot.header_id = doh.id AND dot.status <> 0
                    AND (:remainingStock = FALSE OR dot.quantity > (
                        SELECT COALESCE(SUM(ru.quantity), 0) FROM {h-schema}ref_usage ru
                        WHERE ru.company_id = dot.company_id AND ru.source_type = 'DO'
                          AND ru.source_code = doh.code AND ru.source_trans_id = dot.id
                          AND ru.target_type = 'INV-GI' AND ru.status = 1
                    ))
              )
            ORDER BY doh.create_date DESC, doh.id DESC
            """, countQuery = """
            SELECT COUNT(*)
            FROM {h-schema}do_header doh
            WHERE doh.company_id = :cid AND doh.status = 1
              AND (:keyword = '#' OR LOWER(CONCAT(COALESCE(doh.code, ''), COALESCE(doh.name, ''),
                  COALESCE(doh.trans_type, ''))) LIKE CONCAT('%', LOWER(:keyword), '%'))
              AND EXISTS (
                  SELECT 1 FROM {h-schema}do_transaction dot
                  WHERE dot.company_id = doh.company_id AND dot.header_id = doh.id AND dot.status <> 0
                    AND (:remainingStock = FALSE OR dot.quantity > (
                        SELECT COALESCE(SUM(ru.quantity), 0) FROM {h-schema}ref_usage ru
                        WHERE ru.company_id = dot.company_id AND ru.source_type = 'DO'
                          AND ru.source_code = doh.code AND ru.source_trans_id = dot.id
                          AND ru.target_type = 'INV-GI' AND ru.status = 1
                    ))
              )
            """, nativeQuery = true)
    Page<DoHeaderProjection> searchForRef(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("remainingStock") boolean remainingStock,
            Pageable pageable
    );

    @Query(value = """
            SELECT
                doh.id                          AS id,
                doh.code                        AS code,
                doh.name                        AS name,
                doh.type                        AS type,
                doh.ref_code                    AS refCode,
                doh.related_ref                 AS relatedRef,
                doh.sale_group_id               AS saleGroupId,
                doh.sale_org_id                 AS saleOrgId,
                doh.sales_style                 AS salesStyle,
                doh.trans_code                  AS transCode,
                doh.trans_type                  AS transType,
                doh.trans_date                  AS transDate,
                doh.transaction                 AS transaction,
                doh.period                      AS period,
                doh.customer_code               AS customerCode,
                doh.contract_no                 AS contractNo,
                doh.document_no                 AS documentNo,
                doh.document_date               AS documentDate,
                doh.currency                    AS currency,
                doh.exchange_type               AS exchangeType,
                doh.exchange_rate_effect_date   AS exchangeRateEffectDate,
                doh.exchange_rate               AS exchangeRate,
                doh.total_amount                AS totalAmount,
                doh.requester                   AS requester,
                doh.delivery_status             AS deliveryStatus,
                doh.responsible_id              AS responsibleId,
                doh.is_keep_stock               AS isKeepStock,
                doh.company_id                  AS companyId,
                doh.create_date                 AS createDate,
                doh.create_by                   AS createBy,
                doh.modified_date               AS modifiedDate,
                doh.update_by                   AS updateBy,
                doh.version                     AS version,
                doh.status                      AS status
            FROM {h-schema}do_header doh
            WHERE doh.company_id = :cid
              AND (
                    LOWER(
                        COALESCE(doh.code, '') ||
                        COALESCE(doh.name, '') ||
                        COALESCE(doh.customer_code, '') ||
                        COALESCE(doh.document_no, '')
                    ) LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
              )
              AND ('#' IN (:transCodes) OR doh.trans_code IN (:transCodes))
              AND ('#' IN (:customerCodes) OR doh.customer_code IN (:customerCodes))
              AND (doh.create_date >= COALESCE(:fromDate, doh.create_date))
              AND (doh.create_date <= COALESCE(:toDate, doh.create_date))
              AND (doh.document_date >= COALESCE(:fromDocumentDate, doh.document_date))
              AND (doh.document_date <= COALESCE(:toDocumentDate, doh.document_date))
              AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR doh.total_amount >= :fromTotalAmount)
              AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR doh.total_amount <= :toTotalAmount)
              AND ('#' IN (:creators) OR doh.create_by IN (:creators))
              AND (-1 IN (:statuses) OR doh.status IN (:statuses))
              AND (
                    doh.id IN (
                        SELECT dot.header_id
                        FROM {h-schema}do_transaction dot
                        WHERE dot.company_id = :cid
                          AND dot.ref_header_code IN (
                                SELECT soh.code
                                FROM {h-schema}so_header soh
                                WHERE soh.company_id = :cid
                                  AND (
                                        soh.sale_group_id IN (
                                            SELECT i.entity_id
                                            FROM {h-schema}involve i
                                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                                            WHERE i.company_id = :cid
                                                AND i.entity = 'SoGroup'
                                                AND i.involve_id = :uid
                                                AND (
                                                    i.role = 'admin'
                                                    OR (
                                                        i.role = 'member'
                                                        AND (
                                                            (sg.permission = 'READ_ONLY' AND soh.create_by = :uid)
                                                            OR (sg.permission = 'READ_GROUP')
                                                        )
                                                   )
                                                )
                                        )
                                        OR doh.create_by = :uid
                                  )
                          )
                    )
                    OR (doh.transaction = 'ODOO' 
                        AND EXISTS (
                            SELECT 1
                            FROM {h-schema}involve i
                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                            WHERE i.company_id = :cid
                                AND i.involve_id = :uid
                                AND i.entity = 'SoGroup'
                                AND (
                                    i.role = 'admin'
                                    OR (
                                        i.role = 'member'
                                        AND (
                                            (sg.permission = 'READ_ONLY' AND (doh.create_by = :uid OR doh.create_by = 'system'))
                                            OR (sg.permission = 'READ_GROUP')
                                        )
                                   )
                                )
                                AND doh.sale_group_id = sg.id
                                AND doh.sale_org_id = ANY (sg.orgs)
                        )
                    )
                    OR doh.create_by = :uid
                    OR doh.requester = :uid
                    OR (EXISTS (
                        SELECT 1
                        FROM {h-schema}workflow_task wt
                        INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                        WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'user'
                            AND wi.role = 'responsible'
                            AND wi.involve_id = :uid
                    ))
                    OR (EXISTS (
                        SELECT 1
                        FROM {h-schema}workflow_task wt
                        INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                        INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                        WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'group'
                            AND wi.role = 'responsible'
                            AND array_position(wg.involve_ids, :uid) IS NOT NULL
                    ))
              )
            ORDER BY doh.create_date DESC
            """,
            nativeQuery = true
    )
    Stream<DoHeaderProjection> listAll(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromDocumentDate") Instant fromDocumentDate,
            @Param("toDocumentDate") Instant toDocumentDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            WHERE doh.companyId = :cid
                 AND (
                        LOWER(CONCAT(
                                COALESCE(doh.code, ''),
                                COALESCE(doh.name, ''),
                                COALESCE(doh.customerCode, ''),
                                COALESCE(doh.documentNo, ''))
                            )
                        LIKE CONCAT('%', LOWER(:keyword), '%')
                        OR :keyword = '#'
                      )
                 AND ('#' IN :transCodes OR doh.transCode IN :transCodes)
                 AND ('#' IN :customerCodes OR doh.customerCode IN :customerCodes)
                 AND (doh.createDate >= COALESCE(:fromDate, doh.createDate))
                 AND (doh.createDate <= COALESCE(:toDate, doh.createDate))
                 AND (doh.documentDate >= COALESCE(:fromDocumentDate, doh.documentDate))
                 AND (doh.documentDate <= COALESCE(:toDocumentDate, doh.documentDate))
                 AND (:fromTotalAmount IS NULL OR :fromTotalAmount = -1 OR doh.totalAmount >= :fromTotalAmount)
                 AND (:toTotalAmount IS NULL OR :toTotalAmount = -1 OR doh.totalAmount <= :toTotalAmount)
                 AND ('#' IN :creators OR doh.createBy IN :creators)
                 AND (-1 IN :statuses OR doh.status IN :statuses)
                 AND (
                    :statusWork = -1
                    OR (:statusWork = 0 AND doh.createBy = :uid)
                    OR (
                      :statusWork IN (1, 2)
                        AND (
                            EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                WHERE wt.rootId = doh.id
                                    AND wi.involveType = 'user'
                                    AND wi.role = 'responsible'
                                    AND wi.involveId = :uid
                                    AND (
                                      (:statusWork = 1 AND wt.status = 0)
                                      OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                            OR EXISTS (
                                SELECT 1
                                FROM WorkflowTask wt
                                INNER JOIN WorkflowTaskInvolve wi ON wt.id = wi.taskId
                                INNER JOIN WorkflowGroup wg ON wi.involveId = wg.code AND wg.companyId = :cid
                                WHERE wt.rootId = doh.id
                                    AND wi.involveType = 'group'
                                    AND wi.role = 'responsible'
                                    AND function('array_position', wg.involveIds, :uid) IS NOT NULL
                                    AND (
                                      (:statusWork = 1 AND wt.status = 0)
                                      OR (:statusWork = 2 AND wt.status IN (1, 3))
                                  )
                            )
                        )
                    )
                 )
            ORDER BY doh.createDate DESC
            """)
    Stream<DoHeaderDTO> listWithTask(
            @Param("cid") Long cid,
            @Param("uid") String uid,
            @Param("keyword") String keyword,
            @Param("transCodes") Set<String> transCodes,
            @Param("customerCodes") Set<String> customerCodes,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("fromDocumentDate") Instant fromDocumentDate,
            @Param("toDocumentDate") Instant toDocumentDate,
            @Param("fromTotalAmount") BigDecimal fromTotalAmount,
            @Param("toTotalAmount") BigDecimal toTotalAmount,
            @Param("creators") Set<String> creators,
            @Param("statuses") Set<Integer> statuses,
            @Param("statusWork") Integer statusWork
    );

    @Query("""
            SELECT DISTINCT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            JOIN DoTransaction dot ON dot.headerId = doh.id
            WHERE doh.companyId = :cid
              AND (
                    LOWER(CONCAT(COALESCE(doh.code, ''), COALESCE(doh.name, '')))
                    LIKE CONCAT('%', LOWER(:keyword), '%')
                    OR :keyword = '#'
                  )
              AND (-1 = :status OR doh.status = :status)
            """)
    Stream<DoHeaderDTO> getList(
            @Param("cid") Long cid,
            @Param("keyword") String keyword,
            @Param("status") Integer status
    );

    @Query(value = """
            SELECT
                COUNT(doh.id) AS countAll,
            
                SUM(
                    CASE
                        WHEN EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            WHERE wt.root_id = doh.id
                                AND wi.involve_type = 'user'
                                AND wi.role = 'responsible'
                                AND wi.involve_id = :uid
                                AND wt.status IN (0, 1)
                        ) OR EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                            WHERE wt.root_id = doh.id
                                AND wi.involve_type = 'group'
                                AND wi.role = 'responsible'
                                AND array_position(wg.involve_ids, :uid) IS NOT NULL
                                AND wt.status IN (0, 1)
                        )
                    THEN 1 ELSE 0 END
                ) AS countPending,

                SUM(
                    CASE
                        WHEN EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            WHERE wt.root_id = doh.id
                                AND wi.involve_type = 'user'
                                AND wi.role = 'responsible'
                                AND wi.involve_id = :uid
                                AND wt.status IN (2, 3)
                        ) OR EXISTS (
                            SELECT 1
                            FROM {h-schema}workflow_task wt
                            INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                            INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                            WHERE wt.root_id = doh.id
                                AND wi.involve_type = 'group'
                                AND wi.role = 'responsible'
                                AND array_position(wg.involve_ids, :uid) IS NOT NULL
                                AND wt.status IN (2, 3)
                        )
                    THEN 1 ELSE 0 END
                ) AS countApproved,
            
                SUM(
                    CASE WHEN doh.create_by = :uid THEN 1 ELSE 0 END
                ) AS countRequest
            
            FROM {h-schema}do_header doh
            WHERE doh.company_id = :cid
              AND (
                    doh.id IN (
                        SELECT dot.header_id
                        FROM {h-schema}do_transaction dot
                        WHERE dot.company_id = :cid
                          AND dot.ref_header_code IN (
                                SELECT soh.code
                                FROM {h-schema}so_header soh
                                WHERE soh.company_id = :cid
                                  AND (
                                        soh.sale_group_id IN (
                                            SELECT i.entity_id
                                            FROM {h-schema}involve i
                                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                                            WHERE i.company_id = :cid
                                                AND i.entity = 'SoGroup'
                                                AND i.involve_id = :uid
                                                AND (
                                                    i.role = 'admin'
                                                    OR (
                                                        i.role = 'member'
                                                        AND (
                                                            (sg.permission = 'READ_ONLY' AND soh.create_by = :uid)
                                                            OR (sg.permission = 'READ_GROUP')
                                                        )
                                                   )
                                                )
                                        )
                                        OR doh.create_by = :uid
                                  )
                          )
                    )
                    OR (doh.transaction = 'ODOO' 
                        AND EXISTS (
                            SELECT 1
                            FROM {h-schema}involve i
                            JOIN {h-schema}so_group sg ON sg.id = i.entity_id
                            WHERE i.company_id = :cid
                                AND i.involve_id = :uid
                                AND i.entity = 'SoGroup'
                                AND (
                                    i.role = 'admin'
                                    OR (
                                        i.role = 'member'
                                        AND (
                                            (sg.permission = 'READ_ONLY' AND (doh.create_by = :uid OR doh.create_by = 'system'))
                                            OR (sg.permission = 'READ_GROUP')
                                        )
                                   )
                                )
                                AND doh.sale_group_id = sg.id
                                AND doh.sale_org_id = ANY (sg.orgs)
                        )
                    )
                    OR doh.create_by = :uid
                    OR doh.requester = :uid
                    OR EXISTS (
                        SELECT 1
                        FROM {h-schema}workflow_task wt
                        INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                        WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'user'
                            AND wi.role = 'responsible'
                            AND wi.involve_id = :uid
                    )
                    OR EXISTS (
                        SELECT 1
                        FROM {h-schema}workflow_task wt
                        INNER JOIN {h-schema}workflow_task_involve wi ON wt.id = wi.task_id
                        INNER JOIN {h-schema}workflow_group wg ON wi.involve_id = wg.code AND wg.company_id = :cid
                        WHERE wt.root_id = doh.id
                            AND wi.involve_type = 'group'
                            AND wi.role = 'responsible'
                            AND array_position(wg.involve_ids, :uid) IS NOT NULL
                    )
              )
            """,
            nativeQuery = true
    )
    TaskCountResponse countTaskSummary(
            @Param("cid") Long cid,
            @Param("uid") String uid
    );

    @Query("""
            SELECT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            WHERE doh.companyId = :cid
                AND (doh.id = :id)
            """)
    Optional<DoHeaderDTO> getById(Long cid, Long id);

    @Query("""
            SELECT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            WHERE doh.companyId = :cid
                AND (doh.code = :code)
            """)
    Optional<DoHeaderDTO> getByCode(Long cid, String code);

    @Query("""
            SELECT DISTINCT NEW com.xdp.so.dto.DoHeaderDTO(
                doh.id, doh.code, doh.name, doh.type, doh.refCode, doh.relatedRef, doh.saleGroupId, doh.saleOrgId,
                doh.salesStyle, doh.transCode, doh.transType, doh.transDate, doh.transaction, doh.period, doh.customerCode,
                doh.contractNo, doh.documentNo, doh.documentDate, doh.currency, doh.exchangeType,
                doh.exchangeRateEffectDate, doh.exchangeRate, doh.totalAmount, doh.requester, doh.deliveryStatus, doh.responsibleId,
                doh.isKeepStock,
                doh.companyId, doh.createDate, doh.createBy, doh.modifiedDate,
                doh.updateBy, doh.version, doh.status
            )
            FROM DoHeader doh
            INNER JOIN DoTransaction dot ON dot.headerId = doh.id
            WHERE doh.companyId = :cid
              AND (doh.id IN :ids)
              AND (-1 = :status OR doh.status = :status)
            ORDER BY doh.createDate DESC
            """)
    Stream<DoHeaderDTO> getByIds(
            @Param("cid") Long cid,
            @Param("ids") Set<Long> ids,
            @Param("status") Integer status
    );

    Optional<DoHeader> findByCompanyIdAndCode(Long cid, String code);

    Optional<DoHeader> findByCompanyIdAndId(Long cid, Long id);

    Stream<DoHeader> findByCompanyIdAndIdIn(Long cid, Set<Long> ids);

    boolean existsAllByCompanyIdAndRefCode(Long cid, String refCode);

    boolean existsAllByCompanyIdAndRefCodeIn(Long cid, Set<String> refCodes);

}
