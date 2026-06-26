package com.example.demo.tenant;

import com.example.demo.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantService {

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Transactional
    public TenantResponse create(TenantRequest request) {
        String apiKey = "tk_" + UUID.randomUUID().toString().replace("-", "");
        int rateLimit = request.rateLimit() != null ? request.rateLimit() : 100;
        Tenant tenant = new Tenant(request.name(), apiKey, request.webhookUrl(), rateLimit);
        return TenantResponse.from(tenantRepository.save(tenant));
    }

    public TenantResponse getById(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> BusinessException.notFound("테넌트를 찾을 수 없습니다: " + tenantId));
        return TenantResponse.from(tenant);
    }

    public Tenant getByApiKey(String apiKey) {
        return tenantRepository.findByApiKey(apiKey)
                .orElseThrow(() -> BusinessException.unauthorized("유효하지 않은 API Key입니다."));
    }
}

