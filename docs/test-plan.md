# テスト計画

講義の指示（Controller・Service・MyBatis のテストと、画面の単体・部品テストを手厚く。テスト用の DB を分ける。ブラックボックス・ホワイトボックスを踏まえてケースを考える。E2E は対象外）に沿って、**今あるテストに足りない層を、小分けで足す**計画（Issue #217。2026-12-17 作成）。

## 1. 決めたこと
- テスト用の DB は、**Testcontainers の使い捨て PostgreSQL のまま**（H2 にしない）。SQL で、PostgreSQL 特有の書き方（`ON CONFLICT`・`::bigint`・`ILIKE`）を使っていて、H2 では同じ確認にならないため。開発用の DB には、触れない
- 全部の層に足すが、**大事な所を選ぶ**（全クラスを網羅しない）
- 1 段階＝1 Issue＝1 PR。本体のコードは変えない（不具合が見つかったら、記録して相談する）

## 2. ケースの考え方
| 言葉 | 意味 |
|---|---|
| BB（ブラックボックス） | 中身を見ず、仕様（入力と結果）から考える。同じ結果になる仲間の代表と、境目の値を試す |
| WB（ホワイトボックス） | 中身を見て、分かれ道（`if`・`catch`）の両方を通るように考える |

各ケースは「正常」（普通の使い方）、「異常」（だめな使い方・失敗）、「境界」（境目の値）に分ける。大事な判定（本人確認、入力の決まり）は、分かれ道の両方を必ず通す。

## 3. 今の状態（2026-12-17 に測った）
| | 件数 | 行・命令 | 分岐 |
|---|---|---|---|
| バックエンド（`.\gradlew.bat check`） | 157 件 | 命令 95% | 87% |
| 画面（`npm run test:coverage`） | 208 件 | 行 97% | 89% |

- バックエンドの分岐が低め：`profile` 78%、`auth` 83%、`image` 83%
- 画面の分岐が低め：`useUserSearch` 50%、`useLikeToggle` 67%、`useProfile` 68%
- `useLikeToggle` は、二重送信を防ぐ `if`（17 行目）の「防ぐ側」を、どのテストも通っていない（画面のテストは、ボタンが押せないことで防がれている）
- **手元だけで失敗するテストがある**：`.env` に `SWAGGER_ENABLED=true` があると、`SwaggerClosedByDefaultTests` の 2 件が失敗する（157 件中 2 件）。テストは `.env` を読まないつもりだが、読まれていると考えられる（原因の確認と直しは、別の Issue）。`SWAGGER_ENABLED=false` を付けて実行すると、157 件すべて成功。CI には `.env` がないので、影響しない

| 層 | 今ある物 | 足りない物 |
|---|---|---|
| API を通して DB まで（`@SpringBootTest`） | 中心。多い | ― |
| Controller だけ（`@WebMvcTest`） | なし | 段階 3 |
| MyBatis だけ（`@MybatisTest`） | なし | 段階 1 |
| Service だけ（Mockito） | 4 クラスぶん（いずれも一部の場面） | 段階 2 |
| 画面の hook・部品 | 多い。直接のテストがない物もある | 段階 4・5 |

## 4. 段階とケース

### 段階 1：MyBatis（`@MybatisTest` ＋ Testcontainers）
組み込み DB への置き換えは無効にして、`TestcontainersConfiguration` を使う。

| 対象 | ケース | 分類 |
|---|---|---|
| `PostMapper.findOlderThan` | `before` が空なら最新から／指定すると、それより小さい id だけ（同じ id は含まない）／`limit` 件まで | 正常・境界（WB） |
| `PostMapper.updateBody`・`deleteById` | 本人なら 1 件／他の人の id なら 0 件 | 正常・異常（BB） |
| `UserMapper.search` | 大文字小文字を区別しない／`%`・`_` を付けて渡すと、ただの文字として探す | 正常・境界（WB） |
| `UserMapper.findByUsername` | 大文字で探しても見つかる／いなければ `null` | 正常・異常 |
| `PostLikeMapper.insert`・`FollowMapper.insert` | 同じ組を 2 回入れても 1 件 | 異常（WB） |
| `countByPostIds` | 投稿ごとの数／0 件の投稿は結果に出ない | 正常・境界（WB） |

