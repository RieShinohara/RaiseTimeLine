package com.example.raisetimeline.openapi;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

// API 仕様書（OpenAPI）の、表題と、ログインの札（JWT）の設定。
// 仕様書と Swagger の画面は、SWAGGER_ENABLED=true のときだけ開く（application.yml）。この設定自体は、閉じていても、害はない
@Configuration
public class OpenApiConfig {

	private static final String BEARER = "bearerAuth";

	@Bean
	OpenAPI openApi() {
		return new OpenAPI()
				.info(new Info()
						.title("RaiseTimeLine API")
						.description("テキスト中心のタイムライン SNS の API。コードから自動で作っている仕様書。"
								+ "ログインが要る API は、画面右上の「Authorize」に、ログインで返る accessToken を入れると試せる")
						.version("v0"))
				.components(new Components().addSecuritySchemes(BEARER,
						new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
				// 全部の API に、札を付けられるようにする（ログインなしで使える API は、札がなくても動く）
				.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}

}
