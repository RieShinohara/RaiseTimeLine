# 43. Controller のテスト：`@WebMvcTest`・`@MockitoBean`・なりすまし

2026-12-20 に、`PostController` の入口のテストを書きながら学んだこと（Issue #233、PR #234）。テストの全体の計画は [docs/test-plan.md](../docs/test-plan.md)。前の続きは [ノート 42](42-writing-tests.md)。

**今日のひとこと**：Controller のテストは、入口の判断と、Service への受け渡しだけを見る。

## 1. 通しのテストと、Controller だけのテスト
| | 通しのテスト（`PostApiTests`） | Controller だけ（`PostControllerTests`） |
|---|---|---|
| Service・DB | 本物 | **代役** |
| Docker | 要る | **要らない** |
| 速さ | 遅い | 速い（1 件が一瞬） |
| 確かめること | 全体が動く | **入口の判断**と**Service への受け渡し** |

- 通しのテストは、全部をつなぐので安心だが、遅く、失敗したとき原因を探す手間がかかる。
- 入口だけのテストは、狭く速い。2 つは、役割が違うので、両方ある。

## 2. 新しく出てきた 2 つ
- **`@WebMvcTest(PostController.class)`**：Controller と入口まわり（検査・エラーの返し方）だけを起動する。DB は起動しない。
- **`@MockitoBean`**：Spring の中に、代役を差し込む。`PostService` と `JwtService` を代役にした。サーバーのテストで、`mock(...)` で作った代役と同じ考え方。Spring に作らせるので、このアノテーションを付ける。
- 入口のルール（`SecurityConfig`）は、`@Import` で読み込む。読み込まないと、「ログインなしは 401」を確かめられない。

## 3. 札の持ち主が、Service に届くまで
1. テストが、`Authorization: Bearer test-only-token` を付けて送る。
2. 台本：`when(jwtService.parseUserId("test-only-token")).thenReturn(Optional.of(1L))`（この札は 1 番の札）。
3. `JwtAuthenticationFilter` が、`userId = 1` を「ログイン中の人」にする。
4. Controller の `@AuthenticationPrincipal Long userId` に、`1` が入る。
5. `postService.create(userId, body, null)` に渡る。テストで `verify(postService).create(1L, "はじめての投稿", null)` と確かめる。

**画面は、本文だけを送る。持ち主の id は、札から取る。**

## 4. なりすまし
- わざと、Controller の `create` に別の人の id（`2L`）を渡すように壊すと、受け渡しのテストが失敗した。
- 直さないと、alice の札で送ったのに、別の人の名前で投稿が作られる。**誰でも、他人のふりをして投稿できる**事件になる。
- この間違いは、結果の見た目では気づきにくい。**Service に何が渡されたか**を `verify` で確かめて、はじめて止められる。

## 5. わざと壊した表
| 壊し方 | 失敗したテスト |
|---|---|
| 入口のルールを全部開ける（`permitAll`） | ログインなしの 401（投稿・編集削除） |
| `@Valid` を外す | 空白・281 文字の 400 |
| 持ち主の id に別の人を渡す | 投稿の受け渡し、280/281 の通過 |
| `size` の既定を 30 にする | 一覧の `size` が 20 で渡る |

## 6. 限界と、次
- 見本は、`PostController` の投稿・編集・削除・一覧だけ。認証・コメント・プロフィール・フォローの Controller と、詳細・新着件数は、まだ。
- 昨日・今日で、バックエンドのテストは 175 件から 206 件になった。

## 7. 思い出す問い
1. 通しのテストと、Controller だけのテストの違いは何か。
2. `@MockitoBean` は、何のために付けるか。
3. 「持ち主の id を画面から送らせず、札から取る」のは、なぜか。間違えると、何が起きるか。
4. 「ログインなしは 401 で Service を呼ばない」は、どの道具で確かめるか。
