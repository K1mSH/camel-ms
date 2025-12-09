package com.gims.camel.processor;

import com.gims.camel.service.ExternalModuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 외부 모듈 실행 요청 프로세서
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalModuleProcessor implements Processor {

    private final ExternalModuleService externalModuleService;

    @Override
    public void process(Exchange exchange) throws Exception {
        @SuppressWarnings("unchecked")
        Map<String, Object> body = exchange.getIn().getBody(Map.class);

        String moduleId = (String) body.get("moduleId");
        String moduleUrl = (String) body.get("moduleUrl");
        Long execId = (Long) body.get("execId");

        log.info("외부 모듈 실행 프로세서: moduleId={}, url={}, execId={}", moduleId, moduleUrl, execId);

        // 외부 모듈 실행 요청
        boolean success = externalModuleService.requestModuleExecution(moduleId, moduleUrl, execId);

        // 결과 설정
        Map<String, Object> result = new HashMap<>();
        result.put("moduleId", moduleId);
        result.put("execId", execId);
        result.put("success", success);

        if (!success) {
            result.put("error", "외부 모듈 실행 요청 실패");
        }

        exchange.getIn().setBody(result);
    }
}
