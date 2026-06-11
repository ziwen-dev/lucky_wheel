package com.company.luckywheel.repository;

import com.company.luckywheel.model.Prize;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PrizeRepository {
    private static final String REMAINING_SQL =
            ", p.quantity - IFNULL((SELECT COUNT(*) FROM winning_record wr WHERE wr.prize_id = p.id), 0) AS remaining";

    private static final String RESERVED_SQL =
            "IFNULL((SELECT COUNT(*) FROM participant pt WHERE pt.assigned_prize_id = p.id " +
                    "AND NOT EXISTS (SELECT 1 FROM winning_record wr WHERE wr.participant_name = pt.name)), 0)";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Prize> mapper = (rs, rowNum) -> {
        Prize prize = new Prize();
        prize.setId(rs.getLong("id"));
        prize.setRankName(rs.getString("rank_name"));
        prize.setPrizeName(rs.getString("prize_name"));
        prize.setImageUrl(rs.getString("image_url"));
        prize.setWeight(rs.getInt("weight"));
        prize.setQuantity(rs.getInt("quantity"));
        prize.setSortOrder(rs.getInt("sort_order"));
        prize.setEnabled(rs.getInt("enabled") == 1);
        if (hasColumn(rs, "remaining")) {
            prize.setRemaining(rs.getInt("remaining"));
        }
        return prize;
    };

    public PrizeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Prize> findAll() {
        return jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL + " FROM prize p ORDER BY p.sort_order ASC, p.id ASC",
                mapper);
    }

    public List<Prize> findEnabled() {
        return jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL + " FROM prize p WHERE p.enabled = 1 ORDER BY p.sort_order ASC, p.id ASC",
                mapper);
    }

    public List<Prize> findEnabledWithStock() {
        return jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL +
                        " FROM prize p WHERE p.enabled = 1" +
                        " AND p.quantity > IFNULL((SELECT COUNT(*) FROM winning_record wr WHERE wr.prize_id = p.id), 0)" +
                        " ORDER BY p.sort_order ASC, p.id ASC",
                mapper);
    }

    /**
     * 随机抽奖可用奖品：总库存减去已中奖、再减去指定未抽人数。
     */
    public List<Prize> findEnabledWithStockForRandom() {
        return jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL +
                        " FROM prize p WHERE p.enabled = 1" +
                        " AND (p.quantity - IFNULL((SELECT COUNT(*) FROM winning_record wr WHERE wr.prize_id = p.id), 0) - " +
                        RESERVED_SQL + ") > 0" +
                        " ORDER BY p.sort_order ASC, p.id ASC",
                mapper);
    }

    public Prize findById(Long id) {
        List<Prize> list = jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL + " FROM prize p WHERE p.id = ?",
                mapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Prize findByIdForUpdate(Long id) {
        List<Prize> list = jdbcTemplate.query(
                "SELECT p.*" + REMAINING_SQL + " FROM prize p WHERE p.id = ? FOR UPDATE",
                mapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int countWonByPrizeId(Long prizeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM winning_record WHERE prize_id = ?",
                Integer.class, prizeId);
        return count == null ? 0 : count;
    }

    public void save(Prize prize) {
        if (prize.getId() == null) {
            jdbcTemplate.update(
                    "INSERT INTO prize (rank_name, prize_name, image_url, weight, quantity, sort_order, enabled) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    prize.getRankName(), prize.getPrizeName(), prize.getImageUrl(), prize.getWeight(),
                    prize.getQuantity(), prize.getSortOrder(), Boolean.TRUE.equals(prize.getEnabled()) ? 1 : 0);
        } else {
            jdbcTemplate.update(
                    "UPDATE prize SET rank_name = ?, prize_name = ?, image_url = ?, weight = ?, quantity = ?, sort_order = ?, enabled = ? WHERE id = ?",
                    prize.getRankName(), prize.getPrizeName(), prize.getImageUrl(), prize.getWeight(),
                    prize.getQuantity(), prize.getSortOrder(), Boolean.TRUE.equals(prize.getEnabled()) ? 1 : 0,
                    prize.getId());
        }
    }

    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM prize WHERE id = ?", id);
    }

    private static boolean hasColumn(java.sql.ResultSet rs, String column) {
        try {
            rs.findColumn(column);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
