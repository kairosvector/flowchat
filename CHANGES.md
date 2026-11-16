# Whisper to Input — Fork 改動說明（繁體中文）

原專案：j3soon/whisper-to-input（GPL-3.0，作者 Yan-Bin Diau、Johnson Sun 等，見原 LICENSE 與 README）。

## 2026-11-15 fork6 第二十二輪：剪貼簿釘選（版本 0.4-fork6，versionCode 30）
- 釘選資料層（A）：
  - `ClipboardCore.kt` 新增 `ClipPin` 與 `ClipPins`（純 Kotlin、可單元測試）：上限 20 則、內文 10,000 字、名稱 20 字；空內文、超長、敏感內容（`persistable == false`，含驗證碼／卡號／密碼／身分證）一律拒絕，且不默默截斷；相同內文不重複釘選；新釘的排最前面。
  - 以 sealed `ClipPinResult`（Added／Updated／AlreadyPinned／Full／TooLong／TitleTooLong／Sensitive／Empty／NotFound／Failed）回傳結果，UI 顯示對應提示。
  - `ClipStore.kt` 新增 DataStore key `clip-pins-json` 與 `pins`／`addPin`／`editPin`／`renamePin`／`removePin`／`pinCount`／`clearPins`，全部 best effort。
  - `clearAll()`（清除剪貼簿紀錄）改為只刪 `clip-history-json` 與 `clip-dismissed`，**絕不動釘選**；另以 `ClipStore.clearAllKeys` 與測試鎖住。
  - `ClipList.build(...)` 新增 `pins` 參數：與釘選相同內文的最近項目不再重複顯示，釘選不混進最近清單、也不是 `isCurrent`。
- 鍵盤 📋 分頁釘選區（B）：
  - 剪貼簿分段最上方新增「📌 釘選」獨立區（無釘選時整區不顯示），每則顯示名稱（有就粗體）＋內文前 2 行；點一下以 `onInsertText` 貼到游標位置，不寫入語音紀錄、不影響「🕘 上次」與貼上 chip。
  - 一般項目長按出現「📌 釘選」（48dp 觸控區），按下後顯示短提示（已釘選／已經釘選過了／已滿 20 則／內容超過 10,000 字／敏感內容無法釘選）；敏感與不可保存（OTP、卡號等）項目長按不提供釘選。
  - 釘選項目長按出現「取消釘選」，第一次按鈕變「確定？」，3 秒內再按才刪除（比照 `clipClearArmed`）。
  - 釘選區標題右側「管理」按鈕以 `FLAG_ACTIVITY_NEW_TASK` 開啟「釘選管理」。
- 釘選管理畫面（C）：
  - 新增 `ClipPinsActivity`（`AndroidManifest.xml` 已註冊，`exported=false`）：列表顯示所有釘選與「x / 20」，可新增、點進編輯（名稱＋多行內容＋「字數／10,000」即時顯示）、改名、刪除（二段確認）。
  - 儲存走 `ClipPins` 的驗證，失敗在對應欄位顯示錯誤（不默默吞掉）；內容欄位 `inputType=textMultiLine`、`importantForAutofill=no`。
  - 名稱欄位不硬性截斷，儲存時以 20 字驗證並在欄位顯示錯誤；本畫面不顯示通知，無 `FLAG_SECURE`。
  - 設定頁「剪貼簿」卡片新增「釘選管理」入口（顯示目前 x / 20 則）與「全部取消釘選」（對話框二段確認，只清釘選、不清最近項目）。
- 測試與版本（D）：
  - 新增 `ClipPinsTest.kt`（19 項）：加入、上限 20、10,000／10,001 字邊界、名稱 20／21 字邊界、相同內文、敏感類型（OTP／Luhn 卡號／密碼／身分證）、編輯、改名、移除、encode／parse 來回、壞 JSON、`clearAll` 不動釘選、`ClipList.build` 去重、備份規則仍排除 `datastore/`。
  - 單元測試 204 項全數通過（原 185 + 新增 19），`lintRelease` 0 errors。
  - `versionCode` 29 → 30（versionName 維持 `0.4-fork6`）；簽章維持本機 debug keystore。
  - 釘選只存本機 DataStore；`backup_rules.xml`、`data_extraction_rules.xml` 仍排除整個 `datastore/`，不進雲端備份、不隨換機搬移。

## 2026-11-16 fork6 第二十三輪：鍵盤面板高度可調（版本 0.4-fork6，versionCode 31）
- 全域面板高度（A）：
  - 面板高度由寫死 `280dp` 改為 `@dimen/kb_panel_height`＋執行時可覆寫（只改內層 `panel_root`，不動 IME 會重設的 root）。
  - 新增 `KeyboardHeight` 純規則：預設 280dp、最小 270dp（語音頁不被裁切）、最大 360dp、且不超過螢幕高度 42%（矮螢幕仍保證最小 270dp）。四段預設：緊湊 270／標準 280／寬鬆 320／特大 360。
  - 新 DataStore key `kb-panel-height-dp`（`KeyboardLayoutPrefs`，含記憶體快取）。儲存的是「使用者選的值」，螢幕太小被 clamp 時不覆寫原值；重開 App／重啟仍在。
  - 設定頁新增「鍵盤外觀 → 面板高度」四段單選與「目前 NNN dp」顯示，選了就存，下次鍵盤顯示套用。
  - emoji、剪貼簿、結果卡皆為 `match_parent`，拉高面板三個分頁一起變寬鬆，不需分頁各自設定；語音頁多出的空間留在底部，不重排。
  - 絕對高度的遮罩（語氣選單、指令面板、scrim，起點 y=56dp）改為不超過「面板高度 − 56dp」，menu 超出時內部滾動。
- 拖曳把手（B）：
  - 面板最上緣新增 12dp 把手列（視覺 36×4dp 短條，觸控區 96dp 寬、以 `TouchDelegate` 擴到 24dp 高），拖曳即時改高度，放手寫入 `kb-panel-height-dp`；拖曳中顯示目前 dp，放手 800ms 後淡出。
  - 遮罩開啟時把手不回應拖曳；TalkBack 以設定頁四段為替代路徑。
- 修正（回報後）：
  - 面板拉高（約 ≥300dp）時，語音頁左側「自動」與右側「設定」標籤會和圖示重疊，因為標籤用了硬寫 `marginTop=96dp`（只對 280dp 成立）。改為圖示＋標籤在同一個垂直 `LinearLayout` 堆疊，任何面板高度都不再重疊，280dp 外觀不變。
  - 修正第二件回報：窄螢幕／大字體時「緊湊／標準／寬鬆／特大」四顆按鈕被省略成「…」。按鈕改 12sp、`minWidth=0`、左右 padding 2dp，讓 2 個中文字在 4 等分按鈕內完整顯示（在 900px 寬＋字體 1.3x 驗證）。
- 測試與版本（C）：
  - 新增 `KeyboardHeightTest.kt`（11 項）：四段常數、區間內保留、超上限收斂、低於下限、矮螢幕保證 270、遮罩上限、最近預設值、偏好 key 名稱、layout 使用 dimen 與把手 id、字串存在、語言／設定標籤不得再使用固定 96dp 位移。
  - 單元測試 215 項全過（原 204＋新增 11），`lintRelease` 0 errors。
  - `versionCode` 30 → 31；簽章維持本機 debug keystore。

## 2026-11-03 fork6 第二十一輪：強化基礎整理防改字緊箍咒與過時提示清理（版本 0.4-fork6，versionCode 29）
- 強化「基礎整理」防改字緊箍咒（A）：
  - 核心預設 Addon「基礎整理」（`BASIC_TEXT`）注入嚴格逐字保留約束：
    「嚴禁替換詞彙或潤飾語句；除刪除無意義贅字、結巴重複與保留改口修正外，其餘用字一律原封不動逐字保留。」
  - 確保使用者說出的任何非贅字與非自我修正詞彙，LLM 絕不自作聰明替換詞彙或潤飾句型，維持 100% 原汁原味純淨聽寫。
- 清理編輯語氣頁面的過時提示（B）：
  - 修正 `set_tone_prompt_help` 字串：由舊版過時之 `請保留最後的「特別注意」（防注入）` 更新為 `輸入此語氣的專屬潤飾風格（系統已自動啟用防注入安全防護）`。
  - 解除 `ToneEditActivity` 中對該字串作為錯誤提示之連動，新增 `set_tone_prompt_empty` 與 `set_tone_prompt_len` 專屬錯誤提示，輸入變更時即時清除錯誤。
- 版本升級與自動平順遷移（C）：
  - `POLISH_PROMPT_VERSION` 與 `TonePrompts.VERSION` 升級為 `7`。
  - `ToneMigration.upgradeTones` 自動將既有之內建 `TONE_BASIC` 遷移至 v7 嚴格防改字指令，自訂語氣與客製內容完全保留。
  - `versionCode` 28 → 29；簽章維持本機 debug keystore。

## 2026-11-02 fork6 第十九輪：Base + Addon 模組化 Prompt 架構與長度偏好調節（版本 0.4-fork6，versionCode 28）
- 模組化 Base + Addon 架構與全新 4 大預設語氣（A1–A3，SPEC_r8 v1.6）：
  - 核心 Base Prompt 瘦身與模組化（~85 tokens）：沉澱不變角色定位、繁體中文（台灣用字）防線、防幻覺承諾、`<原文>` 純資料防注入圍欄與純文字輸出規範。
  - 全新 4 大預設語氣 Addon（`TonePrompts.kt`）：
    1. 基礎整理（`basic`，簡稱「基礎」，去贅字修標點，原汁原味）：刪除「嗯、呃、那個」贅字與結巴、修正錯字標點、自我修正保留最後說法、保留口語與自然表達不刻意改成書面語。
    2. 專業潤飾（`pro`，簡稱「專業」，工作訊息，條理成熟）：商務清晰表達、刪除贅字重複與語助詞、不加 emoji、改善語序邏輯、手機簡潔排版。
    3. 高情商聊天（`eq_chat`，簡稱「情商」，溫暖體貼，化解生硬）：有溫度同理心、緩和爭議保留立場真實意思、日常簡潔表達不油膩、自我修正保留最後說法、適當處最多 1 個 emoji。
    4. 幽默聊天（`humor_chat`，簡稱「幽默」，輕鬆風趣，帶梗不尬）：風趣自嘲接話、敏感情境嚴禁強行搞笑、避免低俗爛梗與扭曲事實、日常聊天節奏、適當處最多 1 個 emoji。
  - 動態組裝：發送 API 前，在記憶體中以 `BasePrompt.build(addonPrompt, lengthModifier)` 動態組裝完整 System Prompt。
- 語氣自訂與顯示開關（基礎鎖定機制）（B1–B3）：
  - `Tone` 資料模型新增 `addonPrompt` 與 `enabled: Boolean = true`；升級 `POLISH_PROMPT_VERSION = 6`，平順遷移舊設定為新版 4 預設。
  - 設定頁「AI 潤飾語氣」清單每個語氣右側增加開關（Switch），控制鍵盤快速選單顯示。
  - 「基礎整理」（id: `basic`）開關鎖定開啟且不可停用（`isEnabled = false`，點擊提示「核心基礎不可停用」）。
  - 語氣編輯與新增聚焦於 Addon 風格指令，背後自動受 Base 安全保護。
  - 鍵盤頂列語氣選單僅顯示「關」＋已啟用（`enabled == true`）語氣。
- 長度偏好調節（Length Modifier）與邏輯隔離（C1–C2）：
  - 設定頁新增「潤飾篇幅偏好」（DataStore: `polish-length-mode`）三段分段按鈕：
    - `concise`（精簡）：附加 `- 篇幅極簡俐落，一針見血，精準保留核心意思，不說多餘廢話。`
    - `standard`（標準，預設）：不附加額外篇幅指令。
    - `elaborate`（展開）：附加 `- 可適度委婉展開、豐富細節與修飾，提供充裕的緩衝與完整表達。`
  - 邏輯隔離：篇幅偏好僅套用於專業、情商、幽默（及自訂）語氣，「基礎整理（`basic`）」永遠忽略長度偏好，維持 100% 原汁原味純淨聽寫。
- versionCode 27→28；簽章維持本機 debug keystore。

## 2026-11-02 fork6 第十八輪：頂部導航列標準化與雙軌備援 Key / Model 機制（版本 0.4-fork6，versionCode 27）
- 頂部導航列原生架構標準化（A1–A2，SPEC_r8 v1.6）：
  - 頂部導航列（Top Navigation Bar）動態切換：在子面板模式（`Tab.Emoji` 表情面板、`Tab.Clip` 紀錄面板、`UiState.Inserted` 結果卡）下，頂列 `top_row` 動態切換為子介面導航列：
    - 左上角：常駐 `[← 返回]` 按鈕（48×48dp 觸控，圖示 24dp，contentDescription="返回語音輸入"），點擊立即返回語音輸入主畫面。
    - 中間區：Emoji 模式顯示 Emoji 分類 Tabs；剪貼簿模式顯示標題與清除鍵；結果卡模式顯示狀態資訊。
    - 右上角：常駐 `[⌫ 退格鍵]`（BackspaceButton），支援單字素刪除與長按連續退格。
    - 在子面板模式下隱藏頂列語音分頁、剪貼簿分頁與 AI 語氣鍵；返回語音主畫面待機時，頂列恢復原狀。
  - 底列佈局全面回歸恆穩與對稱：
    - 移除底列按鍵動態變形邏輯（底列不再變為「← 返回」或「⌫ 退格」）。
    - 底列在所有模式下永遠固定為左右完全對稱的 5 顆按鍵：`[切換 52dp]` `[😊 52dp]` `[空白 162dp (weight 1)]` `[。 52dp]` `[Enter 52dp]`，使用者在任何狀態下皆維持穩定肌肉記憶。
