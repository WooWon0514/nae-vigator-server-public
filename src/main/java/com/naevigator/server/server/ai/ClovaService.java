package com.naevigator.server.server.ai;

import com.naevigator.server.server.ai.dto.CoverLetterGenerateRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class ClovaService {

    @Value("${naver.clova.base-url}")
    private String baseUrl;

    @Value("${naver.clova.path}")
    private String path; 

    @Value("${naver.clova.api-key}")
    private String apiKey; // Bearer 키

    private final RestTemplate restTemplate = new RestTemplate();

    public String generateCoverLetter(CoverLetterGenerateRequest req) {
        // -프롬프트 구성 
        String userPrompt = buildPrompt(req);

        // --- 요청 바디(JSON) ---
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messages", List.of(
                Map.of("role", "system", "content",
                        "너는 회사 공고와 질문에 맞춘 한국어 자기소개서 작성 전문가야. "
                        + "자연스럽고 진솔하며 구체적인 예시를 포함해서 작성해줘."),
                Map.of("role", "user", "content", userPrompt)
        ));


        Map<String, Object> gen = new LinkedHashMap<>();
        gen.put("maxTokens", 800);      // 모델별 허용 토큰 수
        gen.put("temperature", 0.7);
        gen.put("topP", 0.9);
        body.put("generationConfig", gen);

        //헤더 설정 
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        headers.set("X-NCP-CLOVASTUDIO-REQUEST-ID", UUID.randomUUID().toString());

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        String url = baseUrl + path;

        try {
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.POST, entity, Map.class);
            if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
                return "[생성 실패] 비정상 응답 코드: " + res.getStatusCode();
            }
            return extractText(res.getBody());
        } catch (RestClientException e) {
            return "[생성 실패] 외부 API 호출 오류: " + e.getMessage();
        }
    }

    // 프롬프트
    private String buildPrompt(CoverLetterGenerateRequest req) {
        String tone = Optional.ofNullable(req.tone()).orElse("진솔하고 전문적인");
        String length = Optional.ofNullable(req.length()).orElse("중간 길이");
        String q = Optional.ofNullable(req.question()).orElse("(질문 미입력)");
        String kws = (req.keywords() == null || req.keywords().isEmpty())
                ? "(키워드 없음)"
                : String.join(", ", req.keywords());

        return """
               아래 정보를 바탕으로 한국어 자기소개서를 작성해줘.
               - 직무: %s
               - 질문: %s
               - 키워드(선택): %s
               - 톤: %s
               - 길이: %s

               요구사항:
               1) 질문에 직답 → 사례(수치/성과) → 배운 점/재현 계획 순서
               2) 키워드를 자연스럽게 녹일 것 (어색한 나열 금지)
               3) 2~4문단, 상투어·과장 최소화
               """.formatted(req.jobType(), q, kws, tone, length);
    }

    // --- 응답 텍스트 추출 ---
    @SuppressWarnings("unchecked")
    private String extractText(Map body) {
        Object result = body.get("result");
        if (result instanceof Map<?, ?> r) {
            // v3 응답 구조: result -> message -> content
            Object message = r.get("message");
            if (message instanceof Map<?, ?> m) {
                Object content = m.get("content");
                if (content != null) return content.toString();
            }
            Object output = r.get("outputText");
            if (output != null) return output.toString();
        }
        return "[생성 실패] 응답에서 텍스트를 찾지 못했습니다.";
    }
}
