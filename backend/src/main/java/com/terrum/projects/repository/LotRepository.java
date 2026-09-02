package com.terrum.projects.repository;

import com.terrum.projects.entity.Lot;
import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LotRepository extends JpaRepository<Lot, Long> {

    boolean existsByProjectIdAndCodeIgnoreCase(Long projectId, String code);

    boolean existsByProjectIdAndCodeIgnoreCaseAndIdNot(Long projectId, String code, Long id);

    java.util.Optional<Lot> findByIdAndProjectPublishedTrue(Long id);

    @Query(value = """
            select l from Lot l
            join fetch l.project p
            where p.slug = :slug and p.published = true
              and (:status is null or l.status = :status)
              and (:areaMin is null or l.areaSquareMeters >= :areaMin)
              and (:areaMax is null or l.areaSquareMeters <= :areaMax)
              and (:priceMin is null or l.price >= :priceMin)
              and (:priceMax is null or l.price <= :priceMax)
              and (:searchPattern is null or lower(l.code) like :searchPattern escape '!')
            """,
            countQuery = """
            select count(l) from Lot l
            join l.project p
            where p.slug = :slug and p.published = true
              and (:status is null or l.status = :status)
              and (:areaMin is null or l.areaSquareMeters >= :areaMin)
              and (:areaMax is null or l.areaSquareMeters <= :areaMax)
              and (:priceMin is null or l.price >= :priceMin)
              and (:priceMax is null or l.price <= :priceMax)
              and (:searchPattern is null or lower(l.code) like :searchPattern escape '!')
            """)
    Page<Lot> searchPublicLots(
            @Param("slug") String slug,
            @Param("status") LotStatus status,
            @Param("areaMin") BigDecimal areaMin,
            @Param("areaMax") BigDecimal areaMax,
            @Param("priceMin") BigDecimal priceMin,
            @Param("priceMax") BigDecimal priceMax,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );

    @Query(value = """
            select l from Lot l
            join fetch l.project p
            where p.id = :projectId
              and (:status is null or l.status = :status)
              and (:searchPattern is null or lower(l.code) like :searchPattern escape '!')
            """,
            countQuery = """
            select count(l) from Lot l
            where l.project.id = :projectId
              and (:status is null or l.status = :status)
              and (:searchPattern is null or lower(l.code) like :searchPattern escape '!')
            """)
    Page<Lot> searchAdminLots(
            @Param("projectId") Long projectId,
            @Param("status") LotStatus status,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );

    long countByStatus(LotStatus status);
}
