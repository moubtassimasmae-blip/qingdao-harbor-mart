package com.restock.warehouse;

import com.restock.common.exception.GlobalExceptionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Import;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Warehouse service: stock and inventory management (default port 8081).
 * A second instance can be started with {@code --server.port=8082} or the
 * {@code instance2} profile, both registering under the same service name
 * so the gateway can load-balance between them.
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.restock.warehouse.mapper")
@Import(GlobalExceptionHandler.class)
public class WarehouseApplication {

    public static void main(String[] args) {
        pinNacosSnapshotDir();
        SpringApplication.run(WarehouseApplication.class, args);
    }

    /**
     * Point the Nacos config client's local snapshot cache at a writable directory.
     *
     * <p>The client defaults to {@code ${user.home}/nacos/config}; where that path cannot be
     * written the config-refresh flow fails while saving a snapshot and
     * {@code POST /actuator/refresh} returns HTTP 500. Keep the cache under the OS temp dir
     * instead (same pattern as the Sentinel log-dir guard).</p>
     */
    private static void pinNacosSnapshotDir() {
        try {
            Path dir = Path.of(System.getProperty("java.io.tmpdir"), "restock-nacos-snapshot");
            Files.createDirectories(dir);
            System.setProperty("JM.SNAPSHOT.PATH", dir.toString());
        } catch (Exception ignored) {
            // best-effort: fall back to the nacos-client default
        }
    }
}
