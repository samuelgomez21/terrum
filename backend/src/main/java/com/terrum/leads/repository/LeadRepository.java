package com.terrum.leads.repository;

import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends JpaRepository<Lead, Long> {

    boolean existsByLotId(Long lotId);

    boolean existsByProjectId(Long projectId);

    @Query("select count(l) > 0 from Lead l where l.lot.project.id = :projectId")
    boolean existsByLotProjectId(@Param("projectId") Long projectId);

    @Query(value = """
            select l from Lead l
            left join fetch l.project p
            left join fetch l.lot lot
            where (:status is null or l.status = :status)
              and (:projectId is null or p.id = :projectId)
              and (:searchPattern is null
                or lower(l.fullName) like :searchPattern escape '!'
                or lower(l.phone) like :searchPattern escape '!'
                or lower(coalesce(l.email, '')) like :searchPattern escape '!')
            """,
            countQuery = """
            select count(l) from Lead l
            left join l.project p
            where (:status is null or l.status = :status)
              and (:projectId is null or p.id = :projectId)
              and (:searchPattern is null
                or lower(l.fullName) like :searchPattern escape '!'
                or lower(l.phone) like :searchPattern escape '!'
                or lower(coalesce(l.email, '')) like :searchPattern escape '!')
            """)
    Page<Lead> searchLeads(
            @Param("status") LeadStatus status,
            @Param("projectId") Long projectId,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );

    long countByStatus(LeadStatus status);
}
