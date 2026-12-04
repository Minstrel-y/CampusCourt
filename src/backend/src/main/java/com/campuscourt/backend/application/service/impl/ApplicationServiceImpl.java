package com.campuscourt.backend.application.service.impl;

import com.campuscourt.backend.application.dto.SpecialApplicationRequest;
import com.campuscourt.backend.application.dto.ReviewRequest;
import com.campuscourt.backend.application.entity.SpecialApplication;
import com.campuscourt.backend.application.entity.SpecialApplicationItem;
import com.campuscourt.backend.application.mapper.SpecialApplicationMapper;
import com.campuscourt.backend.application.mapper.SpecialApplicationItemMapper;
import com.campuscourt.backend.application.service.ApplicationService;
import com.campuscourt.backend.application.vo.ApplicationVO;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.booking.dto.BookingRequest;
import com.campuscourt.backend.booking.entity.Booking;
import com.campuscourt.backend.booking.mapper.BookingMapper;
import com.campuscourt.backend.booking.mapper.OccupancyMapper;
import com.campuscourt.backend.court.mapper.SlotAvailabilityMapper;
import com.campuscourt.backend.court.vo.SlotAvailabilityVO;
import com.campuscourt.backend.notification.mapper.NotificationMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ApplicationServiceImpl implements ApplicationService {
    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceImpl.class);
    private final AuthService auth;
    private final SpecialApplicationMapper applications;
    private final SpecialApplicationItemMapper items;
    private final BookingMapper bookings;
    private final OccupancyMapper occupancies;
    private final SlotAvailabilityMapper slots;
    private final NotificationMapper notifications;

    public ApplicationServiceImpl(AuthService auth, SpecialApplicationMapper applications,
                                  SpecialApplicationItemMapper items, BookingMapper bookings,
                                  OccupancyMapper occupancies, SlotAvailabilityMapper slots,
                                  NotificationMapper notifications) {
        this.auth = auth;
        this.applications = applications;
        this.items = items;
        this.bookings = bookings;
        this.occupancies = occupancies;
        this.slots = slots;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public ApplicationVO submit(SpecialApplicationRequest request) {
        Long userId = auth.requireRole("USER");
        if (request.applicationReason() == null || request.applicationReason().trim().length() < 10) {
            throw badRequest("申请理由至少填写10字");
        }
        if (request.items().size() < 2) {
            throw badRequest("特殊申请至少包含两个时段");
        }
        if (applications.writtenFormColumnCount() != 6) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "特殊预约申请字段未就绪：请重启新版后端并检查启动日志中的数据库迁移结果");
        }
        List<BookingRequest> requested = request.items().stream()
                .sorted(Comparator.comparing(BookingRequest::courtId)
                        .thenComparing(BookingRequest::bookingDate)
                        .thenComparing(BookingRequest::slotId)).toList();
        if (requested.stream().distinct().count() != requested.size()) {
            throw badRequest("申请包含重复时段");
        }
        if (bookings.lockUser(userId) == null) {
            throw conflict("账号不可用");
        }
        LocalDateTime now = LocalDateTime.now();
        for (Long courtId : requested.stream().map(BookingRequest::courtId).distinct().toList()) {
            if (bookings.lockNormalCourt(courtId) == null) {
                throw conflict("场地不可预约：" + courtId);
            }
        }
        for (BookingRequest item : requested) {
            validateSlot(item, now, "AVAILABLE");
        }
        SpecialApplication application = new SpecialApplication();
        application.setUserId(userId);
        application.setApplicantName(request.applicantName().trim());
        application.setContactPhone(request.contactPhone());
        application.setOrganization(request.organization() == null ? null : request.organization().trim());
        application.setActivityName(request.activityName().trim());
        application.setParticipantCount(request.participantCount());
        application.setApplicationReason(request.applicationReason().trim());
        application.setStatus("PENDING");
        application.setCreatedAt(now);
        application.setExpiresAt(now.plusHours(2));
        applications.insert(application);

        for (BookingRequest item : requested) {
            SpecialApplicationItem detail = new SpecialApplicationItem();
            detail.setApplicationId(application.getApplicationId());
            detail.setCourtId(item.courtId());
            detail.setBookingDate(item.bookingDate());
            detail.setSlotId(item.slotId());
            items.insert(detail);
            String status = occupancies.lockStatus(item.courtId(), item.bookingDate(), item.slotId());
            try {
                int claimed = status == null
                        ? occupancies.insertLocked(item.courtId(), item.bookingDate(), item.slotId(), application.getApplicationId())
                        : "AVAILABLE".equals(status)
                        ? occupancies.claimLock(item.courtId(), item.bookingDate(), item.slotId(), application.getApplicationId()) : 0;
                if (claimed != 1) {
                    throw conflict("申请时段已被占用");
                }
            } catch (DuplicateKeyException e) {
                throw conflict("申请时段已被占用");
            }
        }
        log.info("特殊申请提交：applicationId={}, userId={}, itemCount={}",
                application.getApplicationId(), userId, requested.size());
        return ApplicationVO.from(application);
    }

    @Override
    @Transactional
    public ApplicationVO cancel(Long id) {
        Long userId = auth.requireRole("USER");
        List<SpecialApplicationItem> before = items.byApplication(id);
        lockCourts(before.stream().map(SpecialApplicationItem::getCourtId).toList());
        SpecialApplication application = requireOwnedPending(id, userId);
        if (!sameItems(before, items.byApplication(id))) throw conflict("申请时段已变化，请刷新后重试");
        if (applications.cancelByUser(id, userId) != 1) throw conflict("申请已处理");
        if (occupancies.releaseApplication(id) != before.size()) throw conflict("申请时段释放失败");
        application.setStatus("CANCELLED");
        log.info("用户取消特殊申请：applicationId={}, userId={}", id, userId);
        return ApplicationVO.from(application);
    }

    @Override
    @Transactional
    public ApplicationVO update(Long id, SpecialApplicationRequest request) {
        Long userId = auth.requireRole("USER");
        if (request.applicationReason() == null || request.applicationReason().trim().length() < 10) {
            throw badRequest("申请理由至少填写10字");
        }
        if (request.items().size() < 2) throw badRequest("特殊申请至少包含两个时段");
        List<BookingRequest> requested = request.items().stream()
                .sorted(Comparator.comparing(BookingRequest::courtId)
                        .thenComparing(BookingRequest::bookingDate)
                        .thenComparing(BookingRequest::slotId)).toList();
        if (requested.stream().distinct().count() != requested.size()) throw badRequest("申请包含重复时段");

        List<SpecialApplicationItem> before = items.byApplication(id);
        lockCourts(java.util.stream.Stream.concat(before.stream().map(SpecialApplicationItem::getCourtId),
                requested.stream().map(BookingRequest::courtId)).toList());
        SpecialApplication application = requireOwnedPending(id, userId);
        if (!sameItems(before, items.byApplication(id))) throw conflict("申请时段已变化，请刷新后重试");
        Set<BookingRequest> oldKeys = before.stream().map(this::itemKey).collect(java.util.stream.Collectors.toSet());
        Set<BookingRequest> newKeys = Set.copyOf(requested);
        LocalDateTime now = LocalDateTime.now();
        for (BookingRequest key : requested) {
            validateSlot(key, now, oldKeys.contains(key) ? "LOCKED" : "AVAILABLE");
            if (oldKeys.contains(key) && !Objects.equals(id,
                    occupancies.lockApplicationId(key.courtId(), key.bookingDate(), key.slotId()))) {
                throw conflict("原申请时段锁定已失效");
            }
        }
        for (SpecialApplicationItem old : before) {
            if (newKeys.contains(itemKey(old))) continue;
            if (occupancies.releaseApplicationSlot(old.getCourtId(), old.getBookingDate(), old.getSlotId(), id) != 1
                    || items.deleteOwned(old.getItemId(), id) != 1) throw conflict("原申请时段释放失败");
        }
        for (BookingRequest key : requested) {
            if (oldKeys.contains(key)) continue;
            SpecialApplicationItem detail = new SpecialApplicationItem();
            detail.setApplicationId(id);
            detail.setCourtId(key.courtId());
            detail.setBookingDate(key.bookingDate());
            detail.setSlotId(key.slotId());
            if (items.insert(detail) != 1) throw conflict("申请时段保存失败");
            String status = occupancies.lockStatus(key.courtId(), key.bookingDate(), key.slotId());
            try {
                int claimed = status == null
                        ? occupancies.insertLocked(key.courtId(), key.bookingDate(), key.slotId(), id)
                        : "AVAILABLE".equals(status)
                        ? occupancies.claimLock(key.courtId(), key.bookingDate(), key.slotId(), id) : 0;
                if (claimed != 1) throw conflict("申请时段已被占用");
            } catch (DuplicateKeyException e) {
                throw conflict("申请时段已被占用");
            }
        }
        if (applications.updateWrittenForm(id, userId, request) != 1) throw conflict("申请已处理");
        application.setApplicantName(request.applicantName().trim());
        application.setContactPhone(request.contactPhone());
        application.setOrganization(request.organization() == null ? null : request.organization().trim());
        application.setActivityName(request.activityName().trim());
        application.setParticipantCount(request.participantCount());
        application.setApplicationReason(request.applicationReason().trim());
        log.info("用户编辑特殊申请：applicationId={}, userId={}", id, userId);
        return ApplicationVO.from(application);
    }

    @Override
    @Transactional
    public ApplicationVO review(Long id, ReviewRequest request) {
        Long adminId = auth.requireRole("ADMIN");
        // 与预约、维修统一先锁场地再锁申请，减少交叉事务死锁。
        List<SpecialApplicationItem> details = items.byApplication(id);
        boolean courtsNormal = true;
        for (Long courtId : details.stream().map(SpecialApplicationItem::getCourtId).distinct().sorted().toList()) {
            if (bookings.lockNormalCourt(courtId) == null) courtsNormal = false;
        }
        SpecialApplication application = requirePending(id);
        if (!sameItems(details, items.byApplication(id))) throw conflict("申请时段已变化，请重新审核");
        if (!application.getExpiresAt().isAfter(LocalDateTime.now())) {
            expireLocked(application);
            return ApplicationVO.from(application);
        }
        if (!request.approved()) {
            if (request.reason() == null || request.reason().isBlank()) {
                throw badRequest("拒绝申请必须填写原因");
            }
            finish(application, "REJECTED", adminId, request.reason().trim());
            occupancies.releaseApplication(id);
            notifications.send(application.getUserId(), "特殊申请结果", "申请 #" + id + " 已拒绝：" + request.reason().trim());
            log.info("特殊申请拒绝：applicationId={}, adminId={}", id, adminId);
            return ApplicationVO.from(application);
        }

        boolean valid = !details.isEmpty() && courtsNormal;
        for (SpecialApplicationItem detail : details) {
            if (!valid) break;
            try {
                validateSlot(new BookingRequest(detail.getCourtId(), detail.getBookingDate(), detail.getSlotId()),
                        LocalDateTime.now(), "LOCKED");
            } catch (ResponseStatusException e) {
                valid = false;
                break;
            }
            if (!Objects.equals(id, occupancies.lockApplicationId(
                    detail.getCourtId(), detail.getBookingDate(), detail.getSlotId()))) valid = false;
        }
        if (!valid) {
            finish(application, "INVALIDATED", adminId, "场地或时段已不可用");
            occupancies.releaseApplication(id);
            notifications.send(application.getUserId(), "特殊申请结果", "申请 #" + id + " 因场地或时段不可用而失效");
            log.info("特殊申请失效：applicationId={}, adminId={}", id, adminId);
            return ApplicationVO.from(application);
        }

        for (SpecialApplicationItem detail : details) {
            Booking booking = new Booking();
            booking.setUserId(application.getUserId());
            booking.setCourtId(detail.getCourtId());
            booking.setBookingDate(detail.getBookingDate());
            booking.setSlotId(detail.getSlotId());
            booking.setStatus("CONFIRMED");
            booking.setBookingType("SPECIAL");
            booking.setApplicationId(id);
            bookings.insert(booking);
            if (occupancies.bookLocked(detail.getCourtId(), detail.getBookingDate(), detail.getSlotId(),
                    id, booking.getBookingId()) != 1) {
                throw new IllegalStateException("特殊申请占用转换失败");
            }
        }
        finish(application, "APPROVED", adminId, null);
        notifications.send(application.getUserId(), "特殊申请结果", "申请 #" + id + " 已通过");
        log.info("特殊申请通过：applicationId={}, adminId={}", id, adminId);
        return ApplicationVO.from(application);
    }

    @Override
    public List<ApplicationVO> mine() {
        Long userId = auth.requireRole("USER");
        return applications.byUser(userId)
                .stream().map(ApplicationVO::from).toList();
    }

    @Override
    public List<ApplicationVO> pending() {
        auth.requireRole("ADMIN");
        return applications.pending()
                .stream().map(ApplicationVO::from).toList();
    }

    @Override
    public List<SpecialApplicationItem> items(Long id) {
        Long userId = auth.requireRole("USER", "ADMIN");
        SpecialApplication application = applications.findById(id);
        if (application == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "申请不存在");
        if (!userId.equals(application.getUserId())) auth.requireRole("ADMIN");
        return items.byApplication(id);
    }

    @Override
    @Transactional
    public void expire(Long id) {
        SpecialApplication application = applications.lock(id);
        if (application != null && "PENDING".equals(application.getStatus())
                && !application.getExpiresAt().isAfter(LocalDateTime.now())) {
            expireLocked(application);
        }
    }

    @Override
    @Transactional
    public void remind(Long id) {
        SpecialApplication application = applications.lock(id);
        LocalDateTime now = LocalDateTime.now();
        if (application == null || !"PENDING".equals(application.getStatus())
                || !application.getExpiresAt().isAfter(now)
                || application.getExpiresAt().isAfter(now.plusMinutes(30))) return;
        String content = "特殊申请 #" + id + " 将在30分钟内超时，请优先处理";
        for (Long adminId : notifications.adminIds()) {
            if (notifications.countExact(adminId, "特殊申请待审核", content) == 0) {
                notifications.send(adminId, "特殊申请待审核", content);
            }
        }
    }

    private SpecialApplication requirePending(Long id) {
        SpecialApplication application = applications.lock(id);
        if (application == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "申请不存在");
        if (!"PENDING".equals(application.getStatus())) throw conflict("申请已处理");
        return application;
    }

    private SpecialApplication requireOwnedPending(Long id, Long userId) {
        SpecialApplication application = applications.lock(id);
        if (application == null || !userId.equals(application.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "申请不存在");
        }
        if (!"PENDING".equals(application.getStatus())) throw conflict("申请已处理，无法修改或取消");
        if (!application.getExpiresAt().isAfter(LocalDateTime.now())) throw conflict("申请已超时，无法修改或取消");
        return application;
    }

    private void lockCourts(List<Long> courtIds) {
        for (Long courtId : courtIds.stream().distinct().sorted().toList()) {
            if (bookings.lockCourt(courtId) == null) throw conflict("场地不存在：" + courtId);
        }
    }

    private BookingRequest itemKey(SpecialApplicationItem item) {
        return new BookingRequest(item.getCourtId(), item.getBookingDate(), item.getSlotId());
    }

    private boolean sameItems(List<SpecialApplicationItem> first, List<SpecialApplicationItem> second) {
        return first.size() == second.size()
                && first.stream().map(this::itemKey).collect(java.util.stream.Collectors.toSet())
                .equals(second.stream().map(this::itemKey).collect(java.util.stream.Collectors.toSet()));
    }

    private void expireLocked(SpecialApplication application) {
        if (applications.expire(application.getApplicationId()) != 1) throw conflict("申请已处理");
        occupancies.releaseApplication(application.getApplicationId());
        application.setStatus("EXPIRED");
        notifications.send(application.getUserId(), "特殊申请结果",
                "申请 #" + application.getApplicationId() + " 已超时失效");
    }

    private void finish(SpecialApplication application, String status, Long reviewer, String reason) {
        if (applications.review(application.getApplicationId(), status, reviewer, reason) != 1) {
            throw conflict("申请已处理");
        }
        application.setStatus(status);
        application.setRejectReason(reason);
    }

    private void validateSlot(BookingRequest item, LocalDateTime now, String expectedStatus) {
        LocalDate date = item.bookingDate();
        if (date.isBefore(now.toLocalDate()) || date.isAfter(now.toLocalDate().plusDays(7))) {
            throw badRequest("申请日期超出未来七天");
        }
        SlotAvailabilityVO slot = slots.list(item.courtId(), date, date.getDayOfWeek().getValue())
                .stream().filter(s -> item.slotId().equals(s.getSlotId())).findFirst()
                .orElseThrow(() -> badRequest("时段不存在"));
        if (!LocalDateTime.of(date, slot.getStartTime()).isAfter(now)
                || !expectedStatus.equals(slot.getStatus())) {
            throw conflict("时段不可用");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
