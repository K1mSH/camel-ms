package com.gims.camel.controller;

import com.gims.camel.dto.DbConnectionDto;
import com.gims.camel.service.DynamicDataSourceService;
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
 * DB 연결 관리 View Controller
 */
@Slf4j
@Controller
@RequestMapping("/connection")
@RequiredArgsConstructor
public class DbConnectionViewController {

    private final DynamicDataSourceService dynamicDataSourceService;

    /**
     * DB 연결 관리 메인 페이지
     */
    @GetMapping({"", "/"})
    public String index(Model model) {
        List<DbConnectionDto> connections = dynamicDataSourceService.getAllConnections();
        model.addAttribute("connections", connections);
        return "connection/index";
    }

    /**
     * DB 연결 상세 페이지
     */
    @GetMapping("/{connectionId}")
    public String detail(@PathVariable String connectionId, Model model) {
        Optional<DbConnectionDto> connectionOpt = dynamicDataSourceService.getConnection(connectionId);
        if (connectionOpt.isEmpty()) {
            return "redirect:/connection";
        }
        model.addAttribute("connection", connectionOpt.get());
        return "connection/detail";
    }
}
