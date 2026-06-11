package com.company.luckywheel.repository;

import com.company.luckywheel.model.Prize;
import com.company.luckywheel.model.WinningRecord;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class WinningRecordRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<WinningRecord> mapper = (rs, rowNum) -> {
        WinningRecord record = new WinningRecord();
        record.setId(rs.getLong("id"));
        record.setParticipantName(rs.getString("participant_name"));
        record.setPrizeId(rs.getLong("prize_id"));
        record.setRankName(rs.getString("rank_name"));
        record.setPrizeName(rs.getString("prize_name"));
        record.setImageUrl(rs.getString("image_url"));
        record.setCreatedAt(rs.getTimestamp("created_at"));
        return record;
    };

    public WinningRecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<WinningRecord> findLatest() {
        return jdbcTemplate.query("SELECT * FROM winning_record ORDER BY id DESC", mapper);
    }

    public WinningRecord findByName(String name) {
        List<WinningRecord> list = jdbcTemplate.query("SELECT * FROM winning_record WHERE participant_name = ?", mapper, name);
        return list.isEmpty() ? null : list.get(0);
    }

    public WinningRecord create(String participantName, Prize prize) {
        try {
            jdbcTemplate.update(
                    "INSERT INTO winning_record (participant_name, prize_id, rank_name, prize_name, image_url) VALUES (?, ?, ?, ?, ?)",
                    participantName, prize.getId(), prize.getRankName(), prize.getPrizeName(), prize.getImageUrl());
        } catch (DuplicateKeyException ex) {
            return findByName(participantName);
        }
        return findByName(participantName);
    }

    public void clearAll() {
        jdbcTemplate.update("DELETE FROM winning_record");
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM winning_record WHERE id = ?", id);
    }
}
