package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.dto.SystemConfigRequest;
import com.labedit.dto.SystemConfigVO;
import com.labedit.entity.SystemConfig;
import com.labedit.repository.SystemConfigRepository;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class SystemConfigService {

    private static final Logger log = LoggerFactory.getLogger(SystemConfigService.class);

    private final SystemConfigRepository configRepository;

    /** 本地缓存：type -> JSONObject (已启用的配置) */
    private final Map<String, JSONObject> activeConfigCache = new ConcurrentHashMap<>();

    public SystemConfigService(SystemConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    // ========== 公开方法：供其他服务读取已启用配置 ==========

    /**
     * 获取指定类型已启用的配置内容（解析为JSONObject）。
     * 内部缓存，无需重复查库。
     */
    public JSONObject getActiveConfig(String type) {
        return activeConfigCache.computeIfAbsent(type, key -> {
            SystemConfig config = configRepository.findByTypeAndEnabledTrue(key)
                    .orElse(null);
            if (config == null) {
                log.warn("未找到已启用的 {} 配置", key);
                return null;
            }
            return JSONObject.parseObject(config.getConfigContent());
        });
    }

    /**
     * 获取指定类型已启用的配置内容（原始JSON字符串）。
     */
    public String getActiveConfigContent(String type) {
        JSONObject json = getActiveConfig(type);
        return json != null ? json.toJSONString() : null;
    }

    /**
     * 检查指定类型是否有已启用的配置。
     */
    public boolean hasActiveConfig(String type) {
        return getActiveConfig(type) != null;
    }

    // ========== 后台管理CRUD ==========

    public List<SystemConfigVO> listByType(String type) {
        return configRepository.findByTypeOrderByCreatedAtDesc(type)
                .stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    public SystemConfigVO getById(Long id) {
        SystemConfig config = configRepository.findById(id)
                .orElseThrow(() -> new BusinessException("配置不存在"));
        return toVO(config);
    }

    @Transactional
    public SystemConfigVO create(SystemConfigRequest request) {
        SystemConfig config = new SystemConfig();
        config.setType(request.getType());
        config.setConfigName(request.getConfigName());
        config.setConfigContent(request.getConfigContent());

        boolean enable = request.getEnabled() != null && request.getEnabled();
        if (enable) {
            // 如果已有启用的同类型配置，先禁用
            disableOthers(request.getType(), null);
        }
        config.setEnabled(enable);

        config = configRepository.save(config);
        refreshCache(config.getType());
        return toVO(config);
    }

    @Transactional
    public SystemConfigVO update(Long id, SystemConfigRequest request) {
        SystemConfig config = configRepository.findById(id)
                .orElseThrow(() -> new BusinessException("配置不存在"));

        config.setType(request.getType());
        config.setConfigName(request.getConfigName());
        config.setConfigContent(request.getConfigContent());

        boolean enable = request.getEnabled() != null && request.getEnabled();
        if (enable && !config.getEnabled()) {
            disableOthers(request.getType(), id);
        }
        config.setEnabled(enable);

        config = configRepository.save(config);
        refreshCache(config.getType());
        return toVO(config);
    }

    @Transactional
    public void delete(Long id) {
        SystemConfig config = configRepository.findById(id)
                .orElseThrow(() -> new BusinessException("配置不存在"));
        configRepository.delete(config);
        refreshCache(config.getType());
    }

    @Transactional
    public SystemConfigVO enable(Long id) {
        SystemConfig config = configRepository.findById(id)
                .orElseThrow(() -> new BusinessException("配置不存在"));

        disableOthers(config.getType(), id);
        config.setEnabled(true);
        config = configRepository.save(config);
        refreshCache(config.getType());
        return toVO(config);
    }

    /** 清除指定类型的缓存 */
    public void refreshCache(String type) {
        activeConfigCache.remove(type);
    }

    /** 禁用同类型的其他配置 */
    private void disableOthers(String type, Long excludeId) {
        if (excludeId != null) {
            configRepository.disableOtherByTypeAndId(type, excludeId);
        } else {
            List<SystemConfig> others = configRepository.findByTypeOrderByCreatedAtDesc(type);
            for (SystemConfig other : others) {
                other.setEnabled(false);
                configRepository.save(other);
            }
        }
    }

    private SystemConfigVO toVO(SystemConfig config) {
        SystemConfigVO vo = new SystemConfigVO();
        vo.setId(config.getId());
        vo.setType(config.getType());
        vo.setConfigName(config.getConfigName());
        vo.setEnabled(config.getEnabled());
        vo.setConfigContent(config.getConfigContent());
        vo.setCreatedAt(config.getCreatedAt());
        vo.setUpdatedAt(config.getUpdatedAt());
        return vo;
    }
}
