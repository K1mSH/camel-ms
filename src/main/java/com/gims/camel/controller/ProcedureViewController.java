package com.gims.camel.controller;

import com.gims.camel.dto.DbProcedureDto;
import com.gims.camel.service.DbProcedureService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Optional;

/**
 * 프로시저 관리 View Controller
 */
@Slf4j
@Controller
@RequestMapping("/procedure")
@RequiredArgsConstructor
public class ProcedureViewController {

    private final DbProcedureService procedureService;

    /**
     * 프로시저 대시보드 (목록 + 모니터링)
     */
    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        List<DbProcedureDto> procedures = procedureService.getAllProcedures();
        model.addAttribute("procedures", procedures);
        return "procedure/dashboard";
    }

    /**
     * 프로시저 상세 페이지
     */
    @GetMapping("/{procedureId}")
    public String detail(@PathVariable String procedureId, Model model) {
        Optional<DbProcedureDto> procedureOpt = procedureService.getProcedure(procedureId);
        if (procedureOpt.isEmpty()) {
            return "redirect:/procedure";
        }
        model.addAttribute("procedure", procedureOpt.get());
        return "procedure/detail";
    }

    /**
     * 프로시저 등록/수정 폼
     */
    @GetMapping("/form")
    public String form(Model model) {
        model.addAttribute("procedure", new DbProcedureDto());
        model.addAttribute("isNew", true);
        return "procedure/form";
    }

    /**
     * 프로시저 수정 폼
     */
    @GetMapping("/form/{procedureId}")
    public String editForm(@PathVariable String procedureId, Model model) {
        Optional<DbProcedureDto> procedureOpt = procedureService.getProcedure(procedureId);
        if (procedureOpt.isEmpty()) {
            return "redirect:/procedure";
        }
        model.addAttribute("procedure", procedureOpt.get());
        model.addAttribute("isNew", false);
        return "procedure/form";
    }

    /**
     * 실행 로그 페이지
     */
    @GetMapping("/logs")
    public String logs(Model model) {
        return "procedure/logs";
    }

    /**
     * 프로시저별 실행 로그 페이지
     */
    @GetMapping("/logs/{procedureId}")
    public String logsByProcedure(@PathVariable String procedureId, Model model) {
        Optional<DbProcedureDto> procedureOpt = procedureService.getProcedure(procedureId);
        if (procedureOpt.isEmpty()) {
            return "redirect:/procedure/logs";
        }
        model.addAttribute("procedure", procedureOpt.get());
        model.addAttribute("procedureId", procedureId);
        return "procedure/logs";
    }
}
