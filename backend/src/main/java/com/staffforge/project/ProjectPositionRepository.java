package com.staffforge.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ProjectPositionRepository extends JpaRepository<ProjectPosition, Long> {
    List<ProjectPosition> findByProjectId(Long projectId);

    @Query(value = """
            WITH target_position AS (
                SELECT pp.id,
                       CASE pp.seniority_level
                           WHEN 'JUNIOR' THEN 0
                           WHEN 'MID'    THEN 1
                           WHEN 'SENIOR' THEN 2
                           WHEN 'LEAD'   THEN 3
                       END AS target_ord,
                       (SELECT COUNT(*) FROM project_position_skills pps WHERE pps.position_id = pp.id) AS req_skill_count
                FROM project_positions pp
                WHERE pp.id = :positionId
            ),
            candidate_metrics AS (
                SELECT u.id AS user_id,
                       ep.id AS profile_id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       ep.job_title,
                       ep.department,
                       ep.seniority_level,
                       ep.capacity_percentage,
                       tp.req_skill_count,
                       COALESCE(ms.matched_count, 0) AS matched_skill_count,
                       ms.matched_names,
                       CASE
                           WHEN tp.req_skill_count = 0 THEN CAST(100.0 AS DOUBLE PRECISION)
                           ELSE (COALESCE(ms.matched_count, 0) * CAST(100.0 AS DOUBLE PRECISION)) / tp.req_skill_count
                       END AS skill_score,
                       ((3 - ABS(
                           CASE ep.seniority_level
                               WHEN 'JUNIOR' THEN 0
                               WHEN 'MID'    THEN 1
                               WHEN 'SENIOR' THEN 2
                               WHEN 'LEAD'   THEN 3
                           END - tp.target_ord
                       )) * CAST(100.0 AS DOUBLE PRECISION)) / CAST(3 AS DOUBLE PRECISION) AS experience_score,
                       CASE
                           WHEN alloc_stats.has_active = 1 THEN 0
                           ELSE GREATEST(0, CAST(
                               EXTRACT(EPOCH FROM (
                                   CAST(:today AS TIMESTAMP) - CAST(COALESCE(alloc_stats.last_end_date, CAST(ep.created_at AS DATE)) AS TIMESTAMP)
                               )) / 86400 AS INTEGER
                           ))
                       END AS bench_days
                FROM employee_profiles ep
                JOIN users u ON u.id = ep.user_id
                CROSS JOIN target_position tp
                LEFT JOIN (
                    SELECT es.employee_profile_id,
                           COUNT(DISTINCT es.skill_id) AS matched_count,
                           STRING_AGG(s.name, '||' ORDER BY s.name) AS matched_names
                    FROM employee_skills es
                    JOIN project_position_skills pps ON pps.skill_id = es.skill_id AND pps.position_id = :positionId
                    JOIN skills s ON s.id = es.skill_id
                    GROUP BY es.employee_profile_id
                ) ms ON ms.employee_profile_id = ep.id
                LEFT JOIN (
                    SELECT a.user_id,
                           MAX(CASE
                               WHEN pr.status = 'ACTIVE'
                                AND a.allocation_percentage > 0
                                AND a.start_date <= :today
                                AND (a.end_date IS NULL OR a.end_date >= :today)
                               THEN 1 ELSE 0 END) AS has_active,
                           MAX(CASE
                               WHEN pr.status <> 'CANCELLED'
                                AND a.allocation_percentage > 0
                                AND a.end_date IS NOT NULL
                                AND a.end_date < :today
                               THEN a.end_date ELSE NULL END) AS last_end_date
                    FROM allocations a
                    JOIN project_positions p2 ON p2.id = a.position_id
                    JOIN projects pr ON pr.id = p2.project_id
                    GROUP BY a.user_id
                ) alloc_stats ON alloc_stats.user_id = u.id
                WHERE u.enabled = TRUE
                  AND ep.capacity_percentage > COALESCE((
                      SELECT SUM(active_alloc.allocation_percentage)
                      FROM allocations active_alloc
                      JOIN project_positions active_pos ON active_pos.id = active_alloc.position_id
                      JOIN projects active_project ON active_project.id = active_pos.project_id
                      WHERE active_alloc.user_id = u.id
                        AND active_project.status = 'ACTIVE'
                        AND active_alloc.allocation_percentage > 0
                        AND active_alloc.start_date <= :today
                        AND (active_alloc.end_date IS NULL OR active_alloc.end_date >= :today)
                  ), 0)
                  AND NOT EXISTS (
                      SELECT 1 FROM allocations dup
                      WHERE dup.position_id = tp.id AND dup.user_id = u.id
                  )
            ),
            normalized_scores AS (
                SELECT cm.*,
                       CASE
                           WHEN MAX(cm.bench_days) OVER () = 0 THEN CAST(0.0 AS DOUBLE PRECISION)
                           ELSE (cm.bench_days * CAST(100.0 AS DOUBLE PRECISION)) / NULLIF(MAX(cm.bench_days) OVER (), 0)
                       END AS bench_score
                FROM candidate_metrics cm
            ),
            ranked_candidates AS (
                SELECT ns.*,
                       (0.50 * ns.skill_score + 0.30 * ns.experience_score + 0.20 * ns.bench_score) AS raw_final_score,
                       RANK() OVER (
                           ORDER BY ROUND(CAST(0.50 * ns.skill_score + 0.30 * ns.experience_score + 0.20 * ns.bench_score AS NUMERIC), 2) DESC
                       ) AS match_rank
                FROM normalized_scores ns
            )
            SELECT rc.match_rank,
                   rc.user_id,
                   rc.profile_id,
                   rc.first_name,
                   rc.last_name,
                   rc.email,
                   rc.job_title,
                   rc.department,
                   rc.seniority_level,
                   rc.capacity_percentage,
                   rc.matched_skill_count,
                   rc.req_skill_count,
                   rc.matched_names,
                   rc.bench_days,
                   ROUND(CAST(rc.skill_score AS NUMERIC), 2) AS skill_match_score,
                   ROUND(CAST(rc.experience_score AS NUMERIC), 2) AS experience_proximity_score,
                   ROUND(CAST(rc.bench_score AS NUMERIC), 2) AS bench_time_score,
                   ROUND(CAST(rc.raw_final_score AS NUMERIC), 2) AS final_score
            FROM ranked_candidates rc
            ORDER BY final_score DESC,
                     skill_match_score DESC,
                     experience_proximity_score DESC,
                     rc.bench_days DESC,
                     rc.capacity_percentage DESC,
                     rc.user_id ASC
            """, nativeQuery = true)
    List<Object[]> findRankedEngineerMatches(
            @Param("positionId") Long positionId,
            @Param("today") LocalDate today
    );
}