- 雙軌備援 Key 與 Model 機制（B1–B2）：
  - 設定頁新增「備用 API Key」欄位（`fallback_api_key`），使用 DataStore 儲存，密碼遮蔽顯示，不印 log、不寫明文。
  - 主請求遭遇 HTTP 429 速率限制時啟動雙軌備援重試（嚴格守住 8 秒時限）：
    - 若有填寫備用 Key：改用「備用 Key」+ 主模型重試（不同帳號額度立即滿血重置），成功時狀態列顯示「已改用備用金鑰」。
    - 若未填寫備用 Key：自動切換「備用模型」（預設 `openai/gpt-oss-20b`）+ 原 Key 重試（同帳號不同模型配額），成功時狀態列顯示「已改用備用模型」。
    - 兩者皆失敗則優雅退回直接插入原文。
- versionCode 26→27；簽章維持本機 debug keystore。

## 2026-11-01 fork6 第十七輪：Emoji 面板空間釋放與順手度升級（版本 0.4-fork6，versionCode 26）
- Emoji 面板極致順手度與空間釋放（A1–A3，選項 B）：
  - 頂列動態隱藏（釋放 48dp 空間）：切換至 Emoji 模式（`Tab.Emoji`）時，頂列 `top_row` 動態設為 `GONE`，中間區域（`middle_area` / `emoji_panel`）自動向上擴展 48dp（高度由 156dp 擴增至 204dp，垂直視野增加超過 30%，可完整呈現 5 大行 Emoji）。點擊底列「← 返回」（`btn_emoji`）切回語音主畫面時，頂列 `top_row` 立即恢復為 `VISIBLE`。
  - 7 欄舒適排版：維持 `app:emojiGridColumns="7"` 配合 204dp 擴展高度，每顆 Emoji 大圖示、呼吸感充足、間距適中不誤觸。
  - 底列退格鍵動態切換：在 Emoji 模式下，因頂列隱藏，底列右側的 `btn_period`（句點鍵）動態切換為「⌫ 退格鍵」（呈現 `kb_ic_backspace`，點擊調用 `onButtonBackspace()` 一次刪除一個完整字素，支援長按連續退格）；切回語音（`Tab.Voice`）或剪貼簿（`Tab.Clip`）模式時，該鍵自動恢復為「。」句點鍵。底列在 Emoji 模式下的佈局為：`[切換 52]` `[← 返回 52]` `[空白 162]` `[⌫ 52]` `[Enter 52]`。
- versionCode 25→26；簽章維持本機 debug keystore。

## 2026-11-01 fork6 第十六輪：正式改名 FlowChat、Prompt v5 升級（版本 0.4-fork6，versionCode 25）
- 正式改名 FlowChat 與 Package ID 遷移（A1–A2）：
  - 將 Android `applicationId` 與 `namespace` 徹底遷移為 `com.kairosvector.flowchat`。
  - 重構原始碼目錄至 `android/app/src/main/java/com/kairosvector/flowchat/` 與對應 test / androidTest 目錄，全面更新所有程式碼的 package 與 import 宣告。
  - 更新 `AndroidManifest.xml`（IME 服務宣告與名稱）及 `res/values/strings.xml` 中 `app_name` 為 `FlowChat`。
- 全新 Prompt v5 升級（B1–B3）：
  - 共用基底 Prompt 精煉：移除冗長示範例句，直接下達規則，顯著降低 prompt token 消耗（Prompt 總長度自適應減少 21%～34%）。
  - 最前置硬性語言防線：明訂「中文全文必須使用『繁體中文（台灣常用字）』，絕對禁止輸出簡體中文或韓文；若逐字稿是簡體字必須全部轉為繁體。非中文的專有名詞、數字、英文術語保持原樣」。
  - 條列識別換行：講者條列事物時（如第一/第二、首先/然後/最後），各項目獨立自動換行。
  - 結巴清理與中文標點後不留空格：刪除贅字與結巴重複，自我修正時保留最後說法。
  - 語氣特化：專業語氣適用工作商務、拿掉口語語助詞（啦、喔、欸）且不加 emoji；聊天語氣保留口語助詞（啦、喔、欸、哈哈）、自然斷句且可在適合處加最多 1 個貼切 emoji。
  - 版本與平順遷移：`POLISH_PROMPT_VERSION` 升級為 5；`ToneMigration.upgradeTones` 支援將未自訂之舊版內建語氣自動升級為 v5，使用者自訂之語氣與修改過的 prompt 完全保留。
- versionCode 24→25；簽章維持本機 debug keystore。

## 2026-11-01 fork6 第十五輪：剪貼簿 MVP、頂列上次 chip 與淡字、底列對稱句點鍵與 7 欄 Emoji（版本仍是 0.4-fork6，versionCode 24）
- 剪貼簿 MVP 改版（A1–A3，SPEC_r8 §13）：
  - 筆數收斂：歷史紀錄上限調整為最近 5 筆（`ClipHistory.MAX_RECORDS = 5`），超過時最舊者自動汰除。
  - 卡片高度自適應與多行預覽：移除單行限制（`maxLines = 1`），改為最多顯示 3 行（`maxLines = 3`，換行與空格正常排版，超過 3 行末尾以省略號截斷）。卡片高度改為自適應（`wrap_content`，垂直 padding 8dp），在 `clip_scroll`（ScrollView）內可平順垂直滑動。
  - 點擊貼上與返回：點擊卡片任何區域立即將內容貼入目前輸入框（`onInsertText`）並給予觸覺回饋（`KEYBOARD_TAP`）。點擊底列「← 返回」或頂列 🎤 分頁平順返回大麥克風語音主畫面。敏感內容（密碼／卡號）維持遮蔽機制與 👁 暫時查看 5 秒之安全規則。
- 頂列待機狀態（B1–B2，SPEC_r8 §22.4）：
  - 「🕘 上次」chip：換了輸入框（`EditorInfo.packageName` + `fieldId` 與上一筆不同）且在 30 分鐘內，狀態欄顯示上一筆辨識文字（前 40 字，透明底＋1dp `kb_outline` 外框，🕘 圖示與文字 `kb_on_surface_variant`），點一下直接貼上並顯示「已插入」1.5 秒；長按提供「不要顯示這筆」選項。密碼欄與 `IME_FLAG_NO_PERSONALIZED_LEARNING` 欄位不顯示。
  - 淡字提示：無貼上 chip 與上次 chip 時，狀態欄顯示淡字「說完會自動插入」（13sp, `kb_on_surface_variant`, alpha 0.7, TalkBack 忽略不重複唸）。
- 視覺與按鍵優化（C1–C3，SPEC_r8 §22）：
  - 頂列空位修復：頂列舊表情位置（`tab_emoji`）徹底改為 `GONE`，讓 📋 分頁圖示直接緊鄰 🎤，消除 48dp 橘色空位。
  - 底列對稱與新增句點鍵（做法 A）：切換鍵（`btn_left_action`）縮小為 52×52dp；在空白鍵與 Enter 之間新增獨立「。」句點鍵（`btn_period`，52×52dp，點擊送出全形句點 `commitText("。", 1)`，觸覺 `KEYBOARD_TAP`）；Enter 鍵寬度調整為 52dp，中間空白鍵維持 weight 1（約 164dp），底列達成完美左右對稱（切換 52 | 😊 52 | 空白 164 | 。 52 | Enter 52）。
  - Emoji 面板排版舒緩：`emojiGridColumns` 由 9 改為 7（如同 Gboard 7 欄設計），圖示加大、拉開間距，解決按鍵太擠不易點擊的問題。
- versionCode 23→24；簽章維持本機 debug keystore。

## 2026-11-01 fork6 第十四輪：剪貼簿診斷、Groq 429 減量、emoji 面板與統一返回鍵（版本仍是 0.4-fork6，versionCode 23）
- 剪貼簿診斷（A1–A3）：
  - 📋 分頁在剪貼簿標題列顯示目前診斷狀態：「（有讀到）」、「（讀到空的）」或「（被系統拒絕）」，解決 POCO / HyperOS 等系統在後台限制剪貼簿時的問題。診斷狀態純字串呈現，不記錄任何內容，不印 log。
  - 改善讀取時機：在 `onWindowShown` 後觸發更新，並延遲 150ms 重新嘗試讀取一次；`ClipboardWatcher` 區分 `SecurityException` 與其他例外，避免靜默吞掉。
  - 剪貼簿分頁即使沒有項目也不會直接自動 fallback 到歷史紀錄，使用者可清楚看見當前讀取診斷。
- Groq 429 減量與備用潤飾模型（B1–B4）：
  - `PolishClient` 對 Qwen 系列模型送出 `reasoning_effort="none"` 關閉推理 token 產生，大幅降低 token 消耗並保留 `<think>` 標籤剝除保護。
  - 記錄每次 API 回應之 `usage`（prompt_tokens、completion_tokens、total_tokens）數字至 Logcat 與回報。
  - 設定頁新增「備用潤飾模型」（預設 `openai/gpt-oss-20b`，同一把 API key），當主模型遭遇 HTTP 429 時自動切換重試一次（守住 8 秒總時限）；成功時狀態列顯示「已改用備用模型」，皆失敗則直接插入原文。
  - 遭遇 429 且回應包含 `Retry-After` 標頭時，狀態列精確顯示「N 秒後可再試」。
- emoji 面板與字素退格（C1–C4，SPEC_r8 §22）：
  - 底列新增常駐 😊 鍵（412dp 基準：切換 72dp｜😊 52dp｜空白 182dp weight 1｜Enter 72dp，間距 6dp）。
  - 中間卡片區整合官方 `androidx.emoji2.emojipicker.EmojiPickerView`，包含類別列、最近使用、膚色 popup 與 TalkBack 支援。
  - 刪除鍵改用 `android.icu.text.BreakIterator`（JVM 具備完整 fallback 演算與單元測試），一次刪除一個完整字素（包括 👨‍👩‍👧、❤️、🇹🇼 等複合 emoji 不留殘字）。
  - 頂列 56–104 維持 INVISIBLE 不動。
- 統一「← 返回」按鈕（D1–D3，SPEC_r8 §22.10）：
  - 只要中間卡片區被整頁替換（emoji 面板、📋 剪貼簿／紀錄、結果卡 INSERTED／REPOLISHING、指令檢視），底列 😊 格（86,220,52,52）一律切換為「← 返回」（`kb_primary_container` 底色、`kb_ic_arrow_back` 與 11sp「返回」），按了統一回到語音主畫面。
  - 取代 emoji 面板原本的 🎤 按鍵；結果卡第 4 格「✕ 收起」移除留空（由「← 返回」統一收起卡片）。
  - TalkBack 角色與標籤：唸「返回語音輸入，按鈕」，按了播報「已回到語音輸入」並將無障礙焦點移至大麥克風。
- versionCode 22→23；簽章維持本機 debug keystore。

## 2026-10-31 fork6 第十三輪：講完自動插入、語氣選單捲動、設計修正（版本仍是 0.4-fork6，versionCode 22）
- 講完自動插入（SPEC_r8 §21）：徹底移除 RESULT_PENDING 與 EnterAction。轉寫與潤飾完成後立即用 `commitText` 插入輸入框，只插一次；AI 開啟時等待潤飾（最多 8 秒逾時，逾時插原文並標記失敗）；AI 關閉或短句（少於 4 字）直接插入原文且不顯示卡片（回 IDLE）。
- 新版四格結果卡（INSERTED）：
  1. 復原（21,171,78,34）：outline 樣式，比對游標前文字符合則刪除、收起卡片回 IDLE、狀態顯示「已復原，可在紀錄找回」；不符則顯示「游標處的文字已改變，未復原」。
  2. 重新潤飾（105,171,102,34）：outline 樣式，當前選取語氣與卡片不同時顯示「改成 %1$s」；按了使用當前語氣重新潤飾。等待期間 shimmer 動畫、按鍵與語氣鍵停用（38%）、狀態顯示「AI 潤飾中…」；成功且游標符合則 batch 替換並換 tag，游標不符則不替換、卡片顯示新文字供複製。
  3. 複製（213,171,36,34）：複製潤飾結果（失敗時複製原文）。
  4. ✕ 收起（255,171,36,34）：關閉卡片回 IDLE，文字保留。