### 段階 2：Service（Mockito）
形は `PostLikeServiceTests` にそろえる。

| 対象 | ケース | 分類 |
|---|---|---|
| `AuthService.register` | 成功（メールは小文字にして保存）／メール重複 409／ユーザー名重複 409／保存の瞬間の重複 409 | 正常・異常（WB） |
| `AuthService.login` | 成功／ユーザーなし・パスワード違いは、同じ 401／72 バイトは照合し、73 バイトは照合せず 401 | 正常・異常・境界 |
| `AuthService.refresh` | 成功／札がない・無効・期限切れ・持ち主がいない、は 401 | 異常（WB） |
| `ProfileService.update` | 成功／他の人は 403／いない人は 404／更新 0 件は 404 | 正常・異常（WB） |
| `PostService.update`・`delete` | 他の人は 403／ない投稿は 404／同じ本文は更新しない／削除 0 件なら画像を消さない | 正常・異常（WB） |
| `UserSearchService.search` | 空白だけは 400／50 文字は可、51 文字は 400／`size` は 1・50 が可、0・51 は 400／`\` `%` `_` の変換 | 境界（BB・WB） |
| `ImageType`・`ImageFile` | 4 種類の目印／目印が途中で切れている／空／5MB ちょうどは可、1 バイト超は 400 | 正常・境界 |
| `JwtService` | 発行した札を読める／改ざん・期限切れは拒否 | 正常・異常 |

### 段階 3：Controller（`@WebMvcTest` ＋ `@MockitoBean`）
Service は代役。認可の設定（`SecurityConfig`）も読み込む。まず `PostController` を見本にする。

| 対象 | ケース | 分類 |
|---|---|---|
| 投稿 | ログインなしは 401 で、Service を呼ばない | 異常（BB） |
| 本文 | 0 文字・281 文字は 400／1 文字・280 文字は 201／空白だけは 400 | 境界（BB） |
| 受け渡し | ログイン中の id と本文が、そのまま Service に渡る。省略した `size` は 20 | 正常（WB） |
| 認証・コメント・プロフィール・フォロー | 入力の誤りは 400、ログインなしは 401、Service の例外が状態コードになる | 異常 |

### 段階 4：画面の hook
| 対象 | ケース | 分類 |
|---|---|---|
| `useLikeToggle` | 同じ投稿を続けて 2 回呼んでも送信は 1 回／別の投稿は送れる／失敗したら理由が出て、値は変えない | 正常・異常（WB） |
| `useFollowToggle` | 二重送信を防ぐ／失敗したら元のまま | 異常（WB） |
| `useUserSearch` | 古い検索の返事が、新しい結果を上書きしない／失敗してやり直せる | 異常（WB） |

### 段階 5：画面の部品と、失敗の場面
| 対象 | ケース | 分類 |
|---|---|---|
| `CommentThread`・`UserCard`・`Header`・`NewPostsBanner` | 表示の出し分け（ログインの有無、自分かどうか、件数 0） | 正常・境界（BB） |
| 投稿の詳細画面 | いいね失敗／コメント一覧の読み直し失敗（[品質チェック](quality-review.md)の F14 の残り） | 異常（BB） |

### 進み具合（2026-12-20 更新）
- 段階 0・1（測定・MyBatis）：済み（PR #218・#220）
- 段階 2：`AuthService` の 3 つ（PR #222・#224）と `PostService.update`・`delete`（PR #226）は済み。残り：`ProfileService`・`UserSearchService`・`ImageType`・`ImageFile`・`JwtService`
- 段階 3（Controller）：`PostController` の見本は済み（PR #234。投稿・編集・削除・一覧）。残り：認証・コメント・プロフィール・フォロー
- 段階 4：`useLikeToggle` は済み（PR #228）。残り：`useFollowToggle`・`useUserSearch`
- 段階 5：未着手
- 件数：バックエンド 206 件、画面 214 件（2026-12-20）

## 5. 確かめ方
- `backend/` で `.\gradlew.bat check`、`frontend/` で `npm test`・`lint`・`format:check`・`build`
- 新しいテストは、**本体をわざと壊して失敗することを確かめて**、戻す
- CI のログで、テストの件数が増えたことを見る
