package com.runtrip.domain.place.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record FeaturedPlace(
		@Schema(description = "장소 ID", example = "T126508") String placeId,
		@Schema(description = "장소 이름", example = "경복궁") String name,
		@Schema(description = "구", example = "종로구") String district,
		@Schema(description = "분류", example = "관광 명소") String category,
		@Schema(description = "대표 사진 주소", example = "https://tong.visitkorea.or.kr/cms/resource/98/3487598_image2_1.jpg") String imageUrl,
		@Schema(description = "사진 출처", nullable = true, example = "Type1") String imageCredit,
		@Schema(description = "장소 소개", nullable = true, example = "경복궁은 1392년 조선 건국 후 1395년(태조 4)에 창건한 조선왕조 제일의 법궁이다.") String overview
) {
}
