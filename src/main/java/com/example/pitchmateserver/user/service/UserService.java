package com.example.pitchmateserver.user.service;

import com.example.pitchmateserver.auth.repository.RefreshTokenRepository;
import com.example.pitchmateserver.common.exception.BusinessException;
import com.example.pitchmateserver.common.exception.ErrorCode;
import com.example.pitchmateserver.common.storage.LocalStorageService;
import com.example.pitchmateserver.connection.entity.MentorConnection;
import com.example.pitchmateserver.connection.repository.ConnectionRepository;
import com.example.pitchmateserver.evaluation.repository.EvaluationRepository;
import com.example.pitchmateserver.feedback.repository.FeedbackRepository;
import com.example.pitchmateserver.session.repository.SessionRepository;
import com.example.pitchmateserver.user.dto.MenteeDashboardResponse;
import com.example.pitchmateserver.user.dto.MentorDashboardResponse;
import com.example.pitchmateserver.user.dto.UserResponse;
import com.example.pitchmateserver.user.entity.User;
import com.example.pitchmateserver.user.repository.UserRepository;
import com.example.pitchmateserver.video.entity.Video;
import com.example.pitchmateserver.video.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final VideoRepository videoRepository;
    private final LocalStorageService storageService;
    private final ConnectionRepository connectionRepository;
    private final EvaluationRepository evaluationRepository;
    private final FeedbackRepository feedbackRepository;
    private final SessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public UserResponse getMyInfo(Long userId) {
        return UserResponse.from(findUser(userId));
    }

    public UserResponse getUserById(Long userId) {
        return UserResponse.from(findUser(userId));
    }

    public MenteeDashboardResponse getMenteeDashboard(Long userId) {
        long totalVideos = videoRepository.countByUserId(userId);
        Double averageScore = videoRepository.findAverageScoreByUserId(userId);
        long connectedMentorsCount = connectionRepository.countByMenteeIdAndStatus(userId, MentorConnection.ConnectionStatus.ACCEPTED);

        List<Video> recentVideos = videoRepository.findTop4ByUserIdOrderByCreatedAtDesc(userId);
        List<MenteeDashboardResponse.RecentVideoSummary> recentVideoSummaries = recentVideos.stream()
                .map(MenteeDashboardResponse.RecentVideoSummary::from)
                .toList();

        return MenteeDashboardResponse.builder()
                .totalVideos(totalVideos)
                .averageScore(averageScore)
                .connectedMentorsCount(connectedMentorsCount)
                .recentVideos(recentVideoSummaries)
                .build();
    }

    @Transactional
    public void updateProfile(Long userId, String nickname, MultipartFile profileImage, String bio) {
        User user = findUser(userId);
        if (nickname != null) {
            if (!nickname.equals(user.getNickname()) && userRepository.existsByNickname(nickname)) {
                throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
            }
            user.updateNickname(nickname);
        }
        if (profileImage != null && !profileImage.isEmpty()) {
            String imageUrl = storageService.uploadFile(profileImage);
            user.updateProfileImageUrl(imageUrl);
        }
        if (bio != null) {
            user.updateBio(bio);
        }
    }

    @Transactional
    public void deleteAccount(Long userId) {
        // 다른 사람의 영상에서 이 유저를 멘토로 참조하는 FK 해제
        videoRepository.clearRequestedMentor(userId);
        feedbackRepository.clearAuthor(userId);
        evaluationRepository.clearEvaluator(userId);

        // 이 유저 소유 영상들과 자식 데이터 삭제
        List<Video> myVideos = videoRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Video video : myVideos) {
            sessionRepository.deleteByVideoId(video.getId());
            feedbackRepository.deleteByVideoId(video.getId());
            evaluationRepository.deleteByVideoId(video.getId());
        }
        videoRepository.deleteAll(myVideos);

        // 저장된 파일 삭제 (실패해도 로그만 남기고 탈퇴는 계속 진행)
        for (Video video : myVideos) {
            storageService.deleteFile(video.getVideoUrl());
            storageService.deleteFile(video.getThumbnailUrl());
        }

        connectionRepository.deleteByMenteeId(userId);
        connectionRepository.deleteByMentorId(userId);
        refreshTokenRepository.deleteByUserId(userId);

        userRepository.delete(findUser(userId));
    }

    public MentorDashboardResponse getMentorDashboard(Long mentorId) {
        List<Video> requestedVideos = videoRepository.findByRequestedMentorIdOrderByCreatedAtDesc(mentorId);

        List<Long> videoIds = requestedVideos.stream().map(Video::getId).toList();
        Set<Long> completedVideoIds = videoIds.isEmpty() ? Set.of()
                : evaluationRepository.findByVideoIdIn(videoIds)
                        .stream().map(e -> e.getVideo().getId()).collect(Collectors.toSet());

        long completedCount = completedVideoIds.size();
        long pendingCount = requestedVideos.size() - completedCount;
        long connectedMenteeCount = connectionRepository.countByMentorIdAndStatus(mentorId, MentorConnection.ConnectionStatus.ACCEPTED);

        List<MentorDashboardResponse.RequestedVideoSummary> videoSummaries = requestedVideos.stream()
                .filter(v -> !completedVideoIds.contains(v.getId()))
                .map(MentorDashboardResponse.RequestedVideoSummary::of)
                .toList();

        return MentorDashboardResponse.builder()
                .pendingFeedbackCount(pendingCount)
                .completedFeedbackCount(completedCount)
                .connectedMenteeCount(connectedMenteeCount)
                .requestedVideos(videoSummaries)
                .build();
    }

    public User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
