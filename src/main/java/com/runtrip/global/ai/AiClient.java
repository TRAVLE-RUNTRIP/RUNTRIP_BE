package com.runtrip.global.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// Python AI 서버 호출 (API 명세 B파트). 주소는 환경 변수 AI_BASE_URL, 키는 AI_API_KEY (X-API-Key 헤더)
@Component
public class AiClient {

	// 솔버 제한 시간. AI 벤치에서 300ms와 500ms의 결과가 같다
	private static final int OPTIMIZE_TIME_LIMIT_MS = 300;
	// 호출 제한 시간 (API 명세 B-1). 넘기면 예외 → GlobalExceptionHandler가 SERVER_ERROR로 응답
	private static final Duration RECOMMEND_TIMEOUT = Duration.ofMillis(500);
	// nodeCoords를 보내면 AI 응답 상한이 솔버 제한 시간 + 0.5초 (0.8초). 네트워크 여유를 더한다
	private static final Duration OPTIMIZE_TIMEOUT = Duration.ofMillis(1500);
	// /reasons는 코스 응답 뒤 백그라운드로 부른다 (Gemini 1~2초)
	private static final Duration REASONS_TIMEOUT = Duration.ofSeconds(5);
	private static final Duration SAFETY_TIMEOUT = Duration.ofMillis(500);

	private final RestClient recommendClient;
	private final RestClient optimizeClient;
	private final RestClient reasonsClient;
	private final RestClient safetyClient;

	@Autowired
	public AiClient(@Value("${ai.base-url}") String baseUrl, @Value("${ai.api-key}") String apiKey) {
		this(RestClient.builder().requestFactory(requestFactory(RECOMMEND_TIMEOUT)),
				RestClient.builder().requestFactory(requestFactory(OPTIMIZE_TIMEOUT)),
				RestClient.builder().requestFactory(requestFactory(REASONS_TIMEOUT)),
				RestClient.builder().requestFactory(requestFactory(SAFETY_TIMEOUT)), baseUrl, apiKey);
	}

	// 테스트에서 MockRestServiceServer에 묶은 builder를 넘긴다
	public AiClient(RestClient.Builder builder, String baseUrl, String apiKey) {
		this(builder, builder.clone(), builder.clone(), builder.clone(), baseUrl, apiKey);
	}

	private AiClient(RestClient.Builder recommendBuilder, RestClient.Builder optimizeBuilder,
			RestClient.Builder reasonsBuilder, RestClient.Builder safetyBuilder, String baseUrl, String apiKey) {
		this.recommendClient = recommendBuilder.baseUrl(baseUrl).defaultHeader("X-API-Key", apiKey).build();
		this.optimizeClient = optimizeBuilder.baseUrl(baseUrl).defaultHeader("X-API-Key", apiKey).build();
		this.reasonsClient = reasonsBuilder.baseUrl(baseUrl).defaultHeader("X-API-Key", apiKey).build();
		this.safetyClient = safetyBuilder.baseUrl(baseUrl).defaultHeader("X-API-Key", apiKey).build();
	}

	// 점수는 candidates와 같은 순서로 온다
	public List<Double> recommend(List<String> preferences, boolean isNight, List<Candidate> candidates) {
		RecommendResponse response = recommendClient.post()
				.uri("/recommend")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new RecommendRequest(preferences, isNight, candidates))
				.retrieve()
				.body(RecommendResponse.class);
		return response.scores().stream().map(Score::score).toList();
	}

	// distanceMatrixM은 첫 줄 출발지, 마지막 줄 도착지, 가운데는 placeIds 순서.
	// excludedCombos는 다시 만들기에서 이미 보여준 조합 (조합의 장소가 모두 다시 들어가지 않음).
	// nodeCoords는 거리표와 같은 순서의 [위도, 경도]. 있으면 AI가 같은 길 왕복이 적은 코스를 고르고 우회 경유지를 넣는다
	public OptimizeResult optimize(double targetKm, int maxPlaces, List<String> placeIds, List<Double> scores,
			int[][] distanceMatrixM, List<List<String>> excludedCombos, List<double[]> nodeCoords) {
		return optimizeClient.post()
				.uri("/optimize")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new OptimizeRequest(targetKm, maxPlaces, OPTIMIZE_TIME_LIMIT_MS, placeIds, scores,
						distanceMatrixM, excludedCombos, nodeCoords))
				.retrieve()
				.body(OptimizeResult.class);
	}

	// 장소별 추천 이유 (Gemini + 근거 검증). 검증에 실패한 장소는 reason이 null. Gemini 실패는 502 → 예외
	public List<Reason> reasons(List<String> preferences, boolean isNight, List<ReasonPlace> places) {
		return reasonsClient.post()
				.uri("/reasons")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new ReasonsRequest(preferences, isNight, places))
				.retrieve()
				.body(ReasonsResponse.class)
				.reasons();
	}

	// 경로의 조명 환경 점수. path는 [위도, 경도] 배열 (OSRM GeoJSON의 [경도, 위도]와 반대)
	public Safety safety(List<double[]> path, boolean isNight) {
		return safetyClient.post()
				.uri("/safety")
				.contentType(MediaType.APPLICATION_JSON)
				.body(new SafetyRequest(path, isNight))
				.retrieve()
				.body(Safety.class);
	}

	private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(timeout);
		factory.setReadTimeout(timeout);
		return factory;
	}

	public record Candidate(String placeId, double detourRatio) {
	}

	// 해를 찾지 못하면 found=false, orderedPlaceIds=[], totalKm=null, stops=[].
	// stops는 방문 순서 (장소 + 우회 경유지). totalKm은 stops 순서 기준이라 경로도 stops 순서로 만든다
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record OptimizeResult(boolean found, List<String> orderedPlaceIds, Double totalKm, List<Stop> stops) {
	}

	// type이 PLACE면 placeId, WAYPOINT면 lat·lng만 있다
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Stop(String type, String placeId, Double lat, Double lng) {

		public boolean isPlace() {
			return "PLACE".equals(type);
		}
	}

	record RecommendRequest(List<String> preferences, boolean isNight, List<Candidate> candidates) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record RecommendResponse(List<Score> scores) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Score(String placeId, double score) {
	}

	// score·level은 판정할 구간이 없으면 null
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Safety(Integer score, String level, double coverage, double estimated, boolean hasLowSegment,
			List<SafetySegment> segments, List<String> warnings) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SafetySegment(int fromIndex, int toIndex, String grade) {
	}

	record SafetyRequest(List<double[]> path, boolean isNight) {
	}

	public record ReasonPlace(String placeId, String name, String overview, List<String> evidence) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Reason(String placeId, String reason) {
	}

	record ReasonsRequest(List<String> preferences, boolean isNight, List<ReasonPlace> places) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ReasonsResponse(List<Reason> reasons) {
	}

	record OptimizeRequest(double targetKm, int maxPlaces, int timeLimitMs, List<String> placeIds,
			List<Double> scores, int[][] distanceMatrixM, List<List<String>> excludedCombos, List<double[]> nodeCoords) {
	}
}
