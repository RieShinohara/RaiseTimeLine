# 40. Swagger で試す（仕様書の読み方・境界値・401・DTO のお皿）

2026-12-06 に、ノート 39 で入れた Swagger の画面で、仕様書を読んで、実際の API を試して分かったこと（Issue #211）。

## 1. 仕様書（`openapi.json`）は、お店のメニュー
| メニューの物 | 仕様書の、どこか |
|---|---|
| カテゴリ（ドリンク、フードなど） | **`tags`**（認証・投稿・いいね・コメント・フォロー・プロフィールなど 8 つ） |
| 料理の名前 | **道（パス）＋ 注文のしかた**（例：`POST /api/posts`）と、日本語の `summary` |
| 説明書き（何を渡す？何が出る？） | 渡すもの＝**`requestBody`**、受け取るもの＝**`responses`**（複数形） |
| 値段の代わり（注文が通ったか） | **ステータスコード**（`200`・`201`・`204` など） |

仕様書は、**画面を作る人と、サーバーを作る人が、同じ紙を見る**ためのもの。

| 単語 | 意味 |
|---|---|
| `schema` | 形の設計図（どの項目が、どの型で入るか） |
| `$ref` | 「あっちを見て」の案内。同じ形を何度も書かず、名前で指す |
| `in`・`name`・`type` | 渡すもの 1 つ 1 つの説明（どこに書くか・名前・文字か数字か） |

### 注文のしかた（HTTP メソッド）
| 書き方 | 意味 | たいやきで言うと |
|---|---|---|
| GET | 見る | メニューを見せて |
| POST | 新しく作る | 新しく 1 個焼いて |
| PUT | 書き換える | この 1 個を、あんこに替えて |
| DELETE | 消す | この 1 個を下げて |

このアプリでは、いいねを `PUT`（する）と `DELETE`（取り消す）で作っている。

### 結果の番号（見たもの）
| 番号 | 意味 | このアプリでの例 |
|---|---|---|
| 200 | 成功 | ログイン、一覧 |
| 201 | 新しく作れた | 投稿、コメント、登録 |
| 204 | 成功。返す中身はない | 投稿の削除、ログアウト |
| 400 | 注文の中身がおかしい | 本文が空、281 文字 |
| 401 | **誰か分からない**（札がない・期限切れ） | 札を貼っていない・15 分過ぎた |
| 403 | 誰かは分かるが、許されていない | 他の人の投稿を消そうとした |

## 2. 実験の結果（`POST /api/posts`）
| 送った本文 | 結果 | 返ってきたもの |
|---|---|---|
| 空（`""`） | **400** | `本文を入力してください`（`@NotBlank` の message と一字一句同じ） |
| 280 文字 | **201** | 投稿ができた。`likeCount: 0`・`likedByMe: false`・`commentCount: 0`（`PostService.create` の `0, false, 0` と同じ） |
| 281 文字 | **400** | `本文は 280 文字までです`（`@Size(max = 280)`） |

**境界値**：境界の内側のぎりぎり（280）が通り、外側のぎりぎり（281）が止まることを、両方確かめる。もし `max = 279` と書き間違えていたら、280 が止まるので、気づける。

- 数えやすいように、`0123456789` を 28 回並べた文字列を使った。
- 280 で、投稿が 1 件、手元の DB にできたので、`DELETE /api/posts/{id}` で消した（`204`）。

## 3. 文字の数え方：全角も半角も 1 文字
- `a` も `あ` も、**1 文字**（`@Size` は、文字の個数を数える）。
- **文字の数**（個数）と、**データの大きさ**（バイト＝重さ）は別。全角は重いが、個数は 1。
- 画像の「5MB まで」は重さ、本文の「280 文字」は個数で数える。
- **数える前に**、`PostRequest` のコンストラクタが、前後の空白を取り（`strip()`。全角の空白も）、改行を `\r\n`（2 文字）から `\n`（1 文字）にそろえる（`PostDtos.java` の 28 行目）。
- 絵文字は、Java の中で 2 文字ぶんになることがあるので、画面で見える数と、少しずれるかもしれない（**今回は、確かめていない**）。

