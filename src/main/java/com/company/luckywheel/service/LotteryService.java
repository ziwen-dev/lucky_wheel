package com.company.luckywheel.service;

import com.company.luckywheel.model.Participant;
import com.company.luckywheel.model.Prize;
import com.company.luckywheel.model.WinningRecord;
import com.company.luckywheel.repository.ParticipantRepository;
import com.company.luckywheel.repository.PrizeRepository;
import com.company.luckywheel.repository.WinningRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;

@Service
public class LotteryService {
    private final PrizeRepository prizeRepository;
    private final ParticipantRepository participantRepository;
    private final WinningRecordRepository winningRecordRepository;
    private final Random random = new Random();

    public LotteryService(PrizeRepository prizeRepository,
                          ParticipantRepository participantRepository,
                          WinningRecordRepository winningRecordRepository) {
        this.prizeRepository = prizeRepository;
        this.participantRepository = participantRepository;
        this.winningRecordRepository = winningRecordRepository;
    }

    @Transactional
    public WinningRecord draw(String rawName) {
        String name = normalizeName(rawName);
        WinningRecord existing = winningRecordRepository.findByName(name);
        if (existing != null) {
            throw new IllegalStateException("该姓名已经抽过奖");
        }

        Participant participant = participantRepository.findByName(name);
        Prize prize = resolvePrize(participant);
        if (prize == null) {
            throw new IllegalStateException("奖品已全部抽完");
        }

        if (participant == null) {
            Participant created = new Participant();
            created.setName(name);
            participantRepository.upsert(created);
        }

        return winningRecordRepository.create(name, prize);
    }

    @Transactional
    public void clearAllWinningRecords() {
        winningRecordRepository.clearAll();
    }

    @Transactional
    public void deleteWinningRecord(Long id) {
        winningRecordRepository.delete(id);
    }

    private Prize resolvePrize(Participant participant) {
        if (participant != null && participant.getAssignedPrizeId() != null) {
            Prize assigned = prizeRepository.findByIdForUpdate(participant.getAssignedPrizeId());
            if (assigned == null || !Boolean.TRUE.equals(assigned.getEnabled())) {
                throw new IllegalStateException("指定奖品不存在或已停用");
            }
            if (remaining(assigned) <= 0) {
                throw new IllegalStateException("指定奖品已被抽完");
            }
            return assigned;
        }

        for (int attempt = 0; attempt < 5; attempt += 1) {
            List<Prize> available = prizeRepository.findEnabledWithStockForRandom();
            Prize picked = pickPrize(available);
            if (picked == null) {
                return null;
            }
            Prize locked = prizeRepository.findByIdForUpdate(picked.getId());
            if (locked != null && randomRemaining(locked) > 0) {
                return locked;
            }
        }

        throw new IllegalStateException("奖品已被抢完，请重试");
    }

    private int remaining(Prize prize) {
        if (prize.getRemaining() != null) {
            return prize.getRemaining();
        }
        int quantity = prize.getQuantity() == null ? 0 : prize.getQuantity();
        return quantity - prizeRepository.countWonByPrizeId(prize.getId());
    }

    private int randomRemaining(Prize prize) {
        int reserved = participantRepository.countPendingAssignmentsByPrizeId(prize.getId());
        return remaining(prize) - reserved;
    }

    private Prize pickPrize(List<Prize> prizes) {
        if (prizes == null || prizes.isEmpty()) {
            return null;
        }

        int total = 0;
        for (Prize prize : prizes) {
            total += Math.max(1, prize.getWeight() == null ? 1 : prize.getWeight());
        }

        int target = random.nextInt(total);
        for (Prize prize : prizes) {
            target -= Math.max(1, prize.getWeight() == null ? 1 : prize.getWeight());
            if (target < 0) {
                return prize;
            }
        }

        return prizes.get(prizes.size() - 1);
    }

    private String normalizeName(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.length() == 0) {
            throw new IllegalArgumentException("请输入姓名");
        }
        if (name.length() > 64) {
            throw new IllegalArgumentException("姓名不能超过64个字符");
        }
        return name;
    }
}
