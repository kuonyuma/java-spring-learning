package com.campus.barter.service;

import com.campus.barter.common.BusinessException;
import com.campus.barter.common.PageResult;
import com.campus.barter.dto.ReportNotificationDtos.CreateReportRequest;
import com.campus.barter.dto.ReportNotificationDtos.ReportResponse;
import com.campus.barter.entity.Enums.ReportStatus;
import com.campus.barter.entity.Enums.ReportTargetType;
import com.campus.barter.entity.ExchangeReview;
import com.campus.barter.entity.Item;
import com.campus.barter.entity.ReportRecord;
import com.campus.barter.entity.User;
import com.campus.barter.repository.ExchangeReviewRepository;
import com.campus.barter.repository.ItemRepository;
import com.campus.barter.repository.ReportRecordRepository;
import com.campus.barter.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final ReportRecordRepository reportRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ExchangeReviewRepository reviewRepository;
    private final UserService userService;

    public ReportService(
            ReportRecordRepository reportRepository,
            ItemRepository itemRepository,
            UserRepository userRepository,
            ExchangeReviewRepository reviewRepository,
            UserService userService
    ) {
        this.reportRepository = reportRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.userService = userService;
    }

    @Transactional
    public ReportResponse createReport(Long reporterId, CreateReportRequest req) {
        User reporter = userService.getByIdOrThrow(reporterId);

        switch (req.targetType()) {
            case ITEM -> {
                Item item = itemRepository.findWithDetailsByIdAndDeletedFalse(req.targetId())
                        .orElseThrow(() -> new BusinessException(404, "被举报的物品不存在"));
                if (item.getOwner().getId().equals(reporterId)) {
                    throw new BusinessException("不能举报自己发布的物品");
                }
            }
            case USER -> {
                if (req.targetId().equals(reporterId)) {
                    throw new BusinessException("不能举报自己");
                }
                if (!userRepository.existsById(req.targetId())) {
                    throw new BusinessException(404, "被举报的用户不存在");
                }
            }
            case REVIEW -> {
                if (!reviewRepository.existsById(req.targetId())) {
                    throw new BusinessException(404, "被举报的评价不存在");
                }
            }
        }

        ReportRecord record = new ReportRecord();
        record.setReporter(reporter);
        record.setTargetType(req.targetType());
        record.setTargetId(req.targetId());
        record.setReasonCategory(req.reasonCategory().trim());
        record.setDescription(req.description().trim());
        record.setEvidenceImage(req.evidenceImage() == null ? null : req.evidenceImage().trim());
        record.setStatus(ReportStatus.PENDING);

        return toResponse(reportRepository.save(record));
    }

    @Transactional(readOnly = true)
    public PageResult<ReportResponse> listMyReports(Long reporterId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 50));
        Page<ReportRecord> reports = reportRepository.findByReporterIdOrderByCreatedAtDesc(reporterId, pageable);
        return PageResult.from(reports.map(this::toResponse));
    }

    public ReportResponse toResponse(ReportRecord r) {
        return new ReportResponse(
                r.getId(),
                r.getReporter().getId(),
                r.getReporter().getNickname(),
                r.getReporter().getStudentNo(),
                r.getTargetType(),
                r.getTargetType().getLabel(),
                r.getTargetId(),
                resolveTargetSummary(r.getTargetType(), r.getTargetId()),
                r.getReasonCategory(),
                r.getDescription(),
                r.getEvidenceImage(),
                r.getStatus(),
                r.getStatus().getLabel(),
                r.getHandleAction(),
                r.getHandleResult(),
                r.getHandledAt(),
                r.getCreatedAt()
        );
    }

    private String resolveTargetSummary(ReportTargetType type, Long targetId) {
        return switch (type) {
            case ITEM -> itemRepository.findById(targetId)
                    .map(i -> "物品 #" + i.getId() + "《" + i.getTitle() + "》")
                    .orElse("物品 #" + targetId + "（已删除）");
            case USER -> userRepository.findById(targetId)
                    .map(u -> "用户 " + u.getNickname() + "（" + u.getStudentNo() + "）")
                    .orElse("用户 #" + targetId);
            case REVIEW -> reviewRepository.findById(targetId)
                    .map((ExchangeReview rv) -> "评价 #" + rv.getId() + "（" + rv.getRating() + "星）")
                    .orElse("评价 #" + targetId);
        };
    }
}
