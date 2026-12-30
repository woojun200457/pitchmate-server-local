package com.example.pitchmateserver.user.dto;

import com.example.pitchmateserver.video.entity.Video;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class MenteeDashboardResponse {

    private long totalVideos;
    private Double averageScore;
    private long connectedMentorsCount;
    private List<RecentVideoSummary> recentVideos;

    @Getter
    @Builder
    public static class RecentVideoSummary {
        private Long videoId;
        private String title;
        private String thumbnailUrl;
        private Integer durationSeconds;
        private LocalDateTime createdAt;

        public static RecentVideoSummary from(Video video) {
            return RecentVideoSummary.builder()
                    .videoId(video.getId())
                    .title(video.getTitle())
                    .thumbnailUrl(video.getThumbnailUrl())
                    .durationSeconds(video.getDurationSeconds())
                    .createdAt(video.getCreatedAt())
                    .build();
        }
    }
}
