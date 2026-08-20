package com.terrum.projects.controller;

import com.terrum.projects.dto.AdminLotResponse;
import com.terrum.projects.dto.UpdateLotStatusRequest;
import com.terrum.projects.dto.UpsertLotRequest;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.service.AdminLotService;
import com.terrum.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminLotController {

    private final AdminLotService adminLotService;

    public AdminLotController(AdminLotService adminLotService) {
        this.adminLotService = adminLotService;
    }

    @GetMapping("/projects/{projectId}/lots")
    PageResponse<AdminLotResponse> findLots(
            @PathVariable Long projectId,
            @RequestParam(required = false) LotStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return adminLotService.findLots(projectId, status, search, page, size);
    }

    @PostMapping("/projects/{projectId}/lots")
    @ResponseStatus(HttpStatus.CREATED)
    AdminLotResponse createLot(@PathVariable Long projectId, @Valid @RequestBody UpsertLotRequest request) {
        return adminLotService.createLot(projectId, request);
    }

    @PutMapping("/lots/{lotId}")
    AdminLotResponse updateLot(@PathVariable Long lotId, @Valid @RequestBody UpsertLotRequest request) {
        return adminLotService.updateLot(lotId, request);
    }

    @PatchMapping("/lots/{lotId}/status")
    AdminLotResponse updateLotStatus(@PathVariable Long lotId, @Valid @RequestBody UpdateLotStatusRequest request) {
        return adminLotService.updateLotStatus(lotId, request);
    }

    @DeleteMapping("/lots/{lotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteLot(@PathVariable Long lotId) {
        adminLotService.deleteLot(lotId);
    }
}
