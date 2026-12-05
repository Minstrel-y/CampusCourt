package com.campuscourt.backend.fault.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.application.entity.SpecialApplication;
import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.court.mapper.CourtMapper;
import com.campuscourt.backend.fault.dto.FaultReportRequest;
import com.campuscourt.backend.fault.dto.InspectionRequest;
import com.campuscourt.backend.fault.dto.MaintenanceRequest;
import com.campuscourt.backend.fault.dto.RejectMaintenanceRequest;
import com.campuscourt.backend.fault.dto.ExtendMaintenanceRequest;
import com.campuscourt.backend.fault.entity.FaultReport;
import com.campuscourt.backend.fault.entity.InspectionRecord;
import com.campuscourt.backend.fault.entity.MaintenanceRecord;
import com.campuscourt.backend.fault.mapper.FaultReportMapper;
import com.campuscourt.backend.fault.mapper.InspectionMapper;
import com.campuscourt.backend.fault.mapper.MaintenanceMapper;
import com.campuscourt.backend.fault.service.FaultService;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FaultServiceImpl implements FaultService {
    private static final Logger log = LoggerFactory.getLogger(FaultServiceImpl.class);
    private final AuthService auth;
    private final CourtMapper courts;
    private final FaultReportMapper reports;
    private final InspectionMapper inspections;
    private final MaintenanceMapper maintenances;
    private final BookingMapper bookings;
    private final OccupancyMapper occupancies;
    private final SpecialApplicationMapper applications;
    private final NotificationMapper notifications;

    public FaultServiceImpl(AuthService auth, CourtMapper courts, FaultReportMapper reports,
                            InspectionMapper inspections, MaintenanceMapper maintenances,
                            BookingMapper bookings, OccupancyMapper occupancies,
                            SpecialApplicationMapper applications, NotificationMapper notifications) {
        this.auth = auth;
        this.courts = courts;
        this.reports = reports;
        this.inspections = inspections;
        this.maintenances = maintenances;
        this.bookings = bookings;
        this.occupancies = occupancies;
        this.applications = applications;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public FaultReport report(FaultReportRequest request) {
        Long userId = auth.requireRole("USER", "INSPECTOR", "ADMIN");
        if (courts.selectById(request.courtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        FaultReport report = new FaultReport();
        report.setReporterId(userId);
        report.setCourtId(request.courtId());
        report.setFaultType(request.faultType().trim());
        report.setDescription(request.description().trim());
        report.setStatus("PENDING_INSPECTION");
        if (reports.insert(report) != 1) throw new IllegalStateException("故障申报保存失败");
        for (Long inspectorId : notifications.inspectorIds()) {
            notifications.send(inspectorId, "场地故障待核查", "故障申报 #" + report.getReportId() + " 等待现场核查");
        }
        log.info("故障申报创建：reportId={}, courtId={}, reporterId={}", report.getReportId(), report.getCourtId(), userId);
        return report;
    }

    @Override
    public List<FaultReport> reports() {
        auth.requireRole("INSPECTOR", "ADMIN");
        return reports.selectList(new LambdaQueryWrapper<FaultReport>()
                .orderByDesc(FaultReport::getCreatedAt));
    }

    @Override
    @Transactional
    public InspectionRecord inspect(Long reportId, InspectionRequest request) {
        Long inspectorId = auth.requireRole("INSPECTOR");
        FaultReport initial = reports.selectById(reportId);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "故障申报不存在");
        if (reports.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        FaultReport report = reports.lock(reportId);
        if (report == null || !initial.getCourtId().equals(report.getCourtId())) throw conflict("故障申报已变化");
        if (!"PENDING_INSPECTION".equals(report.getStatus())) throw conflict("故障申报已核查");
        String courtStatus = reports.courtStatus(report.getCourtId());
        if ("DISABLED".equals(courtStatus)) throw conflict("场地已停用，无法提交维修审核");

        InspectionRecord inspection = new InspectionRecord();
        inspection.setReportId(reportId);
        inspection.setInspectorId(inspectorId);
        inspection.setResult(request.result());
        inspection.setSeverity(switch (request.result()) {
            case "NO_FAULT" -> "NONE";
            case "GENERAL_FAULT" -> "GENERAL";
            case "EMERGENCY_FAULT" -> "EMERGENCY";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "核查结果不合法");
        });
        inspection.setDescription(request.description().trim());
        if (inspections.insert(inspection) != 1) throw new IllegalStateException("核查记录保存失败");
        String next = "NO_FAULT".equals(request.result()) ? "RESOLVED" : "PENDING_ADMIN";
        if (reports.transition(reportId, "PENDING_INSPECTION", next) != 1) {
            throw conflict("故障申报已核查");
        }
        if (!"NO_FAULT".equals(request.result())) {
            String title = "EMERGENCY_FAULT".equals(request.result()) ? "紧急场地故障" : "场地故障待处理";
            for (Long adminId : notifications.adminIds()) {
                notifications.send(adminId, title, "场地 #" + report.getCourtId() + " 故障申报 #" + reportId + " 待处理");
            }
        }
        notifications.send(report.getReporterId(), "场地故障核查结果",
                "故障申报 #" + reportId + " 核查结果：" + request.result());
        log.info("故障核查：reportId={}, inspectorId={}, result={}", reportId, inspectorId, request.result());
        return inspection;
    }

    @Override
    public List<InspectionRecord> inspections(Long reportId) {
        auth.requireRole("INSPECTOR", "ADMIN");
        if (reports.selectById(reportId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "故障申报不存在");
        }
        return inspections.byReport(reportId);
    }

    @Override
    @Transactional
    public MaintenanceRecord confirmMaintenance(MaintenanceRequest request) {
        Long adminId = auth.requireRole("ADMIN");
        LocalDateTime now = LocalDateTime.now();
        if (!request.startTime().isBefore(request.endTime()) || !request.endTime().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "维修时间范围不合法");
        }
        InspectionRecord inspection = inspections.selectById(request.inspectionId());
        if (inspection == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "核查记录不存在");
        if ("NO_FAULT".equals(inspection.getResult())) throw conflict("无故障记录不能确认维修");
        FaultReport initial = reports.selectById(inspection.getReportId());
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "故障申报不存在");
        if (reports.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        FaultReport report = reports.lock(initial.getReportId());
        if (!"PENDING_ADMIN".equals(report.getStatus())) throw conflict("故障申报已处理");
        if ("DISABLED".equals(reports.courtStatus(report.getCourtId()))) throw conflict("场地已停用");
        MaintenanceRecord maintenance = new MaintenanceRecord();
        maintenance.setInspectionId(inspection.getInspectionId());
        maintenance.setCourtId(report.getCourtId());
        maintenance.setAdminId(adminId);
        maintenance.setDescription(request.description());
        maintenance.setStartTime(request.startTime());
        maintenance.setEndTime(request.endTime());
        maintenance.setStatus("IN_PROGRESS");
        maintenances.insert(maintenance);
        if (maintenances.restrict(report.getCourtId(), maintenance.getMaintenanceId(),
                request.startTime(), request.endTime(), "正式维修") != 1) {
            throw new IllegalStateException("维修时间限制创建失败");
        }
        if (reports.confirmMaintenance(report.getReportId(), adminId) != 1) {
            throw conflict("故障申报已处理");
        }

        handleOverlaps(report.getCourtId(), request.startTime(), request.endTime(), adminId, "场地正式维修");
        log.info("正式维修确认：maintenanceId={}, courtId={}, adminId={}", maintenance.getMaintenanceId(), report.getCourtId(), adminId);
        return maintenance;
    }

    @Override
    @Transactional
    public MaintenanceRecord extendMaintenance(Long id, ExtendMaintenanceRequest request) {
        Long adminId = auth.requireRole("ADMIN");
        MaintenanceRecord initial = maintenances.selectById(id);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "维修记录不存在");
        if (reports.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        MaintenanceRecord maintenance = maintenances.lock(id);
        if (maintenance == null || !initial.getCourtId().equals(maintenance.getCourtId())) throw conflict("维修记录已变化");
        if (!"IN_PROGRESS".equals(maintenance.getStatus())) throw conflict("维修已完成，不能延长");
        LocalDateTime oldEnd = maintenance.getEndTime();
        if (!oldEnd.equals(request.expectedEndTime())) throw conflict("维修截止时间已被修改，请刷新后重试");
        LocalDateTime newEnd = request.newEndTime();
        if (!newEnd.isAfter(oldEnd) || !newEnd.isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "新截止时间必须晚于原截止时间且在未来");
        }
        String note = "[" + LocalDateTime.now() + " 管理员#" + adminId + " 延长维修："
                + oldEnd + " → " + newEnd + "；" + request.reason().trim() + "]";
        String description = (maintenance.getDescription() == null || maintenance.getDescription().isBlank())
                ? note : maintenance.getDescription() + "\n" + note;
        if (maintenances.extend(id, oldEnd, newEnd, description) != 1
                || maintenances.extendRestriction(id, oldEnd, newEnd) != 1) {
            throw conflict("维修时间已变化或时段限制不存在，请刷新后重试");
        }
        handleOverlaps(maintenance.getCourtId(), oldEnd, newEnd, adminId, "维修延期");
        maintenance.setEndTime(newEnd);
        maintenance.setDescription(description);
        log.info("维修时间延长：maintenanceId={}, courtId={}, adminId={}, oldEnd={}, newEnd={}",
                id, maintenance.getCourtId(), adminId, oldEnd, newEnd);
        return maintenance;
    }

    private void handleOverlaps(Long courtId, LocalDateTime start, LocalDateTime end,
                                Long adminId, String reason) {
        for (Booking booking : maintenances.overlappingBookings(courtId, start, end)) {
            if (bookings.cancel(booking.getBookingId()) != 1
                    || occupancies.releaseBooked(booking.getBookingId()) != 1) {
                throw new IllegalStateException("维修取消预约与释放占用不一致");
            }
            notifications.send(booking.getUserId(), "预约因维修取消",
                    "场地 #" + courtId + " " + reason + "，预约 #" + booking.getBookingId() + " 已取消");
        }
        for (Long applicationId : maintenances.overlappingApplicationIds(courtId, start, end)) {
            SpecialApplication application = applications.lock(applicationId);
            if (application != null && "PENDING".equals(application.getStatus())) {
                if (applications.review(applicationId, "INVALIDATED", adminId, reason) != 1) {
                    throw new IllegalStateException("维修使特殊申请失效失败");
                }
                occupancies.releaseApplication(applicationId);
                notifications.send(application.getUserId(), "特殊申请失效",
                        "场地" + reason + "影响申请 #" + applicationId + "，锁定已释放");
            }
        }
    }

    @Override
    @Transactional
    public FaultReport rejectMaintenance(Long reportId, RejectMaintenanceRequest request) {
        Long adminId = auth.requireRole("ADMIN");
        FaultReport initial = reports.selectById(reportId);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "故障申报不存在");
        if (reports.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        FaultReport report = reports.lock(reportId);
        if (report == null || !initial.getCourtId().equals(report.getCourtId())) throw conflict("故障申报已变化");
        if (!"PENDING_ADMIN".equals(report.getStatus())) throw conflict("故障申报已处理");
        if (reports.rejectMaintenance(reportId, adminId, request.reason().trim()) != 1) throw conflict("故障申报已处理");
        report.setStatus("CLOSED");
        report.setAdminReason(request.reason().trim());
        report.setReviewedBy(adminId);
        report.setReviewedAt(LocalDateTime.now());
        String content = "故障申报 #" + reportId + " 未确认正式维修：" + request.reason().trim();
        notifications.send(report.getReporterId(), "故障处理结果", content);
        for (Long inspectorId : inspections.byReport(reportId).stream()
                .map(InspectionRecord::getInspectorId).distinct().toList()) {
            if (!inspectorId.equals(report.getReporterId())) notifications.send(inspectorId, "故障处理结果", content);
        }
        log.info("管理员未确认维修：reportId={}", reportId);
        return report;
    }

    @Override
    @Transactional
    public MaintenanceRecord completeMaintenance(Long id) {
        auth.requireRole("ADMIN");
        MaintenanceRecord initial = maintenances.selectById(id);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "维修记录不存在");
        if (reports.lockCourt(initial.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }
        MaintenanceRecord maintenance = maintenances.lock(id);
        if (!"IN_PROGRESS".equals(maintenance.getStatus())) throw conflict("维修已完成或取消");
        if (maintenances.complete(id) != 1 || maintenances.releaseRestriction(id) != 1
                || maintenances.resolveReport(maintenance.getInspectionId()) != 1) {
            throw new IllegalStateException("维修完成与时段限制释放不一致");
        }
        maintenance.setStatus("COMPLETED");
        maintenance.setCompletedAt(LocalDateTime.now());
        log.info("维修完成：maintenanceId={}, courtId={}", id, maintenance.getCourtId());
        return maintenance;
    }

    @Override
    public List<MaintenanceRecord> maintenances() {
        auth.requireRole("INSPECTOR", "ADMIN");
        return maintenances.selectList(new LambdaQueryWrapper<MaintenanceRecord>()
                .orderByDesc(MaintenanceRecord::getStartTime));
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
