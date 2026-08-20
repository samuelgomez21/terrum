package com.terrum.leads.repository;

import com.terrum.leads.entity.Lead;
import com.terrum.leads.entity.LeadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends JpaRepository<Lead, Long> {

    @Query(value = """
            select l from Lead l
            left join fetch l.project p
            left join fetch l.lot lot
            where (:status is null or l.status = :status)
              and (:projectId is null or p.id = :projectId)
              and (:search is null
                or lower(l.fullName) like lower(concat('%', :search, '%'))
                or lower(l.phone) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.email, '')) like lower(concat('%', :search, '%')))
            """,
            countQuery = """
            select count(l) from Lead l
            left join l.project p
            where (:status is null or l.status = :status)
              and (:projectId is null or p.id = :projectId)
              and (:search is null
                or lower(l.fullName) like lower(concat('%', :search, '%'))
                or lower(l.phone) like lower(concat('%', :search, '%'))
                or lower(coalesce(l.email, '')) like lower(concat('%', :search, '%')))
            """)
    Page<Lead> searchLeads(
            @Param("status") LeadStatus status,
            @Param("projectId") Long projectId,
            @Param("search") String search,
            Pageable pageable
    );

    long countByStatus(LeadStatus status);
}
