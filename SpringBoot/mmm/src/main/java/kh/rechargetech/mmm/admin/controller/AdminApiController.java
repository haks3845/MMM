package kh.rechargetech.mmm.admin.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import kh.rechargetech.mmm.admin.model.vo.AdminMemberVo;
import kh.rechargetech.mmm.admin.service.AdminService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class AdminApiController {

    private final AdminService adminService;

    @GetMapping("/stats/visitors")
    public ResponseEntity<Map<String, Object>> getVisitorStats(
            @RequestParam(name = "days", defaultValue = "7") int days) {
        return ResponseEntity.ok(adminService.getVisitorStats(days));
    }

    @GetMapping("/stats/summary")
    public ResponseEntity<Map<String, Object>> getSummaryStats() {
        return ResponseEntity.ok(adminService.getSummaryStats());
    }
    
    @GetMapping("/allmembers")
    @ResponseBody
    public List<AdminMemberVo> getMemberList() {
        System.out.println("??");
        return adminService.selectAllMembers(); // Mapper 호출 결과 반환
    }
}
