package com.gims.camel.route;

import com.gims.camel.processor.ExternalModuleProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/**
 * 외부 모듈 실행을 위한 Camel Route
 *
 * Enterprise Integration Pattern:
 * - Content-Based Router: 모듈 타입에 따른 라우팅
 * - Dead Letter Channel: 에러 처리
 * - Wire Tap: 실행 로그 기록
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalModuleRoute extends RouteBuilder {

    private final ExternalModuleProcessor externalModuleProcessor;

    @Override
    public void configure() throws Exception {

        // 에러 핸들러 설정
        errorHandler(deadLetterChannel("direct:moduleExecutionError")
            .maximumRedeliveries(3)
            .redeliveryDelay(5000)
            .logRetryAttempted(true)
            .logExhausted(true));

        // 외부 모듈 실행 메인 라우트
        from("direct:executeExternalModule")
            .routeId("external-module-execution")
            .log("외부 모듈 실행 시작: ${body[moduleId]}")

            // Wire Tap - 실행 시작 로그
            .wireTap("direct:logExecutionStart")

            // 외부 모듈 실행 처리
            .process(externalModuleProcessor)

            // Content-Based Router - 성공/실패에 따른 분기
            .choice()
                .when(simple("${body[success]} == true"))
                    .log("외부 모듈 실행 성공: ${body[moduleId]}")
                    .to("direct:handleExecutionSuccess")
                .otherwise()
                    .log("외부 모듈 실행 실패: ${body[moduleId]}")
                    .to("direct:handleExecutionFailure")
            .end();

        // 실행 시작 로그
        from("direct:logExecutionStart")
            .routeId("log-execution-start")
            .log("모듈 실행 시작 로그: moduleId=${body[moduleId]}, execId=${body[execId]}");

        // 실행 성공 처리
        from("direct:handleExecutionSuccess")
            .routeId("handle-execution-success")
            .log("실행 성공 처리: ${body[moduleId]}");

        // 실행 실패 처리
        from("direct:handleExecutionFailure")
            .routeId("handle-execution-failure")
            .log("실행 실패 처리: ${body[moduleId]}, error=${body[error]}");

        // 에러 핸들러 라우트
        from("direct:moduleExecutionError")
            .routeId("module-execution-error")
            .log("모듈 실행 에러: ${exception.message}")
            .process(exchange -> {
                Exception cause = exchange.getProperty(org.apache.camel.Exchange.EXCEPTION_CAUGHT, Exception.class);
                log.error("외부 모듈 실행 중 에러 발생", cause);
            });
    }
}
