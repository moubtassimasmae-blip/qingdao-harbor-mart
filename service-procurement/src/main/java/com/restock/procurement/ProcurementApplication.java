package com.restock.procurement;

import com.restock.common.exception.GlobalExceptionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Procurement service: purchase / restock order management (port 8091).
 * Orchestrates the merchant and warehouse services through OpenFeign.
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.restock.procurement.feign")
@MapperScan("com.restock.procurement.mapper")
@Import(GlobalExceptionHandler.class)
public class ProcurementApplication {

    public static void main(String[] args) {
        pinSentinelLogDir();
        SpringApplication.run(ProcurementApplication.class, args);
    }

    /**
     * Alibaba Sentinel defaults its log directory to {@code ${user.home}/logs/csp} and creates it
     * during class initialisation. On restricted Windows profiles that directory cannot always be
     * created, which aborts {@code FlowRuleManager}'s static initialiser and kills the JVM at
     * startup. Pin the directory to a guaranteed-writable temp location before Sentinel loads.
     */
    private static void pinSentinelLogDir() {
        try {
            Path dir = Path.of(System.getProperty("java.io.tmpdir"), "restock-sentinel-logs");
            Files.createDirectories(dir);
            System.setProperty("csp.sentinel.log.dir", dir.toString());
        } catch (Exception ignored) {
            // Non-fatal: fall back to Sentinel's default directory resolution.
        }
    }
}
