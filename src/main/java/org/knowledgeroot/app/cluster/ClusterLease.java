package org.knowledgeroot.app.cluster;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.net.InetAddress;
import java.time.Duration;
import java.util.List;

/**
 * Leases in the database (table {@code cluster_lease}, roadmap 1.3) so that several instances can share one
 * database: a background job runs on one instance at a time, and the live editing session of a page lives on
 * one instance. The holder renews its lease on every run; another instance takes over only after the lease has
 * expired, for instance when the holder stopped. Expiry uses the database clock, so the clocks of the
 * instances do not matter. Each call runs in its own short transaction, independent of the caller's.
 */
@Component
@Slf4j
public class ClusterLease {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final String instance;

    public ClusterLease(DataSource source, @Value("${knowledgeroot.instance-id:}") String configured) {
        jdbc = new JdbcTemplate(source);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(source));
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        instance = configured == null || configured.isBlank() ? defaultInstance() : configured.trim();
        log.info("Instance id for background jobs and live editing: {}", instance);
    }

    /** The name of this instance in {@code cluster_lease}: {@code KR_INSTANCE_ID}, else host name and process id. */
    public String instance() {
        return instance;
    }

    /**
     * Takes or renews the lease {@code name} for {@code ttl}; true if this instance holds it now. A lease of
     * another instance that has not expired stays with it. Database errors count as "not held".
     */
    public boolean acquire(String name, Duration ttl) {
        try {
            Boolean held = transaction.execute(status -> {
                // MariaDB applies the assignments in order: holder first, then expires against the new holder.
                jdbc.update("""
                        INSERT INTO cluster_lease (name, holder, expires) VALUES (?, ?, NOW(3) + INTERVAL ? MICROSECOND)
                        ON DUPLICATE KEY UPDATE
                            holder = IF(expires < NOW(3) OR holder = VALUES(holder), VALUES(holder), holder),
                            expires = IF(holder = VALUES(holder), VALUES(expires), expires)
                        """, name, instance, ttl.toNanos() / 1000);
                List<String> holders = jdbc.queryForList("SELECT holder FROM cluster_lease WHERE name = ?", String.class, name);
                return !holders.isEmpty() && instance.equals(holders.getFirst());
            });
            return Boolean.TRUE.equals(held);
        } catch (DataAccessException e) {
            log.warn("Lease {} could not be taken: {}", name, e.getMessage());
            return false;
        }
    }

    /** Gives up a lease this instance holds, so that another instance can take it at once. */
    public void release(String name) {
        try {
            jdbc.update("DELETE FROM cluster_lease WHERE name = ? AND holder = ?", name, instance);
        } catch (DataAccessException e) {
            log.warn("Lease {} could not be released: {}", name, e.getMessage());
        }
    }

    /**
     * Whether this instance runs the background job {@code job} that is scheduled every {@code interval}. The
     * lease lasts two intervals and a minute, so the holder keeps the job while it runs and another instance
     * takes over after that time if the holder stops.
     */
    public boolean leads(String job, Duration interval) {
        boolean leads = acquire("job:" + job, interval.multipliedBy(2).plusMinutes(1));
        if (!leads) log.debug("Background job {} runs on another instance", job);
        return leads;
    }

    private static String defaultInstance() {
        String host;
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            host = "unknown";
        }
        String id = host + ":" + ProcessHandle.current().pid();
        return id.length() > 191 ? id.substring(0, 191) : id;
    }
}
