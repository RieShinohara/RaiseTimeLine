# コードの言葉の表（少しずつ足す）

コードに出てくる言葉を、実物のファイルと行で確かめながら、少しずつ集める。行番号は、書いた日の時点（ずれたら、言葉を `Ctrl + Shift + F` で探す）。探し方の操作は、[ノート 36](36-login-path.md) の 6。

**足し方**：①ファイルで言葉を見つける → ②意味を予想する → ③確かめて、表に 1 行足す。「意味」は、読み返すときに、自分の言葉に直してよい。

## 1. 言葉の表

| 言葉 | 読み方 | 意味 | 見た場所 | 仲間の言葉 | 足した日 |
|---|---|---|---|---|---|
| `fetch` | フェッチ | 画面（auth.ts）⇔サーバー（AuthController.java）のやり取り。画面側からお願いを送り、返事を受け取る道具 | [auth.ts:24](../frontend/src/api/auth.ts#L24) | `await`、`res`、JSON | 2026-11-28 |
| `JSON` | ジェイソン | 通信するときの共通の形（文字） | [auth.ts:26-27](../frontend/src/api/auth.ts#L26-L27)、[34](../frontend/src/api/auth.ts#L34) | `JSON.stringify`、`res.json()` | 2026-11-28 |
| `async` | エイシンク（アシンクとも） | 中で待つことがある関数の目印。非同期。元の単語は asynchronous（a＝打ち消し、syn＝一緒に、chron＝時間） | [auth.ts:21](../frontend/src/api/auth.ts#L21)、[AuthContext.tsx:18](../frontend/src/auth/AuthContext.tsx#L18) | `await` | 2026-11-28 |
| `await` | アウェイト | 時間のかかる仕事が終わるのを待ってから、次へ進む | [auth.ts:24](../frontend/src/api/auth.ts#L24)、[32](../frontend/src/api/auth.ts#L32)、[34](../frontend/src/api/auth.ts#L34) | `async` | 2026-11-28 |
| `const` | コンスト | 名前を作って、中身を入れる。あとから入れ直さない | [AuthContext.tsx:19](../frontend/src/auth/AuthContext.tsx#L19)、[tokenStorage.ts:12](../frontend/src/auth/tokenStorage.ts#L12) | `let`、`final`（Java） | 2026-11-28 |
| `let` | レット | 名前を作る。中身は、あとからでも入れられる | [auth.ts:22](../frontend/src/api/auth.ts#L22) | `const` | 2026-11-28 |
| スコープ | — | 名前が使える範囲（`const`・`let` は、作った `{ }` の中） | [auth.ts:22-34](../frontend/src/api/auth.ts#L22-L34) | `{ }` | 2026-11-28 |
| `return` | リターン | 関数の仕事をそこで終えて、呼んだ所へ戻る（結果があれば返す）。成功でも失敗でも使う | [auth.ts:33-34](../frontend/src/api/auth.ts#L33-L34)、[PostDetailPage.tsx:26](../frontend/src/pages/PostDetailPage.tsx#L26) | `throw` | 2026-11-29 |
| `throw` | スロー | 仕事をそこで終えて、エラーを投げる | [auth.ts:32](../frontend/src/api/auth.ts#L32)、[AuthService.java:72](../backend/src/main/java/com/example/raisetimeline/auth/AuthService.java#L72) | `return`、`try`、`catch` | 2026-11-29 |
| `try` | トライ | 失敗するかもしれないことを、やってみる場所 | [auth.ts:23](../frontend/src/api/auth.ts#L23)、[LoginPage.tsx:36](../frontend/src/pages/LoginPage.tsx#L36) | `catch`、`finally` | 2026-11-29 |
| `catch` | キャッチ | 自分の `try` の中で起きた失敗を、受け止める。うまくいけば、飛ばされる | [auth.ts:29](../frontend/src/api/auth.ts#L29)、[LoginPage.tsx:38](../frontend/src/pages/LoginPage.tsx#L38) | `try`、`throw` | 2026-11-29 |
| `finally` | ファイナリー | 成功でも失敗でも、最後に必ず実行する | [LoginPage.tsx:40](../frontend/src/pages/LoginPage.tsx#L40) | `try`、`catch` | 2026-11-29 |
| `true`・`false` | トゥルー・フォルス | はい（本当）・いいえ（うそ）。何への答えかは、名前を見る。`false` は「失敗」ではない | [LoginPage.tsx:20](../frontend/src/pages/LoginPage.tsx#L20)、[35](../frontend/src/pages/LoginPage.tsx#L35)、[41](../frontend/src/pages/LoginPage.tsx#L41) | `useState` | 2026-11-30 |
| `名前?: 型` | — | `?` が `:` の前にあると「省略してよい（なくてもよい）」 | [UserAvatar.tsx:7](../frontend/src/components/UserAvatar.tsx#L7)（`size?: number`） | `interface` | 2026-12-04 |
| `??` | — | 左が `null`（か `undefined`）なら、右を使う | [UserAvatar.tsx:16](../frontend/src/components/UserAvatar.tsx#L16)、[20](../frontend/src/components/UserAvatar.tsx#L20) | `null`、`?` | 2026-12-04 |
| `条件 ? A : B` | 三項演算子（さんこうえんざんし） | 条件が本当なら A、違えば B。`?`＝「もし本当なら」、`:`＝「そうでなければ」 | [ProfileEditDialog.tsx:107](../frontend/src/components/ProfileEditDialog.tsx#L107) | `if`、`true`・`false` | 2026-12-04 |
| `'?'` | — | 引用符の中の `?` は、ただの文字の「？」 | [UserAvatar.tsx:20](../frontend/src/components/UserAvatar.tsx#L20) | 文字列 | 2026-12-04 |
| `FormData` | フォームデータ | 文字と**ファイル**を、一緒に送るための入れ物。送ると `multipart/form-data` という形になる。`Content-Type` は、ブラウザが決める | [posts.ts:116-120](../frontend/src/api/posts.ts#L116-L120) | `JSON`、`MultipartFile` | 2026-12-05 |
| `MultipartFile` | マルチパートファイル | サーバー（Java）側で、`FormData` で届いたファイルを受け取る型 | [PostController.java:84](../backend/src/main/java/com/example/raisetimeline/post/PostController.java#L84) | `FormData`、`@RequestPart` | 2026-12-05 |
| `UUID` | ユーユーアイディー | 世界で、ほぼ重ならない、推測できない長い名前。画像の置き場所の名前に使う | [PostService.java:158](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L158) | `key` | 2026-12-05 |
| `型 名前`（Java） | — | 箱を作るとき、「何の箱か（型）」と「その名前」を並べて書く。**大文字で始まるのが型、小文字で始まるのが名前**。名前は、型を小文字にしたものが多い（`Post post`）。引数も同じ（`String body`） | [PostService.java:136](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L136)、[138](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L138) | クラス、`new` | 2026-12-05 |
| `new` | ニュー | 設計図（クラス）から、箱を新しく 1 つ作る。`new Post()` ＝ 投稿用の箱を作る | [PostService.java:139](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L139) | クラス、`型 名前` | 2026-12-05 |
| `== null` | イコールイコール・ヌル | 「何もない」と等しいか。`==` は「等しいか」の質問（`=` は「入れる」） | [PostService.java:138](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L138) | `条件 ? A : B`、`null` | 2026-12-05 |
| `RuntimeException` | ランタイム・エクセプション | **実行している最中**（Runtime）に起きた、想定外の失敗（Exception）。時間がかかる、という意味ではない。DB や S3 の失敗など | [PostService.java:146](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L146) | `catch`、`e` | 2026-12-05 |
| `e`（`catch` の） | イー | 受け止めた失敗（exception）に付けた**名前**。自由に決めてよい（慣習で `e`）。`throw e` ＝ その失敗を、もう一度、外へ投げる。TypeScript は、使わないなら `catch {` と省略できる | [PostService.java:146-149](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L146-L149)、[http.ts:29](../frontend/src/api/http.ts#L29) | `catch`、`throw` | 2026-12-05 |
| `Quietly`（`deleteImageQuietly`） | クワイエットリー | 失敗が起きても、サーバーの中の**ログに記録するだけ**にして、画面にはエラーを返さない（`throw` しない）。エラーを返しても、利用者には、どうすることもできないから（2026-12-05 自分の言葉） | [PostService.java:170-180](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L170-L180) | `catch`、`throw`、`LOG` | 2026-12-05 |
| `mock` | モック | **偽物（代役）**。本物の S3 や DB の代わりに置いて、「呼ばれたか」を調べられる。テストで、失敗をわざと作るときにも使う | [PostServiceImageTests.java:22-23](../backend/src/test/java/com/example/raisetimeline/post/PostServiceImageTests.java#L22-L23) | `verify`、`doThrow` | 2026-12-05 |
| 引数 | ひきすう | メソッドが**受け取る物**（定義では「型 名前」の欄、呼ぶときは「渡す物」）。（ ）の中が、すべて引数ではない（`catch (...)`・`if (...)` は別）。動作の名前に続く（ ）が引数 | [PostService.java:136](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L136)（定義）、[144](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L144)（呼び出し） | メソッド、`型 名前` | 2026-12-05 |
| `status()`（テストの） | ステータス | 返ってきた**ステータスコード**。テストでは、番号ではなく、`isOk()`（200）などの**英語の名前**で書く | [PostImageApiTests.java:221](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L221) | `isNoContent()`、`andExpect` | 2026-12-05 |
| `verify` | ベリファイ | mock が**呼ばれたか**を、確かめる（mock は、呼ばれたことをメモしている）。呼ばれていなければ、`WantedButNotInvoked` で赤くなる | [PostServiceImageTests.java:35](../backend/src/test/java/com/example/raisetimeline/post/PostServiceImageTests.java#L35) | `mock`、`doThrow` | 2026-12-05 |
| `key`（S3 の） | キー | S3 の中の、ファイルの名前（`posts/〇〇.png`）。DB には、この名前だけを入れる（`image_key`）。画像そのものは入れない | [PostService.java:158](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L158)、[PostMapper.xml:13](../backend/src/main/resources/mapper/PostMapper.xml#L13) | `UUID`、`publicUrl` | 2026-12-05 |

## 2. 短い説明

### JSON：両側が、それぞれ翻訳する

```
画面の中のデータ
   ↓ JSON.stringify（auth.ts 27 行目）
【JSON：文字】 ── 通信 ──→
   ↓ Spring が翻訳（AuthController.java 36 行目の @RequestBody）
Java のデータ（LoginRequest）
```

- 帰りは逆。Java の `LoginResponse` を Spring が JSON にし、画面が `res.json()`（auth.ts 34 行目）で読み戻す。
- JSON は Java 専用ではない。送るときも、受け取るときも使う。
- このアプリの例外：ログアウトの返事は中身がない（番号 204 だけ）。読み込むだけのお願い（GET）は、送る中身がない。

### `async` と `await`

```ts
async function postJson … {      // 21 行目：中で待つことがある仕事
    await fetch(…)               // 24 行目：返事（番号）が届くのを待つ
    await readMessage(res)       // 32 行目：失敗のとき、中身の文言を読むのを待つ
    await res.json()             // 34 行目：中身を読んで、画面で使える形にするのを待つ
}
```

- 関数の中で `await` を使うなら、その関数に `async` を付ける。
- 非同期：待っている間も、画面は固まらない（呼び出しベルを受け取って、料理を待つ間に、ほかのことができる）。
- 返事は 2 回待つ：箱が届くのを待ち（24 行目）、開けて中身を読み終わるのを待つ（32・34 行目）。
- もし [AuthContext.tsx:19](../frontend/src/auth/AuthContext.tsx#L19) の `await` がないと、次の `saveSession(res)` のときに、返事がまだ届いていない（このアプリでは、TypeScript が形の違いをエラーにするので、ビルドで気づける）。

### `const` と `let`、スコープ

```ts
let res: Response        // 22 行目：外で名前だけ作る
try {
  res = await fetch(…)   // 24 行目：中で中身を入れる（前に let が付かない）
} catch {
  throw …
}
// 32〜34 行目：try の外で res を使う
```

- 前に `const` や `let` が付いていれば「作る」。付いていなければ「すでにある名前に入れる」。
- 24 行目で `const res = …` と作ると、`res` は `try { }` の中だけのものになり、32〜34 行目から使えない。だから、外で `let` で作っている。

### `return` と `throw`：そこで仕事が終わる

どちらも、実行されると、**その下の行には進まない**。

| | 意味 | 成功・失敗 | 呼んだ所での受け取り方 |
|---|---|---|---|
| `return` | ここで仕事を終えて、戻る | どちらでも使う | 結果があれば、そのまま使う |
| `throw` | エラーを投げて、対応を任せる | 失敗で使う | `catch` などが受け止める |

失敗でも `return` を使う例（[LoginPage.tsx:30-32](../frontend/src/pages/LoginPage.tsx#L30-L32)）：自分で文言を出してから、終わる。

```ts
if (!email.trim() || !password) {            // 30 行目：入力が空なら
  setError('メールアドレスと…入力してください')   // 31 行目：自分で文言を出して
  return                                     // 32 行目：ここで終了
}
```

画面（auth.ts）：

```ts
if (!res.ok) throw new ApiError(…)             // 32 行目：失敗（401 など）なら、ここで終了
if (res.status === 204) return undefined as T  // 33 行目：成功で中身がない（204）なら、ここで終了
return (await res.json()) as T                 // 34 行目：中身を読んで返して、終了
```

| 返事の番号 | 終わる行 |
|---|---|
| 401（失敗） | 32 |
| 204（成功。中身なし） | 33 |
| 200（成功。中身あり） | 34 |

- 32 行目で投げたエラーは、ログインのときは [LoginPage.tsx:38](../frontend/src/pages/LoginPage.tsx#L38) の `catch` が受け取り、画面に文言を出す。

サーバー（AuthService.java）：

- 71 行目の条件に当てはまる（ユーザーがいない、パスワードが違うなど）と、72 行目の `throw` で終了。**74〜80 行目（更新札と通行札を作る）は実行されない**ので、札は渡らない。
- 投げた `ApiException` は、[ApiExceptionHandler.java:22-25](../backend/src/main/java/com/example/raisetimeline/auth/ApiExceptionHandler.java#L22-L25) が受け取り、401 の返事にする。

画面の部品でも同じ：[PostDetailPage.tsx:26](../frontend/src/pages/PostDetailPage.tsx#L26) は、番号でない URL なら `return` で終わるので、28 行目の `PostDetail` は作られない（通信しない）。

### `try`・`catch`・`finally`：失敗を受け止める

`throw`＝投げる、`catch`＝受け止める。ボール遊びと同じ。

1. `try` と `catch` は、組で使う（`try` と `finally` だけの組もある）。
2. うまくいけば、`catch` は飛ばす。
3. `catch` が受け止めるのは、**自分の `try { }` の中で起きた失敗だけ**。

このアプリのログインには、`catch` が 2 か所ある。

| どの `catch` | `try` の中身 | 受け止める失敗 |
|---|---|---|
| [auth.ts:29](../frontend/src/api/auth.ts#L29) | `fetch` だけ（24 行目） | 返事が何も届かない（ネットが切れている、など） |
| [LoginPage.tsx:38](../frontend/src/pages/LoginPage.tsx#L38) | ログイン全部（37 行目） | 届かないときも、401 などのときも |

```
LoginPage の try ┌──────────────────────────────┐
                 │ login → auth.ts の仕事        │
                 │   auth の try ┌───────┐       │
                 │               │ fetch │       │
                 │               └───────┘       │
                 │   届かない → 30 行目で投げる ─┼─┐
                 │   失敗の番号 → 32 行目で投げる┼─┤
                 └──────────────────────────────┘ │
LoginPage の catch（38 行目） ←────────────────────┘
```

- 受け止める所は、`throw` と同じ場所とは限らない。投げられたエラーは、**呼んだ側へ順に戻りながら**、受け止める所を探す（auth.ts で投げる → AuthContext は通り過ぎる → LoginPage の `catch`）。
- サーバー（Java）では、`catch` と書かずに、受け付け係（`ApiExceptionHandler.java` の `@ExceptionHandler`）が受け止めることもある。
- 誰も受け止めないと、エラーがそのまま残る（画面なら、開発者ツールに `Uncaught` のエラー。サーバーなら、500 番の返事）。
- 流れをひとことで：`try` でやってみる → 失敗したら `throw` が投げる → どこかの `catch` が受け止めて、対応する。
- 失敗の番号（401・500 など）でも、**返事は届いている**ので、`fetch` は成功する。だから、30 行目は通らず、32 行目で別に確かめている。
- 受け止めるかどうかは、エラーの名前（`ApiError`）では決まらない。名前を使うのは [LoginPage.tsx:39](../frontend/src/pages/LoginPage.tsx#L39) で、**どの文言を出すか**を選ぶため。

| ログインの結果 | 37 行目（`try` の中） | 39 行目（`catch` の中） | 41 行目（`finally` の中） |
|---|---|---|---|
| 成功 | 実行 | 飛ばす | 実行 |
| 失敗 | 実行 | 実行 | 実行 |

- 41 行目を「成功のときだけ」にすると、パスワードを間違えた人は「送信中」のままになる。必ず元に戻したい後片付けを、`finally` に書く（料理なら、成功しても失敗しても、最後に火を止める）。

### `true` と `false`：はい・いいえ

| 行（LoginPage.tsx） | コード | 読み方 |
|---|---|---|
| 20 | `useState(false)` | 最初は「送信中？ → いいえ」 |
| 35 | `setSubmitting(true)` | 「送信中？」の答えを「はい」に書き換える |
| 41 | `setSubmitting(false)` | 「いいえ」に書き換える（送り終わった） |

- `submitting`（送信中？）に、答えが入る。`setSubmitting` は、その答えを書き換える係。
- 失敗は、`false` ではなく、`throw`・`catch` のしくみで扱う。

### `?` は、場所で意味が変わる

| 場所 | 例 | 意味 |
|---|---|---|
| 型の宣言（`:` の前） | `size?: number` | 省略してよい |
| 値の途中（`??`） | `iconUrl ?? undefined` | `null` ならこちら |
| 値の途中（`? :`） | `removing ? '外すのをやめる' : '今のアイコンを外す'` | 本当なら A、違えば B |
| 引用符の中 | `'?'` | ただの文字 |

- 見分け方：**引用符の中なら文字、型の宣言なら「省略可」、値の途中なら `??` か `? :`**。
- `removing` が `true`（「外す」を選んだ状態）のとき出るのは、`?` のすぐあとの「外すのをやめる」。ボタンの名前は「いまの状態」ではなく「押したらどうなるか」を表している。
- [UserAvatar.tsx:20](../frontend/src/components/UserAvatar.tsx#L20) の `Array.from(displayName)[0] ?? '?'` は、「表示名の 1 文字目。空なら『？』」。

### 引数：ばらばらに 3 つ、箱に入れて 1 つ

| 場所 | 書き方 | 引数の数 |
|---|---|---|
| [PostService.java:136](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L136) | `create(Long userId, String body, MultipartFile image)` | 3 つ（ばらばらに渡す） |
| [PostService.java:144](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L144) | `postMapper.insert(post)` | 1 つ（`post` の箱に、`userId`・`body`・`imageKey` を入れて渡す） |

- 渡す物が増えても、箱に入れれば、引数は 1 つのまま。
- `delete` は 3 種類ある。**ドットの前の名前**で、どこの物かが分かる：`postMapper.deleteById`（DB の投稿）／`deleteImageQuietly`（S3 の画像を静かに）／`imageStorage.delete`（S3 の画像そのもの）。

### ステータスコード：コードでは、番号ではなく名前で書く

| 番号 | 意味 | 書き方 | 出てきた場所 |
|---|---|---|---|
| 200 | 成功（中身あり） | `isOk()` | [PostImageApiTests.java:114](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L114) |
| 201 | 成功（新しく作った） | `isCreated()` | [128](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L128) |
| 204 | 成功（**返事に中身がない**） | `isNoContent()` | [221](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L221) |
| 403 | 許されていない | `isForbidden()` | [230](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L230) |
| 404 | 見つからない | `isNotFound()` | [222](../backend/src/test/java/com/example/raisetimeline/post/PostImageApiTests.java#L222) |
| 503 | サーバーが今は使えない | `HttpStatus.SERVICE_UNAVAILABLE` | [PostService.java:164](../backend/src/main/java/com/example/raisetimeline/post/PostService.java#L164) |

- 100 の位で、大まかな意味が分かる：**200 番台＝成功／400 番台＝利用者の側に原因／500 番台＝サーバーの側に原因**。
- 名前は、意味を英語にした物。番号を暗記しなくても、**名前を日本語に訳せば読める**（`NoContent`＝中身なし）。
- 例外（`e`）と、ステータスコードは、別の物：例外は Java の内側の失敗の知らせで、番号は、サーバーが画面に返す返事。`ApiException` が、例外を番号に変える。
- `Quietly` の中で `throw e;` を足すと、失敗が外へ飛び出して、テスト（216-223 行）が赤くなる。S3 の削除の失敗は、利用者のせいではない（500 番台）ので、静かにして、ログに残す。

### `toggle`：押すたびに、入れ替える

- 英語の意味：スイッチを**切り替える**。押すたびに、オン → オフ → オン、と入れ替わる。
- このアプリでは、**いいねを押す ⇄ 取り消す**（`useLikeToggle`）、**フォローする ⇄ やめる**（`useFollowToggle`）を、1 つのボタンで切り替える。

| 今の状態 | ボタンを押すと | 呼ぶ関数 |
|---|---|---|
| まだ押していない（`likedByMe` が `false`） | いいねする | `likePost` |
| もう押している（`likedByMe` が `true`） | 取り消す | `unlikePost` |

- 場所：[useLikeToggle.ts:22](../frontend/src/timeline/useLikeToggle.ts#L22) の `post.likedByMe ? await unlikePost(post.id) : await likePost(post.id)`。`? :` は「本当なら A、違えば B」（上の「`?` は、場所で意味が変わる」）。
- 名前の分け方：`use`（React の hook の印）＋ `Like`（いいね）＋ `Toggle`（切り替え）＝「いいねの切り替え」を担当する道具。
- 中の関数 `toggle(post)` は、「この投稿のいいねを、今の状態と逆にする」。フォローの方は、[useFollowToggle.ts:16](../frontend/src/profile/useFollowToggle.ts#L16) の `toggleFollow`。
- 「押す」と「取り消す」で関数が 2 つに分かれるのは、サーバーの宛先が違うから（`PUT` と `DELETE`）。画面の切り替えは、`likedByMe` を見て、どちらを呼ぶかを選んでいる。

## 3. 次に足したい言葉（候補）
`export`・`import`、`function`、`interface`、Java の `private`・`static`・`final`・`public`。
