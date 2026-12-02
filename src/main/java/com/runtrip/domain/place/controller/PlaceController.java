package com.runtrip.domain.place.controller;

import com.runtrip.domain.place.dto.FeaturedPlacesResponse;
import com.runtrip.domain.place.service.FeaturedPlaceService;
import com.runtrip.global.config.ApiErrorExamples;
import com.runtrip.global.rsdata.RsData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Place", description = "관광지")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/places")
public class PlaceController {

	private final FeaturedPlaceService featuredPlaceService;

	@Operation(summary = "서울 대표 관광지", description = "미리 고른 대표 관광지 후보 중 6곳을 요청마다 무작위로 골라 반환합니다.")
	@ApiResponse(responseCode = "200", description = "조회 성공")
	@ApiResponse(responseCode = "401", description = "세션 쿠키가 없거나 만료됨",
			content = @Content(examples = @ExampleObject(value = ApiErrorExamples.UNAUTHENTICATED)))
	@GetMapping("/featured")
	public RsData<FeaturedPlacesResponse> featured() {
		return RsData.success(new FeaturedPlacesResponse(featuredPlaceService.pick()));
	}
}