- 語氣選單與設定頁（SPEC_r8 §20）：
  - 語氣選單採用方案 A：頂部「關」固定不捲動，分隔線，清單 4 個以上高度 154dp 可捲動並有底部漸層遮罩；自動捲動至目前選中的項目。
  - 設定頁「AI 潤飾語氣」移至第一層（不再收合在進階選項內），從鍵盤點「指令」可直接跳轉編輯該語氣，返回時精確定位。
  - 語氣預覽抓取「語氣：」後面的關鍵描述，並加「…」前綴。
  - 敏感剪貼簿膠囊 TalkBack 補上分類名稱（「貼上%1$s，已隱藏」）。
- 設計審查與剪貼簿修正（B/C 項目）：
  - 修正剪貼簿過期未自記憶體清空問題（超過 2 分鐘或鍵盤隱藏時清空）；剪貼簿協程生命週期綁定鍵盤 lifecycle；設定頁新增「清除」按鈕與二次確認對話框。
  - 修正行高（20sp/19sp 與 includeFontPadding=false），選單列幾何對齊，拖曳 handle 48x48 觸控區與無障礙上移/下移動作。
- versionCode 21→22；簽章沒變（debug keystore）。

## 2026-10-31 fork6 第十二輪：剪貼簿、潤飾失敗直接插入（R2；版本仍是 0.4-fork6，versionCode 21）
- 潤飾失敗：第一次潤飾失敗時，原文直接插進輸入框（不再出現待插入的結果卡）；狀態欄顯示「潤飾失敗：…」短句（長按看完整原因），卡片上有「重試」，重試成功就把剛插入的原文換成潤飾結果。紀錄只留一筆原文。潤飾成功、短句、AI 關閉的流程和卡片上「重新潤飾」失敗的處理都沒變。
- 內建語氣（專業、聊天）的說明文字固定用字串資源（「工作訊息」「口語＋emoji」），不再吃已存的資料；自訂語氣照自己的說明。`tones-json` 格式沒變、不需遷移。
- 剪貼簿（SPEC_r8 §2.7、§13）：鍵盤顯示時才讀剪貼簿（開啟時讀一次、之後監聽變化，鍵盤關閉就移除）。狀態欄在空閒時出現「貼上」膠囊（最多 2 分鐘，貼過或按「不要顯示這筆 ✕」就不再出現）；📋 分頁分「剪貼簿」「紀錄」兩段，剪貼簿段第一列是目前的系統剪貼簿，再來是最近的複製內容，點一下就貼上，「清除」按兩次（3 秒內）。
- 敏感內容：系統標記為敏感、卡號（Luhn）、疑似密碼或金鑰（sk-、gsk_、ghp_、AKIA、xox 開頭）、身分證字號會遮成「••••」，膠囊與列表都標 🔒，點 👁 顯示 5 秒；貼上時貼的是完整內容。驗證碼（4–8 位數字）不遮，但只放記憶體。遮住的內容和驗證碼都不寫入檔案，2 分鐘後或鍵盤關閉就消失。
- 設定頁新增「剪貼簿」區：「記錄剪貼簿」開關（預設開，關掉會立刻清空）和「清除剪貼簿紀錄」（顯示目前筆數、需確認）。只存一般文字，最多 20 筆、24 小時。
- versionCode 20→21；簽章沒變。

## 2026-10-31 fork6 第十一輪：D 版面、語氣（專業／聊天）——R1 完成（11a 版面與狀態機，11b 語氣；版本仍是 0.4-fork6，versionCode 20）
- 依 SPEC_r8（v1.1）改成 D 版面：頂列是 🎤／😊（保留位置、不顯示）／📋 分頁、狀態欄、語氣鍵、退格；中列是 語言｜麥克風｜設定；「上次」鍵拿掉，紀錄改到 📋 分頁。
- 狀態機：結果卡在「插入」之前只是待插入，輸入框沒有任何文字；插入後可「復原」回到待插入；待插入時語氣鍵與 😊／📋 分頁停用（38%）；Enter＝插入＋送出（欄位有 send／go／search／done／next 就執行該動作，否則換行）；捨棄 ✕ 和復原是同一顆鍵。AI 關閉或短句（少於 4 字）不出現結果卡，直接插入。
- 紀錄最多 20 筆（舊的單筆檔案仍可讀）；📋 分頁列出紀錄，點一下插入，長按出現「刪除」。
- 429 時提示列只寫「請稍後再試」；錯誤提早清掉時提示列和狀態欄同時清掉。字級上限統一 1.15x。
- 語氣（11b）：語氣鍵點一下開語氣選單（關／專業／聊天／自訂，每個語氣旁有「指令」鍵可看完整指令，系統返回鍵先關選單），語氣鍵上顯示該語氣的簡稱；結果卡的 tag 是該卡的語氣，重新潤飾沿用卡片的語氣；送出的潤飾請求用當下語氣的完整指令。
- 設定頁「AI 潤飾語氣」取代原本的單一潤飾指令欄位：語氣清單（拖曳排序、最多 8 個、新增）和編輯語氣畫面（名稱、鍵上簡稱、完整指令、重設為預設、刪除自訂語氣、缺少防注入說明時提醒、沒存就離開時確認）。鍵盤收起再叫出來時會重新讀取語氣清單。
- 資料：新增 `tones-json`、`polish-tone`（`polish-enabled` 保留並同步）。第一次啟動時把舊的單一 `llm-prompt` 搬進「專業」（沒改過就用新的預設，改過就保留你的內容），「聊天」用新的預設，`polish-enabled=false` 變成「關」；舊的 `llm-prompt` 只讀不刪。內建兩個語氣的指令是原本的潤飾指令，在「特別注意」前面加一段語氣說明（`POLISH_PROMPT_VERSION` 3→4）。
- 動畫（SPEC §7）和剩下的觸覺回饋（SPEC §8）；系統關閉動畫時直接切換。
- 修正：IME 版面裡 `app:tint` 不會生效，淺色模式的空白鍵圖示、Enter 圖示和幾個新圖示因此看不見，改成 `android:tint`。

## 2026-10-31 fork6 第十輪：錯誤短句再縮短、換新圖示（版本仍是 0.4-fork6，versionCode 19）
- 狀態列錯誤原因縮短到 9 個全形字寬以內：「轉寫失敗：金鑰無效／次數超量／服務異常／連線逾時／沒有網路／錯誤 418」，潤飾失敗用同一組原因。
- 完整原因（例如「轉寫失敗：次數超量，請稍後再試（HTTP 429）」）放在狀態列的 contentDescription（TalkBack）和長按 tooltip，錯誤消失就清掉；HTTP 429 時提示列在錯誤顯示期間改顯示「請稍後再試」（有 ↻ 重試鍵時是「請稍後再按 ↻ 重試」）。伺服器回傳內容、例外訊息、key 仍然不會出現在畫面或 log。
- 潤飾失敗仍是灰白字、優先於「已插入」、顯示 4 秒。
- App 啟動圖示換成 B_final（adaptive icon，含 monochrome 層供 Android 13+ 主題圖示；API 24／25 用 PNG），移除舊的 ic_launcher*.webp。沒有改版面與簽章。

## 2026-10-31 fork6 第九輪：錯誤訊息改成短句（版本仍是 0.4-fork6，versionCode 18）
- 鍵盤狀態列的轉寫錯誤不再顯示伺服器回傳的原始 JSON，改成「轉寫失敗：API Key 無效／次數超量，請稍後再試／伺服器錯誤／連線逾時／沒有網路／發生錯誤（代碼 N）／發生錯誤」；潤飾失敗同樣改成「潤飾失敗：…」，結果卡與「重新潤飾」兩處都適用。
- 新增 `ErrorMessageMapper`（純 Kotlin，有單元測試）；回應內容讀到就丟，logcat 只寫階段與 HTTP 碼或例外類別名稱，不再寫回應內容。
- 沒有改版面、設定頁、測試連線文案與簽章；移除不再使用的 `kb_toast_repolish_failed`。

## 2026-10-31 fork6 第八輪：ROUND 7 補驗證與小修（版本仍是 0.4-fork6，versionCode 17）
- 頂列四顆鍵（上次、AI 潤飾、設定、退格）的背景沒有畫出來：`ripple` 底下直接放 `shape` 不會繪製，改成包在 `item` 裡（`kb_bg_top_key`、`kb_bg_top_ai`），AI 開啟時的 tertiaryContainer 底與關閉時的外框才會出現。
- `kb_listening` 尾端多一個空白，狀態列「● 聆聽中 0:03」不再有雙空白。
- 沒有新增功能；點「上次」鍵沒有狀態提示，因為 SPEC_layout §3.4 沒有要求。ROUND 7 補拍截圖、補量測、補 ROUND 6 驗證證據，詳見 REPORT。

## 2026-10-31 fork6 第七輪：鍵盤主畫面新版面（版本仍是 0.4-fork6，versionCode 16）

依據 .agent/design/layout_r7/SPEC_layout.md 與 handoff ROUND 7 TASK 重構鍵盤主畫面版面，維持固定 280dp 面板高度。簽章設定維持本機 debug keystore，versionName 維持 0.4-fork6。

### 1. 頂列全新五欄佈局（移除舊預覽長 chip 與 AI pill）
- 頂列四顆同尺寸圖示鍵：
  - 「上次」（`btn_last`）：最左側（中心 x=32dp, y=30dp），圖示為貼上/剪貼簿，點擊直接貼上上一筆轉寫紀錄，無紀錄時 disabled 並半透明淡化（alpha=0.38）。
  - 「AI 潤飾開關」（`btn_polish_toggle`）：第二欄（中心 x=80dp, y=30dp），改為獨立正方形圖示鍵（48x48dp 觸控，40x40dp 可視，圓角 12dp），以 Material StateList 驅動：啟用時為 tertiaryContainer 紫色實心背景與填滿星芒圖示，關閉時為 outline 圖示；無障礙狀態描述為「已開啟」/「已關閉」；點擊切換時於狀態區顯示短暫提示「AI 潤飾已開啟」/「AI 潤飾已關閉」（1.5s）。
  - 「狀態文字區」（`status_text`）：中央（0dp, layout_weight=1, 寬度 204dp, 中心 x=206dp），單行文字水平垂直居中，多餘字元以省略號截斷。全面接管錄音計時、處理狀態、短暫提示與錯誤提示。
  - 「設定」（`btn_settings`）：第四欄（中心 x=332dp, y=30dp），齒輪圖示，錄音與處理中自動禁用。
  - 「退格」（`btn_backspace`）：最右側（中心 x=380dp, y=30dp），移至頂列最右端，移除「長按」副標籤純顯示刪除圖示，保留按住連刪邏輯（禁用或 detach 時自動安全取消連刪）。
- 四顆按鍵統一視覺規範：48x48dp 觸控範圍、40x40dp 可視背景、12dp 圓角、`@drawable/kb_bg_top_key`。

### 2. 中間排左右對稱佈局
- 中間排高度 144dp，中央為 96dp 實心主要麥克風鍵（中心 x=206dp, y=122dp）。
- 兩側槽位（`left_slot` 與 `right_slot`）改為左右對稱佈局：
  - 語言鍵（`btn_language`）：中心 x=44dp, y=122dp，與麥克風中心共線（水平 y=122dp），下方 4dp 帶 11sp 語言標籤（自動 / 繁體中文 / 英文）。
  - 歷史紀錄鍵（`btn_history`）：中心 x=368dp, y=122dp，與麥克風中心共線，下方 4dp 帶 11sp 標籤。
  - 對齊精確度在實機/模擬器量測誤差 ≤ 0.4dp（完全落在 SPEC 容許誤差 ±1dp 內）。

### 3. 底排三鍵對稱佈局
- 佈局結構：切換鍵盤（72dp, 中心 44dp）｜空白鍵（0dp weight 1, 寬度 240dp, 中心永遠鎖定 206dp）｜Enter（72dp, 中心 368dp）。
- 空白鍵寬度由 weight 1 自動填滿，確保無論左右按鍵狀態如何，空白鍵永遠置中（中心 x=206dp）。

### 4. 狀態文字優先權解析器（StatusResolver）
- 新增純邏輯優先權解析類別 `StatusResolver`（含完整單元測試）：
  - 優先權順序：`Error > Recording Timer > Processing Step > Transient Prompt > Default (Hint)`。
  - 錄音計時支援 `fontFeatureSettings = "tnum"` 等寬數字與粗體，錄音中與錯誤狀態呈現 `@color/kb_recording`（珊瑚紅）。
  - 原本彈出的 Toast 大部分收斂至狀態列（「AI 潤飾已開啟/關閉」、「已貼上上次結果」、「無上次轉寫文字」、「請先輸入 API Key」、「轉寫失敗：...」等）；跨視窗之系統 Toast（如複製至剪貼簿成功）予以保留。

### 5. 字級上限防破版與無障礙
- 依據 SPEC 規範：頂列狀態文字、中間排語言/歷史標籤、底排按鍵標籤字級縮放上限皆限制於 1.15x；結果卡內文上限限制於 1.3x，在大字級（如 1.45x）下依然保持佈局完整不破版。
- 各元件補齊清晰之無障礙說明（`contentDescription` 與 `stateDescription`）。

