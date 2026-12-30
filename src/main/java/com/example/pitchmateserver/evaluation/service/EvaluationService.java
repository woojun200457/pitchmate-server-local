package com.example.pitchmateserver.evaluation.service;

import com.example.pitchmateserver.common.exception.BusinessException;
import com.example.pitchmateserver.common.exception.ErrorCode;
import com.example.pitchmateserver.evaluation.dto.EvaluationRequest;
import com.example.pitchmateserver.evaluation.dto.EvaluationResponse;
import com.example.pitchmateserver.evaluation.entity.Evaluation;
import com.example.pitchmateserver.evaluation.entity.EvaluationScore;
import com.example.pitchmateserver.evaluation.repository.EvaluationRepository;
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
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;
    private final RubricRepository rubricRepository;
    private final VideoService videoService;
    private final UserService userService;

    @Transactional
    public EvaluationResponse createMentorEvaluation(Long mentorId, Long videoId, EvaluationRequest request) {
        User mentor = userService.findUser(mentorId);
        Video video = videoService.findVideo(videoId);

        if (video.getRequestedMentor() == null || !video.getRequestedMentor().getId().equals(mentorId)) {
            throw new BusinessException(ErrorCode.VIDEO_ACCESS_DENIED);
        }
        if (evaluationRepository.existsByVideoId(videoId)) {
            throw new BusinessException(ErrorCode.EVALUATION_ALREADY_EXISTS);
        }

        Evaluation evaluation = evaluationRepository.save(Evaluation.builder()
                .video(video)
                .evaluator(mentor)
                .comment(request.getComment())
                .totalScore(0)
                .maxTotalScore(0)
                .build());

        List<EvaluationScore> scores = request.getScores().stream()
                .map(sr -> {
                    Rubric rubric = rubricRepository.findById(sr.getRubricId())
                            .orElseThrow(() -> new BusinessException(ErrorCode.RUBRIC_NOT_FOUND));
                    int cappedScore = Math.max(0, Math.min(sr.getScore(), rubric.getMaxScore()));
                    return EvaluationScore.builder()
                            .evaluation(evaluation)
                            .rubric(rubric)
                            .score(cappedScore)
                            .build();
                })
                .toList();

        evaluation.getScores().addAll(scores);
        int total = scores.stream().mapToInt(EvaluationScore::getScore).sum();
        int maxTotal = scores.stream().mapToInt(s -> s.getRubric().getMaxScore()).sum();
        evaluation.updateTotals(total, maxTotal);

        return EvaluationResponse.from(evaluation);
    }

    public List<EvaluationResponse> getEvaluationsByVideo(Long userId, Long videoId) {
        Video video = videoService.findVideo(videoId);
        checkAccess(userId, video);
        return evaluationRepository.findByVideoIdWithScores(videoId)
                .stream()
                .map(EvaluationResponse::from)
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

    public EvaluationResponse getEvaluation(Long evaluationId) {
        Evaluation evaluation = evaluationRepository.findById(evaluationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EVALUATION_NOT_FOUND));
        return EvaluationResponse.from(evaluation);
    }
}
