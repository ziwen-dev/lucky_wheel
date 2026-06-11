package com.company.luckywheel.web;

import com.company.luckywheel.model.Participant;
import com.company.luckywheel.model.Prize;
import com.company.luckywheel.model.ThemeSetting;
import com.company.luckywheel.repository.ParticipantRepository;
import com.company.luckywheel.repository.PrizeRepository;
import com.company.luckywheel.repository.ThemeSettingRepository;
import com.company.luckywheel.repository.WinningRecordRepository;
import com.company.luckywheel.service.LotteryService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final PrizeRepository prizeRepository;
    private final ParticipantRepository participantRepository;
    private final ThemeSettingRepository themeSettingRepository;
    private final WinningRecordRepository winningRecordRepository;
    private final LotteryService lotteryService;

    public AdminController(PrizeRepository prizeRepository,
                           ParticipantRepository participantRepository,
                           ThemeSettingRepository themeSettingRepository,
                           WinningRecordRepository winningRecordRepository,
                           LotteryService lotteryService) {
        this.prizeRepository = prizeRepository;
        this.participantRepository = participantRepository;
        this.themeSettingRepository = themeSettingRepository;
        this.winningRecordRepository = winningRecordRepository;
        this.lotteryService = lotteryService;
    }

    @GetMapping("/prizes")
    public ApiResponse<?> allPrizes() {
        return ApiResponse.ok(prizeRepository.findAll());
    }

    @PostMapping("/prizes")
    public ApiResponse<?> savePrize(@RequestBody Prize prize) {
        if (!StringUtils.hasText(prize.getRankName()) || !StringUtils.hasText(prize.getPrizeName())) {
            return ApiResponse.fail("请填写奖项和奖品名称");
        }
        if (prize.getWeight() == null || prize.getWeight() < 1) {
            prize.setWeight(1);
        }
        if (prize.getQuantity() == null || prize.getQuantity() < 1) {
            prize.setQuantity(1);
        }
        if (prize.getSortOrder() == null) {
            prize.setSortOrder(0);
        }
        if (prize.getEnabled() == null) {
            prize.setEnabled(true);
        }
        if (prize.getId() != null) {
            int won = prizeRepository.countWonByPrizeId(prize.getId());
            if (prize.getQuantity() < won) {
                return ApiResponse.fail("奖品数量不能小于已中奖数量（" + won + "）");
            }
        }
        prizeRepository.save(prize);
        return ApiResponse.ok(prizeRepository.findAll());
    }

    @DeleteMapping("/prizes/{id}")
    public ApiResponse<?> deletePrize(@PathVariable Long id) {
        prizeRepository.delete(id);
        return ApiResponse.ok(prizeRepository.findAll());
    }

    @PostMapping("/upload")
    public ApiResponse<String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ApiResponse.fail("请选择图片");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            ext = name.substring(dot).toLowerCase();
        }
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        File dir = new File("uploads").getAbsoluteFile();
        if (!dir.exists() && !dir.mkdirs()) {
            return ApiResponse.fail("无法创建上传目录");
        }
        file.transferTo(new File(dir, filename));
        return ApiResponse.ok("/uploads/" + filename);
    }

    @GetMapping("/theme")
    public ApiResponse<?> theme() {
        return ApiResponse.ok(themeSettingRepository.getTheme());
    }

    @PostMapping("/theme")
    public ApiResponse<?> saveTheme(@RequestBody ThemeSetting theme) {
        return ApiResponse.ok(themeSettingRepository.saveTheme(theme));
    }

    @GetMapping("/participants")
    public ApiResponse<?> participants() {
        return ApiResponse.ok(participantRepository.findAll());
    }

    @PostMapping("/participants")
    public ApiResponse<?> saveParticipant(@RequestBody Participant participant) {
        if (!StringUtils.hasText(participant.getName())) {
            return ApiResponse.fail("请填写姓名");
        }
        participant.setName(participant.getName().trim());
        participantRepository.save(participant);
        return ApiResponse.ok(participantRepository.findAll());
    }

    @PostMapping("/participants/import")
    public ApiResponse<?> importParticipants(@RequestBody Map<String, String> body) {
        String raw = body == null ? null : body.get("names");
        List<String> names = ParticipantRepository.parseNames(raw);
        if (names.isEmpty()) {
            return ApiResponse.fail("请填写至少一个姓名，多个姓名用中文逗号分隔");
        }
        int count = participantRepository.batchImportRandom(names);
        return ApiResponse.ok(participantRepository.findAll(), "成功导入 " + count + " 人（均为随机抽奖）");
    }

    @DeleteMapping("/participants/{id}")
    public ApiResponse<?> deleteParticipant(@PathVariable Long id) {
        participantRepository.delete(id);
        return ApiResponse.ok(participantRepository.findAll());
    }

    @GetMapping("/winners")
    public ApiResponse<?> winners() {
        return ApiResponse.ok(winningRecordRepository.findLatest());
    }

    @PostMapping("/winners/clear")
    public ApiResponse<?> clearWinners() {
        lotteryService.clearAllWinningRecords();
        return ApiResponse.ok(winningRecordRepository.findLatest(), "中奖记录已清理，奖品剩余数量已还原");
    }

    @DeleteMapping("/winners/{id}")
    public ApiResponse<?> deleteWinner(@PathVariable Long id) {
        lotteryService.deleteWinningRecord(id);
        return ApiResponse.ok(winningRecordRepository.findLatest(), "记录已删除，奖品剩余数量已同步更新");
    }
}