### 6. ROUND 6 補驗證
- **vc14/15 升級測試**：驗證從 vc14/15 升級安裝至 vc16 後，DataStore（`files/datastore/settings.preferences_pb`）內設定無損保留。
- **D1 備份排除驗證**：透過 `bmgr backupnow` 搭配備份規則檢驗，確認 DataStore 敏感金鑰確實排除於備份之外。
- **連線偵測測試**：確認 `ConnectionTest` 在 `/models` 返回 404 時正確回退至靜音測試音訊，且正確處理 NVIDIA NIM 的音訊格式需求。

## 2026-10-31 fork6 第六輪：設定頁改版（版本仍是 0.4-fork6，versionCode 15）

依據設計稿與 SPEC_settings.md 全面改版設定頁（`MainActivity` / `res/layout/activity_main.xml`）。鍵盤（IME）本身 UI 與行為維持不變，簽章設定維持本機 debug keystore。

### 即時儲存（移除 Apply 按鈕）
- 原版的 Apply 按鈕已完全移除。
- 開關（MaterialSwitch）、下拉選單（ExposedDropdownMenu）、切換按鈕組（MaterialButtonToggleGroup）改動即時寫入 DataStore。
- 文字輸入欄位在失去焦點、按下鍵盤完成（Done）、或頁面進入 `onPause` 時進行驗證並自動存檔，儲存成功跳出短暫 Snackbar「已儲存」。
- 驗證失敗時欄位顯示錯誤提示且不阻擋離開，舊的合法值予以保留。

### D1：API Key 不跟隨系統備份與換機轉移
- 設定檔 DataStore 排除在 Android 備份與換機傳輸外，保護敏感 API Key：
  - API 31+：`res/xml/data_extraction_rules.xml` 中的 `<cloud-backup>` 與 `<device-transfer>` 皆加入 `<exclude domain="file" path="datastore/settings.preferences_pb"/>`。
  - API 30 以下：`res/xml/backup_rules.xml` 的 `<full-backup-content>` 同步加入該 exclude 規則。
  - `allowBackup` 維持 `true`，其他一般資料維持正常備份。

### 移除通知權限（POST_NOTIFICATIONS）
- 狀態卡與 AndroidManifest 移除了對 `POST_NOTIFICATIONS` 的檢查與要求。
- 理由：經全面清查，全專案沒有任何傳送 Notification 或使用 NotificationManager 的程式碼，過往要求此權限造成使用者困惑且非必要。

### 版面結構與視覺語言
- 採用 Material 3 結構：`CoordinatorLayout > AppBarLayout(liftOnScroll=true, MaterialToolbar) + NestedScrollView`，捲動時 Toolbar 底色由 background 轉為 card。
- 卡片式分區由上而下：狀態卡（IME 啟用、當前 IME、麥克風權限檢查）→ 語音辨識 → AI 潤飾（tertiary 配色）→ 輸入與行為 → 關於。
- API Key 欄位預設使用 `LastFourTransformation` 遮罩（僅顯示最後 4 碼，如 `••••••••••••3f9a`），點擊眼睛圖示切換顯示，離開頁面（`onPause`）自動恢復遮罩。
- 新增語音辨識與 AI 潤飾的「測試連線」Tonal 按鈕，支援模型列表與端點連線偵測，能解析 401、404、429、500 等狀態並遮蔽敏感金鑰。
- 顯示中文但儲存英文原值：服務後端、繁簡轉換選項對應英文原字串並移至 `res/values/donottranslate.xml`，確保與現有 Transcriber 及 Service 完全相容。
- 補齊 lint 設定以忽略 `keyboard_view.xml` 既有 `UseAppTint` 檢查，所有 45 個單元測試全數通過。

## 2026-10-31 fork6 第五輪修正（版本仍是 0.4-fork6，versionCode 14）

處理第四輪回報裡 Kevy 做的決定。簽章設定沒有動，沒有動設定頁。

### 潤飾字數門檻改成「不計標點與空白，滿 4 字就潤飾」
- 舊：標點與空白都算字，`trimmedCore.length > POLISH_MIN_LENGTH(10)` 才潤飾（所以「約後天不然是明天才對」剛好 10 字被略過）。
- 新：`PolishClient.kt` 的 `countPolishChars()` 算「有效字數」：排除所有空白（含全形空白、NBSP、控制／格式字元）與標點（Unicode 標點、ASCII 標點、全形／半形標點）；字母、數字、中日韓文字、emoji 都算，且以「看得到的一個字」計（用 `BreakIterator` 的字元分界，surrogate pair 的 emoji 算 1 個）。`POLISH_MIN_COUNTED_CHARS = 4`（含 4），`shouldPolish()` 是 `>=`；舊的 `POLISH_MIN_LENGTH` 已移除。
- 略過時 log：`polish skipped: N counted chars (punctuation/whitespace excluded), minimum is 4`，不印文字、不印 key。
- 單元測試：`PolishCharCountTest`（10 個）：「好的。」2、「約明天」3、「約後天吧」4、「約後天，不然是明天才對」10、「， 。 ！ ?」0、「OK 好」3，加上數字、ASCII／全形標點、emoji。
- 「文字太短，未潤飾 · 仍要潤飾」那一列保留：有效字數 < 4 時出現，按「仍要潤飾」會強制潤飾（處理中→結果）；≥ 4 時不會出現。

### 重試成功後自動換成潤飾版
- 條件：潤飾成功，且這次結果的原文已經在輸入框裡，且潤飾版與原文不同。
- 安全檢查與復原同一套（`WhisperInputService.onReplaceInserted`）：`getTextBeforeCursor(len, 0)` 必須等於當初插入的文字（含空白鍵／Enter／結尾空白帶進去的尾巴），而且沒有選取範圍；相符才在 `beginBatchEdit()/endBatchEdit()` 裡先刪掉原文、再 commit 潤飾文字（尾巴保留）。
- 不相符（游標被移動、文字被改、換了輸入框）：不取代、不刪任何東西；卡片顯示潤飾版，「插入」變回可按，上方 chip 回到「點下方按鈕插入文字」。重試失敗仍是第四輪行為（失敗列＋原文已插入），不動輸入框；「無需修改」不取代。
- 取代後：記錄的已插入文字更新成潤飾版，「插入」維持「✓ 已插入」disabled，chip「已插入」。
- 復原：取代後按「復原」會把輸入框裡的潤飾文字**還原成原文**（先比對潤飾文字，不相符就不動並提示「游標處的文字已改變，未復原」），toast「已還原為原文」。還原後卡片仍顯示潤飾版，「插入」是 primary 實心可按，chip「已插入」（輸入框裡是原文）；再按「插入」會把原文**換成**潤飾版（不會多貼一份）；再按「復原」會回到原文。沒有取代過時，復原跟以前一樣（刪掉剛插入的文字）。
- 取代前後游標更新可能連報兩次，所以取代／還原後 0.5 秒內的游標更新只重新記錄位置，不會被當成使用者移動游標。

### 清理
- CHANGES.md 最早一節（ROUND 1）的 versionCode 標記改回 10（`d998cbd` 當時的 build.gradle）。
- 移除沒有任何引用的 `kb_hold_hint`（「長按」）字串；專案只有 `values/` 一份字串，沒有其他語系。
- `.claude/` 維持現狀：不加進 .gitignore、不刪、不 commit。

## 2026-10-31 fork6 第四輪修正（版本仍是 0.4-fork6，versionCode 13）

Kevy 實機測試（vc12）加上 UI review 的修正，簽章設定沒有動，沒有動設定頁。

### P0
1. **底部白條**：`WhisperInputService.applyNavigationBarStyle()` 把輸入法視窗的 `navigationBarColor`（與 `navigationBarDividerColor`）設成面板底色 token `kb_background`，並用 `WindowInsetsControllerCompat.isAppearanceLightNavigationBars = !isDark` 配合淺／深圖示；在 `onCreateInputView`、`onStartInputView`、`onConfigurationChanged` 都會重套，所以主題切換會跟著更新。API 35 以上（強制 edge-to-edge）由第三輪的根 View insets padding 補上：現在取 `navigationBars`（忽略可見性）與 `mandatorySystemGestures` 的 bottom 較大者，由根 View 的 `kb_background` 填滿。
2. **潤飾只出原文**：
   - 根因與證據見 REPORT。程式現在把每次潤飾的結果分成四種（`PolishNote`：關閉／文字太短／失敗／成功），結果卡一定會說明，不會再安靜地只給原文。
   - `PolishClient.polishDetailed()` 回傳失敗原因並寫 log（tag `PolishClient`／`WhisperTranscriber`：HTTP 碼、錯誤 type/code、耗時、字數、是否與輸入相同；不印 key、不印文字）。
   - 潤飾失敗：結果卡顯示「AI 潤飾失敗 · 重試」（13sp、錯誤色，「重試」是文字按鈕，48dp 高），重試只重跑潤飾（處理中狀態），原文已插入、「插入」可用。文字太短（≤ `POLISH_MIN_LENGTH`）被略過時顯示「文字太短，未潤飾 · 仍要潤飾」，可強制潤飾。潤飾成功但與原文相同：照常顯示潤飾區並加註「無需修改」。
   - Prompt 補上「A，不然是 B 才對」「應該是 B 才對」這類口語自我更正，加範例「約後天，不然是明天才對」→「約明天」；`POLISH_PROMPT_VERSION` 升為 3，沒改過的舊預設（fork5、第一～三輪）會一次性遷移到新預設。
   - 順手：推理型模型回傳開頭的 `<think>…</think>` 會被剝掉。
3. **高度不跳動**：所有狀態面板主體固定 280dp（外層根 View 只多加導覽列 inset），結果卡用剩餘高度並在內部捲動；insets 改用「忽略可見性」的穩定值，導覽列顯示／隱藏不會改變面板高度。

### 結果卡（Kevy 的決定）
- 上面是「✦ AI 潤飾」標籤＋潤飾文字（粗體），下面是「原文」標籤＋原文：onSurfaceVariant 灰字、不加刪除線、預設 2 行（`maxLines=2` ＋ ellipsize），點一下展開／收合。潤飾關閉或失敗時只顯示一段文字（完整、onSurface 色、沒有「原文」標籤）。只有文字區捲動，動作列固定在卡片底部。
- 結果卡左右 padding 16dp，文字可換行。

### P1
- 「插入」：未插入時 primary 實心；插入後變「✓ 已插入」tonal（primaryContainer）且 `isEnabled = false`。復原照舊可用。
- 上方 chip 的文字「已插入，可復原或重新潤飾」改成「已插入」。
- 退格鍵拿掉「長按」角標，只剩圖示；長按連續刪除（0.4s 開始、1.5s 後逐詞）不變。
- 字級：結果卡按鈕列、chip、「AI 潤飾失敗 · 重試」那列在 1.45 倍字級下都沒有溢出或被裁（第三輪的字級上限維持）。

### 驗證
- 模擬器（API 36）：淺／深各一張，面板底色一路延伸到螢幕底，底部那條與面板同色（深 `#12141A`、淺 `#EEF0F8`，連續切換 4 次主題都跟著變）；第三輪版本（vc12）在同一台模擬器上底部那條是純黑 `#000000`。
- 用本機的假伺服器（暫時，已移除）測了潤飾成功／回應與輸入相同／HTTP 500／文字太短／重試／`<think>` 剝除，以及 1.45 倍字級。各狀態輸入法視窗高度一致（861px = 280dp 面板＋系統的 48dp 導覽列區）。
- 沒有驗證到：真的 Groq 回應、實機（Kevy 的手機）上的底部條與高度跳動、`isAppearanceLightNavigationBars` 在舊 API 的外觀。

## 2026-10-31 fork6 第三輪修正（版本仍是 0.4-fork6，versionCode 12）

設計審查帶出來的視覺修正，加上 Kevy 的四個決定與第二輪 code review 的建議。簽章設定沒有動。

### Kevy 的決定
- D1 字級：`WhisperKeyboard.capFontScale()` 在建立畫面時走訪所有 TextView，系統字級超過上限就把 px 字級縮回上限：標籤、提示、角標、按鈕文字最多 1.15 倍，結果卡內文最多 1.3 倍（可捲動），「長按」角標固定不放大。面板仍是 280dp。
- D2 錄音中不做即時字幕：紅底 chip 只有紅點、「聆聽中…」和計時。
- D3 處理中左下鍵維持「取消」，樣式與錄音中相同（keyAlt 底、錄音紅 ✕）。
- D4 停止鍵：`kb_on_recording`（淺 #FFFFFF／深 #690005）早在第一輪就加進兩份 kb_colors.xml，停止方塊用它；按鍵本身仍是 recording 色。

