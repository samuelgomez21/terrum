package com.terrum.projects.repository;

import com.terrum.projects.entity.ProjectDocument;
import com.terrum.projects.entity.ProjectDocumentType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectDocumentRepository extends JpaRepository<ProjectDocument, Long> {
    List<ProjectDocument> findByProjectIdAndActiveTrueOrderBySortOrderAscIdAsc(Long projectId);
    List<ProjectDocument> findByProjectIdOrderByIdAsc(Long projectId);
    Optional<ProjectDocument> findFirstByProjectIdAndTypeAndActiveTrueOrderByIdDesc(Long projectId, ProjectDocumentType type);
    Optional<ProjectDocument> findFirstByStorageKeyAndActiveTrue(String storageKey);
}
