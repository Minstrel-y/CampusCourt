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
        report.setFaultType(request.faultType());
        report.setDescription(request.description());
        report.setStatus("PENDING_INSPECTION");
        reports.insert(report);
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
        FaultReport report = reports.lock(reportId);
        if (report == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "故障申报不存在");
        if (!"PENDING_INSPECTION".equals(report.getStatus())) throw conflict("故障申报已核查");
        if (reports.lockCourt(report.getCourtId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "场地不存在");
        }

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
        inspection.setDescription(request.description());
        inspections.insert(inspection);
        String next = "NO_FAULT".equals(request.result()) ? "RESOLVED" : "PENDING_ADMIN";
        if (reports.transition(reportId, "PENDING_INSPECTION", next) != 1) {
            throw conflict("故障申报已核查");
        }
        if (!"NO_FAULT".equals(request.result())) {
            if (reports.transitionCourt(report.getCourtId(), "NORMAL", "TEMP_CLOSED") != 1) {
                throw conflict("场地已关闭或维修，不能重复临时关闭");
            }
            String title = "EMERGENCY_FAULT".equals(request.result()) ? "紧急场地故障" : "场地故障待处理";
            for (Long adminId : notifications.adminIds()) {
                notifications.send(adminId, title, "场地 #" + report.getCourtId() + " 故障申报 #" + reportId + " 待处理");
            }
        }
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
        if (reports.transitionCourt(report.getCourtId(), "TEMP_CLOSED", "MAINTENANCE") != 1) {
            throw conflict("场地状态不允许确认维修");
        }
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
        if (reports.transition(report.getReportId(), "PENDING_ADMIN", "MAINTENANCE") != 1) {
            throw conflict("故障申报已处理");
        }

        for (Booking booking : maintenances.overlappingBookings(report.getCourtId(),
                request.startTime(), request.endTime())) {
            if (bookings.cancel(booking.getBookingId()) != 1
                    || occupancies.releaseBooked(booking.getBookingId()) != 1) {
                throw new IllegalStateException("维修取消预约与释放占用不一致");
            }
            notifications.send(booking.getUserId(), "预约因维修取消",
                    "场地 #" + report.getCourtId() + " 维修，预约 #" + booking.getBookingId() + " 已取消");
        }
        for (Long applicationId : maintenances.overlappingApplicationIds(report.getCourtId(),
                request.startTime(), request.endTime())) {
            SpecialApplication application = applications.lock(applicationId);
            if (application != null && "PENDING".equals(application.getStatus())) {
                if (applications.review(applicationId, "INVALIDATED", adminId, "场地正式维修") != 1) {
                    throw new IllegalStateException("维修使特殊申请失效失败");
                }
                occupancies.releaseApplication(applicationId);
                notifications.send(application.getUserId(), "特殊申请失效",
                        "场地维修影响申请 #" + applicationId + "，锁定已释放");
            }
        }
        log.info("正式维修确认：maintenanceId={}, courtId={}, adminId={}", maintenance.getMaintenanceId(), report.getCourtId(), adminId);
        return maintenance;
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
        if (maintenances.complete(id) != 1 || reports.transitionCourt(maintenance.getCourtId(),
                "MAINTENANCE", "NORMAL") != 1) {
            throw new IllegalStateException("维修完成与场地恢复不一致");
        }
        maintenances.releaseRestriction(id);
        maintenances.resolveReport(maintenance.getInspectionId());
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
