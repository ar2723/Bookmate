package com.acorn.soso.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.acorn.soso.support.OracleIntegrationTest;
import com.acorn.soso.users.dao.UsersDao;
import com.acorn.soso.users.dto.UsersDto;

/**
 * 결함(2026-11-30 발견): 공개 주소 GET /users/socialaccess?id=X 가 검사 없이 세션 "id"를 X로 바꿨다.
 * 레거시 코드는 세션 "id"를 로그인 사용자로 믿으므로, 아무 계정으로 로그인한 뒤 이 주소를 부르면
 * 다른 회원으로 행세할 수 있었다(비로그인도 X의 social 값을 바꿀 수 있었다).
 * 네이버 로그인은 운영에 설정이 없고 버튼도 주석 처리된 미사용 기능이라 통째로 제거했다.
 */
@AutoConfigureMockMvc
class SocialAccessRemovedTest extends OracleIntegrationTest {

	@Autowired MockMvc mvc;
	@Autowired UsersDao usersDao;
	@Autowired JdbcTemplate jdbc;

	@BeforeEach
	void setUp() {
		usersDao.insert(UsersDto.builder().id("victim").pwd("x").email("victim@example.com").name("피해자").build());
	}

	@Test
	void loggedInUserCannotSwitchSessionIdToAnotherMember() throws Exception {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(LegacySession.LOGIN_ID, "attacker");

		mvc.perform(get("/users/socialaccess").param("id", "victim").session(session).with(user("attacker")));

		assertThat(session.getAttribute(LegacySession.LOGIN_ID)).isEqualTo("attacker");
		assertThat(socialOf("victim")).isZero();
	}

	@Test
	void anonymousCannotChangeSocialFlag() throws Exception {
		mvc.perform(get("/users/socialaccess").param("id", "victim"));

		assertThat(socialOf("victim")).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = {"/users/socialaccess", "/naver/login", "/naver/callback", "/naver/index"})
	void naverEndpointsAreGoneOrClosed(String url) throws Exception {
		int status = mvc.perform(get(url).with(user("someone"))).andReturn().getResponse().getStatus();
		assertThat(status).isEqualTo(404);
	}

	private int socialOf(String id) {
		return jdbc.queryForObject("SELECT NVL(social, 0) FROM users_tb WHERE user_id = ?", Integer.class, id);
	}
}
