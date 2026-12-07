package com.xdp.so.migrate.constant;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.MessageContext;

/**
 * Quy ước dùng chung của package migrate, cùng cách tổ chức với Inventory.
 * Mỗi phân hệ khai báo cụm riêng; DTO/service mới không tự rải lại mã lỗi, trạng thái hoặc message key.
 * Message nằm trong language/message*.properties của SO để dùng chung locale và cơ chế override hiện hữu.
 */
public final class MigrationConstants {

    private MigrationConstants() {
    }

    public static final class RefUsage {

        public static final int DEFAULT_MAX_ROWS = 50000;
        public static final int MAX_ROWS = 200000;
        public static final int DEFAULT_DETAIL_LIMIT = 200;
        public static final int MAX_DETAIL_LIMIT = 2000;
        public static final int RELATED_TARGET_LIMIT = 20;
        public static final int INSERT_BATCH_SIZE = 500;
        public static final int ENTITY_ACTIVE = 1;
        public static final int APPROVED = 1;
        public static final int PENDING = 2;

        private RefUsage() {
        }
    }

    public enum ResultState {
        CHECKED, BLOCKED, SYNCED
    }

    /** Mã lỗi từng chứng từ giữ nguyên contract JSON để công cụ đối soát hiện có tiếp tục đọc được. */
    public enum IssueCode {
        SOURCE_INVALID, MASTER_MISSING, DIMENSION_MISMATCH, QUANTITY_INVALID,
        CONVERSION_INVALID, CONVERSION_PRECISION, SOURCE_EXCEEDED, ISSUE_NOT_POSTED
    }

    public enum Message {
        KEY_INVALID("migrate.key.invalid"),
        REQUEST_INVALID("migrate.ref_usage.request.invalid"),
        LIMIT_EXCEEDED("migrate.ref_usage.limit.exceeded"),
        SYNC_BUSY("migrate.ref_usage.sync.busy"),
        STORAGE_UNAVAILABLE("migrate.ref_usage.storage.unavailable"),
        SOURCE_INVALID("migrate.ref_usage.source.invalid"),
        MASTER_MISSING("migrate.ref_usage.master.missing"),
        DIMENSION_MISMATCH("migrate.ref_usage.dimension.mismatch"),
        QUANTITY_INVALID("migrate.ref_usage.quantity.invalid"),
        CONVERSION_INVALID("migrate.ref_usage.conversion.invalid"),
        CONVERSION_PRECISION("migrate.ref_usage.conversion.precision"),
        SOURCE_EXCEEDED("migrate.ref_usage.source.exceeded"),
        ISSUE_NOT_POSTED("migrate.ref_usage.issue.not_posted");

        private final String key;

        Message(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        public String text(Object... arguments) {
            return MessageContext.getMessage(key, arguments);
        }
    }

    /** Mã lỗi envelope không đổi; không trả SQL, key hoặc stack trace cho người vận hành. */
    public enum Validation {
        REQUEST_INVALID("9510", Message.REQUEST_INVALID),
        LIMIT_EXCEEDED("9511", Message.LIMIT_EXCEEDED),
        SYNC_BUSY("9512", Message.SYNC_BUSY),
        STORAGE_UNAVAILABLE("9513", Message.STORAGE_UNAVAILABLE),
        KEY_INVALID("9514", Message.KEY_INVALID);

        private final String code;
        private final Message message;

        Validation(String code, Message message) {
            this.code = code;
            this.message = message;
        }

        public BusinessException exception(Object... arguments) {
            return new BusinessException(code, message.text(arguments));
        }
    }
}
