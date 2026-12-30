package com.example.pitchmateserver.evaluation.controller;

import com.example.pitchmateserver.common.response.ApiResponse;
import com.example.pitchmateserver.common.response.SuccessCode;
import com.example.pitchmateserver.common.security.CurrentUser;
import com.example.pitchmateserver.evaluation.dto.EvaluationRequest;
import com.example.pitchmateserver.evaluation.dto.EvaluationResponse;
import com.example.pitchmateserver.evaluation.service.EvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "평가", description = "멘토 루브릭 평가(총평) 작성 및 조회 API")
@RestController
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;

    @Operation(
            summary = "멘토 총평 작성",
            description = """
                    멘토가 멘티의 영상에 루브릭 기반 점수와 종합 총평을 작성합니다.

                    **요청 형식**
                    ```json
                    {
                      "scores": [
                        { "rubricId": 1, "score": 8 },
                        { "rubricId": 2, "score": 7 }
                      ],
                      "comment": "전반적으로 좋은 발표였습니다."
                    }
                    ```
                    루브릭 ID는 `GET /api/rubrics`에서 조회합니다.

                    **에러 응답**
                    - 400 (code 4000): scores 미입력
                    - 401: 인증 토큰 없음 또는 만료
                    - 403 (code 4009): 해당 영상의 피드백 요청받은 멘토가 아님
                    - 404 (code 4008): 영상을 찾을 수 없음
                    - 404 (code 4014): 루브릭을 찾을 수 없음
                    - 409 (code 4025): 이미 이 영상에 총평을 작성함
                    """
    )
    @PostMapping("/api/videos/{videoId}/evaluations")
    public ResponseEntity<ApiResponse<EvaluationResponse>> createMentorEvaluation(
            @CurrentUser Long userId,
            @PathVariable Long videoId,
            @Valid @RequestBody EvaluationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(SuccessCode.SUCCESS, HttpStatus.CREATED,
                        evaluationService.createMentorEvaluation(userId, videoId, request)));
    }

    @Operation(
            summary = "평가 목록 조회",
            description = """
                    특정 영상의 멘토 평가 목록을 반환합니다.

                    각 평가에는 다음이 포함됩니다.
                    - `totalScore` / `maxTotalScore`: 합산 점수 / 만점 (예: 75 / 100)
                    - `comment`: 멘토의 종합 총평
                    - `scores`: 루브릭별 점수 및 코멘트

                    **에러 응답**
                    - 401: 인증 토큰 없음 또는 만료
                    - 403 (code 4009): 본인 영상이 아니거나 피드백 요청받은 멘토가 아님
                    - 404 (code 4008): 영상을 찾을 수 없음
                    """
    )
    @GetMapping("/api/videos/{videoId}/evaluations")
    public ResponseEntity<ApiResponse<List<EvaluationResponse>>> getEvaluationsByVideo(
            @CurrentUser Long userId,
            @PathVariable Long videoId) {
        return ResponseEntity.ok(ApiResponse.ok(evaluationService.getEvaluationsByVideo(userId, videoId)));
    }
}
