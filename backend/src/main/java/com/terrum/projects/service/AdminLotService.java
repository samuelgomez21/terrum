package com.terrum.projects.service;

import com.terrum.projects.dto.AdminLotResponse;
import com.terrum.projects.dto.UpdateLotStatusRequest;
import com.terrum.projects.dto.UpsertLotRequest;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminLotService {

    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;
    private final LeadRepository leadRepository;

    public AdminLotService(ProjectRepository projectRepository, LotRepository lotRepository, LeadRepository leadRepository) {
        this.projectRepository = projectRepository;
        this.lotRepository = lotRepository;
        this.leadRepository = leadRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminLotResponse> findLots(Long projectId, LotStatus status, String search, int page, int size) {
        ensureProjectExists(projectId);
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_ADMIN_PAGE);
        int safeSize = Math.clamp(size, 1, 50);
        String searchPattern = LikePattern.containsLowercase(search);

        return PageResponse.from(lotRepository.searchAdminLots(
                projectId,
                status,
                searchPattern,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.asc("code"), Sort.Order.asc("id")))
        ).map(this::toResponse));
    }

    @Transactional
    public AdminLotResponse createLot(Long projectId, UpsertLotRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
        String code = request.code().trim();
        if (lotRepository.existsByProjectIdAndCodeIgnoreCase(projectId, code)) {
            throw new IllegalArgumentException("Ya existe un lote con ese codigo dentro del proyecto");
        }

        Lot lot = new Lot();
        lot.setProject(project);
        applyLotData(lot, request);
        return toResponse(lotRepository.save(lot));
    }

    @Transactional
    public AdminLotResponse updateLot(Long lotId, UpsertLotRequest request) {
        Lot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote no encontrado"));
        Long projectId = lot.getProject().getId();
        String code = request.code().trim();
        if (lotRepository.existsByProjectIdAndCodeIgnoreCaseAndIdNot(projectId, code, lotId)) {
            throw new IllegalArgumentException("Ya existe un lote con ese codigo dentro del proyecto");
        }

        applyLotData(lot, request);
        return toResponse(lot);
    }

    @Transactional
    public AdminLotResponse updateLotStatus(Long lotId, UpdateLotStatusRequest request) {
        Lot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote no encontrado"));
        lot.setStatus(request.status());
        return toResponse(lot);
    }

    @Transactional
    public void deleteLot(Long lotId) {
        Lot lot = lotRepository.findById(lotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote no encontrado"));
        if (leadRepository.existsByLotId(lotId)) {
            throw lotHasLeadsConflict();
        }

        try {
            lotRepository.delete(lot);
            lotRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw lotHasLeadsConflict();
        }
    }

    private ResponseStatusException lotHasLeadsConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El lote no puede eliminarse porque tiene contactos asociados");
    }

    private void ensureProjectExists(Long projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Proyecto no encontrado");
        }
    }

    private void applyLotData(Lot lot, UpsertLotRequest request) {
        lot.setCode(request.code().trim());
        lot.setAreaSquareMeters(request.areaSquareMeters());
        lot.setPrice(request.price());
        lot.setStatus(request.status());
        lot.setTopography(clean(request.topography()));
        lot.setCommercialNote(clean(request.commercialNote()));
    }

    private AdminLotResponse toResponse(Lot lot) {
        Project project = lot.getProject();
        return new AdminLotResponse(
                lot.getId(),
                project.getId(),
                project.getName(),
                lot.getCode(),
                lot.getAreaSquareMeters(),
                lot.getPrice(),
                lot.getStatus(),
                lot.getTopography(),
                lot.getCommercialNote()
        );
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
