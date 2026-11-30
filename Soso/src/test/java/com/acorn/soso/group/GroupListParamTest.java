package com.acorn.soso.group;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.acorn.soso.support.OracleIntegrationTest;

/** 공개 목록 화면은 genre 가 없거나 숫자가 아니면 전체 목록(-1)으로 보여준다(예전에는 500). */
@AutoConfigureMockMvc
class GroupListParamTest extends OracleIntegrationTest {

	@Autowired MockMvc mvc;

	@ParameterizedTest
	@ValueSource(strings = {"/group/list", "/group/ajax_list"})
	void missingGenreShowsAllGroups(String url) throws Exception {
		mvc.perform(get(url)).andExpect(status().isOk()).andExpect(view().name(url.substring(1)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"/group/list", "/group/ajax_list"})
	void nonNumericGenreShowsAllGroups(String url) throws Exception {
		mvc.perform(get(url).param("genre", "abc")).andExpect(status().isOk()).andExpect(view().name(url.substring(1)));
	}
}
