package com.company.luckywheel.repository;

import com.company.luckywheel.model.Participant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Repository
public class ParticipantRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Participant> mapper = (rs, rowNum) -> {
        Participant participant = new Participant();
        participant.setId(rs.getLong("id"));
        participant.setName(rs.getString("name"));
        long assignedPrizeId = rs.getLong("assigned_prize_id");
        participant.setAssignedPrizeId(rs.wasNull() ? null : assignedPrizeId);
        return participant;
    };

    public ParticipantRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Participant> findAll() {
        return jdbcTemplate.query("SELECT * FROM participant ORDER BY id DESC", mapper);
    }

    public Participant findByName(String name) {
        List<Participant> list = jdbcTemplate.query("SELECT * FROM participant WHERE name = ?", mapper, name);
        return list.isEmpty() ? null : list.get(0);
    }

    public void save(Participant participant) {
        if (participant.getId() == null) {
            jdbcTemplate.update(
                    "INSERT INTO participant (name, assigned_prize_id) VALUES (?, ?) " +
                            "ON DUPLICATE KEY UPDATE assigned_prize_id = VALUES(assigned_prize_id)",
                    participant.getName(), participant.getAssignedPrizeId());
        } else {
            jdbcTemplate.update(
                    "UPDATE participant SET name = ?, assigned_prize_id = ? WHERE id = ?",
                    participant.getName(), participant.getAssignedPrizeId(), participant.getId());
        }
    }

    public void upsert(Participant participant) {
        save(participant);
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM participant WHERE id = ?", id);
    }

    public int batchImportRandom(List<String> names) {
        if (names == null || names.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String name : names) {
            jdbcTemplate.update(
                    "INSERT INTO participant (name, assigned_prize_id) VALUES (?, NULL) " +
                            "ON DUPLICATE KEY UPDATE assigned_prize_id = NULL",
                    name);
            count += 1;
        }
        return count;
    }

    public static List<String> parseNames(String raw) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        if (raw == null || raw.trim().isEmpty()) {
            return new ArrayList<>();
        }
        for (String part : raw.split("[，,]")) {
            String name = part.trim();
            if (!name.isEmpty()) {
                unique.add(name);
            }
        }
        return new ArrayList<>(unique);
    }

    /**
     * 已指定该奖品、但尚未完成抽奖的人数（需为指定人预留库存）。
     */
    public int countPendingAssignmentsByPrizeId(Long prizeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM participant p WHERE p.assigned_prize_id = ? " +
                        "AND NOT EXISTS (SELECT 1 FROM winning_record wr WHERE wr.participant_name = p.name)",
                Integer.class, prizeId);
        return count == null ? 0 : count;
    }
}
