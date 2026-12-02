package com.runtrip.domain.place.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record FeaturedPlacesResponse(
		@Schema(description = "대표 관광지 최대 6곳. 요청마다 무작위로 고르고 섞는다") List<FeaturedPlace> places
) {
}
