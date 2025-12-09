package com.gims.camel.controller;

import com.gims.camel.entity.SyncModuleEntity;
import com.gims.camel.repository.SyncModuleRepository;
import com.gims.camel.service.MappingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 매핑 설정 화면 Controller
 */
@Slf4j
@Controller
@RequestMapping("/mapping")
@RequiredArgsConstructor
public class MappingViewController {

    private final SyncModuleRepository moduleRepository;
    private final MappingService mappingService;

    /**
     * 매핑 설정 메인 화면 (모듈 목록)
     */
    @GetMapping("")
    public String mappingMain(Model model) {
        List<SyncModuleEntity> modules = moduleRepository.findAll();
        model.addAttribute("modules", modules);
        return "mapping/index";
    }

    /**
     * 모듈별 매핑 설정 화면
     */
    @GetMapping("/{moduleId}")
    public String moduleMapping(@PathVariable String moduleId, Model model) {
        SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);
        if (module == null) {
            return "redirect:/mapping";
        }

        model.addAttribute("module", module);
        model.addAttribute("tableMappings", mappingService.getTableMappings(moduleId));
        model.addAttribute("columnMappings", mappingService.getAllColumnMappings(moduleId));

        return "mapping/module-mapping";
    }

    /**
     * 테이블 매핑 추가/수정 화면
     */
    @GetMapping("/{moduleId}/table")
    public String tableMapping(@PathVariable String moduleId, Model model) {
        SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);
        if (module == null) {
            return "redirect:/mapping";
        }

        model.addAttribute("module", module);
        return "mapping/table-mapping-form";
    }

    /**
     * 테이블 매핑 수정 화면
     */
    @GetMapping("/{moduleId}/table/{tableMappingId}")
    public String editTableMapping(@PathVariable String moduleId,
                                   @PathVariable Long tableMappingId,
                                   Model model) {
        SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);
        if (module == null) {
            return "redirect:/mapping";
        }

        model.addAttribute("module", module);
        mappingService.getTableMapping(tableMappingId)
                .ifPresent(tm -> model.addAttribute("tableMapping", tm));

        return "mapping/table-mapping-form";
    }

    /**
     * 컬럼 매핑 설정 화면
     */
    @GetMapping("/{moduleId}/column/{sourceTable}/{targetTable}")
    public String columnMapping(@PathVariable String moduleId,
                                @PathVariable String sourceTable,
                                @PathVariable String targetTable,
                                Model model) {
        SyncModuleEntity module = moduleRepository.findById(moduleId).orElse(null);
        if (module == null) {
            return "redirect:/mapping";
        }

        model.addAttribute("module", module);
        model.addAttribute("sourceTable", sourceTable);
        model.addAttribute("targetTable", targetTable);
        model.addAttribute("columnMappings",
                mappingService.getColumnMappings(moduleId, sourceTable, targetTable));

        return "mapping/column-mapping";
    }
}
