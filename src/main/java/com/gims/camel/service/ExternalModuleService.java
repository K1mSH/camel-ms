package com.gims.camel.service;

import com.gims.camel.dto.MappingConfigDto;
import com.gims.camel.dto.TableMappingDto;
import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.SyncModuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 외부 모듈 HTTP 통신 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalModuleService {

    private final RestTemplate restTemplate;
    private final MappingService mappingService;
    private final SyncModuleRepository moduleRepository;

    @Value("${sync.external-module.default-timeout:30000}")
    private int readTimeout;

    /**
     * 외부 모듈에 동기화 실행 요청 (모듈 설정의 기간 정보 사용)
     */
    public boolean requestModuleExecution(String moduleId, String moduleUrl, Long execId) {
        return requestModuleExecution(moduleId, moduleUrl, execId, null, null);
    }

    /**
     * 외부 모듈에 동기화 실행 요청 (단발성 실행 - 특정 기간 지정)
     */
    public boolean requestModuleExecution(String moduleId, String moduleUrl, Long execId,
                                           LocalDateTime customStartDt, LocalDateTime customEndDt) {
        String endpoint = moduleUrl + "/api/module/execute";

        try {
            log.info("외부 모듈 실행 요청: moduleId={}, url={}, execId={}", moduleId, endpoint, execId);

            // 모듈 정보 조회 (기간 설정)
            SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);

            // 매핑 설정 조회
            MappingConfigDto mappingConfig = mappingService.getMappingConfig(moduleId);

            // 기간 정보 설정
            LocalDateTime syncStartDt;
            LocalDateTime syncEndDt;

            if (customStartDt != null && customEndDt != null) {
                // 단발성 실행: 직접 지정한 기간 사용
                syncStartDt = customStartDt;
                syncEndDt = customEndDt;
                log.info("단발성 실행 기간: {} ~ {}", syncStartDt, syncEndDt);
            } else if (module != null) {
                // 모듈 설정의 기간 사용
                syncStartDt = module.getEffectiveStartDt();
                syncEndDt = module.getEffectiveEndDt();
                log.info("모듈 설정 기간 ({}): {} ~ {}",
                        module.getSyncPeriodMode(), syncStartDt, syncEndDt);
            } else {
                syncStartDt = null;
                syncEndDt = null;
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("moduleId", moduleId);
            requestBody.put("execId", execId);
            requestBody.put("callbackUrl", "http://localhost:8087/camel-manager/api/callback");

            // 매핑 설정에 기간 정보 추가
            if (mappingConfig != null) {
                // 기간 정보 추가
                Map<String, Object> mappingWithPeriod = buildMappingConfigWithPeriod(
                        mappingConfig, syncStartDt, syncEndDt);
                requestBody.put("mappingConfig", mappingWithPeriod);
                log.info("매핑 설정 포함: {} 개의 테이블 매핑, 기간: {} ~ {}",
                        mappingConfig.getTableMappings() != null ? mappingConfig.getTableMappings().size() : 0,
                        syncStartDt, syncEndDt);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                endpoint,
                HttpMethod.POST,
                request,
                Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                log.info("외부 모듈 실행 요청 성공: moduleId={}, execId={}", moduleId, execId);
                return true;
            } else {
                log.error("외부 모듈 실행 요청 실패: moduleId={}, status={}", moduleId, response.getStatusCode());
                return false;
            }

        } catch (HttpClientErrorException e) {
            String errorMsg = String.format("외부 모듈 클라이언트 오류: HTTP %d - %s",
                e.getStatusCode().value(), e.getStatusText());
            log.error("{} - moduleId: {}, url: {}", errorMsg, moduleId, endpoint, e);
            return false;

        } catch (HttpServerErrorException e) {
            String errorMsg = String.format("외부 모듈 서버 오류: HTTP %d - %s",
                e.getStatusCode().value(), e.getStatusText());
            log.error("{} - moduleId: {}, url: {}", errorMsg, moduleId, endpoint, e);
            return false;

        } catch (ResourceAccessException e) {
            String errorMsg;
            if (e.getCause() instanceof ConnectException) {
                errorMsg = String.format("외부 모듈 연결 실패: 모듈이 실행 중이지 않거나 URL이 잘못되었습니다 (%s)", moduleUrl);
            } else if (e.getCause() instanceof SocketTimeoutException) {
                errorMsg = String.format("외부 모듈 응답 타임아웃: 모듈이 응답하지 않습니다 (timeout: %dms)", readTimeout);
            } else {
                errorMsg = String.format("외부 모듈 네트워크 오류: %s", e.getMessage());
            }
            // 스택트레이스 없이 에러 메시지만 로깅 (연결 실패는 자주 발생할 수 있음)
            log.error("{} - moduleId: {}", errorMsg, moduleId);
            return false;

        } catch (Exception e) {
            log.error("외부 모듈 실행 요청 중 예기치 않은 오류 발생: moduleId={}, url={}", moduleId, endpoint, e);
            return false;
        }
    }

    /**
     * 매핑 설정에 기간 정보를 추가한 Map 생성
     */
    private Map<String, Object> buildMappingConfigWithPeriod(MappingConfigDto mappingConfig,
                                                              LocalDateTime syncStartDt,
                                                              LocalDateTime syncEndDt) {
        Map<String, Object> result = new HashMap<>();
        result.put("moduleId", mappingConfig.getModuleId());
        result.put("moduleName", mappingConfig.getModuleName());

        // 기간 정보 추가
        if (syncStartDt != null) {
            result.put("syncStartDt", syncStartDt.toString());
        }
        if (syncEndDt != null) {
            result.put("syncEndDt", syncEndDt.toString());
        }

        // 테이블 매핑 변환 (sourceDateColumn 포함)
        if (mappingConfig.getTableMappings() != null) {
            List<Map<String, Object>> tableMappingList = mappingConfig.getTableMappings().stream()
                    .map(tm -> {
                        Map<String, Object> tmMap = new HashMap<>();
                        tmMap.put("tableMappingId", tm.getTableMappingId());
                        tmMap.put("moduleId", tm.getModuleId());
                        tmMap.put("mappingName", tm.getMappingName());
                        tmMap.put("sourceTable", tm.getSourceTable());
                        tmMap.put("targetTable", tm.getTargetTable());
                        tmMap.put("pkColumn", tm.getPkColumn());
                        tmMap.put("targetPkColumn", tm.getTargetPkColumn());
                        tmMap.put("sourceDateColumn", tm.getSourceDateColumn());

                        // 컬럼 매핑
                        if (tm.getColumnMappings() != null) {
                            List<Map<String, Object>> colMappings = tm.getColumnMappings().stream()
                                    .map(cm -> {
                                        Map<String, Object> cmMap = new HashMap<>();
                                        cmMap.put("mappingId", cm.getMappingId());
                                        cmMap.put("sourceTable", cm.getSourceTable());
                                        cmMap.put("sourceColumn", cm.getSourceColumn());
                                        cmMap.put("targetTable", cm.getTargetTable());
                                        cmMap.put("targetColumn", cm.getTargetColumn());
                                        return cmMap;
                                    })
                                    .collect(Collectors.toList());
                            tmMap.put("columnMappings", colMappings);
                        }
                        return tmMap;
                    })
                    .collect(Collectors.toList());
            result.put("tableMappings", tableMappingList);
        }

        return result;
    }
}