## 4. 札（アクセストークン）の期限切れ → 401
- ログインすると、札が発行される。Swagger の **Authorize** に貼ると、鍵つきの API を呼べる。
- アクセストークンは **15 分**で切れる。切れたあとに `DELETE` を押すと、**401**。
- 直し方：もう一度ログイン → 新しい札をコピー → Authorize で貼り直す（Logout してから貼る）。
- 画面を読み込み直す（F5）と、貼った札も消える。
- 実験用のユーザーは、Swagger の `POST /api/auth/register` で、**架空の**名前・メール（`example.com`）・使い捨てのパスワードで作った。**パスワードは、チャットに書かない。**

## 5. DTO は、運ぶお皿（向きが 2 つ）
| 向き | 例（`PostDtos.java`） | 名前の決まり |
|---|---|---|
| 画面 → サーバー（入力） | `PostRequest`・`PostImageForm` | `〜Request`（頼まれたもの） |
| サーバー → 画面（出力） | `PostResponse`・`AuthorResponse` | `〜Response`（返すもの） |

- **`PostImageForm` は、実際の受け取りには使わない**（`createWithImage` が、`body` と `image` を別々の引数で受ける）。**仕様書に `image` の欄を出すためだけの、説明の形**。
- `@Schema(description = ..., maxLength = 280)` は、仕様書に載せる説明を、コードの中に書いておく印。`PostRequest` の `@NotBlank`・`@Size` は、印を付けるだけで、仕様書に自動で出る。

## 6. 仕様書は、コードから作られる
```
コードの条件（@NotBlank、@Size）と説明（@Schema）を書く
   ↓ 自動で
仕様書（openapi.json）ができる
```
だから、仕様書だけを手で直さず、**コードを直す**。コードを変えると、仕様書も変わる。ずれは、スナップショットテスト（ノート 39）が、CI で見張る。

## 7. 気づいたこと（直していない）
- 画面の `400` に **「Undocumented」** と出た。**仕様書に、成功（`201`）しか書かれておらず、失敗の形（`{"message": "..."}`）が載っていない。** 使う人が「本文が空だと何が返る？」を、仕様書だけでは知れない。**不具合ではなく、改善点**。必要になったら、Issue にする。

## 8. 思い出す問い
1. `openapi.json` の `tags`・`requestBody`・`responses` は、メニューのどれにあたる？
2. `400`・`401`・`403` の違いは？ 札の期限が切れたときは、どれ？
3. 280 文字と 281 文字を、両方試すのは、なぜ？
4. 全角の `あ` は、1 文字？ 2 文字？ 「文字の数」と「大きさ」は、何が違う？
5. `PostImageForm` は、なぜ、実際の受け取りに使わないのに、あるの？
6. 仕様書の `maxLength: 280` は、誰が書いた？

---

# 追記（2026-12-06 午後）：投稿の道すじ（サーバー側）と写経

仕様書（`POST /api/posts`）を地図にして、サーバーの中を、入口から DB まで歩いた（Issue #213）。

## 9. 道すじ：Controller → Service → Mapper → DB
```
画面 → PostController → PostService → PostMapper（＋ PostMapper.xml）→ DB
```
| 場所 | 役目 | 見た行 |
|---|---|---|
| **Controller**（入口） | 届いた注文を受け取り、検査（`@Valid`）して、Service に渡す | `PostController.java` の 83（`create`）・84、94（`createWithImage`）・96 |
| **Service**（中身の仕事） | 画像を S3 に保存 → `Post` に値を入れる → Mapper に渡す | `PostService.java` の 136〜153 |
| **Mapper**（DB の窓口） | Java 側は名前と引数だけ。SQL の本体は XML | `PostMapper.java` の 12、`PostMapper.xml` の 12〜15 |

- `create` は 2 か所にある（Controller の `create` と、Service の `create`）。**同じつづりでも別の物**。84・96 行目は、Service の `create` を**呼んでいる**行。
- **同じ URL・同じ方式の入口が 2 つ**ある。どちらが受けるかは、送り方（`consumes` ＝ JSON か multipart）で決まる。画像なしは Service に `null` を渡す。
- 画像つきの入口は、`body` と `image` を**別々の引数**で受けるので、仕様書の自動作成が `image` を拾えなかった（→ `PostImageForm`）。

## 10. `userId` は、画面から来ない（札から取る）
```java
public PostResponse create(@Valid @RequestBody PostRequest request, @AuthenticationPrincipal Long userId)
```
| 値 | 誰が決める？ | 信じてよい？ |
|---|---|---|
| `body`（本文） | 画面（ユーザー） | 検査してから使う |
| `userId`（誰か） | **サーバーが、札から取り出す** | 信じてよい（書き換えると署名が合わず 401） |

