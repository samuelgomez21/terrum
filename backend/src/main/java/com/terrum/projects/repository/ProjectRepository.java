package com.terrum.projects.repository;

import com.terrum.projects.dto.PublicProjectCardResponse;
import com.terrum.projects.dto.PublicProjectDetailResponse;
import com.terrum.projects.entity.LotStatus;
import com.terrum.projects.entity.Project;
import com.terrum.projects.entity.ProjectStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsBySlug(String slug);

    Optional<Project> findByIdAndPublishedTrue(Long id);

    @EntityGraph(attributePaths = "lots")
    Optional<Project> findBySlugAndPublishedTrue(String slug);

    @EntityGraph(attributePaths = "lots")
    List<Project> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "lots")
    List<Project> findByIdIn(List<Long> ids);

    @EntityGraph(attributePaths = "lots")
    @Query("select p from Project p where p.id = :id")
    Optional<Project> findWithLotsById(@Param("id") Long id);

    @Query("""
            select p.id from Project p
            where (:status is null or p.status = :status)
              and (:searchPattern is null
                or lower(p.name) like :searchPattern escape '!'
                or lower(p.location) like :searchPattern escape '!')
            """)
    Page<Long> searchProjectIds(
            @Param("searchPattern") String searchPattern,
            @Param("status") ProjectStatus status,
            Pageable pageable
    );

    @Query(value = """
            select new com.terrum.projects.dto.PublicProjectCardResponse(
                p.id,
                p.slug,
                p.name,
                p.location,
                coalesce(p.shortDescription, substring(p.description, 1, 280)),
                p.status,
                p.startingPrice,
                p.areaRange,
                count(l.id),
                p.mainImageUrl,
                p.featured,
                null
            )
            from Project p
            left join Lot l on l.project = p and l.status = :availableStatus
            where p.published = true
              and (:status is null or p.status = :status)
              and (:featured is null or p.featured = :featured)
              and (:locationPattern is null or lower(p.location) like :locationPattern escape '!')
              and (:searchPattern is null
                or lower(p.name) like :searchPattern escape '!'
                or lower(p.location) like :searchPattern escape '!'
                or lower(p.description) like :searchPattern escape '!')
            group by p.id, p.slug, p.name, p.location, p.shortDescription, p.description, p.status,
                p.startingPrice, p.areaRange, p.mainImageUrl, p.featured, p.sortOrder
            """,
            countQuery = """
            select count(p)
            from Project p
            where p.published = true
              and (:status is null or p.status = :status)
              and (:featured is null or p.featured = :featured)
              and (:locationPattern is null or lower(p.location) like :locationPattern escape '!')
              and (:searchPattern is null
                or lower(p.name) like :searchPattern escape '!'
                or lower(p.location) like :searchPattern escape '!'
                or lower(p.description) like :searchPattern escape '!')
            """)
    Page<PublicProjectCardResponse> searchPublicProjects(
            @Param("searchPattern") String searchPattern,
            @Param("locationPattern") String locationPattern,
            @Param("status") ProjectStatus status,
            @Param("featured") Boolean featured,
            @Param("availableStatus") LotStatus availableStatus,
            Pageable pageable
    );

    @Query("""
            select new com.terrum.projects.dto.PublicProjectDetailResponse(
                p.id,
                p.slug,
                p.name,
                p.location,
                coalesce(p.shortDescription, substring(p.description, 1, 280)),
                p.description,
                p.status,
                p.startingPrice,
                p.areaRange,
                count(l.id),
                p.mainImageUrl,
                p.featured,
                p.metaTitle,
                p.metaDescription,
                null
            )
            from Project p
            left join Lot l on l.project = p and l.status = :availableStatus
            where p.published = true and p.slug = :slug
            group by p.id, p.slug, p.name, p.location, p.shortDescription, p.description, p.status,
                p.startingPrice, p.areaRange, p.mainImageUrl, p.featured, p.metaTitle, p.metaDescription
            """)
    Optional<PublicProjectDetailResponse> findPublicDetailBySlug(
            @Param("slug") String slug,
            @Param("availableStatus") LotStatus availableStatus
    );
}
