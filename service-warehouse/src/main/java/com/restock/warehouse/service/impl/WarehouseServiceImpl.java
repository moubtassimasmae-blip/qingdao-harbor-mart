package com.restock.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.restock.common.dto.ProductDTO;
import com.restock.common.exception.BizException;
import com.restock.warehouse.config.WarehousePromoConfig;
import com.restock.warehouse.entity.WarehouseProduct;
import com.restock.warehouse.mapper.WarehouseProductMapper;
import com.restock.warehouse.service.WarehouseService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class WarehouseServiceImpl implements WarehouseService {

    /** Cache region holding individual product snapshots. */
    private static final String PRODUCT_CACHE = "warehouse:product";

    private final WarehouseProductMapper productMapper;

    /** Refreshable bulk-discount configuration (hot-reloaded from Nacos). */
    private final WarehousePromoConfig promoConfig;

    /** Port this instance is serving on, exposed to demonstrate load balancing. */
    private final Integer servedByPort;

    public WarehouseServiceImpl(WarehouseProductMapper productMapper,
                                WarehousePromoConfig promoConfig,
                                @Value("${server.port:8081}") Integer servedByPort) {
        this.productMapper = productMapper;
        this.promoConfig = promoConfig;
        this.servedByPort = servedByPort;
    }

    @Override
    @Cacheable(cacheNames = PRODUCT_CACHE, key = "#id")
    public ProductDTO getProduct(Long id) {
        return toDTO(requireProduct(id));
    }

    @Override
    public List<ProductDTO> listProducts() {
        return productMapper.selectList(new QueryWrapper<>())
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @CacheEvict(cacheNames = PRODUCT_CACHE, key = "#id")
    public ProductDTO deductStock(Long id, Integer quantity) {
        WarehouseProduct product = requireProduct(id);
        validateQuantity(quantity);
        if (product.getAvailableStock() < quantity) {
            throw new BizException(400, "Insufficient stock for product " + id);
        }
        product.setAvailableStock(product.getAvailableStock() - quantity);
        productMapper.updateById(product);
        return toDTO(product);
    }

    @Override
    @CacheEvict(cacheNames = PRODUCT_CACHE, key = "#id")
    public ProductDTO restoreStock(Long id, Integer quantity) {
        WarehouseProduct product = requireProduct(id);
        validateQuantity(quantity);
        product.setAvailableStock(product.getAvailableStock() + quantity);
        productMapper.updateById(product);
        return toDTO(product);
    }

    @Override
    public Integer getServedByPort() {
        return servedByPort;
    }

    @Override
    public BigDecimal getPromoRate() {
        return promoConfig.getBulkDiscountRate();
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BizException(400, "Quantity must be a positive integer");
        }
    }

    private WarehouseProduct requireProduct(Long id) {
        if (id == null) {
            throw new BizException(400, "Product id is required");
        }
        WarehouseProduct product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException(404, "Product not found: " + id);
        }
        return product;
    }

    private ProductDTO toDTO(WarehouseProduct product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setSkuCode(product.getSkuCode());
        dto.setProductName(product.getProductName());
        dto.setWholesalePrice(product.getWholesalePrice());
        dto.setMinOrderQty(product.getMinOrderQty());
        dto.setAvailableStock(product.getAvailableStock());
        dto.setPromoRate(promoConfig.getBulkDiscountRate());
        dto.setServedByPort(servedByPort);
        return dto;
    }
}
