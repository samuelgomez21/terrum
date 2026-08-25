package com.terrum.concierge.repository;

import com.terrum.projects.entity.LotStatus;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.terrum.projects.entity.Lot;

public interface ConciergeLotSearchRepository extends JpaRepository<Lot, Long> {

    @Query("""
            select count(l)
            from Lot l
            join l.project p
            where p.published = true
              and l.status = :status
            """)
    long countPublishedLots(@Param("status") LotStatus status);

    @Query(value = """
            select new com.terrum.concierge.repository.ConciergeLotSearchProjection(
                p.id,
                p.name,
                p.slug,
                p.location,
                p.mainImageUrl,
                l.id,
                l.code,
                l.areaSquareMeters,
                l.price,
                l.status,
                l.topography,
                l.commercialNote
            )
            from Lot l
            join l.project p
            where p.published = true
              and (:status is null or l.status = :status)
              and (:areaMin is null or l.areaSquareMeters >= :areaMin)
              and (:areaMax is null or l.areaSquareMeters <= :areaMax)
              and (:priceMin is null or l.price >= :priceMin)
              and (:priceMax is null or l.price <= :priceMax)
              and (:topographyPattern is null or lower(l.topography) like :topographyPattern escape '!')
              and (:locationPattern is null or lower(p.location) like :locationPattern escape '!')
              and (:projectPattern is null or lower(p.name) like :projectPattern escape '!' or lower(p.slug) like :projectPattern escape '!')
              and (:featured is null or p.featured = :featured)
              and (:searchTextPattern is null
                   or lower(p.name) like :searchTextPattern escape '!'
                   or lower(p.location) like :searchTextPattern escape '!'
                   or lower(l.code) like :searchTextPattern escape '!')
            order by
              case when :sortKey = 'PRICE_ASC' then l.price end asc,
              case when :sortKey = 'PRICE_DESC' then l.price end desc,
              case when :sortKey in ('AREA_ASC', 'SMALLEST') then l.areaSquareMeters end asc,
              case when :sortKey in ('AREA_DESC', 'LARGEST') then l.areaSquareMeters end desc,
              case when :sortKey = 'NEWEST' then l.id end desc,
              p.featured desc,
              p.sortOrder asc,
              p.name asc,
              l.code asc,
              l.id asc
            """,
            countQuery = """
            select count(l)
            from Lot l
            join l.project p
            where p.published = true
              and (:status is null or l.status = :status)
              and (:areaMin is null or l.areaSquareMeters >= :areaMin)
              and (:areaMax is null or l.areaSquareMeters <= :areaMax)
              and (:priceMin is null or l.price >= :priceMin)
              and (:priceMax is null or l.price <= :priceMax)
              and (:topographyPattern is null or lower(l.topography) like :topographyPattern escape '!')
              and (:locationPattern is null or lower(p.location) like :locationPattern escape '!')
              and (:projectPattern is null or lower(p.name) like :projectPattern escape '!' or lower(p.slug) like :projectPattern escape '!')
              and (:featured is null or p.featured = :featured)
              and (:searchTextPattern is null
                   or lower(p.name) like :searchTextPattern escape '!'
                   or lower(p.location) like :searchTextPattern escape '!'
                   or lower(l.code) like :searchTextPattern escape '!')
            """)
    Page<ConciergeLotSearchProjection> searchLots(
            @Param("status") LotStatus status,
            @Param("areaMin") BigDecimal areaMin,
            @Param("areaMax") BigDecimal areaMax,
            @Param("priceMin") BigDecimal priceMin,
            @Param("priceMax") BigDecimal priceMax,
            @Param("topographyPattern") String topographyPattern,
            @Param("locationPattern") String locationPattern,
            @Param("projectPattern") String projectPattern,
            @Param("featured") Boolean featured,
            @Param("searchTextPattern") String searchTextPattern,
            @Param("sortKey") String sortKey,
            Pageable pageable
    );
}
