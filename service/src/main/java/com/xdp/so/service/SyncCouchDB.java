package com.xdp.so.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.utils.MapperUtils;
import com.xdp.scm_so.sdk.utils.MapUtils;
import com.xdp.so.dto.CouchDbEntity;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.ektorp.CouchDbConnector;
import org.ektorp.CouchDbInstance;
import org.ektorp.DocumentNotFoundException;
import org.ektorp.http.StdHttpClient;
import org.ektorp.impl.StdCouchDbInstance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SyncCouchDB<T extends CouchDbEntity> {

    @Value("${couchdb.url:http://dev-couchdb.xdp.vn}")
    private String url;

    @Value("${couchdb.username:admin}")
    private String username;

    @Value("${couchdb.password:admin}")
    private String password;

    @Value("${couchdb.application:scm-so-service}")
    private String application;

    private CouchDbInstance dbInstance;

    // Cache các connector theo bucket (application.entityName)
    private final Map<String, CouchDbConnector> connectorCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        try {
            StdHttpClient.Builder builder = new StdHttpClient.Builder()
                    .url(url)
                    .username(username)
                    .password(password);
            this.dbInstance = new StdCouchDbInstance(builder.build());
            log.info("CouchDB instance initialized for application: {}", application);
        } catch (Exception ex) {
            log.error("Failed to initialize CouchDB instance", ex);
        }
    }

    /**
     * Tạo bucket name theo format: application.entityName
     * VD: "user-service.users", "order-service.orders"
     */
    private String createBucketName(String entityName) {
        // CouchDB bucket name phải lowercase và không có ký tự đặc biệt
        String bucketName = (application + "_" + entityName).toLowerCase()
                .replaceAll("[^a-z0-9._-]", "-");

        log.debug("Created bucket name: {}", bucketName);
        return bucketName;
    }

    /**
     * Get hoặc tạo connector cho entity cụ thể
     * Mỗi entity có bucket riêng
     */
    public CouchDbConnector getConnector(Class<T> entityClass) {
        String entityName = entityClass.getSimpleName().toLowerCase();
        return getConnectorByName(entityName);
    }

    /**
     * Get connector theo tên entity tùy chỉnh
     */
    public CouchDbConnector getConnectorByName(String entityName) {
        String bucketName = createBucketName(entityName);

        return connectorCache.computeIfAbsent(bucketName, key -> {
            try {
                if (dbInstance == null) {
                    log.error("CouchDB instance not initialized");
                    return null;
                }

                // createIfNotExists = true: Tự động tạo bucket nếu chưa có
                CouchDbConnector connector = dbInstance.createConnector(bucketName, true);
                log.info("Created/Connected to bucket: {}", bucketName);
                return connector;
            } catch (Exception ex) {
                log.error("Failed to create connector for bucket: {}", bucketName, ex);
                return null;
            }
        });
    }

    /**
     * Save hoặc update một entity vào bucket của entity đó
     */
    public T save(T entity) {
        try {
            CouchDbConnector conn = getConnector((Class<T>) entity.getClass());
            if (conn == null) {
                log.error("Connector is null, cannot save entity");
                return null;
            }

            String id = entity.getCouchId();

            if (id != null && !id.isEmpty()) {
                try {
                    Map<String, Object> target = conn.get(Map.class, id);
                    Map<String, Object> source = entity.toMap();
                    copyToMap(source, target, "_id", "_rev");

//                    entity.setRevision(existing.getRevision());
                    conn.update(target);
                    log.debug("Updated entity {} with id: {}", entity.getClass().getSimpleName(), id);
                } catch (DocumentNotFoundException e) {
                    entity.setRevision(null);
                    Map<String, Object> target = entity.toMap();
                    conn.create(target);
                    log.debug("Created new entity {} with id: {}", entity.getClass().getSimpleName(), id);
                }
            } else {
                entity.setRevision(null);
                Map<String, Object> target = entity.toMap();
                conn.create(target);
                log.debug("Created new entity {} with auto-generated id: {}",
                        entity.getClass().getSimpleName(), entity.getCouchId());
            }

            return entity;
        } catch (Exception ex) {
            log.error("Error saving entity: {}", entity, ex);
            return null;
        }
    }

    public static void copyToMap(Map<String, Object> source, Map<String, Object> destination, String... ignore) {
//        Map<String, Object> temp = MapUtils.toMap(source);
        if (ignore != null) {
            for (String key : ignore) {
                source.remove(key);
            }
        }
        destination.putAll(source);
    }


    /**
     * Save với entity class cụ thể (dùng khi class bị generic)
     */
    public T save(T entity, Class<T> entityClass) {
        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                log.error("Connector is null, cannot save entity");
                return null;
            }

            String id = entity.getCouchId();

            if (id != null && !id.isEmpty()) {
                try {
                    T existing = conn.get(entityClass, id);
                    entity.setRevision(existing.getRevision());
                    conn.update(entity);
                    log.debug("Updated entity {} with id: {}", entityClass.getSimpleName(), id);
                } catch (DocumentNotFoundException e) {
                    entity.setRevision(null);
                    conn.create(entity.getCouchId(), entity);
                    log.debug("Created new entity {} with id: {}", entityClass.getSimpleName(), id);
                }
            } else {
                entity.setRevision(null);
                conn.create(entity);
                log.debug("Created new entity {} with auto-generated id: {}",
                        entityClass.getSimpleName(), entity.getCouchId());
            }

            return entity;
        } catch (Exception ex) {
            log.error("Error saving entity: {}", entity, ex);
            return null;
        }
    }

    /**
     * Bulk save vào bucket của entity class
     */
    public List<T> saveAll(List<T> entities, Class<T> entityClass) {
        if (entities == null || entities.isEmpty()) {
            log.warn("Empty entity list, nothing to save");
            return new ArrayList<>();
        }

        List<T> savedEntities = new ArrayList<>();

        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                log.error("Connector is null, cannot save entities");
                return savedEntities;
            }

            for (T entity : entities) {
                try {
                    String id = entity.getCouchId();

                    if (id != null && !id.isEmpty()) {
                        try {
                            T existing = conn.get(entityClass, id);
                            entity.setRevision(existing.getRevision());
                        } catch (DocumentNotFoundException e) {
                            entity.setRevision(null);
                        }
                    } else {
                        entity.setRevision(null);
                    }
                } catch (Exception e) {
                    log.warn("Error preparing entity: {}", entity.getCouchId(), e);
                    entity.setRevision(null);
                }
            }

            conn.executeBulk(entities);
            log.info("Saved {} entities to bucket: {}.{}",
                    entities.size(), application, entityClass.getSimpleName().toLowerCase());
            savedEntities.addAll(entities);

        } catch (Exception ex) {
            log.error("Error saving entity list", ex);
        }

        return savedEntities;
    }

    /**
     * Sync từ PostgreSQL với entity class cụ thể
     */
    public T syncFromPostgres(T entity, Class<T> entityClass) {
        return save(entity, entityClass);
    }

    /**
     * Bulk sync từ PostgreSQL
     */
    public List<T> bulkSyncFromPostgres(List<T> entities, Class<T> entityClass) {
        return saveAll(entities, entityClass);
    }

    /**
     * Get entity từ bucket của entity class
     */
    public T get(String id, Class<T> entityClass) {
        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                log.error("Connector is null, cannot get entity");
                return null;
            }

            return conn.get(entityClass, id);
        } catch (DocumentNotFoundException e) {
            log.warn("Entity {} not found with id: {}", entityClass.getSimpleName(), id);
            return null;
        } catch (Exception ex) {
            log.error("Error getting entity with id: {}", id, ex);
            return null;
        }
    }

    /**
     * Xóa entity từ bucket của entity class
     */
    public boolean delete(String id, Class<T> entityClass) {
        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                log.error("Connector is null, cannot delete entity");
                return false;
            }

            T entity = conn.get(entityClass, id);
            conn.delete(entity);
            log.debug("Deleted entity {} with id: {}", entityClass.getSimpleName(), id);
            return true;
        } catch (DocumentNotFoundException e) {
            log.warn("Entity {} not found with id: {}", entityClass.getSimpleName(), id);
            return false;
        } catch (Exception ex) {
            log.error("Error deleting entity with id: {}", id, ex);
            return false;
        }
    }

    /**
     * Check entity có tồn tại không
     */
    public boolean exists(String id, Class<T> entityClass) {
        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                return false;
            }
            return conn.contains(id);
        } catch (Exception ex) {
            log.error("Error checking entity existence: {}", id, ex);
            return false;
        }
    }

    /**
     * Xóa toàn bộ bucket (cẩn thận!)
     */
    public boolean deleteBucket(Class<T> entityClass) {
        try {
            String entityName = entityClass.getSimpleName().toLowerCase();
            String bucketName = createBucketName(entityName);

            dbInstance.deleteDatabase(bucketName);
            connectorCache.remove(bucketName);

            log.warn("DELETED entire bucket: {}", bucketName);
            return true;
        } catch (Exception ex) {
            log.error("Error deleting bucket for entity: {}", entityClass.getSimpleName(), ex);
            return false;
        }
    }

    /**
     * Get danh sách tất cả buckets của application này
     */
    public List<String> getAllBuckets() {
        try {
            return dbInstance.getAllDatabases().stream()
                    .filter(db -> db.startsWith(application.toLowerCase() + "."))
                    .toList();
        } catch (Exception ex) {
            log.error("Error getting all buckets", ex);
            return new ArrayList<>();
        }
    }

    /**
     * Đồng bộ từ database lên CouchDB theo stream với batch size
     *
     * @param entitySupplier Function cung cấp Stream của entities từ database
     * @param entityClass    Class của entity
     * @param batchSize      Số lượng entities trong mỗi batch (recommended: 100-1000)
     * @return Tổng số entities đã sync
     */
    public long streamSyncFromDatabase(
            java.util.function.Supplier<java.util.stream.Stream<T>> entitySupplier,
            Class<T> entityClass,
            int batchSize) {

        long totalSynced = 0;
        List<T> batch = new ArrayList<>(batchSize);

        try {
            CouchDbConnector conn = getConnector(entityClass);
            if (conn == null) {
                log.error("Connector is null, cannot sync entities");
                return 0;
            }

            try (java.util.stream.Stream<T> stream = entitySupplier.get()) {
                java.util.Iterator<T> iterator = stream.iterator();

                while (iterator.hasNext()) {
                    batch.add(iterator.next());

                    // Khi đủ batch size hoặc hết data
                    if (batch.size() >= batchSize) {
                        int synced = processBatch(batch, conn, entityClass);
                        totalSynced += synced;
                        log.info("Synced batch of {} entities. Total: {}", synced, totalSynced);
                        batch.clear();
                    }
                }

                // Xử lý batch cuối cùng (nếu có)
                if (!batch.isEmpty()) {
                    int synced = processBatch(batch, conn, entityClass);
                    totalSynced += synced;
                    log.info("Synced final batch of {} entities. Total: {}", synced, totalSynced);
                }
            }

            log.info("Stream sync completed. Total entities synced: {}", totalSynced);

        } catch (Exception ex) {
            log.error("Error during stream sync", ex);
        }

        return totalSynced;
    }

    /**
     * Xử lý một batch entities
     */
    private int processBatch(List<T> batch, CouchDbConnector conn, Class<T> entityClass) {
        try {
            // Lấy _rev cho các entities đã tồn tại
            for (T entity : batch) {
                try {
                    String id = entity.getCouchId();
                    if (id != null && !id.isEmpty()) {
                        try {
                            T existing = conn.get(entityClass, id);
                            entity.setRevision(existing.getRevision());
                        } catch (DocumentNotFoundException e) {
                            entity.setRevision(null);
                        }
                    } else {
                        entity.setRevision(null);
                    }
                } catch (Exception e) {
                    log.warn("Error preparing entity: {}", entity.getCouchId(), e);
                    entity.setRevision(null);
                }
            }

            // Bulk insert/update
            conn.executeBulk(batch);
            return batch.size();

        } catch (Exception ex) {
            log.error("Error processing batch", ex);
            return 0;
        }
    }

    /**
     * Đồng bộ từ database với default batch size = 500
     */
    public long streamSyncFromDatabase(
            java.util.function.Supplier<java.util.stream.Stream<T>> entitySupplier,
            Class<T> entityClass) {
        return streamSyncFromDatabase(entitySupplier, entityClass, 500);
    }
}