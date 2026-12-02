package com.runtrip.domain.place;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.runtrip.domain.place.service.FeaturedPlaceService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PlaceApiTests {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	@WithMockUser
	void 대표_후보_중_6곳을_중복_없이_사진과_함께_준다() throws Exception {
		List<Map<String, Object>> places = featured();

		assertThat(places).hasSize(6);
		assertThat(places).extracting(p -> p.get("placeId")).doesNotHaveDuplicates()
				.allSatisfy(id -> assertThat(FeaturedPlaceService.CANDIDATES).containsKey((String) id));
		assertThat(places).allSatisfy(p -> {
			assertThat((String) p.get("imageUrl")).isNotBlank();
			assertThat((String) p.get("name")).isNotBlank();
			assertThat(p.get("district")).isEqualTo(FeaturedPlaceService.CANDIDATES.get((String) p.get("placeId")));
		});
	}

	@Test
	@WithMockUser
	void 호출할_때마다_목록이나_순서가_바뀐다() throws Exception {
		Set<List<Object>> orders = new HashSet<>();
		for (int i = 0; i < 5; i++) {
			orders.add(featured().stream().map(p -> p.get("placeId")).toList());
		}
		assertThat(orders).hasSizeGreaterThan(1);
	}

	@Test
	void 대표_후보는_모두_DB에_있고_사진이_있다() {
		assertThat(jdbcTemplate.queryForObject(
				"select count(*) from places where image_url is not null and place_id = any(?)", Integer.class,
				(Object) FeaturedPlaceService.CANDIDATES.keySet().toArray(String[]::new)))
				.isEqualTo(FeaturedPlaceService.CANDIDATES.size());
	}

	@Test
	void 로그인하지_않으면_UNAUTHENTICATED() throws Exception {
		mockMvc.perform(get("/api/places/featured"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
	}

	private List<Map<String, Object>> featured() throws Exception {
		String body = mockMvc.perform(get("/api/places/featured"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.data.places");
	}
}
