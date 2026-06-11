package com.company.luckywheel.web;

import com.company.luckywheel.model.WinningRecord;
import com.company.luckywheel.repository.PrizeRepository;
import com.company.luckywheel.repository.ThemeSettingRepository;
import com.company.luckywheel.repository.WinningRecordRepository;
import com.company.luckywheel.service.LotteryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class LotteryController {
    private final LotteryService lotteryService;
    private final PrizeRepository prizeRepository;
    private final ThemeSettingRepository themeSettingRepository;
    private final WinningRecordRepository winningRecordRepository;

    public LotteryController(LotteryService lotteryService,
                             PrizeRepository prizeRepository,
                             ThemeSettingRepository themeSettingRepository,
                             WinningRecordRepository winningRecordRepository) {
        this.lotteryService = lotteryService;
        this.prizeRepository = prizeRepository;
        this.themeSettingRepository = themeSettingRepository;
        this.winningRecordRepository = winningRecordRepository;
    }

    @GetMapping("/prizes")
    public ApiResponse<?> prizes() {
        return ApiResponse.ok(prizeRepository.findEnabledWithStock());
    }

    @GetMapping("/theme")
    public ApiResponse<?> theme() {
        return ApiResponse.ok(themeSettingRepository.getTheme());
    }

    @GetMapping("/winners")
    public ApiResponse<?> winners() {
        return ApiResponse.ok(winningRecordRepository.findLatest());
    }

    @PostMapping("/draw")
    public ApiResponse<WinningRecord> draw(@RequestBody Map<String, String> body) {
        try {
            return ApiResponse.ok(lotteryService.draw(body.get("name")));
        } catch (RuntimeException ex) {
            return ApiResponse.fail(ex.getMessage());
        }
    }
}
