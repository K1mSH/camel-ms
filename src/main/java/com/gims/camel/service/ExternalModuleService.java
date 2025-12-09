package com.gims.camel.service;

import com.gims.camel.dto.MappingConfigDto;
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
import java.util.HashMap;
import java.util.Map;

/**
 * 외부 모듈 HTTP 통신 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalModuleService {

    private final RestTemplate restTemplate;
    private final MappingService mappingService;

    @Value("${sync.external-module.default-timeout:30000}")
    private int readTimeout;

    /**
     * 외부 모듈에 동기화 실행 요청
     */
    public boolean requestModuleExecution(String moduleId, String moduleUrl, Long execId) {
        String endpoint = moduleUrl + "/api/module/execute";

        try {
            log.info("외부 모듈 실행 요청: moduleId={}, url={}, execId={}", moduleId, endpoint, execId);

            // 매핑 설정 조회
            MappingConfigDto mappingConfig = mappingService.getMappingConfig(moduleId);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("moduleId", moduleId);
            requestBody.put("execId", execId);
            requestBody.put("callbackUrl", "http://localhost:8087/camel-manager/api/callback");

            // 매핑 설정 추가
            if (mappingConfig != null) {
                requestBody.put("mappingConfig", mappingConfig);
                log.info("매핑 설정 포함: {} 개의 테이블 매핑",
                    mappingConfig.getTableMappings() != null ? mappingConfig.getTableMappings().size() : 0);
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
}