### 必修
- 脈動環：scale 1.0→1.25、alpha 0.35→0、1.2s；靜止 +9／+18dp、線寬 3／2dp、35%／15%。動畫啟停用 `isShown`，離開錄音狀態一定停。外圈放大後最大半徑 75dp，`group_main` 打開 `clipChildren`，所以環只會畫在 mic_row（136dp）裡，不會蓋到頂列或提示列；被切到的部分已經淡到 7% 以下。
- 觸控範圍：結果卡四顆按鈕與預覽 chip 的「插入」鈕都是 48dp；視覺大小用 inset 背景維持（按鈕 34dp、插入鈕 28dp 圓）。預覽 chip 與 AI 潤飾 pill 的列也改成 48dp 觸控區（視覺仍 36dp）。
- 結果卡只有文字區捲動，動作列固定在卡片底部（`ScrollView`，第二輪已做）。
- 停止鍵：不再用 scale 縮。主鍵的真實 layout 大小在 96dp 與 84dp 之間用 120ms 動畫切換（置中在 132dp 的 mic_frame，周圍不會跳動），停止方塊是 28dp、圓角 6dp 的 drawable，脈動環以 84dp 的半徑固定計算，不隨動畫變。
- 波形：維持第一輪規格（每 50ms、平滑衰減、8–52dp、每側 12 根、寬 4、間距 3）。
- 字級 1.45 不爆版：見 D1。結果卡按鈕列在放不下時自動變成純圖示（`fitResultActions()` 先量完整寬度，超過卡片可用寬度就隱藏重新潤飾／複製／復原的文字、各補到最小 48dp 寬，contentDescription 保留）；預覽 chip 用 weight + ellipsize，AI 潤飾 pill 不會擠壓它；「長按」角標固定大小，不會撞到退格圖示。

### 視覺細節
- 結果卡底色新增 token `kb_card`（淺 #FFFFFF／深 #1C1F27）；1dp outline、圓角 16dp。
- AI 潤飾 pill 開／關兩態（填色＋自繪 26×16 開關／外框＋灰色開關）沿用第一輪的 drawable，對照 04_idle_dark.png。
- 結果卡：（第三輪；第四輪起順序與刪除線已作廢，見第四輪）潤飾文字沿用 bold（沒有改成 medium：Android 的 CJK 字型不一定有 500 字重，bold 才能保證看得出差異）；標籤 62dp、11sp 粗體，潤飾標籤前加 12dp ✦。
- 待機／結果／錄音中的主鍵有 3dp 陰影，處理中沒有（由程式設定 elevation）；處理中 spinner 外擴 6dp、線寬 4dp。
- 計時：13sp 粗體、錄音紅、`fontFeatureSettings="tnum"`。
- 圖示尺寸：主麥 44（96dp 鍵、padding 26）、處理中 ✦ 40、側鍵與底列 22（Enter 鍵原本被擠成 16，已改 22）、空白 20、AI pill 18、插入與卡片按鈕 16、潤飾標籤 12。
- 底部手勢列：根 View 用 `OnApplyWindowInsetsListener` 把導覽列／手勢列的 bottom inset 變成面板下方的 padding，所以 8dp 下邊距量在系統列之上（輸入法視窗本來就在系統列上方時 inset 為 0，什麼都不會多加）。
- 深色處理中步驟 chip：進行中 primaryContainer #2A4199，其他 #22252D＋次要文字色（第一輪的 token 本來就是這組值）。

### 第二輪 review 的建議修
- 語言欄位驗證：新增 `LanguageSettings.normalize()`。送出 `language` 欄位前、顯示與記成自訂碼前，一律轉小寫，遇到 `-`／`_` 取前一段（`zh-TW`→`zh`），結果必須符合 `^[a-z]{2,3}$` 且不是 `multi`，否則當成 auto。採用「取前一段」而不是「不符就 auto」，因為使用者手打 `zh-TW` 時，Groq 會直接回 400，轉成 `zh` 才符合意圖。NVIDIA NIM 後端的 `language` 欄位維持原樣。
- 結果卡捲動歸零：`showResult`、`onHistoryClick` 和重新潤飾完成時都把 `result_scroll` 捲回頂部。
- 自訂語言碼可清除：設定頁按 Apply 後呼叫 `LanguageSettings.syncCustomFromSetting()`，Language Code 是 auto／zh／en 或無效值就移除 `custom_language_code`，是其他合法代碼才記下。
- 結果卡按鈕的 ripple 範圍：背景是 34dp 的 inset drawable，水波只在視覺按鈕範圍內。
- 1.25 倍脈動外圈：見上，被 `clipChildren` 限制在 mic_row 內。
- 順手：重試 chip 的垂直 padding 3dp→1dp，大字級時不再貼到底列；四個結果卡按鈕加 contentDescription。

### 驗證
- release／debug 建置通過。模擬器（淺色以外只看深色）確認：錄音中畫面（聆聽中…、計時、keyAlt ✕、28dp 停止方塊）、字級 1.45 的待機與結果卡、密度 520dpi（約 320dp 寬）加字級 1.45 時按鈕列自動變純圖示、預覽 chip 被 ellipsize 而不是被 pill 擠掉。
- 沒有驗證到：處理中畫面（需要真的 API key）、淺色模式這輪的改動、導覽列 inset 在真的有 inset 的裝置上的效果、語言欄位實際送給 Groq、自訂語言碼清除流程、TalkBack。

## 2026-10-31 fork6 第二輪修正（版本仍是 0.4-fork6，versionCode 11）

針對第一輪 code review 的修正，簽章設定沒有動。

### 必修
- 復原不會再刪錯字：`onUndoInsert` 先用 `getTextBeforeCursor(len, 0)` 比對，內容不等於剛插入的文字（或有選取範圍）就不刪，改顯示「游標處的文字已改變，未復原」並停用復原鍵。結果狀態下按空白、Enter、退格（含整詞刪除）、預覽 chip 的「插入」都會清掉記錄；`WhisperInputService.onUpdateSelection` 偵測到游標被移到別處（或出現選取）也會清掉，並重新啟用「插入」。插入本身造成的第一次游標更新只用來記住游標位置，不會誤清。

### 建議修
- 結果卡來源：`WhisperTranscriber.startAsync` 的 callback 直接帶 `text / raw / polished`，`showResult(raw, polished, inserted)` 不再重讀 history 檔，history 寫入失敗也不會顯示上一筆。
- 結果卡長文字：原文與潤飾拿掉 `maxLines` 與 `ellipsize`，放進 `ScrollView`（卡片剩餘高度），四個動作鈕固定在下方。
- 語言鍵：OpenAI 相容後端在語言不是 auto（也不是空白）時加 `addFormDataPart("language", code)`，auto 時請求維持原樣。循環清單為 auto / zh / en /（設定頁的自訂碼），自訂碼記在 SharedPreferences（`custom_language_code`），不會被蓋成 auto。
- 標籤剝除：`stripOriginalTags` 只剝回傳文字頭尾的 `<原文>`／`</原文>`（含頭尾空白），中間的標籤與空白不動。
- 重設按鈕時序：設定載入完成（`setupSettingItemsDone`）前「重設為預設」是停用的，載入完成才啟用。
- 按住說話被系統 `ACTION_CANCEL` 打斷：若這次觸控是開始錄音的那一次，視同取消錄音、回待機。

### 小修
- 脈動環放大改為規格的 1.0→1.25。
- 結果卡四個動作鈕觸控區 48dp，視覺維持 34dp（`kb_bg_action_*_touch` 用 inset 把背景縮到 34dp）。
- 脈動環與 spinner 的動畫啟停改用 `isShown`（含祖先與視窗不可見的情況）。
- 處理中左下鍵維持「取消 ✕」：轉寫或重新潤飾時網路可能卡很久，使用者需要明確的中止；取消會停掉請求，重新潤飾取消時回到結果卡。切換鍵盤本身也會停掉請求（`onWindowHidden`），所以沒有取消鍵反而讓使用者不知道會被中止。

### 驗證
- release／debug 都建置通過。模擬器上確認：長文字結果卡可捲動、動作鈕排列正常；插入後復原有效；插入後移動游標，復原鍵立刻變灰且提示變回「點下方按鈕插入文字」；錄音畫面正常。
- 沒有驗證到：游標不動但文字被改掉時的「未復原」提示（邏輯是同一段比對，沒有實際製造）、Groq 實際收到 `language` 欄位（沒有 API key）、`ACTION_CANCEL` 路徑、自訂語言碼循環。

## 2026-10-30 fork6 改動（版本 0.4-fork6，versionCode 10）

### 做了兩件事：鍵盤 UI redesign、潤飾 prompt 更新
設計稿來源：`whisper-input-redesign.zip`（DESIGN_NOTES.md 的 dp 與色票為準，Compose 提示改用 XML View 實作）。沒有動轉寫／潤飾管線、短句門檻（仍是 `POLISH_MIN_LENGTH = 10`）、Groq 預設值、fork5 的生命週期修正。

### 1. 鍵盤 UI redesign
- 整個面板由一個狀態列舉驅動（`Idle / Recording / Processing / Result`），畫面上哪些元件顯示、顯示什麼，全部集中在 `WhisperKeyboard.render()` 一處決定，沒有散在各處的 visibility 判斷。
- 版面（`res/layout/keyboard_view.xml`）：面板高 280dp、padding 左右 8／上 6／下 8；頂列 48dp（預覽 chip｜AI 潤飾 pill 開關｜設定）；底列 52dp 在每個狀態位置固定（左鍵｜空白｜退格｜Enter）。Android 輸入法框架會忽略根 View 的高度，所以 280dp 是掛在內層 LinearLayout 上。
- 淺色／深色色票照 DESIGN_NOTES（seed #3B5BDB）：`values/kb_colors.xml`、`values-night/kb_colors.xml`。圖示全部改成 Material Symbols Rounded 風格的 vector drawable（`kb_ic_*`），背景與按鍵形狀為 `kb_bg_*`。
- 待機：96dp 實心 primary 圓形麥克風，下方提示「點一下開始 · 按住說話」；兩側 48×48 的「語言」「紀錄」鍵取代原本的複製鍵。
- 錄音中：主鍵變 84dp 紅色停止鍵（28dp 圓角方塊）、兩圈脈動環（+9／+18dp，1.2s）、左右各 12 根波形（每 50ms 更新）、頂列紅底顯示紅點、「聆聽中…」與計時 `0:07`（第三輪起；沒有即時字幕）；提示「放開送出 · 點擊停止 · 上滑取消」；左下鍵變「取消 ✕」。自訂 View 在 `keyboard/KeyboardViews.kt`（`WaveformView`、`PulseRingView`、`SpinnerRingView`）。
- 處理中：主鍵改 primaryContainer 底＋✦，外圈 indeterminate spinner（外擴 6dp、線寬 4dp）；下方步驟 chip 顯示「✓ 錄音　轉寫中…／✓ 轉寫　AI 潤飾中…」，依實際階段更新；潤飾關閉時不列出潤飾步驟。
- 結果卡：AI 潤飾（粗體）在上、原文（灰、預設 2 行、點一下展開，不加刪除線）在下（第四輪起），四個動作：插入、重新潤飾、複製、復原；結果狀態時底列左鍵變麥克風。
- 手勢：點一下＝開始／停止；按住（≥400ms）＝說話、放開送出；錄音中上滑超過 48dp＝取消（放開才取消，提示會變成「放開即取消」）。
- 退格：按住 400ms 後每 50ms 連刪，按住滿 1.5s 後改為整詞刪除（`BreakIterator`，中文也會斷詞）。
- 手動／自動錄音、上次結果、空白鍵／Enter 在錄音中帶結尾空白／換行送出、重試上次錄音、切換鍵長按叫出系統輸入法選擇器、鍵盤上的潤飾開關（同一個 `POLISH_ENABLED`）都保留。

### 「語言」「紀錄」鍵實際接到什麼
- 語言：循環切換設定頁的「Language Code」（`LANGUAGE_CODE`）：auto → zh → en →（設定頁填過的自訂碼，例如 ja）→ auto，標籤顯示「自動／中文／English／代碼」，並跳出提示。第二輪起 OpenAI 相容後端在語言不是 auto 時會送 `language` 表單欄位，見下方「第二輪修正」。
- 紀錄：顯示上次結果的結果卡（原文／潤飾對照），可再插入、複製、重新潤飾；沒有紀錄時提示「尚無紀錄」。

### 結果卡動作的行為
- 轉寫完成後文字照舊在潤飾完才一次插入，並進入結果卡；這時「插入」呈灰色（已插入），「復原」可用。
- 復原：只在游標前的文字與剛插入的文字完全相同時才刪（第二輪加的防呆，見下方）；換 App、鍵盤隱藏後再顯示也會清掉這個記錄。
- 重新潤飾：對原文再呼叫一次潤飾（不管開關與短句門檻，因為是使用者明確要求），成功後更新上次紀錄與結果卡，不會自動插入；失敗提示「潤飾失敗，保留原文」。若前一次的結果還在輸入框裡，請先按「復原」再按「插入」。
- 預覽 chip 右側的小「插入」鈕：直接插入上次結果；點預覽文字＝複製上次結果（維持原行為）。

### 2. 潤飾 prompt 更新
- `DEFAULT_POLISH_PROMPT` 換成新版（與交付文字逐字比對一致），user message 改送 `<原文>` + 文字 + `</原文>`。
- `unwrap()` 會剝掉模型回傳開頭與結尾殘留的 `<原文>`／`</原文>`（第二輪起只剝頭尾，見下方），並保留原本的 markdown 圍欄與外層雙引號清理。
- 舊版 prompt 遷移（`PolishPromptMigration.kt`）：prompt 版本號存在 SharedPreferences（`polish_prompt_version`，目前 2）。已存的 prompt 若是空白、或與 fork5 預設「完全相同」就改成新版預設，只做一次；使用者改過的內容不動。服務啟動與設定頁開啟時都會檢查。
- 設定頁潤飾 prompt 欄位上方新增「重設為預設」按鈕：先跳確認，確認後覆蓋欄位並立即存成新版預設。設定頁的預設值改成直接用 `DEFAULT_POLISH_PROMPT`（原本重複寫在 `strings.xml` 的字串已移除，只剩一份來源）。

