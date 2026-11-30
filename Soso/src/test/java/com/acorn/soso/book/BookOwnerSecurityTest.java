package com.acorn.soso.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.acorn.soso.group.dao.GroupDao;
import com.acorn.soso.group.dto.GroupDto;
import com.acorn.soso.support.OracleIntegrationTest;

/**
 * 모임 책 목록(/test/bookUpdate, /test/bookDelete, /test/bookUpdateForm)은 모임장만 바꿀 수 있다.
 * 예전에는 로그인한 사용자 누구나 group_num 만 바꿔 남의 모임 책 목록을 추가·삭제할 수 있었다.
 */
@AutoConfigureMockMvc
class BookOwnerSecurityTest extends OracleIntegrationTest {

	static final String OWNER = "owner";
	static final String INTRUDER = "intruder";

	@Autowired MockMvc mvc;
	@Autowired GroupDao groupDao;
	@Autowired JdbcTemplate jdbc;

	int groupNum;

	@BeforeEach
	void setUp() {
		groupNum = groupDao.groupNumSeq();
		groupDao.insert(GroupDto.builder()
				.num(groupNum).name("책 모임").caption("소개").img_path("/group/images/x.png")
				.start_dt("26/12/01").deadline_dt("26/11/30").ended_dt("27/03/01")
				.manager_id(OWNER).max_people(5).meeting_loc("서울").meeting_time("화 20:00")
				.genre(1).on_off(1).manager_comment("-")
				.build());
		jdbc.update("INSERT INTO book_tb (group_num, title, isbn) VALUES (?, ?, ?)", groupNum, "기존 책", "111");
	}

	@Test
	void nonManagerCannotAddBooks() throws Exception {
		mvc.perform(addBook(INTRUDER, "222")).andExpect(status().isForbidden());
		assertThat(bookCount("222")).isZero();
	}

	@Test
	void nonManagerCannotDeleteBooks() throws Exception {
		mvc.perform(deleteBook(INTRUDER, "111")).andExpect(status().isForbidden());
		assertThat(bookCount("111")).isOne();
	}

	@Test
	void nonManagerCannotOpenUpdateForm() throws Exception {
		mvc.perform(get("/test/bookUpdateForm").param("group_num", String.valueOf(groupNum))
				.with(user(INTRUDER)).sessionAttr("id", INTRUDER))
				.andExpect(status().isForbidden());
	}

	@Test
	void managerCanAddAndDeleteBooks() throws Exception {
		mvc.perform(addBook(OWNER, "222")).andExpect(status().isOk());
		assertThat(bookCount("222")).isOne();

		mvc.perform(deleteBook(OWNER, "111")).andExpect(status().isOk());
		assertThat(bookCount("111")).isZero();
	}

	@Test
	void unknownGroupIsForbidden() throws Exception {
		mvc.perform(post("/test/bookDelete").param("group_num", "-12345").param("isbn", "111")
				.with(user(OWNER)).sessionAttr("id", OWNER).with(csrf()))
				.andExpect(status().isForbidden());
	}

	private org.springframework.test.web.servlet.RequestBuilder addBook(String userId, String isbn) {
		// 화면은 네이버 검색 결과의 값을 모두 보낸다(빈 값이면 MyBatis 가 null 을 Oracle 에 못 넘겨 저장이 조용히 실패한다).
		String body = "[{\"group_num\":" + groupNum + ",\"title\":\"새 책\",\"link\":\"https://example.com/b\","
				+ "\"image\":\"https://example.com/b.jpg\",\"isbn\":\"" + isbn + "\",\"description\":\"설명\"}]";
		return post("/test/bookUpdate").contentType(MediaType.APPLICATION_JSON).content(body)
				.with(user(userId)).sessionAttr("id", userId).with(csrf());
	}

	private org.springframework.test.web.servlet.RequestBuilder deleteBook(String userId, String isbn) {
		return post("/test/bookDelete").param("group_num", String.valueOf(groupNum)).param("isbn", isbn)
				.with(user(userId)).sessionAttr("id", userId).with(csrf());
	}

	private int bookCount(String isbn) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM book_tb WHERE group_num = ? AND isbn = ?",
				Integer.class, groupNum, isbn);
	}
}
