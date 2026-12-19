package com.careerradar.job.source;

import com.careerradar.job.JobContent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Fake postings for development and tests only. Enabled by collect.mock.enabled=true.
 * Stored under source MOCK and shown with a "테스트 데이터" badge; hidden from search when disabled.
 */
@Component
@ConditionalOnProperty(name = "collect.mock.enabled", havingValue = "true")
public class MockJobAdapter implements JobSourceAdapter {

    @Override public String code() { return "MOCK"; }
    @Override public String displayName() { return "테스트 데이터"; }
    @Override public String accessType() { return "MOCK"; }
    @Override public boolean isConfigured() { return true; }
    @Override public int dailyCallLimit() { return 0; }

    @Override
    public FetchResult fetch(Instant since, int maxCalls) {
        LocalDate today = LocalDate.now(SaraminJobAdapter.KST);
        return FetchResult.ok(List.of(
                job("m1", "(테스트) 레이더소프트", "백엔드 개발자 (Java/Spring) 신입", "서울 강남구", "신입", 0, today.plusDays(2), List.of("java", "spring boot", "mysql")),
                job("m2", "(테스트) 데이터웍스", "데이터 엔지니어", "경기 성남시", "경력 2~5년", 2, today.plusDays(20), List.of("python", "spark", "aws")),
                job("m3", "(테스트) 프론트랩", "프론트엔드 개발자 (React)", "서울 마포구", "신입·경력", 0, today.plusDays(9), List.of("react", "javascript", "typescript")),
                job("m4", "(테스트) 클라우드원", "DevOps 엔지니어", "서울 송파구", "경력 3년 이상", 3, null, List.of("kubernetes", "aws", "terraform")),
                job("m5", "(테스트) 핀테크하우스", "서버 개발자 신입 공채", "서울 영등포구", "신입", 0, today.plusDays(5), List.of("java", "spring boot", "jpa")),
                job("m6", "(테스트) 모바일팩토리", "안드로이드 개발자", "부산 해운대구", "경력 1년 이상", 1, today.plusDays(30), List.of("kotlin", "android"))), 1);
    }

    private static JobContent job(String id, String company, String title, String region, String career, int minYears,
                                  LocalDate deadline, List<String> keywords) {
        return new JobContent(id, "https://example.com/mock-jobs/" + id, company, title, "소프트웨어 개발", "정규직",
                career, minYears, "학력무관", region, "회사내규에 따름", null, LocalDate.now(SaraminJobAdapter.KST),
                deadline, true, keywords);
    }
}
