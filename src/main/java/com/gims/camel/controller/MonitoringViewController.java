package com.gims.camel.controller;

import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.SyncModuleRepository;
import com.gims.camel.service.MappingService;
import com.gims.camel.service.ModuleMonitoringService;
import com.gims.camel.service.SyncValidationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 모니터링 화면 Controller
 */
@Slf4j
@Controller
@RequestMapping("/monitoring")
@RequiredArgsConstructor
public class MonitoringViewController {

    private final SyncModuleRepository moduleRepository;
    private final ModuleMonitoringService monitoringService;
    private final SyncValidationService validationService;
    private final MappingService mappingService;

    /**
     * 모니터링 대시보드 (전체 모듈 상태)
     */
    @GetMapping("")
    public String monitoringDashboard(Model model) {
        List<SyncModuleEntity> modules = moduleRepository.findByUseYn("Y");
        model.addAttribute("modules", modules);
        model.addAttribute("statusList", monitoringService.getAllCurrentStatus());
        return "monitoring/dashboard";
    }

    /**
     * 모듈별 상세 모니터링
     */
    @GetMapping("/{moduleId}")
    public String moduleDetail(@PathVariable String moduleId, Model model) {
        SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);
        if (module == null) {
            return "redirect:/monitoring";
        }

        model.addAttribute("module", module);
        model.addAttribute("currentStatus", monitoringService.getCurrentStatus(moduleId));
        model.addAttribute("errorLogs", monitoringService.getErrorLogsByModuleId(moduleId));
        model.addAttribute("latestValidation", validationService.getLatestValidation(moduleId));
        model.addAttribute("validationHistory", validationService.getValidationHistory(moduleId));
        model.addAttribute("tableMappings", mappingService.getTableMappings(moduleId));
        return "monitoring/module-detail";
    }

    /**
     * 장애 로그 목록
     */
    @GetMapping("/logs")
    public String errorLogs(Model model) {
        model.addAttribute("errorLogs", monitoringService.getErrorLogs());
        return "monitoring/error-logs";
    }
}
