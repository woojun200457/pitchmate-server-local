package com.example.pitchmateserver.feedback.service;

import com.example.pitchmateserver.common.exception.BusinessException;
import com.example.pitchmateserver.common.exception.ErrorCode;
import com.example.pitchmateserver.feedback.dto.FeedbackRequest;
import com.example.pitchmateserver.feedback.dto.FeedbackResponse;
import com.example.pitchmateserver.feedback.entity.Feedback;
import com.example.pitchmateserver.feedback.repository.FeedbackRepository;
import com.example.pitchmateserver.rubric.entity.Rubric;
import com.example.pitchmateserver.rubric.repository.RubricRepository;
import com.example.pitchmateserver.user.entity.User;
import com.example.pitchmateserver.user.service.UserService;
import com.example.pitchmateserver.video.entity.Video;
import com.example.pitchmateserver.video.service.VideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final VideoService videoService;
    private final UserService userService;
    private final RubricRepository rubricRepository;

    @Transactional
    public FeedbackResponse createMentorFeedback(Long mentorId, Long videoId, FeedbackRequest request) {
        User mentor = userService.findUser(mentorId);
        Video video = videoService.findVideo(videoId);

        if (video.getRequestedMentor() == null || !video.getRequestedMentor().getId().equals(mentorId)) {
            throw new BusinessException(ErrorCode.VIDEO_ACCESS_DENIED);
        }

        Rubric rubric = request.getRubricId() != null
                ? rubricRepository.findById(request.getRubricId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.RUBRIC_NOT_FOUND))
                : null;

        Feedback.Rating rating = request.getRating() != null
                ? Feedback.Rating.valueOf(request.getRating())
                : null;

        Feedback feedback = feedbackRepository.save(Feedback.builder()
                .video(video)
                .author(mentor)
                .rubric(rubric)
                .rating(rating)
                .startTimeSeconds(request.getStartTimeSeconds())
                .endTimeSeconds(request.getEndTimeSeconds())
                .content(request.getContent())
                .build());

        return FeedbackResponse.from(feedback);
    }

    public List<FeedbackResponse> getFeedbacksByVideo(Long userId, Long videoId) {
        Video video = videoService.findVideo(videoId);
        checkAccess(userId, video);
        return feedbackRepository.findByVideoIdOrderByStartTimeSecondsAsc(videoId)
                .stream()
                .map(FeedbackResponse::from)
                .toList();
    }

    private void checkAccess(Long userId, Video video) {
        boolean isOwner = video.getUser().getId().equals(userId);
        boolean isRequestedMentor = video.getRequestedMentor() != null
                && video.getRequestedMentor().getId().equals(userId);
        if (!isOwner && !isRequestedMentor) {
            throw new BusinessException(ErrorCode.VIDEO_ACCESS_DENIED);
        }
    }

}