- 画面から `userId` を送らせると、**自分のログインのまま、他人の番号に書き換えて**、なりすましで投稿できてしまう。
- 流れ：画面が札を付けて送る → フィルターが札を鑑定 → 中の `userId` を「今の持ち主」として覚える → `@AuthenticationPrincipal` が受け取る。
- 「**画面から来た値は疑う。誰かは、札から決める**」。

## 11. `PostMapper.xml` の `insert`：Java の欄と SQL の穴をつなぐ
```xml
<insert id="insert" useGeneratedKeys="true" keyProperty="id" keyColumn="id">
    INSERT INTO posts (user_id, body, image_key)
    VALUES (#{userId}, #{body}, #{imageKey, jdbcType=VARCHAR})
</insert>
```
| Java の行 | SQL の穴 | 列 |
|---|---|---|
| `post.setUserId(userId)` | `#{userId}` | `user_id` |
| `post.setBody(body)` | `#{body}` | `body` |
| `post.setImageKey(imageKey)` | `#{imageKey, jdbcType=VARCHAR}` | `image_key` |

- `PostMapper.java` の `insert` と、XML の `id="insert"`・`namespace` は、**名前の文字**でつながる（1 文字違うとつながらない）。
- `#{}` は「穴」。値は穴に入れる（`${}` は SQL インジェクションの元なので使わない）。
- `jdbcType=VARCHAR`：画像なし（`null`）を、DB に安全に渡すための指定。
- `image_key` は「画像の名前」＝ **S3 の中の置き場所の名前（キー）**。画像そのものは S3 にある。

### `id` は、DB が決める
- `<insert id="insert">` の `id` ＝ **SQL の名前札**（Java の関数 `insert` と結ぶ）。投稿の `id` とは別の物。
- 投稿の `id` は、`V2__create_posts.sql` の `id BIGSERIAL PRIMARY KEY`（**1 行足すたびに自動で増える番号**）。
- `useGeneratedKeys="true" keyProperty="id"`：DB が決めた番号を、MyBatis が `post` の `id` 欄に**書き戻す**。だから `PostService` の 152 行目で `post.getId()` が使える（Swagger の `"id": 71` は、この道すじで決まった）。

## 12. 名前の書き方：Java は `userId`、DB は `user_id`
| 場所 | 書き方 | 例 |
|---|---|---|
| Java（変数・欄・関数） | キャメルケース（頭を大文字でつなぐ） | `userId`・`imageKey` |
| DB（表・列） | スネークケース（小文字と `_`） | `user_id`・`image_key` |
| Java のクラス名 | パスカルケース | `Post`・`PostService` |

- INSERT は、`#{userId}` の名前で穴を探して、`user_id` 列に入れる（SQL の中で並べて書く）。
- SELECT は、`application.yml` の `map-underscore-to-camel-case: true` が、`user_id` を `userId` に自動で読み替える。なければ `null` になる。
- 見かけたら「どこの世界の名前か」：`user_id` なら DB、`userId` なら Java。

## 13. 写経（初めて）
- 練習用のファイルを、**リポジトリの外**（`local-notes/practice/`）に作り、見本を見ながら、**コピペせず**に、1 文字ずつ打った（`insert` の 4 行）。
- 機械で比べて、**1 文字の違いもなかった**（行頭の字下げ・行末の空白は無視）。
- そのあと、1 行を自分の言葉で説明し、穴埋め（`keyProperty`・列の名前・穴の名前）に答えた。
- 打ち間違えやすい所：`#{}` のかっこ、`jdbcType=VARCHAR` の `=` の前後、`<insert>` と `</insert>` のペア、`user_id` の `_`。

## 14. 思い出す問い（追記）
1. 投稿の入口から DB まで、3 つの場所を、順に言える？ それぞれの役目は？
2. `userId` が、画面から送られず、札から取られるのは、なぜ？
3. `<insert id="insert">` の `id` と、`posts` 表の `id` は、何が違う？
4. `post.getId()` が使えるのは、なぜ？（`useGeneratedKeys`）
5. `userId` と `user_id`、どちらが Java で、どちらが DB？
