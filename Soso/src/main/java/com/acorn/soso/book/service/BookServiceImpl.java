package com.acorn.soso.book.service;


import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import com.acorn.soso.book.dao.BookDao;
import com.acorn.soso.book.dto.BookDto;
import com.acorn.soso.book.dto.NaverResultDto;
import com.acorn.soso.group.dao.GroupDao;
import com.acorn.soso.group.dto.GroupDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class BookServiceImpl implements BookService{
	
	@Autowired
	private BookDao bookDao;

	@Autowired
	private GroupDao groupDao;

	@Value("${naver.search.client-id}")
	private String clientId;

	@Value("${naver.search.client-secret}")
	private String clientSecret;

	@Override
	public void getBookList(Model model, HttpServletRequest request) {
		

	// 네이버 검색 API 요청
    
    //parameter로 가져온 파라메터를 읽어온
    String text = request.getParameter("search");
    
    //처음 검색했을때 초기값
    int pageNum = 1;
    
    
    //String apiURL = "https://openapi.naver.com/v1/search/blog?query=" + text;    // JSON 결과
    URI uri = UriComponentsBuilder
    		  .fromUriString("https://openapi.naver.com")//기본 주소
    		  .path("/v1/search/book.json")//경로
    		  .queryParam("query", text)//어떤 쿼리를 사용할 것인가
    		  .queryParam("display", 10)//결과는 얼마나 보여줄 것인가
    		  .queryParam("start", pageNum) //출력을 시작할 페이지 넘
    		  .queryParam("sort", "sim")
    		  .encode() // 인코딩하고
    		  .build() //조립한다
    		  .toUri(); //Uri로 가공한다.
 
    		  
    // Spring 요청 제공 클래스 
    //네이버 API를 요청하기 위해 클라이언트 ID, 비밀번호를 headerd에 담을 필요가 있다.
    RequestEntity<Void> req = RequestEntity
    						 .get(uri)	// 방금만든 uri를 불러와서
    						 .header("X-Naver-Client-Id", clientId) //클라이언트 아이디와 
    						 .header("X-Naver-Client-Secret", clientSecret) //클라이언트 비밀번호를 불러오고
    						 .build();//빌드
    
    // Spring 제공 restTemplate
    // 네이버 서버에 보낼 요청 템플릿을 만들고, 받아올 준비를 한다.
    RestTemplate restTemplate = new RestTemplate();
    ResponseEntity<String> resp = restTemplate.exchange(req, String.class);
    
    // JSON 파싱 (Json 문자열을 객체로 만듦, 문서화)
    ObjectMapper om = new ObjectMapper();
    List<BookDto> dto = new ArrayList<BookDto>();
    NaverResultDto naverDto = null;
    
    try {
    	//네이버로 요청을 보내서 받아온 것을 naverDto에 담는다.
    	naverDto = om.readValue(resp.getBody(), NaverResultDto.class);
	} catch (JsonMappingException e) {
		e.printStackTrace();
	} catch (JsonProcessingException e) {
		e.printStackTrace();
	}
    
    List<BookDto> books = naverDto.getItems();	// books를 list.html에 출력 -> model 선언
    model.addAttribute("books", books);
}

	//책을 저장해보
	@Override
	public void saveBook(List<BookDto> bookList, String userId) {
		// 권한 검사는 저장 전에, 아래 try 밖에서 한다(예외를 삼키면 남의 모임에 저장된다).
		bookList.stream().map(BookDto::getGroup_num).distinct().forEach(num -> checkManager(num, userId));
		try {
			for (BookDto dto : bookList) {
				bookDao.saveBook(dto);
        }
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Override
	public void bookList(int group_num, Model model) {
		List<BookDto> booklist = bookDao.bookList(group_num);
		model.addAttribute("booklist", booklist);
		
	}

	@Override
	public void bookDelete(String isbn, int group_num, String userId) {
		checkManager(group_num, userId);
		BookDto dto = new BookDto();
		dto.setIsbn(isbn);
		dto.setGroup_num(group_num);

		bookDao.deleteBook(dto);
	}

	@Override
	public void checkManager(int group_num, String userId) {
		GroupDto group = groupDao.getData(group_num);
		if (userId == null || group == null || !userId.equals(group.getManager_id())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "모임장만 책 목록을 바꿀 수 있습니다.");
		}
	}
}
