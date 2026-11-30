package com.acorn.soso.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.acorn.soso.support.OracleIntegrationTest;

/**
 * 레거시 코드는 Integer.parseInt(request.getParameter(...)) 로 번호를 읽는다(24곳).
 * 번호가 없거나 숫자가 아니면 NumberFormatException 이 500 으로 나갔다 → 400 + 공통 경고 화면.
 */
@AutoConfigureMockMvc
class BadNumberParamTest extends OracleIntegrationTest {

	@Autowired MockMvc mvc;

	@ParameterizedTest
	@ValueSource(strings = {"/group/detail?num=abc", "/group/detail", "/group/faq/list?num=1%27"})
	void malformedNumberIsBadRequest(String url) throws Exception {
		mvc.perform(get(url)).andExpect(status().isBadRequest()).andExpect(view().name("error/info"));
	}
}