### 與設計稿不同、或這版做不到的地方
- 預覽 chip 沒有「即時字幕」：目前沒有串流辨識，錄音中只顯示紅點、「聆聽中…」與計時（Kevy 決定 D2，第三輪）。
- 波形用的是 `MediaRecorder.maxAmplitude`（峰值，每 150ms 取一次，其間每 50ms 衰減平滑），不是真正的 RMS。
- 處理中狀態左下鍵是「取消 ✕」（設計稿畫的是切換鍵盤），因為轉寫中要能取消，這是原本就有的功能（第二輪檢視後維持，理由見下方）。
- 處理中的預覽 chip 沒有進度條，改顯示目前階段文字／原文。
- 重試上次錄音的按鈕改成提示列旁的「↻ 重試」小 chip。
- 舊的 `mic_*.png`、`btn_*.png` 圖檔已不再使用，但沒有刪除。

### 驗證（模擬器 Pixel 類 1080×2400，沒有在實機測）
- 建置通過；待機、錄音中（計時、波形、脈動環）、結果卡（含刪除線與動作鈕）、淺色與深色模式都有在模擬器上看過截圖；插入與復原實際對輸入框操作過一次。
- 沒有驗證到：處理中畫面（需要真的 API key 連網）、按住說話／上滑取消手勢（只用單點測過）、重新潤飾、prompt 遷移（只比對過舊版常數與 fork5 內容一致）。請 kevy 實機測這幾項。

### 簽章與安裝方式（重要）
- fork1～fork5 用的 debug keystore（憑證 SHA-256 `45920e60…62bcf4`）已經遺失，沒辦法再簽出同一把簽章。fork6 改用本機 Gradle 內建的 debug keystore（`~/.android/debug.keystore`，alias `androiddebugkey`）簽，release 建置的 `signingConfig` 指向它（`app/build.gradle.kts`）；憑證 SHA-256 為 `81a29dbbc74cc0a59ed17947bfedc52bde166ebb78fea44d1d9442c1bf29b644`。
- 因為簽章不同，**不能覆蓋安裝 fork5**：請先解除安裝 fork5，再安裝 fork6，App 內的設定會被清掉，要重新填 Groq API key（其他欄位預設已是 Groq，不用重填）。從 fork6 起，之後的版本只要沿用同一把本機 debug keystore 就能直接覆蓋安裝。
- 上次結果（轉寫紀錄）存在 App 私有儲存，解除安裝後也會一起消失。

### 程式位置
- 面板狀態與全部畫面邏輯：`keyboard/WhisperKeyboard.kt`（`render()`、`setupMicGesture()`、結果卡動作）；自訂 View：`keyboard/KeyboardViews.kt`；退格：`keyboard/BackspaceButton.kt`。
- 服務端的插入／復原／整詞刪除／重新潤飾接線：`WhisperInputService.kt`；重新潤飾：`WhisperTranscriber.polishAsync`。
- prompt：`PolishClient.kt`（`DEFAULT_POLISH_PROMPT`、`LEGACY_POLISH_PROMPT_V1`、`POLISH_PROMPT_VERSION`、`unwrap`）、`PolishPromptMigration.kt`、`MainActivity.kt`＋`res/layout/activity_main.xml`（重設按鈕）。

## 2026-10-30 fork5 改動（版本 0.4-fork5，versionCode 9）

### 要解決的問題（kevy 實機回報，精確重現步驟）
- 在 Google Gboard 長按空白鍵，切換到 Whisper；接著整個畫面 focus 還在輸入框，但是 Whisper 的鍵盤沒有出現。
- 最常發生在 Muse Android App 的聊天輸入框；輸入框本身有 focus、其他東西都正常，就是鍵盤不見，頁面裡切不出去再點回來也沒用，只有重新整理頁面或用系統層切換／重啟輸入法服務才有機會恢復。
- 驗收要求不只「切換時第一次就出現」：如果切換後一開始還是沒出現，使用者再點一次輸入框（輸入框本來就已經有 focus），鍵盤就一定要出現。這個第二點是可靠的恢復手段，本版要同時顧到。

### 程式碼審查的結論：先說沒有找到什麼（誠實說明）
- **程式碼審查未找到 Gboard 長按切換特有的確定原因。** 切換輸入法是系統驅動的：不管是用 Gboard 長按空白鍵、用導覽列小鍵盤圖示、用 Whisper 自己的切換鍵，系統最後都是同一組回呼交給 Whisper（綁定服務 → onStartInput → 建輸入畫面 → onStartInputView → 顯示視窗 → onWindowShown），Whisper 程式碼裡沒有任何「只有 Gboard 長按才走」的分支，所以不存在一個只屬於長按切換的缺口可以單點修掉。
- 這不代表問題不存在，而是說：問題最可能出在切換那一刻本來就會跑到的幾條路徑上——服務在切換時被叫到的回呼裡崩潰、錄音器在切換時狀態不對而拋例外、或是系統根本沒有決定要顯示這個輸入畫面。本版就是針對這幾條路徑做防禦性修復。
- **本版沒有在真機重現過這個 bug，也沒有辦法在沒有 Android 裝置的情況下證實哪一處就是 kevy 那一台的元兇。** 下面每一處改動都是「讓切換時可能讓鍵盤消失的路徑不再能讓鍵盤消失」，不是「已經證實修好了 kevy 那個特定案例」。請 kevy 照下面「真機測試」那段測，第一次切換和第二點都要測，結果才是驗收。

### 調查到的切換路徑缺口（程式碼上實際存在的）
1. 服務生命週期回呼裡到處是 `recorderManager!!`：舊程式只在 `onCreateInputView()` 裡建立 RecorderManager，但 `onWindowShown()`、`onWindowHidden()`、`onDestroy()`、`onStartRecording()`、`onStartTranscription()` 全都用 `!!` 強制解包。如果切換時系統叫回呼的順序跟預期不同（例如視窗回呼在畫面建立之前就先到，或是服務被綁定後還沒建畫面就先被銷毀），任何一個 `!!` 都會在主執行緒拋出例外、服務進程死掉，鍵盤就靜默消失——跟回報的症狀一模一樣，而且不會跳任何錯誤框。
2. 切換進來第一次就會自動開始錄音，而錄音啟動本來就會拋例外：舊 `onWindowShown()` 第一次被叫到時（預設自動開始錄音是開的）會直接叫錄音；舊 `RecorderManager.start()` 是先把 `prepare()` 失敗記下來、然後不管怎樣都叫 `start()`，而 `start()` 在麥克風還被前一個輸入法／其他 App 佔著時會拋例外。這個例外以前沒有被接住，會直接在主執行緒殺掉服務——也就是說，切換成功、視窗正要出現、自動錄音一失敗，鍵盤就沒了。
3. 停止錄音也會拋例外：舊 `RecorderManager.stop()` 直接叫 `MediaRecorder.stop()`，但錄音器在還沒開始、已經停止、或是完全沒錄到資料時叫 `stop()` 本身就會拋 `IllegalStateException`／`RuntimeException`。而 `stop()` 正是 `onWindowShown()`／`onWindowHidden()`／`onDestroy()`（全是切換時會跑到的回呼）裡第一件做的事。
4. 服務完全沒有覆寫「要不要顯示輸入畫面」的決策：舊程式沒有 `onStartInputView()`，也沒有 `onEvaluateInputViewShown()`，切換後畫面要不要出現完全交給預設行為。輸入框本來就有 focus、只是換輸入法時，系統不一定會像「點輸入框叫鍵盤」那樣完整重走顯示流程，這裡沒有任何一處明確告訴系統「這個畫面要顯示」。
5. 切換時建畫面還會在主執行緒同步載入轉換表：舊 `onCreateInputView()` 裡兩次 `ChineseUtils.preLoad()` 都是同步做在主執行緒，第一次切換進來時這段載入會擋住畫面建立的時間。

### 本版做的防禦性修復（只做這些，沒有改其他功能）
- RecorderManager 改到服務建立時就建立：`WhisperInputService.onCreate()` 裡就建立 RecorderManager 並接好音量回呼，`onCreateInputView()` 只在萬一還沒建立時才補建。服務所有生命週期回呼裡的 `recorderManager!!` 全部改成安全呼叫（`?.`），並且 `onStartRecording()` 在錄音器不存在時只把鍵盤回到閒置、不會崩潰。從此「回呼順序跟預期不同」這一類原因不可能再讓服務死掉。
- 錄音啟動改成回傳成功／失敗，不再拋例外：`RecorderManager.start()` 現在回傳 Boolean，`prepare()` 或 `start()` 失敗時會釋放錄音器、記一筆 log、回傳 false；`onStartRecording()` 收到 false 就把鍵盤回到閒置，讓使用者可以再點一次麥克風。切換後自動錄音失敗時，結果是「鍵盤還在、只是沒開始錄」，不再是「鍵盤整個不見」。
- 錄音停止改成永遠不拋例外：`RecorderManager.stop()` 現在把 `stop()`／`release()` 各自包在 try/catch 裡，不管錄音器是什麼狀態，最後一定釋放並忘掉它。切換時的 `onWindowShown()`／`onWindowHidden()`／`onDestroy()` 因此不可能再被停止錄音拖垮。
- 每次顯示輸入畫面都重新同步：新增 `onStartInputView()`，裡面先叫父類別實作、再叫 `whisperKeyboard.reset()`（重新讀回上次結果與潤飾開關、回到閒置）。這個回呼在切換後、以及之後每一次畫面重新顯示時都會跑，而且 `reset()` 本身是等冪的（重複叫沒有副作用），所以「已經有畫面」「已經顯示過」都不會讓第二次顯示被跳過；它也不會停止進行中的錄音或轉寫（停止錄音／轉寫仍留在原本的視窗回呼裡）。
- 明確告訴系統要顯示畫面：新增 `onEvaluateInputViewShown()`，只要有編輯器資訊、且編輯器不是明確要求不要軟鍵盤（inputType 為 TYPE_NULL），就回傳 true；還沒有編輯器資訊時則交給父類別預設行為，不亂猜。使用者主動用返回鍵收起鍵盤是走隱藏視窗的路，不是走這個決策，所以這個改動不會讓鍵盤在使用者不想看的時候硬跳出來。
- 轉換表預載改到服務建立時先在背景暖機：`onCreate()` 裡用背景執行緒先跑兩次 `preLoad()`，`onCreateInputView()` 裡的同步 `preLoad()` 刻意保留，作為轉換正確性的保證——暖機之後它通常只是命中快取，不再是第一次載入的完整等待；就算暖機還沒跑完，行為也跟舊版完全一樣，沒有把預載拿掉的風險。

### 第二點（再點一次輸入框）的恢復手段：fork5 能保證到哪裡、不能保證到哪裡
- fork5 能保證的（輸入法這邊）：只要系統因為第二次點輸入框而再次進入輸入法——也就是再次綁定服務、再次叫 `onStartInput`／`onStartInputView`／`onWindowShown` 其中任何一條——這邊一定會把畫面建出來、不會崩潰、`onEvaluateInputViewShown()` 會回答要顯示、`onStartInputView()` 會重新同步鍵盤狀態。服務如果在第一次切換時已經死掉，第二次點輸入框觸發系統重新綁定時，新的服務實例會從 `onCreate()` 就把錄音器建好、再建畫面，不會重蹈第一次的覆轍。
- fork5 不能保證的（App 這邊，誠實寫明）：輸入法沒有辦法自己強迫跳出來，它只能等系統叫它。如果 Muse App 在輸入框已經有 focus 的情況下、使用者再點一次時完全不向系統要求鍵盤（不叫顯示軟鍵盤、不重新要求輸入），系統就不會再進入輸入法，fork5 也就沒有機會顯示。也就是說，第二點要成立，前提是 App 那一次點按有向系統要求鍵盤；如果 App 那邊根本沒要求，問題就不在輸入法這邊，要另外從 App 端看。這一點在真機測試時要分開判斷：第二次點了有沒有用，先看下面測試步驟裡的對照。
- 沒有改的東西：自動開始錄音的預設值不動（仍是開的）、麥克風置中、上排對齊、兩行顯示、潤飾開關、潤飾管線、短句門檻（仍是預設 10 字）、Groq 預設值全部不動；沒有倉頡、沒有串流／分段辨識。

### 真機測試（請 kevy 兩步都測，缺一不可）
1. 第一次切換：打開 Muse 聊天輸入框，先用 Gboard，長按空白鍵切到 Whisper，看鍵盤有沒有出現；如果出現，講一段話確認錄音／轉寫／潤飾都還正常（這版不應該改到這些）。
2. 第二點恢復：如果第一步切換後鍵盤還是沒出現，不要先重新整理頁面，先再點一次輸入框（輸入框本來就有 focus），看鍵盤有沒有出現；如果出現，這一步就是有效的恢復手段。
3. 對照組（幫助判斷是哪一邊的問題）：如果第二點點了也沒用，改用導覽列小鍵盤圖示切一次 Whisper、或是切回 Gboard 再切回來，看有沒有用；如果系統層切換有用、但頁面裡再點沒用，那比較可能就是 App 那一次點按沒有向系統要求鍵盤（見上一節的限制），要再從 App 端想辦法。

