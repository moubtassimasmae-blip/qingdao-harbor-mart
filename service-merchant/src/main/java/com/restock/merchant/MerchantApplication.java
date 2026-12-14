package com.restock.merchant;

import com.restock.common.exception.GlobalExceptionHandler;
import com.restock.merchant.payment.PaymentProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Import;

/**
 * Merchant service: merchant/wholesale profile management (port 8071).
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.restock.merchant.mapper")
@EnableConfigurationProperties(PaymentProperties.class)
@Import(GlobalExceptionHandler.class)
public class MerchantApplication {

    public static void main(String[] args) {
        SpringApplication.run(MerchantApplication.class, args);
    }
}
