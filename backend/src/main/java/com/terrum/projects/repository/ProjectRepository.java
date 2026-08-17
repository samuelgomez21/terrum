package com.terrum.projects.repository;

import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @EntityGraph(attributePaths = "lots")
    List<Project> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "lots")
    List<Project> findByIdIn(List<Long> ids);

    @Query("""
            select p.id from Project p
            where (:status is null or p.status = :status)
              and (:search is null
                or lower(p.name) like lower(concat('%', :search, '%'))
                or lower(p.location) like lower(concat('%', :search, '%')))
            """)
    Page<Long> searchProjectIds(
            @Param("search") String search,
            @Param("status") ProjectStatus status,
            Pageable pageable
    );
}
