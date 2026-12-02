package com.runtrip.domain.place.service;

import com.runtrip.domain.place.dto.FeaturedPlace;
import com.runtrip.domain.place.entity.Place;
import com.runtrip.domain.place.repository.PlaceRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeaturedPlaceService {

	private static final int COUNT = 6;

	// 메인 화면 대표 관광지 후보 (장소 ID → 구). places에 구 정보가 없어서 여기에 둔다. 사진이 있는 장소만 고른다
	public static final Map<String, String> CANDIDATES = Map.ofEntries(
			Map.entry("T126508", "종로구"),       // 경복궁
			Map.entry("T775394", "종로구"),       // 광화문광장
			Map.entry("T126537", "종로구"),       // 북촌한옥마을
			Map.entry("T126511", "종로구"),       // 창경궁
			Map.entry("T264353", "종로구"),       // 인사동
			Map.entry("T129501", "종로구"),       // 낙산공원
			Map.entry("T1102845", "종로구"),      // 이화벽화마을
			Map.entry("T129507", "중구·종로구"),  // 청계천
			Map.entry("T126509", "중구"),         // 덕수궁
			Map.entry("T2470006", "중구"),        // 동대문디자인플라자(DDP)
			Map.entry("T264311", "중구"),         // 명동
			Map.entry("T129703", "용산구"),       // 국립중앙박물관
			Map.entry("T128611", "성동구"),       // 서울숲
			Map.entry("T754052", "송파구"),       // 석촌호수
			Map.entry("T1059479", "영등포구"),    // 여의도한강공원
			Map.entry("T970138", "서초구"),       // 반포한강공원
			Map.entry("T970052", "서초구"),       // 세빛섬
			Map.entry("T2654607", "마포구"));     // 하늘공원

	private final PlaceRepository placeRepository;

	// 후보 중 DB에 있고 사진이 있는 장소를 섞어 COUNT곳까지 반환
	public List<FeaturedPlace> pick() {
		List<Place> places = new ArrayList<>(placeRepository.findAllById(CANDIDATES.keySet()).stream()
				.filter(place -> place.getImageUrl() != null)
				.toList());
		Collections.shuffle(places);
		return places.stream()
				.limit(COUNT)
				.map(place -> new FeaturedPlace(place.getId(), place.getTitle(), CANDIDATES.get(place.getId()),
						place.getCategory(), place.getImageUrl(), place.getImageCredit(), place.getOverview()))
				.toList();
	}
}
