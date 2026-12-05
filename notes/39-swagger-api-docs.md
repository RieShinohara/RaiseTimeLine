# 39. API 仕様書の自動生成（Swagger / OpenAPI）

講義の指示「Swagger を使った自動生成の仕組みを考える」（Issue #209）で学んだこと。

## 1. 言葉：OpenAPI・Swagger・springdoc
| 言葉 | 意味 |
|---|---|
| **OpenAPI** | API の仕様書の**書き方の決まり**（JSON の形）。`/v3/api-docs` で見える |
| **Swagger UI** | OpenAPI を、**画面で読んで、試せる**道具。`/swagger-ui.html` |
| **springdoc** | Spring Boot の Controller・DTO を読んで、OpenAPI を**自動で作る部品** |

コードから作るので、「仕様書を書く手間」が減り、**コードと仕様書がずれにくい**。

## 2. 版の決め方
- Spring Boot 4 は、springdoc の **3.x**（2.x は Boot 3 用）。Maven Central で、最新（3.2.1）を調べて、**入れて、動かして**確かめた。
- 検索の結果を、そのまま信じず、公式の置き場（Maven Central）で、版を確かめた。

## 3. 「既定は閉じる」：本番を守る
| 仕組み | 内容 |
|---|---|
| `application.yml` | `springdoc.api-docs.enabled: ${SWAGGER_ENABLED:false}`。何も書かなければ **false** |
| `.env`（手元だけ） | `SWAGGER_ENABLED=true` と書くと、開く |
| 閉じているとき | `/v3/api-docs` は **404**（`SecurityConfig` では許可しているが、中身がない） |

API の一覧は、攻撃の手がかりになる。公開リポジトリ・本番で見せない（ユーザー決定。案 A）。

**本番を守るテスト**（`SwaggerClosedByDefaultTests`）：既定で 404 を確かめる。**わざと壊した**：既定を `true` にすると、2 件とも赤になった。
- 手元の `.env` に `SWAGGER_ENABLED=true` があっても、テストの結果が変わらないように、テストの中では `spring.config.import` を差し替えて、`.env` を読まない。

## 4. 仕様書から見つけた「抜け」
画面で `POST /api/posts` を見ると、`body` しかなく、**`image` の欄が抜けて**いた。
- 原因：`createWithImage` は、`body` を箱（`PostRequest`）から、`image` を**別の引数**から受けている。springdoc は、箱の中身しか拾わなかった。
- 直し方：動作は変えず、仕様書にだけ、正しい形（`PostImageForm`）を教える。**テストで、`image` の欄が、また抜けないように見張る**。
- 同じ URL と方式（`POST /api/posts`）は、仕様書では **1 つの項目**にまとまる。JSON 用と multipart 用は、右上のプルダウンの 2 つの形。見出しは、片方しか残らないので、同じ文にした。

## 5. 「ずれを検出する」仕組み（スナップショットテスト）
| 場所 | 内容 |
|---|---|
| `docs/api/openapi.json` | コードから作った仕様書を、ファイルにして、コミットしておく |
| `OpenApiSnapshotTests` | 今のコードから仕様書を作って、**ファイルと比べる**。違えば失敗 → **PR の CI が赤くなる** |
| 作り直し | `.\gradlew.bat test --tests "*OpenApiSnapshotTests" -Dopenapi.update=true`（そのあと、**差分を読んで**から、コミット） |

- 毎回同じ形になるよう、キーの順をそろえ、実行場所で変わる `servers` を除き、見出し（`tags`）を名前の順にしてから比べる。
- **わざと壊して確かめた**：ファイルがない／説明文を 1 か所だけ変えて作り直し忘れた、のどちらでも、失敗した。

## 6. つまずいたこと
- SpotBugs が、テストのコードの `Path.getParent()`（`null` を返すことがある）を指摘した。除外せず、「親のフォルダ」を先に別の名前で持つ形に直した。
- Spring Boot 4 の JSON の部品は、新しい版（`tools.jackson`、Jackson 3）。`com.fasterxml.jackson` ではない。
- 公開するファイル（`openapi.json`）に、秘密・個人情報が入っていないか、入れる前に確かめた（入っていたのは、項目の名前だけ）。

## 7. 今日の一言
> **自動で作った物は、そのまま信じず、画面で見て、ずれを探す。そして、ずれを見張るテストを、わざと壊して確かめる。**
