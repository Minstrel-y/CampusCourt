package com.campuscourt.backend.court.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.court.dto.CourtWriteRequest;
import com.campuscourt.backend.court.dto.OpeningRuleRequest;
import com.campuscourt.backend.court.dto.RestrictionRequest;
import com.campuscourt.backend.court.entity.Court;
import com.campuscourt.backend.court.entity.CourtOpeningRule;
import com.campuscourt.backend.court.entity.CourtSlotRestriction;
import com.campuscourt.backend.court.exception.CourtNotFoundException;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.court.mapper.OpeningRuleMapper;
import com.campuscourt.backend.court.mapper.RestrictionMapper;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class AdminCourtService {
    private final AuthService auth;
    private final CourtMapper courts;
    private final OpeningRuleMapper rules;
    private final RestrictionMapper restrictions;
    private final FaultReportMapper locks;

    public AdminCourtService(AuthService auth, CourtMapper courts, OpeningRuleMapper rules,
                             RestrictionMapper restrictions, FaultReportMapper locks) {
        this.auth = auth;
        this.courts = courts;
        this.rules = rules;
        this.restrictions = restrictions;
        this.locks = locks;
    }

    @Transactional
    public Court create(CourtWriteRequest request) {
        auth.requireRole("ADMIN");
        Court court = new Court();
        court.setCourtName(request.courtName());
        court.setLocation(request.location());
        court.setDescription(request.description());
        court.setStatus("NORMAL");
        courts.insert(court);
        return court;
    }

    @Transactional
    public Court update(Long id, CourtWriteRequest request) {
        auth.requireRole("ADMIN");
        lockCourt(id);
        Court court = courts.selectById(id);
        court.setCourtName(request.courtName());
        court.setLocation(request.location());
        court.setDescription(request.description());
        courts.updateById(court);
        return court;
    }

    public List<CourtOpeningRule> rules(Long courtId) {
        auth.requireRole("ADMIN");
        requireCourt(courtId);
        return rules.selectList(new LambdaQueryWrapper<CourtOpeningRule>()
                .eq(CourtOpeningRule::getCourtId, courtId)
                .orderByAsc(CourtOpeningRule::getWeekday, CourtOpeningRule::getStartTime));
    }

    @Transactional
    public CourtOpeningRule addRule(Long courtId, OpeningRuleRequest request) {
        auth.requireRole("ADMIN");
        if (!request.startTime().isBefore(request.endTime())) badWindow();
        lockCourt(courtId);
        CourtOpeningRule rule = new CourtOpeningRule();
        rule.setCourtId(courtId);
        rule.setWeekday(request.weekday());
        rule.setStartTime(request.startTime());
        rule.setEndTime(request.endTime());
        rule.setStatus("ACTIVE");
        rules.insert(rule);
        return rule;
    }

    @Transactional
    public void deactivateRule(Long id) {
        auth.requireRole("ADMIN");
        CourtOpeningRule rule = rules.selectById(id);
        if (rule == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "开放规则不存在");
        lockCourt(rule.getCourtId());
        if (rules.deactivate(id) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "开放规则已停用");
    }

    public List<CourtSlotRestriction> restrictions(Long courtId) {
        auth.requireRole("ADMIN");
        requireCourt(courtId);
        return restrictions.selectList(new LambdaQueryWrapper<CourtSlotRestriction>()
                .eq(CourtSlotRestriction::getCourtId, courtId)
                .orderByDesc(CourtSlotRestriction::getStartAt));
    }

    @Transactional
    public CourtSlotRestriction addRestriction(Long courtId, RestrictionRequest request) {
        auth.requireRole("ADMIN");
        if (!request.startAt().isBefore(request.endAt())) badWindow();
        lockCourt(courtId);
        CourtSlotRestriction restriction = new CourtSlotRestriction();
        restriction.setCourtId(courtId);
        restriction.setStartAt(request.startAt());
        restriction.setEndAt(request.endAt());
        restriction.setReason(request.reason());
        restriction.setRestrictionType(request.restrictionType());
        restriction.setStatus("ACTIVE");
        restrictions.insert(restriction);
        return restriction;
    }

    @Transactional
    public void releaseRestriction(Long id) {
        auth.requireRole("ADMIN");
        CourtSlotRestriction restriction = restrictions.selectById(id);
        if (restriction == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "限制不存在");
        lockCourt(restriction.getCourtId());
        if (restrictions.release(id) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "限制已释放或需由维修流程解除");
        }
    }

    private void lockCourt(Long id) {
        if (locks.lockCourt(id) == null) throw new CourtNotFoundException(id);
    }

    private void requireCourt(Long id) {
        if (courts.selectById(id) == null) throw new CourtNotFoundException(id);
    }

    private void badWindow() {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "时间范围不合法");
    }
}
