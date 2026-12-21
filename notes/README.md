# 学習ノート

AIエンジニア養成コースの学習記録です。Claude Code と一緒に、SNS アプリ（RaiseTimeLine）を作る中で学んだことを、あとから見返せるようにまとめています。
1本目（タスク管理アプリ）と同じ技術（Java + Spring Boot + PostgreSQL + React）で作ります。

| ノート | 内容 |
|---|---|
| [01-auth-basics.md](01-auth-basics.md) | 認証の基礎：トークン、JWT、セッション方式との違い、CSRF・XSS・CORS、札の保存場所 |
| [02-future-feature-ideas.md](02-future-feature-ideas.md) | 将来の機能のアイデア：絵文字（手間、文字数の数え方の落とし穴、次のアプリで決めること） |
| [03-auth-implementation.md](03-auth-implementation.md) | 認証の実装：ファイルの役割（レストランのたとえ）、ログインの流れ、AuthService の読み方、札の自動更新、つまずき |
| [04-quality-check-1.md](04-quality-check-1.md) | 品質チェック（1回目）：道具と読んで確かめること、「部品だけあって使われていないコード」、文字数とバイト数、応答時間の差 |
| [05-posts-api.md](05-posts-api.md) | 投稿の API：API 設計の表の読み方、状態コード（401 と 403）、N+1 を避ける JOIN、ページ番号方式の弱点、日時の細かさ |
| [06-timeline-frontend.md](06-timeline-frontend.md) | タイムラインの画面：無限スクロール（IntersectionObserver）、フック、続きの目印（id 方式）、モーダルの作り |
| [07-quality-check-2.md](07-quality-check-2.md) | 品質チェック（2回目）：確認と実行の間の競合、動かして確かめる、ボタンの名前と読み上げ、N+1 の予行 |
| [08-review-a.md](08-review-a.md) | 復習 A（問題と自分の答え）：全体の地図、画面と DB の間にサーバーを置く理由、画面とサーバーの二重チェック、JWT の署名、札の自動更新 |
| [09-review-c.md](09-review-c.md) | 復習 C：id・user_id・SQL の基本（表の見方）、`#{}` と SQL インジェクション、N+1（1 + N）の入口、更新の「隙間」（B8） |
| [10-review-d.md](10-review-d.md) | 復習 D：品質チェックの道具の役割（Checkstyle・SpotBugs・oxlint・Prettier・tsc・テスト・ArchUnit・CI）、3 枚の網、curl の読み方、401 と 403 |
| [11-likes-api-n-plus-one.md](11-likes-api-n-plus-one.md) | いいねの API と N+1 問題：「41 回」を「3 回」にする、GROUP BY と IN、SQL の回数をテストで数える、二重のいいねを防ぐ（主キーの組み合わせ） |
| [12-review-b.md](12-review-b.md) | 復習 B：パスワードのハッシュ（BCrypt・塩）、ログイン失敗の文言（ユーザー列挙の防止）、CORS は「利用者を守る」ブラウザの決まり、Cookie と CSRF、curl は誰でも使える普通の道具、XSS と React の書き方、攻撃の種類と守る場所の表 |
| [13-likes-frontend.md](13-likes-frontend.md) | いいねの画面：結果を待ってから変える、一覧を読むときにも札が要る、二重に送らない（useRef の印）、押した状態を色だけで伝えない、テストの想定のずれ |
| [14-comments-api.md](14-comments-api.md) | コメントの API：自分の表を指す（返信）、`ON DELETE CASCADE` で連鎖して消す、入れ子は 1 回の SQL、削除の権限（401・403・404）、N+1 の予想と結果 |
| [15-comments-frontend.md](15-comments-frontend.md) | コメントの画面：URL の引数（useParams）、書いたあとは一覧を読み直す、入力欄の使い回し、画面の権限と本当の権限、つまずき |
| [16-quality-check-3.md](16-quality-check-3.md) | 品質チェック（3回目）：読んだことと動かして確かめたことの区別、認可を curl で確かめる（403 は 3 人目が要る）、「見えない」と「消えた」の違い、起動ログの警告、確かめる→する の隙間、見出しの中にボタンを入れない |
| [17-backend-qc3-fixes.md](17-backend-qc3-fixes.md) | 品質チェック 3 回目の指摘を直す（バックエンド）：直す前にテストを失敗させる、確かめるとするの隙間を DB の制約が止める、エラーの形を 1 か所でそろえる、使わない部品でも定義しないと Spring が勝手に作る |
| [18-frontend-qc3-fixes.md](18-frontend-qc3-fixes.md) | 品質チェック 3 回目の指摘を直す（画面）：古い応答が新しい結果を上書きする競合（番号札で対策・応答の順番を逆にするテスト）、ダイアログの名前は見出しの文字から作られる、警告は「閉じるとき」に出ていた（開くときだけ調べて、見落とした）、フォーカスを戻すタイミング、jsdom と本物のブラウザの違い |
| [19-mybatis-xml-mappers.md](19-mybatis-xml-mappers.md) | MyBatis の SQL を XML に統一：アノテーション方式と XML 方式の比べ方、interface と XML を名前（namespace・id）で結ぶ、`<` を `&lt;` と書く、`<sql>`・`<include>` で列を使い回す、わざと壊して XML が使われていることを確かめる。**基礎の復習つき**：SQL・MyBatis・XML とは、.java と .xml の関係（メニュー表とレシピ）、`id` と `post_id`、JOIN、クラスとメソッド |
| [20-follow-api.md](20-follow-api.md) | フォローの API：「誰が、誰を」の組の表（follower・followee）、二重・自分自身・相手が消えた場合を、DB の守りで止める（主キー・CHECK・外部キー）、いいねと同じ作りの再利用、わざと壊して数えるテストを確かめる |
| [21-profile-api.md](21-profile-api.md) | プロフィールの API：GET と PUT で別の API、「本人だけ」をサーバーが守る（403）、`/me` を使わない理由、既存の処理を取り出して使い回す、応答に出してはいけない物（メール）、境界（50・51、160・161）でテストする、わざと壊す確認 |
| [22-review-e.md](22-review-e.md) | 復習 E：SQL は人が書き MyBatis は運び屋、.java（メニュー）と .xml（レシピ）は名前の文字の一致でつながる、`id` と `post_id`、返す型 `List<…>` で 1 件か複数件かを見分ける、JOIN の `ON` はつなぎ目、クラスとメソッド・引数・`int` と `long`（`long` と `Long` の違い） |
| [23-follow-list-api.md](23-follow-list-api.md) | フォロー中・フォロワーの一覧の API：follower と followee の向き（同じ JOIN で、探す列とつなぐ列が逆）、取り出す列を明示して出してはいけない物を取り出さない、「フォロー済みか」をまとめ読み（SQL は 3 回）、最初の 50 件と hasNext、わざと壊すのは 1 回に 1 か所 |
| [24-profile-page.md](24-profile-page.md) | プロフィールの画面：`useTimeline` に「読み先」を渡して一覧を使い回す、`key` で別のユーザーのとき作り直す、リンクでなく「押されたら呼ぶ関数」を渡して既存のテストを壊さない、送信中に押せないボタンのテスト、わざと壊して 1 か所ずつ確かめる、本物のブラウザでの確認 |
| [25-profile-edit.md](25-profile-edit.md) | プロフィールの編集の画面：ヘッダーの名前が別の入れ物から出ているので、画面の状態と保存の両方を更新する、空白を取った内容で「変わったか」を決める、失敗したときは閉じずに入力を残す、`key` で作り直す、ダイアログ中は後ろが aria-hidden、わざと壊して確かめる |
| [44-logging-and-monitoring.md](44-logging-and-monitoring.md) | ログと監視：JSON の構造化ログ、残さない物、レベル（WARN は数と偏りを見る）、499 と 500 の境界値、保存は 2 段階、障害対応はまず被害を止める |
| [43-controller-tests.md](43-controller-tests.md) | Controller のテスト：通しのテストとの違い（Service・DB は代役、Docker 要らず）、`@WebMvcTest`・`@MockitoBean`、札の持ち主が Service に届くまでの 5 段、なりすまし（持ち主の id は画面から送らせず札から取る）、わざと壊した表 |
| [42-writing-tests.md](42-writing-tests.md) | テストを書いて読む：準備・実行・確認、代役の台本（書いたことしか知らない・書き換わらない）、`never()` で「呼ばれなかった」を確かめる、`ArgumentCaptor`（渡された物を取り出す）、`\|\|` の左から順は安全の順番でもある、`useRef`（今すぐ見える札）と `useState`（あとで映すランプ）、わざと壊して確かめた表 |
| [41-review-token-s3-status-codes.md](41-review-token-s3-status-codes.md) | 復習（12/7 の内容を、自分の言葉で）：札は「ヘッダー.本体.署名」で DB に保存せず、署名の計算し直しで改ざんを検出（有効期限 15 分）、画像つき投稿は S3 → DB の順（見える壊れより見えないゴミ）、Quietly は飲み込む・`throw e;` は上に渡す、ステータスコードの表（200・201・204・400・401・403・404。4xx は送った側、5xx はサーバー）、間違えた英語の一覧 |
| [40-swagger-experiments.md](40-swagger-experiments.md) | Swagger で試す：仕様書（`openapi.json`）はお店のメニュー（`tags`・`requestBody`・`responses`・結果の番号）、POST・PUT・DELETE、400・401・403 の違い、境界値の実験（280 → 201、281 → 400）、全角も半角も 1 文字（文字の数とバイトは別）、札は 15 分で切れて 401、DTO は運ぶお皿（`〜Request`・`〜Response`。`PostImageForm` は仕様書のためだけの形）、仕様書はコードから作られる、「Undocumented」（失敗の形が仕様書にない）。**追記（12-06 午後）**：投稿の道すじ（Controller → Service → Mapper → DB。ファイルと行）、`userId` は画面から送らせず札から取る（なりすまし防止）、`insert` の Java の欄と SQL の穴の対応、`id` は DB が決めて書き戻す（`useGeneratedKeys`）、Java は `userId`・DB は `user_id`（キャメルとスネーク）、写経の初回 |
| [39-swagger-api-docs.md](39-swagger-api-docs.md) | API 仕様書の自動生成（Swagger / OpenAPI）：OpenAPI・Swagger UI・springdoc の違い、既定は閉じる（`SWAGGER_ENABLED`。本番を守るテスト）、仕様書から「image の欄が抜けている」を見つけて直した、同じ URL は 1 項目にまとまる、`docs/api/openapi.json` と比べるスナップショットテスト（ずれを CI で検出）、わざと壊して確かめる、SpotBugs の `getParent()` |
| [38-image-and-icon.md](38-image-and-icon.md) | 画像（S3）とアイコン画像の流れ：実体は S3・名前は DB・URL はサーバーが作り、ブラウザが S3 から直接取る（表示のときサーバーは S3 に触らない）、名前は UUID、差し替えは「新しい保存に成功してから古い画像を消す」、代役（mock）は `default` メソッドを実行しない、MockMvc は 400・本物は 413、`sed` の一括置換と「検査が通る＝合っている、ではない」、コードの場所の地図。**追記（12-04）**：アイコンの道すじを 1 本で（画面→サーバー→画面、ファイルと行）、失敗の場所で何が残るか（見える壊れより見えないゴミ）、`?`・`??`・`? :` の違い |
| [37-code-words.md](37-code-words.md) | コードの言葉の表（少しずつ足す）：`fetch`・`JSON`・`async`・`await`・`const`・`let`・スコープ・`return`・`throw`・`try`・`catch`・`finally`・`true`・`false` を、読み方・意味・見た場所・仲間の言葉で。JSON は両側が翻訳する、返事は 2 回待つ、`try` の中で作った名前は外で使えない、`return` と `throw` はそこで仕事が終わる。**追記（12-04）**：`?` は場所で意味が変わる（`size?: number`＝省略可、`??`＝null ならこちら、`? :`＝本当なら A・違えば B、引用符の中＝ただの文字） |
| [36-login-path.md](36-login-path.md) | ログインの道すじ：画面 → サーバー → DB → 画面を、ファイルと行で追う（図と表）、画面とサーバーは URL と名前の文字でつながる、ログインの 401 は Service が返す、呼ぶ場所と作る場所、同じつづりでも別の物、探し方の操作（`Ctrl + P`・`Ctrl + Shift + F`・`F12`）、思い出す問い |
| [35-review-g.md](35-review-g.md) | 復習 G：認証の 3 ファイル（JwtService＝札の発行と鑑定、Filter＝スタンプ係で止めない、SecurityConfig＝ルール表で止める）、札を書き換える実験（ID の書き換えは 401、署名の最後の 1 文字は余りの部分で変えても通る）、401（誰か分からない）と 403（許されていない）を実際に出す、札の 2 種類（アクセスは覚えない・リフレッシュは DB に覚える。ログアウト後もアクセスは最大 15 分使える。リフレッシュの札はハッシュ化していない）、画面側の札の自動更新（止めるのはサーバー・やり直すのは画面、401 のあと同じ操作をもう一度送る、更新は同時でも 1 回だけ、通信の失敗と札の無効を区別）、実験が空振りしたときに仮説を立てて確かめる、守る場所の表（5 枚の網） |
| [34-code-map.md](34-code-map.md) | コードの場所の地図：「どのファイルの何行目に何が書いてあるか」と、日本語⇔英単語を、表にする復習（いいね・フォローの道すじ）。英単語の一覧、`FollowUser`（型）と `followUser`（関数）は別、`posts` と `POST` は別、ルール表は住所＋方式で上から順、主キー・外部キー・`NOT NULL` と、外部キーと JOIN の違い、確認は `throw` を目印に探す |
| [33-review-f.md](33-review-f.md) | 復習 F：Controller・Service・Mapper（Repository＝Mapper。確認は「形」と「中身の決まり」で違う）、401 は誰か分からない・403 は許されていない（止まる場所も違う）、主キー・外部キー・CHECK は「間違ったデータを DB が断る」、follower（する人）と followee（される人）、探す列と読む列、DB の守りは 3 枚目の網（悪意以外の理由も） |
| [32-composer-focus-f21.md](32-composer-focus-f21.md) | 投稿ダイアログの aria-hidden の警告（F21）：閉じるときの順番の問題（フォーカスを戻す→aria-hidden を外す）、`useRestoreFocusOnClose` を新規だけに使う、編集は先に確かめて直さなかった（同じ仕組みを使うとフォーカスが戻らなくなる）、変更の前後をブラウザで比べる、テストでできること・できないこと |
| [31-flaky-test-f20.md](31-flaky-test-f20.md) | たまに落ちるテストを、測って直す（F20）：まずテストごとの時間を測る、`type` は 1 文字ずつ打つので全体実行で遅くなる、`paste` に変えて半分に、制限を延ばさなかった理由、わざと壊して入力を確かめる |
| [30-user-search-page.md](30-user-search-page.md) | ユーザー検索の画面：検索の言葉を URL に持たせる（`/search?q=`。更新しても消えない）、フォロー一覧と部品を共通にする（リファクタリング。既存テストが無修正で通る）、狭い画面で検索欄を 2 段目に回す、「画面が動かない」を直接確かめるテスト（最初のテストは壊しを見逃した） |
| [29-user-search-api.md](29-user-search-api.md) | ユーザー検索の API：`/api/users?q=` にした理由（ユーザー名「search」と衝突しない）、`LIKE` の `%`・`_` を文字として扱う（エスケープ。`\` を最初に直す）、SQL インジェクションとの違い、`ILIKE` と並び順、わざと壊して 1 か所ずつ確かめる |
| [28-following-timeline-page.md](28-following-timeline-page.md) | 「フォロー中」タイムラインの画面：一覧の部品を `kind` で 2 回使い回す（中身を移しただけなので既存テストが無修正で通った）、`key` で、タブごとに作り直す、「フォロー中」で投稿したときはお知らせ（自分の投稿は入らないので）、わざと壊して 1 か所ずつ確かめる、原因を疑うときは「変更を外して同じ結果か」で確かめる |
| [27-following-timeline-api.md](27-following-timeline-api.md) | 「フォロー中」タイムラインの API：宛先を分けてログイン必須を入口のルール表に 1 行で書く、ルール表は上から順に当てはめる（`{id}` に「following」が当てはまって通ってしまう穴）、JOIN で「自分がフォローしている人の投稿」に絞る、テストの相手役は「間違った実装なら混ざる人」にする |
| [26-follow-list-page.md](26-follow-list-page.md) | フォロー中・フォロワーの一覧の画面：同じ部品を `kind` で切り替えて 2 つの URL に使う、ダイアログでなく別の URL にした理由、`key` に種類と名前の両方、50 人までを正直に出す、見た目の構造でなくユーザーが見る形でテストを探す、わざと壊して確かめる |
