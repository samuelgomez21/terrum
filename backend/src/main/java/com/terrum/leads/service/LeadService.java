package com.terrum.leads.service;

import com.terrum.leads.dto.AdminLeadResponse;
import com.terrum.leads.dto.CreateLeadRequest;
import com.terrum.leads.dto.PublicLeadResponse;
import com.terrum.leads.dto.UpdateLeadStatusRequest;
import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import com.terrum.leads.entity.LeadSource;
import com.terrum.leads.repository.LeadRepository;
import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.Project;
import com.terrum.projects.repository.LotRepository;
import com.terrum.projects.repository.ProjectRepository;
import com.terrum.shared.pagination.PageResponse;
import com.terrum.shared.pagination.PaginationGuard;
import com.terrum.shared.persistence.LikePattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LeadService {

    private final LeadRepository leadRepository;
    private final ProjectRepository projectRepository;
    private final LotRepository lotRepository;

    public LeadService(LeadRepository leadRepository, ProjectRepository projectRepository, LotRepository lotRepository) {
        this.leadRepository = leadRepository;
        this.projectRepository = projectRepository;
        this.lotRepository = lotRepository;
    }

    @Transactional
    public PublicLeadResponse createPublicLead(CreateLeadRequest request) {
        return createLead(request, LeadSource.WEB);
    }

    @Transactional
    public PublicLeadResponse createConciergeLead(CreateLeadRequest request) {
        return createLead(request, LeadSource.CONCIERGE);
    }

    private PublicLeadResponse createLead(CreateLeadRequest request, LeadSource source) {
        Lead lead = new Lead();
        lead.setFullName(request.fullName().trim());
        lead.setPhone(request.phone().trim());
        lead.setEmail(clean(request.email()));
        lead.setMessage(clean(request.message()));
        lead.setSource(source.name());
        lead.setStatus(LeadStatus.NEW);
        assignProjectAndLot(lead, request.projectId(), request.lotId());

        Lead saved = leadRepository.save(lead);
        return new PublicLeadResponse(saved.getId(), "Solicitud recibida correctamente");
    }

    private void assignProjectAndLot(Lead lead, Long projectId, Long lotId) {
        Project project = null;

        if (projectId != null) {
            project = projectRepository.findByIdAndPublishedTrue(projectId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referencia publica no valida"));
        }

        if (lotId == null) {
            lead.setProject(project);
            return;
        }

        Lot lot = lotRepository.findByIdAndProjectPublishedTrue(lotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referencia publica no valida"));
        Project lotProject = lot.getProject();

        if (project != null && !lotProject.getId().equals(project.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referencia publica no valida");
        }

        lead.setProject(project == null ? lotProject : project);
        lead.setLot(lot);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminLeadResponse> findAdminLeads(LeadStatus status, Long projectId, String search, int page, int size) {
        int safePage = PaginationGuard.requirePageInRange(page, PaginationGuard.MAX_ADMIN_PAGE);
        int safeSize = Math.clamp(size, 1, 50);
        return PageResponse.from(leadRepository.searchLeads(
                status,
                projectId,
                LikePattern.containsLowercase(search),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        ).map(this::toAdminResponse));
    }

    @Transactional
    public AdminLeadResponse updateStatus(Long id, UpdateLeadStatusRequest request) {
        Lead lead = leadRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead no encontrado"));
        lead.setStatus(request.status());
        return toAdminResponse(lead);
    }

    private AdminLeadResponse toAdminResponse(Lead lead) {
        Project project = lead.getProject();
        Lot lot = lead.getLot();
        return new AdminLeadResponse(
                lead.getId(),
                lead.getFullName(),
                lead.getPhone(),
                lead.getEmail(),
                lead.getMessage(),
                lead.getSource(),
                lead.getStatus(),
                project == null ? null : project.getId(),
                project == null ? null : project.getName(),
                lot == null ? null : lot.getId(),
                lot == null ? null : lot.getCode(),
                lead.getCreatedAt()
        );
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
