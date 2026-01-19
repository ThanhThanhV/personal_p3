//package com.xdp.so.service;
//
//import com.xdp.so.dto.CouchDbEntity;
//import jakarta.annotation.PostConstruct;
//import lombok.extern.slf4j.Slf4j;
//import org.ektorp.CouchDbConnector;
//import org.ektorp.CouchDbInstance;
//import org.ektorp.DocumentNotFoundException;
//import org.ektorp.http.StdHttpClient;
//import org.ektorp.impl.StdCouchDbInstance;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//
//import java.util.ArrayList;
//import java.util.Iterator;
//import java.util.List;
//import java.util.Map;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.function.Supplier;
//import java.util.stream.Stream;
//
//@Slf4j
//@Service
//public class SyncCouchDB<T extends CouchDbEntity> {
//
//    @Value("${couchdb.url:http://dev-couchdb.xdp.vn}")
//    private String url;
//
//    @Value("${couchdb.username:admin}")
//    private String username;
//
//    @Value("${couchdb.password:admin}")
//    private String password;
//
//    @Value("${couchdb.application:scm-so-service}")
//    private String application;
//
//    private CouchDbInstance dbInstance;
//
//    private final Map<String, CouchDbConnector> connectorCache = new ConcurrentHashMap<>();
//
//    @PostConstruct
//    public void init() {
//        try {
//            StdHttpClient.Builder builder = new StdHttpClient.Builder()
//                    .url(url)
//                    .username(username)
//                    .password(password);
//            this.dbInstance = new StdCouchDbInstance(builder.build());
//        } catch (Exception ex) {
//            log.error("Failed to initialize CouchDB instance", ex);
//        }
//    }
//
//    private String createBucketName(String entityName) {
//        String bucketName = (application + "_" + entityName).toLowerCase()
//                .replaceAll("[^a-z0-9_$()+-/]", "_");
//
//        if (!bucketName.matches("^[a-z].*")) {
//            bucketName = "db_" + bucketName;
//        }
//
//        log.debug("Created bucket name: {}", bucketName);
//        return bucketName;
//    }
//
//    public CouchDbConnector getConnector(Class<T> entityClass) {
//        String entityName = entityClass.getSimpleName().toLowerCase();
//        return getConnectorByName(entityName);
//    }
//
//    public CouchDbConnector getConnectorByName(String entityName) {
//        String bucketName = createBucketName(entityName);
//
//        return connectorCache.computeIfAbsent(bucketName, key -> {
//            try {
//                if (dbInstance == null) {
//                    log.error("CouchDB instance not initialized");
//                    return null;
//                }
//                CouchDbConnector connector = dbInstance.createConnector(bucketName, true);
//                return connector;
//            } catch (Exception ex) {
//                log.error("Failed to create connector for bucket: {}", bucketName, ex);
//                return null;
//            }
//        });
//    }
//
//    /**
//     * Save hoặc update một entity - dùng Map
//     */
//    public T save(T entity) {
//        try {
//            Class<T> entityClass = (Class<T>) entity.getClass();
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot save entity");
//                return null;
//            }
//
//            String id = entity.getCouchId();
//            if (id == null) {
//                log.warn("Entity ID is null, cannot save");
//                return null;
//            }
//
//            try {
//                // Get existing document
//                Map<String, Object> target = conn.get(Map.class, id);
//                Map<String, Object> source = entity.toMap();
//
//                // Copy data, giữ lại _id và _rev của document hiện tại
//                copyToMap(source, target, "_id", "_rev");
//
//                // Update
//                conn.update(target);
//                log.debug("Updated entity {} with id: {}", entityClass.getSimpleName(), id);
//
//            } catch (DocumentNotFoundException e) {
//                // Document chưa tồn tại, tạo mới
//                Map<String, Object> target = entity.toMap();
//                conn.create(id, target);
//                log.debug("Created new entity {} with id: {}", entityClass.getSimpleName(), id);
//            }
//
//            return entity;
//        } catch (Exception ex) {
//            log.error("Error saving entity: {}", entity.getCouchId(), ex);
//            return null;
//        }
//    }
//
//    /**
//     * Save với entity class cụ thể
//     */
//    public T save(T entity, Class<T> entityClass) {
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot save entity");
//                return null;
//            }
//
//            String id = entity.getCouchId();
//            if (id == null) {
//                log.warn("Entity ID is null, cannot save");
//                return null;
//            }
//
//            try {
//                Map<String, Object> target = conn.get(Map.class, id);
//                Map<String, Object> source = entity.toMap();
//                copyToMap(source, target, "_id", "_rev");
//                conn.update(target);
//                log.debug("Updated entity {} with id: {}", entityClass.getSimpleName(), id);
//            } catch (DocumentNotFoundException e) {
//                Map<String, Object> target = entity.toMap();
//                conn.create(id, target);
//                log.debug("Created new entity {} with id: {}", entityClass.getSimpleName(), id);
//            }
//
//            return entity;
//        } catch (Exception ex) {
//            log.error("Error saving entity: {}", entity.getCouchId(), ex);
//            return null;
//        }
//    }
//
//    /**
//     * Bulk save - dùng Map
//     */
//    public List<T> saveAll(List<T> entities, Class<T> entityClass) {
//        if (entities == null || entities.isEmpty()) {
//            log.warn("Empty entity list, nothing to save");
//            return new ArrayList<>();
//        }
//
//        List<T> savedEntities = new ArrayList<>();
//
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot save entities");
//                return savedEntities;
//            }
//
//            List<Map<String, Object>> bulkDocs = new ArrayList<>();
//
//            for (T entity : entities) {
//                try {
//                    String id = entity.getCouchId();
//                    if (id == null || id.isEmpty()) {
//                        log.warn("Skipping entity with null/empty ID");
//                        continue;
//                    }
//
//                    Map<String, Object> doc;
//
//                    try {
//                        // Get existing document để lấy _rev
//                        Map<String, Object> existing = conn.get(Map.class, id);
//                        doc = entity.toMap();
//
//                        // Giữ lại _rev từ document hiện tại
//                        doc.put("_id", id);
//                        doc.put("_rev", existing.get("_rev"));
//
//                    } catch (DocumentNotFoundException e) {
//                        // Document mới
//                        doc = entity.toMap();
//                        doc.put("_id", id);
//                        // Không cần _rev cho document mới
//                        doc.remove("_rev");
//                    }
//
//                    bulkDocs.add(doc);
//
//                } catch (Exception e) {
//                    log.warn("Error preparing entity: {}", entity.getCouchId(), e);
//                }
//            }
//
//            if (!bulkDocs.isEmpty()) {
//                // Bulk insert/update
//                conn.executeBulk(bulkDocs);
//                savedEntities.addAll(entities);
//            }
//
//        } catch (Exception ex) {
//            log.error("Error saving entity list", ex);
//        }
//
//        return savedEntities;
//    }
//
//    /**
//     * Get entity từ CouchDB - trả về Map
//     */
//    public Map<String, Object> getAsMap(String id, Class<T> entityClass) {
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot get entity");
//                return null;
//            }
//
//            Map<String, Object> doc = conn.get(Map.class, id);
//            log.debug("Retrieved entity {} with id: {}", entityClass.getSimpleName(), id);
//            return doc;
//
//        } catch (DocumentNotFoundException e) {
//            log.warn("Entity {} not found with id: {}", entityClass.getSimpleName(), id);
//            return null;
//        } catch (Exception ex) {
//            log.error("Error getting entity with id: {}", id, ex);
//            return null;
//        }
//    }
//
//    /**
//     * Get entity từ CouchDB - trả về entity object (nếu cần)
//     */
//    public T get(String id, Class<T> entityClass) {
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot get entity");
//                return null;
//            }
//
//            // Lấy Map và convert về entity nếu cần
//            Map<String, Object> doc = conn.get(Map.class, id);
//
//            // Có thể dùng Jackson để convert Map -> Entity
//            // hoặc return Map trực tiếp tùy use case
//            return conn.get(entityClass, id);
//
//        } catch (DocumentNotFoundException e) {
//            log.warn("Entity {} not found with id: {}", entityClass.getSimpleName(), id);
//            return null;
//        } catch (Exception ex) {
//            log.error("Error getting entity with id: {}", id, ex);
//            return null;
//        }
//    }
//
//    /**
//     * Xóa entity
//     */
//    public boolean delete(String id, Class<T> entityClass) {
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot delete entity");
//                return false;
//            }
//
//            // Get document để lấy _rev
//            Map<String, Object> doc = conn.get(Map.class, id);
//
//            // Delete với _rev
//            conn.delete(id, (String) doc.get("_rev"));
//
//            log.debug("Deleted entity {} with id: {}", entityClass.getSimpleName(), id);
//            return true;
//
//        } catch (DocumentNotFoundException e) {
//            log.warn("Entity {} not found with id: {}", entityClass.getSimpleName(), id);
//            return false;
//        } catch (Exception ex) {
//            log.error("Error deleting entity with id: {}", id, ex);
//            return false;
//        }
//    }
//
//    /**
//     * Bulk delete
//     */
//    public int deleteAll(List<String> ids, Class<T> entityClass) {
//        if (ids == null || ids.isEmpty()) {
//            return 0;
//        }
//
//        int deletedCount = 0;
//
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot delete entities");
//                return 0;
//            }
//
//            List<Map<String, Object>> bulkDeletes = new ArrayList<>();
//
//            for (String id : ids) {
//                try {
//                    Map<String, Object> doc = conn.get(Map.class, id);
//
//                    // Mark for deletion
//                    doc.put("_deleted", true);
//                    bulkDeletes.add(doc);
//
//                } catch (DocumentNotFoundException e) {
//                    log.warn("Entity not found for deletion: {}", id);
//                } catch (Exception e) {
//                    log.warn("Error preparing delete for: {}", id, e);
//                }
//            }
//
//            if (!bulkDeletes.isEmpty()) {
//                conn.executeBulk(bulkDeletes);
//                deletedCount = bulkDeletes.size();
//            }
//
//        } catch (Exception ex) {
//            log.error("Error bulk deleting entities", ex);
//        }
//
//        return deletedCount;
//    }
//
//    /**
//     * Check entity có tồn tại không
//     */
//    public boolean exists(String id, Class<T> entityClass) {
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                return false;
//            }
//            return conn.contains(id);
//        } catch (Exception ex) {
//            log.error("Error checking entity existence: {}", id, ex);
//            return false;
//        }
//    }
//
//    /**
//     * Stream sync từ database
//     */
//    public long streamSyncFromDatabase(Supplier<Stream<T>> entitySupplier, Class<T> entityClass, int batchSize) {
//        long totalSynced = 0;
//        List<T> batch = new ArrayList<>(batchSize);
//        try {
//            CouchDbConnector conn = getConnector(entityClass);
//            if (conn == null) {
//                log.error("Connector is null, cannot sync entities");
//                return 0;
//            }
//            try (Stream<T> stream = entitySupplier.get()) {
//                Iterator<T> iterator = stream.iterator();
//                while (iterator.hasNext()) {
//                    batch.add(iterator.next());
//                    if (batch.size() >= batchSize) {
//                        int synced = processBatchWithMap(batch, conn, entityClass);
//                        totalSynced += synced;
//                        batch.clear();
//                    }
//                }
//                if (!batch.isEmpty()) {
//                    int synced = processBatchWithMap(batch, conn, entityClass);
//                    totalSynced += synced;
//                }
//            }
//        } catch (Exception ex) {
//            log.error("Error during stream sync", ex);
//        }
//        return totalSynced;
//    }
//
//    /**
//     * Process batch với Map
//     */
//    private int processBatchWithMap(List<T> batch, CouchDbConnector conn, Class<T> entityClass) {
//        try {
//            List<Map<String, Object>> bulkDocs = new ArrayList<>();
//            for (T entity : batch) {
//                try {
//                    String id = entity.getCouchId();
//                    if (id == null || id.isEmpty()) {
//                        continue;
//                    }
//                    Map<String, Object> doc;
//                    try {
//                        // Get existing để lấy _rev
//                        Map<String, Object> existing = conn.get(Map.class, id);
//                        doc = entity.toMap();
//                        doc.put("_id", id);
//                        doc.put("_rev", existing.get("_rev"));
//                    } catch (DocumentNotFoundException e) {
//                        doc = entity.toMap();
//                        doc.put("_id", id);
//                        doc.remove("_rev");
//                    }
//                    bulkDocs.add(doc);
//                } catch (Exception e) {
//                    log.warn("Error preparing entity: {}", entity.getCouchId(), e);
//                }
//            }
//            if (!bulkDocs.isEmpty()) {
//                conn.executeBulk(bulkDocs);
//                return bulkDocs.size();
//            }
//            return 0;
//        } catch (Exception ex) {
//            log.error("Error processing batch", ex);
//            return 0;
//        }
//    }
//
//    /**
//     * Stream sync với default batch size
//     */
//    public long streamSyncFromDatabase(Supplier<Stream<T>> entitySupplier, Class<T> entityClass) {
//        return streamSyncFromDatabase(entitySupplier, entityClass, 500);
//    }
//
//    /**
//     * Sync từ PostgreSQL
//     */
//    public T syncFromPostgres(T entity, Class<T> entityClass) {
//        return save(entity, entityClass);
//    }
//
//    /**
//     * Bulk sync từ PostgreSQL
//     */
//    public List<T> bulkSyncFromPostgres(List<T> entities, Class<T> entityClass) {
//        return saveAll(entities, entityClass);
//    }
//
//    /**
//     * Xóa toàn bộ bucket
//     */
//    public boolean deleteBucket(Class<T> entityClass) {
//        try {
//            String entityName = entityClass.getSimpleName().toLowerCase();
//            String bucketName = createBucketName(entityName);
//
//            dbInstance.deleteDatabase(bucketName);
//            connectorCache.remove(bucketName);
//
//            log.warn("DELETED entire bucket: {}", bucketName);
//            return true;
//        } catch (Exception ex) {
//            log.error("Error deleting bucket for entity: {}", entityClass.getSimpleName(), ex);
//            return false;
//        }
//    }
//
//    /**
//     * Get tất cả buckets
//     */
//    public List<String> getAllBuckets() {
//        try {
//            String prefix = application.toLowerCase().replaceAll("[^a-z0-9_-]", "_") + "_";
//            return dbInstance.getAllDatabases().stream()
//                    .filter(db -> db.startsWith(prefix))
//                    .toList();
//        } catch (Exception ex) {
//            log.error("Error getting all buckets", ex);
//            return new ArrayList<>();
//        }
//    }
//
//    /**
//     * Copy map data, ignore specified keys
//     */
//    public static void copyToMap(Map<String, Object> source, Map<String, Object> destination, String... ignore) {
//        if (ignore != null) {
//            for (String key : ignore) {
//                source.remove(key);
//            }
//        }
//        destination.putAll(source);
//    }
//}