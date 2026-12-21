package com.example.raisetimeline.auth;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.example.raisetimeline.image.ImageFile;

// エラーを、{"message": "..."} の形にそろえて返す
@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	ResponseEntity<Map<String, String>> handleApi(ApiException e) {
		return ResponseEntity.status(e.getStatus()).body(Map.of("message", e.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
		// 誤りが複数あるときは、入力の項目の順（DTO に書いた順）で、先頭の 1 件を返す。
		// 以前は、メッセージを日本語の文字順に並べていて、どれが出るかに意味がなかった（B6）
		List<String> order = fieldOrder(e.getBindingResult().getTarget());
		String message = e.getBindingResult().getFieldErrors().stream()
				.sorted(Comparator.comparingInt((FieldError error) -> positionOf(order, error.getField()))
						.thenComparing(error -> String.valueOf(error.getDefaultMessage())))
				.map(FieldError::getDefaultMessage)
				.findFirst()
				.orElse("入力が正しくありません");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
	}

	// 壊れた JSON など、読み取れない入力。Spring 標準の形（timestamp・status・error・path）でなく、
	// 他のエラーと同じ {"message": "..."} にそろえる（B12）
	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<Map<String, String>> handleNotReadable(HttpMessageNotReadableException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "入力の形式が正しくありません"));
	}

	// パスや検索条件の値の型が違う（例：/api/posts/abc。数が要る所に文字）。同じく {"message": "..."} にする（B12）
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ResponseEntity<Map<String, String>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "指定された値が正しくありません"));
	}

	// 送られたファイルが、上限（application.yml の spring.servlet.multipart）を超えた
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	ResponseEntity<Map<String, String>> handleTooLarge(MaxUploadSizeExceededException e) {
		return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
				.body(Map.of("message", ImageFile.TOO_LARGE_MESSAGE));
	}

	// 想定外のエラー（バグ・DB の障害など）。ERROR でログに残し（例外の中身は、ここだけに出す）、
	// 利用者には、詳しい中身を見せずに、500 を返す（エラーの詳細は、攻撃の手がかりになる）。
	// RuntimeException だけを受ける。存在しない URL（404）や方式違い（405）など、Spring 自身の例外（ErrorResponse）は、
	// 500 に化けないように、受けずに、これまでどおり Spring に任せる（投げ直す）
	@ExceptionHandler(RuntimeException.class)
	ResponseEntity<Map<String, String>> handleUnexpected(RuntimeException e) {
		if (e instanceof ErrorResponse) {
			throw e;
		}
		LOG.error("想定外のエラーが起きました", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "サーバーでエラーが起きました"));
	}

	// 入力の DTO（record）の項目名を、書いた順に返す。record でなければ、空
	private static List<String> fieldOrder(Object target) {
		if (target == null || !target.getClass().isRecord()) {
			return List.of();
		}
		return Arrays.stream(target.getClass().getRecordComponents()).map(RecordComponent::getName).toList();
	}

	private static int positionOf(List<String> order, String field) {
		int index = order.indexOf(field);
		return index < 0 ? Integer.MAX_VALUE : index;
	}

}