### 如果還是發生，請這樣幫忙抓資訊（不用現在就做，之後發生時再記下來就好）
- 當時是怎麼切的：Gboard 長按空白鍵、還是導覽列小鍵盤圖示、還是 Whisper 自己的切換鍵。
- 切換後再點一次輸入框有沒有用、切回 Gboard 再切回來有沒有用。
- 鍵盤消失那一次，Whisper 是不是正要自動開始錄音（第一次切進來會自動錄音，麥克風圖示有沒有先亮一下）。
- 如果之後願意提供 logcat（到時候再另外教怎麼抓，本版不要求任何額外步驟），搜尋 `whisper-input` 開頭的 log 會最有幫助，特別是錄音啟動失敗的那一行。

### 程式位置
- 服務生命週期與顯示決策：`WhisperInputService.kt`（`onCreate`、`onCreateInputView`、`onStartInputView`、`onEvaluateInputViewShown`、`onWindowShown`、`onWindowHidden`、`onDestroy`、`onStartRecording`、`onStartTranscription`、`onCancelRecording`）。
- 錄音器不再拋例外：`recorder/RecorderManager.kt`（`start` 回傳 Boolean、`stop` 永遠不拋例外）。
- 沒有改的檔案（對照用）：`keyboard/WhisperKeyboard.kt`、`WhisperTranscriber.kt`、`PolishClient.kt`、兩行顯示與潤飾開關的版面與邏輯。

### 安裝方式
- fork5 的安裝方式要看簽名比對結果（見交付訊息）：簽名跟 fork4 相同才能直接覆蓋安裝、設定保留；簽名不同就必須先解除安裝 fork4、設定要重填一次。不要憑感覺覆蓋安裝。

## 2026-10-30 fork4 改動（版本 0.4-fork4，versionCode 8）

## 2026-10-30 fork4 改動（版本 0.4-fork4，versionCode 8）

### 原文＋潤飾後同時顯示（只做這件事）
- 位置與樣式：鍵盤上排不再只有一條會輪流換內容的標題，改成同一個上排容器裡的兩行（版面在 `res/layout/keyboard_view.xml`，新容器 `result_texts`，在原本切換鍵與潤飾開關之間、垂直置中）。
  - 上面一行沿用原本的 `label_status`：顯示偵測出來的原文，前面加「原文：」，比較淡（alpha 0.65）、字比較小（13sp）。
  - 下面一行是新的 `label_polished`：顯示潤飾完、實際插進去的那段，前面加「潤飾後：」，正常大小（15sp）、粗體。
  - 兩行各自最多三行、太長省略（maxLines=3 + ellipsize），不會因為長句無限拉長面板；前綴只是顯示用的標籤，複製時不會把「原文：」／「潤飾後：」一起複製進去。
- 分段流程（插入方式不變，只在最後插入一次，不先插原文再替換）：
  - 剛轉寫完：只顯示原文那行，潤飾後那行還沒有（不會顯示空的潤飾後行）。
  - 正在潤飾時：原文那行留著，潤飾後那行顯示「潤飾後：正在潤飾中…」，不會把原文蓋掉；等待圖示與取消鍵跟轉寫中狀態相同。
  - 潤飾完：原文那行留著，潤飾後那行改成潤飾後結果，文字欄位也在此時才插入一次（潤飾後）。
  - 關掉潤飾、太短跳過（仍是預設 10 字）、潤飾失敗／超時／模型不存在：只顯示原文那行，不顯示空的潤飾後行，插入原文，跟 fork3 行為一致。
  - 正在錄音或正在轉寫新的一段、還沒出新原文時：上排先顯示「錄音中」／「轉寫中」狀態，潤飾後行隱藏，不會殘留上一段的原文／潤飾後結果來混淆新一段；取消回到閒置時，照舊顯示上一筆已插入的結果。
  - 潤飾完成那段沒有新增階段回呼：轉寫器回呼仍是原文 → 正在潤飾中兩段，最終兩行是轉寫完成後從上一筆紀錄讀回來的（原文＋潤飾後），這也是鍵盤 view 重建時的同一條路。
- 複製行為：
  - 左邊複製鍵：複製實際插進去的那段（潤飾成功時是潤飾後，跳過／失敗／關掉時是原文），跟 fork3 一致。
  - 點原文那行：複製原文完整內容（不是被截斷的顯示文字）。
  - 點潤飾後那行：複製潤飾後完整內容；正在潤飾中時點潤飾後那行不會複製「正在潤飾中…」這句狀態文字（此時還沒有潤飾後內容，點了沒反應）。
  - 錄音中／單純轉寫中（還沒出原文）時點任一行都不會複製上一段的舊文字。
- 鍵盤 view 重建：從上一筆紀錄讀回並同時顯示兩行（有 polishedText 就顯示原文＋潤飾後，沒有就只顯示原文），不要只顯示其中一段。
- 排版不動既定設計：切換鍵、潤飾開關、設定齒輪、上排對齊、麥克風置中都不動；上排因多一行會變高、麥克風約束在上排下方所以會跟著往下移一點，這是預期的，沒有硬改麥克風位置或上排高度。

### 沒有做的事（明確不在本次範圍）
- 沒有改潤飾管線、分段插入方式、短句跳過門檻（仍是預設 10 字）、Groq 預設值、潤飾開關。
- 沒有修 Gboard → Whisper 切換時鍵盤消失的問題（那是另一個待查 bug，不在本版範圍）。
- 沒有倉頡鍵盤、沒有串流／邊講邊出字。

### 使用方式
- fork4 的安裝方式要看簽名比對結果（見交付訊息）：本次簽名跟 fork3 相同，可以直接覆蓋安裝、設定保留；不要憑感覺先解除安裝。
- 講完話後看上排：先出原文那行 → 潤飾後那行變「正在潤飾中…」→ 潤飾後那行變潤飾後結果並插入，原文那行一直留著給你對照；點兩行可以分別複製原文與潤飾後。

### 程式位置
- 兩行顯示與複製：`keyboard/WhisperKeyboard.kt`（`label_polished`、`rawResultText`、`polishedResultText`、`polishingInFlight`、`renderResultLines`、`copyRawResult`、`copyPolishedResult`）。
- 上排版面與前綴字串：`res/layout/keyboard_view.xml`（`result_texts`、`label_polished`）、`res/values/strings.xml`（`result_raw_prefix`／`result_polished_prefix`）。
- 最終兩行來源（本版未改，只確認）：`TranscriptionHistory.kt`（上一筆 rawText＋polishedText）、`WhisperInputService.kt` 的 `transcriptionCallback`（插入後呼叫 setLastResult，再 reset 從紀錄讀回兩行）。

## 2026-10-30 fork3 改動（版本 0.4-fork3，versionCode 7）

### 鍵盤上的潤飾開關（只做這一顆按鈕）
- 位置：鍵盤上排、設定齒輪左邊（切換鍵 — 上排標題 — 潤飾開關 — 設定齒輪），新 id `btn_polish_toggle`，版面在 `res/layout/keyboard_view.xml` 的 `top_row` 內。
- 圖示：專案現有 drawable 裡沒有星星／魔法棒／潤飾圖（只有返回、取消、重試、退格、設定、麥克風、複製等圖），也沒有下載任何外部素材；本版新增一個簡單的自繪向量圖 `res/drawable/ic_polish.xml`（一大一小兩顆四角星星，星星圖案），跟 `ic_copy` 一樣用 `?attr/colorControlNormal` 著色，會跟著主題走。
- 跟設定頁同一個開關：這顆按鈕直接讀寫設定頁潤飾開關同一個 DataStore key（`POLISH_ENABLED`，見 `MainActivity.kt`），不是另外開一個新開關。鍵盤上點一下就切換並持久存下來，下次打開鍵盤還是上次狀態；設定頁那個開關讀的是同一個 key，所以兩邊不會打架（設定頁改完回鍵盤時，鍵盤在 `reset()`／視窗顯示時會重新讀一次，不用重建 view 也會同步）。預設值跟設定頁一致（預設開）。
- 開關狀態怎麼看：開的時候圖示全亮（alpha 1.0），關的時候明顯變淡（alpha 0.35，跟面板上「沒有上次結果時複製鍵淡化」是同一種做法）；鍵盤 view 建立時會先讀 DataStore 把狀態畫對，不會先顯示錯的狀態。無障礙說明文字也會跟著變（開：潤飾已開啟，點一下關閉；關：潤飾已關閉，點一下開啟）。
- 只影響下一段錄音：切換不會中途切掉或取消正在錄音／正在潤飾的那段。已實際確認現有程式本來就是這樣：`WhisperTranscriber.kt` 在轉寫開始時把 `POLISH_ENABLED` 連同其他設定一次讀成快照，之後的潤飾判斷只用那份快照，中途不會重新讀取開關狀態，所以本版不需要改潤飾管線來達成這一點。
- 排版不動既定設計：上排維持 48dp 同一垂直中心線，切換鍵與設定齒輪位置不動，麥克風維持置中不動；只是多一顆 48dp 按鈕，標題寬度因此變窄 48dp，這是預期的。上排高度與麥克風位置都沒有改。

### 沒有做的事（明確不在本次範圍）
- 沒有改潤飾管線、分段顯示（STT 原文 → 正在潤飾中 → 潤飾後結果、一次插入）、短句跳過門檻（仍是預設 10 字）、Groq 預設值。
- 沒有修 Gboard → Whisper 切換時鍵盤消失的問題（那是另一個待查 bug，不在本版範圍）。

### 使用方式
- fork3 的安裝方式要看簽名比對結果（見交付訊息）：簽名跟 fork2 相同才能直接覆蓋安裝、設定保留；簽名不同就必須先解除安裝 fork2、設定要重填一次。不要憑感覺覆蓋安裝。
- 講話前點一下上排的星星開關就能決定這段要不要潤飾，不用進設定頁；開著就照 fork2 流程走（夠長才潤飾、太短直接出原文、失敗退回原文），關掉就永遠只插原文。

### 程式位置
- 鍵盤開關按鈕與狀態：`keyboard/WhisperKeyboard.kt`（`btn_polish_toggle`、`polishEnabled`、`refreshPolishToggle`、`onButtonPolishToggleClick`、`updatePolishToggleButton`）。
- 上排版面與圖示：`res/layout/keyboard_view.xml`（`btn_polish_toggle`）、`res/drawable/ic_polish.xml`、`res/values/strings.xml`（`polish_toggle_hint`／`polish_toggle_on`／`polish_toggle_off`）。
- 潤飾啟用快照（本版未改，只確認）：`WhisperTranscriber.kt`（`startAsync` 開始時一次讀取 `POLISH_ENABLED`）。

## 2026-10-30 fork2 改動（版本 0.4-fork2，versionCode 6）

### 潤飾管線：轉寫 → 判斷 → 潤飾 → 一次插入
- 流程：轉寫成功、後處理轉繁體後先得到原文（rawText），再決定要不要潤飾，最後只插入一次。潤飾成功插潤飾後文字，跳過或失敗插原文。
- **一次插入的安全理由**：不要先插原文、之後再去替換成潤飾後文字，因為使用者在等潤飾時可能已經動了游標或改了字，事後替換會蓋掉他的編輯。等潤飾有結果才插入，就沒有這個問題。
- 潤飾預設用 Groq chat completions：端點 `https://api.groq.com/openai/v1/chat/completions`，模型 `qwen/qwen3.8-27b`，temperature 0.2（保真、不要發散）。Groq 免費模型輪換時，使用者在設定頁自己改模型字串即可，不用重編。
- 潤飾 prompt 預設（設定頁可編輯）：「你是文字編輯，只輸出整理後的成品，不要加任何解釋、前言或引號。規則：刪除贅字（嗯、呃、那個、就是說），修正文法、補上標點；講者自我修正時只保留最後版本，例如『約明天下午、不對、是後天』只留『後天』；全文必須是繁體中文，絕對不要輸出簡體字，逐字稿是簡體也要轉成繁體；數字、英文術語保持原樣；不要擴寫、不要腦補、不要改變原意；非中文內容保持原語言，不要硬翻成中文。」
- 回傳處理：取 choices[0].message.content，trim 後若整段被 markdown 圍欄或雙引號包住就去掉外層包裝；去不掉、為空、或解析失敗都視為潤飾失敗，退回原文。

