# PitchMate Server — 로컬 실행용

발표·면접 연습 영상을 올리면 연결된 멘토가 구간 피드백과 루브릭 평가를 남기는 서비스의 백엔드입니다.

이 레포는 **외부 서비스 없이 내 컴퓨터 하나로 돌아가는 버전**입니다. 클라우드, 외부 DB 서버, 외부 API를 쓰지 않습니다. AWS와 Gemini AI가 연결된 배포용 버전은 [pitchmate-server-deploy](https://github.com/woojun200457/pitchmate-server-deploy)에 있습니다.

## 실행

필요한 것: Java 21

```bash
./gradlew bootRun
```

- 서버: http://localhost:8080
- Swagger (API 문서·테스트): http://localhost:8080/swagger-ui.html
- DB: H2 파일 DB. 앱 안에서 같이 실행되며 데이터는 `./data/`에 저장됩니다.
- 업로드 파일: `./uploads/`에 저장되고 `http://localhost:8080/uploads/<파일명>`으로 제공됩니다.
- 썸네일과 영상 길이 자동 추출은 ffmpeg가 설치되어 있으면 동작합니다. 없으면 건너뜁니다. 경로는 `ffmpeg.path`, `ffprobe.path`로 설정합니다.
- 데이터를 처음부터 다시 시작하려면 서버를 끄고 `data/`, `uploads/` 폴더를 지우세요.

## 설정 (선택)

기본값으로 바로 돌아갑니다. 바꾸고 싶으면 환경변수로 덮어쓰세요.

| 환경변수 | 기본값 |
|---|---|
| `SERVER_PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` |
| `JWT_SECRET` | 로컬 개발용 기본값 (실제 서비스에서는 반드시 변경) |
| `FILE_UPLOAD_DIR` | `uploads` |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:file:./data/pitchmate` |

## 사용 흐름

1. 멘티와 멘토가 각각 회원가입합니다 (`POST /api/auth/signup`, `role: MENTEE / MENTOR`).
2. 멘티가 멘토에게 연결을 신청하고 (`POST /api/connections`), 멘토가 수락합니다.
3. 멘티가 영상을 올립니다 (`POST /api/videos`, `requestedMentorId`에 멘토 지정).
4. 멘토가 구간 피드백(`POST /api/videos/{id}/feedbacks`)과 루브릭 평가·총평(`POST /api/videos/{id}/evaluations`)을 남깁니다.
5. 멘티가 히스토리에서 확인하고 비교합니다 (`GET /api/history`, `/api/history/video/{id}`, `/api/history/compare`).

## 기술 스택

Java 21, Spring Boot 4.0.5, Spring Security + JWT, Spring Data JPA, H2, springdoc-openapi

자세한 코드 설명은 [CODE_GUIDE.md](CODE_GUIDE.md)를 참고하세요.
