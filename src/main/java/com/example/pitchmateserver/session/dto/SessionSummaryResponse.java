package com.example.pitchmateserver.session.dto;

import com.example.pitchmateserver.session.entity.Session;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SessionSummaryResponse {

    private Long videoId;
    private String videoTitle;
    private String videoThumbnailUrl;
    private Integer durationSeconds;
    private Integer totalScore;  // 멘토 평가 점수 (100점 만점), 평가 전이면 null
    private LocalDateTime createdAt;

    public static SessionSummaryResponse from(Session session, Integer totalScore) {
        return SessionSummaryResponse.builder()
                .videoId(session.getVideo().getId())
                .videoTitle(session.getVideo().getTitle())
                .videoThumbnailUrl(session.getVideo().getThumbnailUrl())
                .durationSeconds(session.getVideo().getDurationSeconds())
                .totalScore(totalScore)
                .createdAt(session.getCreatedAt())
                .build();
    }
}