### 分段顯示（只改鍵盤上排顯示，不改插入方式）
- 第一段：轉寫完成後，上排先顯示 STT 原文結果（最多三行、太長省略，跟 fork1 的上次結果顯示方式一致）。
- 第二段：開始送 LLM 潤飾時，上排改成顯示「正在潤飾中…」，不要還停在原文、也不要先顯示潤飾後結果，讓使用者知道現在是在等 LLM，不是卡住。等待圖示與取消鍵跟轉寫中狀態相同。
- 第三段：LLM 回來後，上排改成顯示潤飾後結果，複製鍵複製的也是潤飾後結果，文字欄位插入的也是潤飾後結果。
- 複製目標跟著階段走：第一段時複製原文，第三段時複製潤飾後結果（或失敗／跳過時的原文），不會複製到上一段的舊文字。錄音中／單純轉寫中（還沒出原文）時，點上排不會複製舊結果。
- 短句跳過時：直接顯示原文當最終結果，不經過「正在潤飾中」那段。
- 潤飾失敗／超時／模型不存在時：直接顯示原文當最終結果並插入原文，不會卡在「正在潤飾中」。取消錄音或取消轉寫也會結束分段顯示，不會殘留「正在潤飾中」。

### 短句跳過（門檻是 fork 預設值，不是 kevy 定的數字）
- kevy 的規則只有「太短的字不用潤飾」，沒有定數字。本版用一個明確的預設值：trim 後長度 ≤ 10 個字元就直接跳過 LLM，插入原文，polishedText 保持 null，上排顯示原文。
- 門檻只有一處常數（PolishClient.kt 的 POLISH_MIN_LENGTH），kevy 之後想改數字只要改這一處，不要在其他地方硬編第二個門檻。

### 失敗一律退回原文
- LLM 超時（連線 30 秒、讀取 60 秒）、HTTP 錯誤、模型不存在、回傳空字串，都插入原文，polishedText 保持 null，上排顯示原文。鍵盤不會卡住、不會丟失文字、不會跳會擋住打字的錯誤框（轉寫本身失敗的舊錯誤提示不動）。

### 設定欄位（設定頁，照現有寫法新增）
- LLM Polish（開關，預設開）：關掉就永遠只插原文，不送 LLM。
- LLM Endpoint（預設如上）。
- LLM Model（預設如上，可手動改字串）。
- LLM API Key（預設留空＝沿用轉寫那個 Groq key，填了就用填的，不用強迫使用者填兩次同一個 key；key 只在手機設定頁輸入，不寫進程式碼）。
- LLM Polish Prompt（可編輯，預設如上）。
- 轉寫設定（後端、端點、模型、語言、後處理）全部不動；潤飾開關關掉或短句跳過時，行為跟 fork1 完全相同。

### 設定頁預設改成 Groq＋Whisper（fork2，轉寫設定）
- 轉寫設定的預設值從 OpenAI 預設改成 Groq 預設：後端選項維持「OpenAI API」不動（那只是 OpenAI 相容協定的選項名稱），端點預設改成 `https://api.groq.com/openai/v1/audio/transcriptions`，模型預設改成 `whisper-large-v3-turbo`，語言維持 `auto`（kevy 實機跑通過的那組，不擅自改成 zh），後處理維持轉繁體。
- 潤飾設定的預設值本來就是 Groq（端點 `https://api.groq.com/openai/v1/chat/completions`、模型 `qwen/qwen3.8-27b`、key 留空沿用轉寫 key），確認沒有被蓋回 OpenAI。
- 新安裝的使用者只要在設定頁填 Groq key 就好，端點跟模型兩欄已經是 Groq 預設值。絕對沒有把任何真實 API key 寫進預設值、程式碼或本文件。
- **升級不會洗掉舊設定（已實際檢查程式）**：設定頁的 SettingText／SettingStringDropdown／SettingDropdown 在初始化時，只有在 DataStore 裡完全沒有該欄位值時才寫入預設值；已經存好的值會直接讀出來用，不會被預設值覆蓋。後端切換選單的處理也有 `setupSettingItemsDone` 保護，初始化時不會觸發覆蓋。轉寫器的 Groq 預設也只是「讀不到值時的備用值」，不會寫回設定。所以 fork1 已填好 Groq 的使用者升級到 fork2 後，原本的設定保持不變；只有全新安裝、欄位還沒存過時才會拿到 Groq 預設值。
- 轉寫器讀不到設定時的備用值也改成 Groq（端點、模型、語言 auto），跟設定頁預設一致；同樣只是讀取備用，不會覆蓋已存設定。

### 紀錄與顯示（只存上一筆的規則不變）
- 潤飾成功時，同一筆紀錄填 rawText＋polishedText，插入的是 polishedText，上排顯示 polishedText，複製鍵複製 polishedText（也就是實際插入的那段）。
- 跳過或失敗時，插入 rawText，上排與複製鍵都是 rawText，polishedText 保持 null。
- 鍵盤 view 重建（換 App 再回來）時，上排顯示該筆實際插入的文字（有潤飾後就顯示潤飾後，否則顯示原文）。
- 不做完整紀錄清單，不記目標 App 名稱，不記 API key，紀錄只存在手機本機 App 私有儲存。

### 沒有做的事（明確不在本次範圍）
- 沒有加倉頡鍵盤。
- 沒有做串流／邊講邊出字的轉寫（那是之後的另一個階段）。
- 沒有完整紀錄清單。
- 沒有動麥克風置中、上排對齊、左邊複製鍵、長按切換的 fork1 行為。

### 使用方式
- 先解除安裝 fork1（簽名不同，無法直接覆蓋安裝；package 不變，仍是 com.example.whispertoinput），再安裝 fork2，設定要重新填一次；全新安裝時轉寫欄位已經預設是 Groq（端點、模型、語言 auto、轉繁體），只要填 Groq key 就好，潤飾欄位也有預設值，LLM key 留空就會沿用轉寫的 Groq key。
- 講完話後看上排：先出原文 → 變「正在潤飾中…」→ 出潤飾後結果並插入；太短的句子會直接出原文，不經過潤飾中那段。

### 程式位置
- 潤飾呼叫與回傳清理：`android/app/src/main/java/com/example/whispertoinput/PolishClient.kt`（POLISH_MIN_LENGTH、預設端點／模型／prompt、超時設定）。
- 轉寫→潤飾→一次插入流程：`WhisperTranscriber.kt`（Outcome：rawCore／polishedCore、PolishStage 回呼）。
- 分段顯示與複製目標：`keyboard/WhisperKeyboard.kt`（showTranscriptionStage、showPolishingStage、pipelineActive、refreshLastResult 改為潤飾後優先）。
- 階段回呼轉到主執行緒：`WhisperInputService.kt`（onPolishStage）。
- 紀錄：`TranscriptionHistory.kt`（add 加上 polishedText 參數）。
- 設定：`MainActivity.kt`（POLISH_ENABLED、LLM_ENDPOINT、LLM_MODEL、LLM_API_KEY、LLM_PROMPT）、`res/layout/activity_main.xml`、`res/values/strings.xml`（含「正在潤飾中…」）。

## 2026-10-30 fork1 改動

### 1. 上次結果（只存上一筆，不做完整紀錄清單）
- 每次轉寫成功後，實際插入的那段文字（已做後處理，例如轉繁體；空白鍵／換行鍵附加的結尾空白或換行在存檔時會先去掉）會存成「上一筆」。
- 每筆紀錄有：時間戳（epoch millis，顯示時用裝置本地時間）、rawText、polishedText。
- polishedText 目前一律是 null，未來潤飾用。本次沒有做任何 LLM 呼叫、也沒有編任何潤飾內容，未來加潤飾時直接填這個欄位即可，不用改資料結構。
- 只存上一筆，不存 50 筆、沒有 App 裡的完整紀錄清單（本 fork 早期曾寫過清單版，已依 kevy 定案拿掉，成品裡沒有）。
- 只存在手機本機 App 私有儲存（transcription_history.json），不上傳、不送到任何伺服器、不記錄目標 App 名稱、不記錄 API key。
- 存檔失敗不會影響插入文字：存檔用 try/catch 包起來，失敗就靜靜跳過，插入流程優先。

### 2. 鍵盤面板顯示上次結果（上排標題位置）
- 顯示位置是鍵盤面板上方現有的 label_status 那一條，不是中間，所以麥克風不需要讓位。
- 轉寫完成、文字插入後，上排顯示上次結果，並且在下次錄音開始前都保持顯示（不會一回到 Idle 就被預設「Whisper To Input」蓋掉）。
- 錄音中顯示「錄音中」、轉寫中顯示「轉寫中」，狀態優先，不會被結果蓋掉。
- 鍵盤 view 重建（換 App 再回來）時，會從本機儲存讀回上次結果顯示；還沒有任何結果時，顯示原本的預設標題。
- 上次結果最多顯示三行、太長省略（版面 maxLines=3 + ellipsize），點一下標題可複製完整文字（不是被截斷的顯示文字）。

### 3. 上排對齊＋左邊複製鍵（麥克風維持置中）
- 上排改法：切換鍵、標題／上次結果文字、設定齒輪改成同一個 48dp 起跳的上排容器（top_row），三者同一垂直中心線、按鈕同高 48dp、上下邊距一致。原本切換鍵 60x40、設定 50x50、各自對 top_bar／label_status 的不同約束已全部拿掉，改成在容器內左右貼邊、垂直置中；標題文字在兩個按鈕之間置中，不會被擠歪。容器高度是 wrap_content、最小 48dp，所以三行結果長高時按鈕仍保持垂直置中、不會被裁掉。
- 麥克風 frame 的置中約束完全不動（Start／End 都對 parent、沒有左右移），這是 kevy 明確要求的。
- 左邊補空：麥克風左邊、跟右邊退格鍵對稱的位置（同樣 60x50dp、距麥克風 16dp、對麥克風上下置中），加一顆「複製上次結果」鍵（ic_copy 圖示），點一下複製完整上次結果。
  - 這個位置原本就是取消／重試鍵的位置，所以三者共用左邊槽位，不會重疊：閒置且沒有重試時顯示複製鍵（沒有上次結果時顯示為淡化、不可點，不會點了沒反應）；錄音／轉寫中顯示取消鍵、複製鍵隱藏；需要重試時顯示重試鍵、複製鍵隱藏（此時點標題仍可複製）。
- 下面空白鍵、換行鍵、退格鍵、麥克風大小與位置、錄音／轉寫狀態顯示，全部不動。

### 4. 切換鍵長按跳出系統輸入法選擇器
- 鍵盤左上那顆切換鍵：短按保持原行為（切回上一個輸入法），長按則呼叫 InputMethodManager.showInputMethodPicker()，跳出系統輸入法選擇器，可以選任何已開啟的輸入法，不只限於上一個（例如 Gboard 倉頡或其他鍵盤）。
- 長按有震動回饋（LONG_PRESS），沒有加動畫；長按回傳 true，所以不會同時再觸發短按切換。
- 如果系統判定不應提供切換鍵（按鍵本身被隱藏），長按也同樣不可用，這跟短按原行為一致。
- 其他按鍵（麥克風、退格、換行、空白鍵等）的行為全部不動。

### 沒有做的事（明確不在本次範圍）
- 沒有加 LLM 潤飾、沒有加任何新網路請求。
- 沒有加倉頡鍵盤。
- 後端、端點、模型、語言、後處理、麥克風／取消／退格／換行／切換鍵的現有行為全部不動。

### 使用方式
- 先解除安裝手機上原版 v0.4（本 fork 的簽名是本機 debug 簽名，與官方 v0.4 的簽名不同，無法直接覆蓋安裝），再安裝本 fork APK，設定（包括 Groq key、端點、模型）要重新填一次。
- 講完話、文字插入後，鍵盤上排就會顯示上次結果；點上排文字或點麥克風左邊的複製鍵，都可以複製完整上次結果。
- 切換輸入法：點左上切換鍵是回上一個輸入法，長按左上切換鍵是跳出系統選擇器、任選輸入法。
- 版本：0.4-fork1（versionCode 5），package 不變，仍是 com.example.whispertoinput。

## 程式位置（未來加潤飾時看這裡）
- 上次結果模型與儲存：`android/app/src/main/java/com/example/whispertoinput/TranscriptionHistory.kt`（只存上一筆，loadLast / add / clear）
- 轉寫成功後寫紀錄：`WhisperTranscriber.kt` 的 `startAsync`（IO 執行緒內，插入前先寫檔，寫檔失敗不影響插入）
- 上排顯示／複製鍵／標題點按複製：`keyboard/WhisperKeyboard.kt`（setLastResult、refreshLastResult、updateStatusLabelForIdle、updateCopyButton、copyLastResult、setKeyboardStatus 的 Idle 分支）
- 轉寫完成後把結果交給鍵盤：`WhisperInputService.kt` 的 `transcriptionCallback`（commit 後呼叫 setLastResult，之後的 reset 會從儲存讀回同一筆，不會清掉）
- 上排版面與複製鍵版面：`res/layout/keyboard_view.xml`（top_row 容器、btn_copy_last_result、ic_copy 圖示）
- 切換鍵長按：`keyboard/WhisperKeyboard.kt`（長按監聽＋震動）、`WhisperInputService.kt` 的 `onShowInputMethodPicker()`
- 未來加潤飾時：轉寫後在 `WhisperTranscriber.kt` 拿到 polished 文字後，把同一筆紀錄的 polishedText 從 null 改成該文字即可；資料結構、儲存、上排顯示都已經留好位置。另外 kevy 已先給一條未來潤飾規則：太短的文字要跳過 LLM 潤飾，門檻由他之後再定，不要自己編一個數字。
