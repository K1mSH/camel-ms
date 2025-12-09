package com.gims.camel.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.CamelContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 외부 모듈로부터 콜백을 받는 컨트롤러
 */
@Slf4j
@RestController
@RequestMapping("/api/callback")
@RequiredArgsConstructor
public class ModuleCallbackController {

    /**
     * 외부 모듈 실행 시작 보고
     */
    @PostMapping("/execution/start")
    public ResponseEntity<Map<String, Object>> reportExecutionStart(@RequestBody Map<String, Object> request) {
        String moduleId = (String) request.get("moduleId");
        // execId 필드는 외부 모듈에서 보내지 않으므로 null 체크
        Long executionId = request.get("execId") != null ?
            ((Number) request.get("execId")).longValue() : null;

        log.info("외부 모듈 실행 시작 보고: moduleId={}, execId={}", moduleId, executionId);

        return ResponseEntity.ok(Map.of("success", true, "status", "received"));
    }

    /**
     * 외부 모듈 진행 상황 보고
     */
    @PostMapping("/progress")
    public ResponseEntity<Map<String, Object>> reportProgress(@RequestBody Map<String, Object> request) {
        String moduleId = (String) request.get("moduleId");
        // execId 필드 처리 (null 체크)
        Long executionId = request.get("execId") != null ?
            ((Number) request.get("execId")).longValue() : null;
        Integer percentage = request.get("progressPercent") != null ?
            (Integer) request.get("progressPercent") : null;
        String message = (String) request.get("message");

        log.info("외부 모듈 진행 상황: moduleId={}, execId={}, progress={}%, message={}",
            moduleId, executionId, percentage, message);

        return ResponseEntity.ok(Map.of("status", "received"));
    }

    /**
     * 외부 모듈 실행 완료 보고
     */
    @PostMapping("/execution/complete")
    public ResponseEntity<Map<String, Object>> reportExecutionComplete(@RequestBody Map<String, Object> request) {
        String moduleId = (String) request.get("moduleId");
        // execId 필드 처리 (null 체크)
        Long executionId = request.get("execId") != null ?
            ((Number) request.get("execId")).longValue() : null;
        Boolean success = (Boolean) request.get("success");
        String message = request.get("resultMessage") != null ?
            (String) request.get("resultMessage") : (String) request.get("message");
        Object processedCount = request.get("processedCount");
        Object errorCount = request.get("errorCount");

        log.info("외부 모듈 실행 완료 보고: moduleId={}, execId={}, success={}, processed={}, errors={}, message={}",
            moduleId, executionId, success, processedCount, errorCount, message);

        return ResponseEntity.ok(Map.of("status", "received"));
    }
}
