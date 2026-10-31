package io.github.felixrodrigo19.reserva.service.adapters.outbound.repository;

import io.github.felixrodrigo19.reserva.service.adapters.outbound.entity.EventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public interface EventRepository extends JpaRepository<EventEntity, UUID> {
    String SEARCH_FILTER = """
            FROM evento ev
            WHERE (CAST(:venue AS text) IS NULL OR ev.local ILIKE '%' || CAST(:venue AS text) || '%')
                AND (CAST(:date AS timestamptz) IS NULL OR EXISTS (
                    SELECT 1 FROM sessao s
                    WHERE s.evento_id = ev.id AND s.inicio >= CAST(:date AS timestamptz)))
                AND (CAST(:tsQuery AS text) IS NULL
                    OR to_tsvector('pt_unaccent', coalesce(ev.nome, '') || ' ' || coalesce(ev.descricao, ''))
                        @@ to_tsquery('pt_unaccent', CAST(:tsQuery AS text))
                    OR f_unaccent(coalesce(ev.nome, '') || ' ' || coalesce(ev.descricao, ''))
                        ILIKE f_unaccent(CAST(:pattern AS text)))
            """;

    @Query(value = """
            SELECT e.* FROM (
                SELECT ev.*,
                        ts_rank(to_tsvector('pt_unaccent', coalesce(ev.nome, '') || ' ' || coalesce(ev.descricao, '')),
                                to_tsquery('pt_unaccent', CAST(:tsQuery AS text))) AS relevance
            """ + SEARCH_FILTER + ") e ",
            countQuery = "SELECT count(*) " + SEARCH_FILTER,
            nativeQuery = true)
    Page<EventEntity> findByFilter(@Param("venue") String venue,
                                   @Param("date") LocalDateTime date,
                                   @Param("tsQuery")  String tsQuery,
                                   @Param("pattern") String pattern,
                                   Pageable pageable);
}
