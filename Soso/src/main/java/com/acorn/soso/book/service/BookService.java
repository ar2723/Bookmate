package com.acorn.soso.book.service;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.ui.Model;

import com.acorn.soso.book.dto.BookDto;

public interface BookService {

	//책의 정보를 불러오기 위한 서비스
	public void getBookList(Model model, HttpServletRequest request);
	
	//책을 DB에 저장(목록에 든 모든 group_num 의 모임장이 userId 여야 한다)
	public void saveBook(List<BookDto> bookList, String userId);

	//책 리스트 불러오기
	public void bookList(int group_num, Model model);

	//책 삭제하기(모임장만)
	public void bookDelete(String isbn, int group_num, String userId);

	//모임장이 아니거나 없는 모임이면 403(ResponseStatusException)
	public void checkManager(int group_num, String userId);
}
