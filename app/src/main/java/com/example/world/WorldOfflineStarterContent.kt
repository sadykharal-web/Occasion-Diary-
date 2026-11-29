package com.example.world

internal data class StarterOfflineTemplate(
    val id: String,
    val title: String,
    val summary: String,
    val type: OfflineItemType,
    val fileName: String,
    val htmlContent: String
)

internal object WorldOfflineStarterContent {

    fun templates(): List<StarterOfflineTemplate> = listOf(
        StarterOfflineTemplate(
            id = "starter_read_neondra_guide",
            title = "Neondra & Family Etiquette Guide",
            summary = "Bilingual Urdu & English reading guide for family events, gift balance, and etiquette.",
            type = OfflineItemType.READING_PAGE,
            fileName = "starter_read_neondra_guide.html",
            htmlContent = READING_NEONDRA_GUIDE_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_read_event_checklist",
            title = "Wedding & Family Event Checklist",
            summary = "Complete offline checklist for Nikah, Walima, Aqiqah, and family gatherings.",
            type = OfflineItemType.READING_PAGE,
            fileName = "starter_read_event_checklist.html",
            htmlContent = READING_EVENT_CHECKLIST_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_read_gift_ledger_tips",
            title = "Smart Gift Balance & Budgeting",
            summary = "Practical tips for keeping track of reciprocal gifts (In vs Out) smoothly.",
            type = OfflineItemType.READING_PAGE,
            fileName = "starter_read_gift_ledger_tips.html",
            htmlContent = READING_GIFT_BUDGET_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_game_2048",
            title = "2048 Number Puzzle",
            summary = "Classic swipe-and-merge tile puzzle with offline high-score saving.",
            type = OfflineItemType.GAME,
            fileName = "starter_game_2048.html",
            htmlContent = GAME_2048_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_game_memory",
            title = "Memory Card Match",
            summary = "Flip and match celebration cards offline in the fewest moves.",
            type = OfflineItemType.GAME,
            fileName = "starter_game_memory.html",
            htmlContent = GAME_MEMORY_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_game_snake",
            title = "Retro Snake",
            summary = "Classic arcade Snake playable offline with touch swipe or directional pad.",
            type = OfflineItemType.GAME,
            fileName = "starter_game_snake.html",
            htmlContent = GAME_SNAKE_HTML
        ),
        StarterOfflineTemplate(
            id = "starter_game_tictactoe",
            title = "Tic-Tac-Toe (AI & 2P)",
            summary = "Play offline against smart AI or pass-and-play with a family member.",
            type = OfflineItemType.GAME,
            fileName = "starter_game_tictactoe.html",
            htmlContent = GAME_TICTACTOE_HTML
        )
    )

    fun wrapCustomArticleHtml(title: String, bodyText: String): String {
        val safeTitle = escapeHtml(title)
        val paragraphs = bodyText
            .trim()
            .split(Regex("\\n\\s*\\n"))
            .filter { it.isNotBlank() }
            .joinToString("\n") { block ->
                "<p>${escapeHtml(block).replace("\n", "<br/>")}</p>"
            }
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>$safeTitle</title>
              $READING_SHARED_STYLE
            </head>
            <body>
              <div class="reader-shell">
                <div class="toolbar">
                  <span class="badge">Saved Reading Page</span>
                  <div class="font-controls">
                    <button onclick="adj(-1)">A-</button>
                    <button onclick="adj(1)">A+</button>
                    <button onclick="toggleTheme()">Theme</button>
                  </div>
                </div>
                <article id="article">
                  <h1>$safeTitle</h1>
                  ${if (paragraphs.isNotBlank()) paragraphs else "<p>(Empty note)</p>"}
                </article>
              </div>
              $READING_SHARED_SCRIPT
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '&' -> append("&amp;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private const val READING_SHARED_STYLE = """
<style>
  :root {
    --bg: #0c171b;
    --card: #132329;
    --text: #e9f2f4;
    --muted: #9eb7be;
    --accent: #3be2b0;
    --border: rgba(59, 226, 176, 0.22);
  }
  body.light {
    --bg: #f4f7f6;
    --card: #ffffff;
    --text: #122328;
    --muted: #526a70;
    --accent: #0f766e;
    --border: rgba(15, 118, 110, 0.18);
  }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    padding: 16px;
    background: var(--bg);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    line-height: 1.7;
  }
  .reader-shell { max-width: 720px; margin: 0 auto; }
  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    padding: 10px 14px;
    margin-bottom: 14px;
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: 14px;
  }
  .badge {
    font-size: 12px;
    font-weight: 700;
    color: var(--accent);
    letter-spacing: 0.3px;
  }
  .font-controls { display: flex; gap: 6px; }
  .font-controls button {
    background: transparent;
    color: var(--text);
    border: 1px solid var(--border);
    border-radius: 8px;
    padding: 6px 10px;
    font-size: 13px;
    font-weight: 600;
  }
  article {
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 20px;
    font-size: 16px;
  }
  h1 { margin-top: 0; font-size: 1.45em; line-height: 1.3; color: var(--accent); }
  h2 { font-size: 1.15em; margin-top: 1.3em; color: var(--accent); }
  ul { padding-left: 20px; }
  li { margin-bottom: 6px; }
  .urdu {
    direction: rtl;
    text-align: right;
    background: rgba(59, 226, 176, 0.08);
    border-right: 3px solid var(--accent);
    padding: 12px 14px;
    border-radius: 10px;
    margin: 12px 0;
  }
  .muted { color: var(--muted); font-size: 0.92em; }
</style>
"""

    private const val READING_SHARED_SCRIPT = """
<script>
  var size = 16;
  function adj(delta) {
    size = Math.min(24, Math.max(13, size + delta));
    document.getElementById('article').style.fontSize = size + 'px';
  }
  function toggleTheme() {
    document.body.classList.toggle('light');
  }
</script>
"""

    private val READING_NEONDRA_GUIDE_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Neondra & Family Etiquette Guide</title>
  $READING_SHARED_STYLE
</head>
<body>
  <div class="reader-shell">
    <div class="toolbar">
      <span class="badge">Offline Reading • Saved Locally</span>
      <div class="font-controls">
        <button onclick="adj(-1)">A-</button>
        <button onclick="adj(1)">A+</button>
        <button onclick="toggleTheme()">Theme</button>
      </div>
    </div>
    <article id="article">
      <h1>Neondra &amp; Family Etiquette Guide</h1>
      <p class="muted">Offline reference saved on your device for quick reading anytime.</p>
      <div class="urdu">
        <strong>نیوندرا اور خاندانی لین دین کی اہم باتیں:</strong><br/>
        خوشی اور غمی کے مواقع پر خاندانوں کے درمیان تحائف اور نیوندرا باہمی محبت، تعاون اور احترام کی علامت ہے۔ ہر خاندان کا ریکارڈ (FN نمبر، نام، ولدیت اور پتہ) واضح رکھنے سے پرانے حساب کتاب میں کبھی غلط فہمی نہیں ہوتی۔
      </div>
      <h2>1. Recording Every Occasion Clearly</h2>
      <ul>
        <li>Always match the <strong>Family Number (FN)</strong>, Name, Father's Name, and Address so every future wedding or ceremony links to the right family.</li>
        <li>Separate <strong>Cash (نقد)</strong>, <strong>Haar (ہار)</strong>, <strong>Salami (سلامی)</strong>, <strong>Neondra (نیوندرا)</strong>, and <strong>Home Gifts (تحائف)</strong> accurately.</li>
        <li>Mark <strong>In (Received)</strong> when your family receives a gift, and <strong>Out (Given)</strong> when attending another family's event.</li>
      </ul>
      <h2>2. Reviewing Balance Before Attending Events</h2>
      <p>Before going to a wedding or Aqiqah, open the <strong>Families</strong> section and compare the selected family's total In vs Out history. This helps you decide a thoughtful and fair contribution.</p>
      <div class="urdu">
        کسی بھی تقریب میں جانے سے پہلے متعلقہ خاندان کی پچھلی انٹریز چیک کر لینے سے مناسب نیوندرا طے کرنے میں آسانی رہتی ہے۔
      </div>
    </article>
  </div>
  $READING_SHARED_SCRIPT
</body>
</html>
""".trimIndent()

    private val READING_EVENT_CHECKLIST_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Wedding & Family Event Checklist</title>
  $READING_SHARED_STYLE
</head>
<body>
  <div class="reader-shell">
    <div class="toolbar">
      <span class="badge">Offline Reading • Saved Locally</span>
      <div class="font-controls">
        <button onclick="adj(-1)">A-</button>
        <button onclick="adj(1)">A+</button>
        <button onclick="toggleTheme()">Theme</button>
      </div>
    </div>
    <article id="article">
      <h1>Wedding &amp; Family Event Checklist</h1>
      <p class="muted">Works 100% offline. Tap items mentally or keep it handy while preparing.</p>
      <h2>شادی و نکاح (Wedding &amp; Nikah)</h2>
      <ul>
        <li>Finalize date, hall/venue, and invitation list with Family Numbers (FN).</li>
        <li>Set up a dedicated Event Name (e.g., "Bilal Wedding") so all entries group together under Events.</li>
        <li>Prepare envelopes for Salami, Haar, and Cash Neondra in advance.</li>
        <li>Enable event reminders 1 day before so nothing is missed.</li>
      </ul>
      <h2>عقیقہ و سالگرہ (Aqiqah &amp; Birthday)</h2>
      <ul>
        <li>Confirm meal/sweets arrangements and fruit or gift packages.</li>
        <li>Record guest gifts immediately on the event day using the Quick نیوندرا sheet.</li>
      </ul>
      <div class="urdu">
        تقریب کے دن ہی تمام اندراجات محفوظ کرنے سے فہرست مکمل اور درست رہتی ہے اور بعد میں بیک اپ بھی باآسانی بنایا جا سکتا ہے۔
      </div>
    </article>
  </div>
  $READING_SHARED_SCRIPT
</body>
</html>
""".trimIndent()

    private val READING_GIFT_BUDGET_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Smart Gift Balance & Budgeting</title>
  $READING_SHARED_STYLE
</head>
<body>
  <div class="reader-shell">
    <div class="toolbar">
      <span class="badge">Offline Reading • Saved Locally</span>
      <div class="font-controls">
        <button onclick="adj(-1)">A-</button>
        <button onclick="adj(1)">A+</button>
        <button onclick="toggleTheme()">Theme</button>
      </div>
    </div>
    <article id="article">
      <h1>Smart Gift Balance &amp; Budgeting</h1>
      <p>Reciprocal family gifting works best when planned calmly across the whole year rather than last-minute.</p>
      <h2>Practical Habits</h2>
      <ul>
        <li><strong>Monthly Event Buffer:</strong> Review upcoming reminders in Settings to see how many weddings or ceremonies fall in the coming 30 days.</li>
        <li><strong>Track Physical Items:</strong> Note suit counts (زنانہ / مردانہ / بچگانہ سوٹ) and sweets/fruits (کلوگرام) alongside cash amounts.</li>
        <li><strong>Regular Local Backups:</strong> Export an Excel (.xlsx) backup from Settings after major events so your family ledger stays safe on your device.</li>
      </ul>
    </article>
  </div>
  $READING_SHARED_SCRIPT
</body>
</html>
""".trimIndent()

    private val GAME_2048_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
  <title>2048 Puzzle</title>
  <style>
    * { box-sizing: border-box; user-select: none; -webkit-user-select: none; }
    body {
      margin: 0; padding: 14px;
      background: #0c171b; color: #f2f7f8;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      display: flex; flex-direction: column; align-items: center;
      touch-action: none;
    }
    .hdr { width: 100%; max-width: 360px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
    .scores { display: flex; gap: 8px; }
    .box { background: #15282f; padding: 6px 12px; border-radius: 10px; text-align: center; min-width: 68px; }
    .lbl { font-size: 10px; color: #8cb0b8; text-transform: uppercase; font-weight: 700; }
    .val { font-size: 16px; font-weight: 800; color: #3be2b0; }
    .btn { background: #3be2b0; color: #09201a; border: none; border-radius: 10px; padding: 10px 14px; font-weight: 800; font-size: 13px; }
    .grid {
      width: 100%; max-width: 360px; aspect-ratio: 1;
      background: #14252b; border-radius: 14px; padding: 8px;
      display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px;
    }
    .cell {
      background: #1d343d; border-radius: 10px;
      display: flex; align-items: center; justify-content: center;
      font-weight: 800; font-size: 24px; color: #f4f7f8;
      transition: transform 0.08s ease;
    }
    .v2{background:#21414b;} .v4{background:#265460;} .v8{background:#1b7a6b;}
    .v16{background:#189779;} .v32{background:#25b489;} .v64{background:#3be2b0;color:#08221b;}
    .v128{background:#eab308;color:#1b1502;font-size:21px;} .v256{background:#f59e0b;color:#1b1502;font-size:21px;}
    .v512{background:#f97316;color:#fff;font-size:21px;} .v1024{background:#ef4444;color:#fff;font-size:18px;}
    .v2048{background:#a855f7;color:#fff;font-size:18px;}
    .pad { margin-top: 14px; display: grid; grid-template-columns: repeat(3, 56px); gap: 8px; }
    .pad button { height: 48px; border-radius: 12px; border: 1px solid #2b4a54; background: #162b32; color: #e8f3f5; font-size: 18px; font-weight: 700; }
    .msg { margin-top: 8px; font-size: 13px; color: #9ec0c7; text-align: center; }
  </style>
</head>
<body>
  <div class="hdr">
    <div><div style="font-size:24px;font-weight:900;color:#3be2b0;">2048</div><div style="font-size:11px;color:#8cb0b8;">Offline Game</div></div>
    <div class="scores">
      <div class="box"><div class="lbl">Score</div><div class="val" id="sc">0</div></div>
      <div class="box"><div class="lbl">Best</div><div class="val" id="bs">0</div></div>
      <button class="btn" onclick="init()">New</button>
    </div>
  </div>
  <div class="grid" id="grid"></div>
  <div class="pad">
    <div></div><button onclick="mv('up')">&#9650;</button><div></div>
    <button onclick="mv('left')">&#9664;</button><button onclick="mv('down')">&#9660;</button><button onclick="mv('right')">&#9654;</button>
  </div>
  <div class="msg" id="msg">Swipe on the board or tap arrows to merge tiles!</div>
<script>
  var b = [], score = 0, best = 0;
  try { best = parseInt(localStorage.getItem('offline_2048_best') || '0', 10) || 0; } catch(e){}
  function init() {
    b = [0,0,0,0, 0,0,0,0, 0,0,0,0, 0,0,0,0];
    score = 0;
    addTile(); addTile();
    document.getElementById('msg').textContent = 'Swipe on the board or tap arrows to merge tiles!';
    draw();
  }
  function addTile() {
    var empty = [];
    for (var i=0;i<16;i++) if (b[i]===0) empty.push(i);
    if (!empty.length) return;
    b[empty[Math.floor(Math.random()*empty.length)]] = Math.random() < 0.9 ? 2 : 4;
  }
  function slideLine(line) {
    var arr = line.filter(function(x){return x!==0;});
    for (var i=0;i<arr.length-1;i++) {
      if (arr[i]===arr[i+1]) { arr[i]*=2; score+=arr[i]; arr[i+1]=0; i++; }
    }
    arr = arr.filter(function(x){return x!==0;});
    while (arr.length<4) arr.push(0);
    return arr;
  }
  function mv(dir) {
    var prev = b.slice();
    for (var i=0;i<4;i++) {
      var line = [];
      for (var j=0;j<4;j++) {
        var idx = dir==='left' ? i*4+j : dir==='right' ? i*4+(3-j) : dir==='up' ? j*4+i : (3-j)*4+i;
        line.push(b[idx]);
      }
      var res = slideLine(line);
      for (var j=0;j<4;j++) {
        var idx = dir==='left' ? i*4+j : dir==='right' ? i*4+(3-j) : dir==='up' ? j*4+i : (3-j)*4+i;
        b[idx] = res[j];
      }
    }
    var changed = prev.some(function(v, k){ return v !== b[k]; });
    if (changed) {
      addTile();
      if (score > best) {
        best = score;
        try { localStorage.setItem('offline_2048_best', String(best)); } catch(e){}
      }
      draw();
      if (b.indexOf(2048) !== -1) document.getElementById('msg').textContent = 'You reached 2048! Keep going!';
      else if (!canMove()) document.getElementById('msg').textContent = 'Game Over! Tap New to play again.';
    }
  }
  function canMove() {
    for (var i=0;i<16;i++) {
      if (b[i]===0) return true;
      var r=Math.floor(i/4), c=i%4;
      if (c<3 && b[i]===b[i+1]) return true;
      if (r<3 && b[i]===b[i+4]) return true;
    }
    return false;
  }
  function draw() {
    document.getElementById('sc').textContent = score;
    document.getElementById('bs').textContent = best;
    var g = document.getElementById('grid'); g.innerHTML = '';
    for (var i=0;i<16;i++) {
      var d = document.createElement('div');
      var v = b[i];
      d.className = 'cell' + (v ? ' v' + Math.min(v, 2048) : '');
      d.textContent = v ? v : '';
      g.appendChild(d);
    }
  }
  var sx=0, sy=0;
  var gridEl = document.getElementById('grid');
  gridEl.addEventListener('touchstart', function(e){ sx=e.touches[0].clientX; sy=e.touches[0].clientY; }, {passive:true});
  gridEl.addEventListener('touchend', function(e){
    var dx = e.changedTouches[0].clientX - sx, dy = e.changedTouches[0].clientY - sy;
    if (Math.max(Math.abs(dx), Math.abs(dy)) < 24) return;
    if (Math.abs(dx) > Math.abs(dy)) mv(dx>0?'right':'left'); else mv(dy>0?'down':'up');
  }, {passive:true});
  init();
</script>
</body>
</html>
""".trimIndent()

    private val GAME_MEMORY_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Memory Card Match</title>
  <style>
    * { box-sizing: border-box; user-select: none; }
    body {
      margin: 0; padding: 16px;
      background: #0c171b; color: #f2f7f8;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      display: flex; flex-direction: column; align-items: center;
    }
    .top { width: 100%; max-width: 360px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
    .stats { font-size: 14px; font-weight: 700; color: #9ec0c7; }
    .stats span { color: #3be2b0; }
    button { background: #3be2b0; color: #08221b; border: none; border-radius: 10px; padding: 10px 14px; font-weight: 800; }
    .board {
      width: 100%; max-width: 360px;
      display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px;
    }
    .card {
      aspect-ratio: 1; border-radius: 14px;
      background: #173038; border: 2px solid #264a55;
      display: flex; align-items: center; justify-content: center;
      font-size: 28px; cursor: pointer;
    }
    .card.open { background: #1e424c; border-color: #3be2b0; }
    .card.done { background: #12483b; border-color: #3be2b0; opacity: 0.85; }
    .msg { margin-top: 14px; font-size: 14px; font-weight: 700; color: #3be2b0; min-height: 22px; }
  </style>
</head>
<body>
  <div class="top">
    <div><div style="font-size:20px;font-weight:800;color:#3be2b0;">Memory Match</div><div class="stats">Moves: <span id="mv">0</span> &bull; Pairs: <span id="pr">0</span>/8</div></div>
    <button onclick="start()">Restart</button>
  </div>
  <div class="board" id="board"></div>
  <div class="msg" id="msg"></div>
<script>
  var icons = ['\u2B50','\uD83C\uDF89','\uD83C\uDF38','\uD83C\uDFE0','\uD83C\uDF81','\uD83D\uDC8E','\uD83C\uDF19','\u2764\uFE0F'];
  var deck = [], openIdx = [], matched = 0, moves = 0, lock = false;
  function start() {
    deck = icons.concat(icons).sort(function(){ return Math.random() - 0.5; });
    openIdx = []; matched = 0; moves = 0; lock = false;
    document.getElementById('msg').textContent = 'Find all 8 matching pairs!';
    render();
  }
  function render() {
    document.getElementById('mv').textContent = moves;
    document.getElementById('pr').textContent = matched;
    var b = document.getElementById('board'); b.innerHTML = '';
    deck.forEach(function(sym, i){
      var btn = document.createElement('div');
      var isOpen = openIdx.indexOf(i) !== -1;
      var isDone = sym === null;
      btn.className = 'card' + (isDone ? ' done' : (isOpen ? ' open' : ''));
      btn.textContent = isDone ? '\u2714' : (isOpen ? sym : '?');
      btn.onclick = function(){ tap(i); };
      b.appendChild(btn);
    });
  }
  function tap(i) {
    if (lock || deck[i] === null || openIdx.indexOf(i) !== -1) return;
    openIdx.push(i);
    render();
    if (openIdx.length === 2) {
      moves++;
      lock = true;
      var a = openIdx[0], c = openIdx[1];
      if (deck[a] === deck[c]) {
        setTimeout(function(){
          deck[a] = null; deck[c] = null;
          openIdx = []; matched++; lock = false;
          render();
          if (matched === 8) document.getElementById('msg').textContent = 'Completed in ' + moves + ' moves!';
        }, 280);
      } else {
        setTimeout(function(){ openIdx = []; lock = false; render(); }, 650);
      }
    }
  }
  start();
</script>
</body>
</html>
""".trimIndent()

    private val GAME_SNAKE_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
  <title>Retro Snake</title>
  <style>
    * { box-sizing: border-box; user-select: none; }
    body {
      margin: 0; padding: 14px;
      background: #0c171b; color: #f2f7f8;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      display: flex; flex-direction: column; align-items: center;
      touch-action: none;
    }
    .hdr { width: 100%; max-width: 340px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
    .btn { background: #3be2b0; color: #08221b; border: none; border-radius: 10px; padding: 8px 14px; font-weight: 800; }
    canvas { background: #13252b; border: 2px solid #2b4a54; border-radius: 14px; width: 320px; height: 320px; max-width: 92vw; }
    .pad { margin-top: 12px; display: grid; grid-template-columns: repeat(3, 58px); gap: 8px; }
    .pad button { height: 48px; border-radius: 12px; border: 1px solid #2b4a54; background: #162b32; color: #e8f3f5; font-size: 18px; font-weight: 700; }
  </style>
</head>
<body>
  <div class="hdr">
    <div><div style="font-size:20px;font-weight:800;color:#3be2b0;">Retro Snake</div><div style="font-size:13px;color:#9ec0c7;">Score: <b id="sc">0</b> &bull; Best: <b id="bs">0</b></div></div>
    <button class="btn" onclick="reset()">Restart</button>
  </div>
  <canvas id="cv" width="320" height="320"></canvas>
  <div class="pad">
    <div></div><button onclick="setDir(0,-1)">&#9650;</button><div></div>
    <button onclick="setDir(-1,0)">&#9664;</button><button onclick="setDir(0,1)">&#9660;</button><button onclick="setDir(1,0)">&#9654;</button>
  </div>
<script>
  var cv = document.getElementById('cv'), ctx = cv.getContext('2d');
  var N = 16, S = 20, snake, dir, nextDir, food, sc, best = 0, timer;
  try { best = parseInt(localStorage.getItem('offline_snake_best') || '0', 10) || 0; } catch(e){}
  function reset() {
    snake = [{x:8,y:8},{x:7,y:8},{x:6,y:8}];
    dir = {x:1,y:0}; nextDir = {x:1,y:0}; sc = 0;
    spawnFood();
    if (timer) clearInterval(timer);
    timer = setInterval(step, 145);
    draw();
  }
  function spawnFood() {
    do { food = {x:Math.floor(Math.random()*N), y:Math.floor(Math.random()*N)}; }
    while (snake.some(function(p){ return p.x===food.x && p.y===food.y; }));
  }
  function setDir(x, y) {
    if (x === -dir.x && y === -dir.y) return;
    nextDir = {x:x, y:y};
  }
  function step() {
    dir = nextDir;
    var head = {x: snake[0].x + dir.x, y: snake[0].y + dir.y};
    if (head.x < 0 || head.y < 0 || head.x >= N || head.y >= N ||
        snake.some(function(p){ return p.x===head.x && p.y===head.y; })) {
      clearInterval(timer);
      ctx.fillStyle = 'rgba(0,0,0,0.55)'; ctx.fillRect(0,0,320,320);
      ctx.fillStyle = '#fff'; ctx.font = 'bold 20px sans-serif'; ctx.textAlign = 'center';
      ctx.fillText('Game Over • Score ' + sc, 160, 160);
      return;
    }
    snake.unshift(head);
    if (head.x === food.x && head.y === food.y) {
      sc += 10;
      if (sc > best) { best = sc; try { localStorage.setItem('offline_snake_best', String(best)); } catch(e){} }
      spawnFood();
    } else {
      snake.pop();
    }
    draw();
  }
  function draw() {
    document.getElementById('sc').textContent = sc;
    document.getElementById('bs').textContent = best;
    ctx.fillStyle = '#13252b'; ctx.fillRect(0,0,320,320);
    ctx.fillStyle = '#f59e0b'; ctx.beginPath();
    ctx.arc(food.x*S + S/2, food.y*S + S/2, 7, 0, Math.PI*2); ctx.fill();
    snake.forEach(function(p, idx){
      ctx.fillStyle = idx === 0 ? '#3be2b0' : '#1fa984';
      ctx.fillRect(p.x*S+2, p.y*S+2, S-4, S-4);
    });
  }
  var sx=0, sy=0;
  cv.addEventListener('touchstart', function(e){ sx=e.touches[0].clientX; sy=e.touches[0].clientY; }, {passive:true});
  cv.addEventListener('touchend', function(e){
    var dx = e.changedTouches[0].clientX - sx, dy = e.changedTouches[0].clientY - sy;
    if (Math.max(Math.abs(dx), Math.abs(dy)) < 20) return;
    if (Math.abs(dx) > Math.abs(dy)) setDir(dx>0?1:-1, 0); else setDir(0, dy>0?1:-1);
  }, {passive:true});
  reset();
</script>
</body>
</html>
""".trimIndent()

    private val GAME_TICTACTOE_HTML = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Tic-Tac-Toe</title>
  <style>
    * { box-sizing: border-box; user-select: none; }
    body {
      margin: 0; padding: 18px;
      background: #0c171b; color: #f2f7f8;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      display: flex; flex-direction: column; align-items: center;
    }
    .hdr { width: 100%; max-width: 340px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
    .mode { display: flex; gap: 8px; margin-bottom: 14px; }
    .mode button { border: 1px solid #2b4a54; background: #15282f; color: #e8f3f5; padding: 8px 14px; border-radius: 10px; font-weight: 700; }
    .mode button.active { background: #3be2b0; color: #08221b; border-color: #3be2b0; }
    .board { width: 100%; max-width: 320px; display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
    .cell {
      aspect-ratio: 1; border-radius: 16px; background: #15282f; border: 2px solid #264852;
      display: flex; align-items: center; justify-content: center; font-size: 42px; font-weight: 900;
    }
    .cell.x { color: #3be2b0; }
    .cell.o { color: #fbbf24; }
    .status { margin-top: 16px; font-size: 16px; font-weight: 700; color: #bfe0e6; }
    .rst { margin-top: 12px; background: #3be2b0; color: #08221b; border: none; border-radius: 12px; padding: 10px 22px; font-weight: 800; }
  </style>
</head>
<body>
  <div class="hdr">
    <div style="font-size:22px;font-weight:900;color:#3be2b0;">Tic-Tac-Toe</div>
    <div style="font-size:12px;color:#8cb0b8;">Offline Game</div>
  </div>
  <div class="mode">
    <button id="mAi" class="active" onclick="setMode(true)">vs Smart AI</button>
    <button id="m2p" onclick="setMode(false)">2 Players</button>
  </div>
  <div class="board" id="board"></div>
  <div class="status" id="st">Your turn (X)</div>
  <button class="rst" onclick="reset()">New Round</button>
<script>
  var b, turn, over, vsAi = true;
  var wins = [[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8],[0,4,8],[2,4,6]];
  function setMode(ai) {
    vsAi = ai;
    document.getElementById('mAi').className = ai ? 'active' : '';
    document.getElementById('m2p').className = !ai ? 'active' : '';
    reset();
  }
  function reset() {
    b = ['','','','','','','','','']; turn = 'X'; over = false;
    document.getElementById('st').textContent = vsAi ? 'Your turn (X)' : "Player X's turn";
    draw();
  }
  function winner(board) {
    for (var i=0;i<wins.length;i++) {
      var w=wins[i];
      if (board[w[0]] && board[w[0]]===board[w[1]] && board[w[0]]===board[w[2]]) return board[w[0]];
    }
    return board.indexOf('') === -1 ? 'DRAW' : null;
  }
  function tap(i) {
    if (over || b[i]) return;
    b[i] = turn;
    var w = winner(b);
    if (w) return finish(w);
    turn = turn === 'X' ? 'O' : 'X';
    if (vsAi && turn === 'O') {
      draw();
      setTimeout(aiMove, 220);
    } else {
      document.getElementById('st').textContent = "Player " + turn + "'s turn";
      draw();
    }
  }
  function aiMove() {
    if (over) return;
    var bestMove = findBestMove();
    if (bestMove !== -1) b[bestMove] = 'O';
    var w = winner(b);
    if (w) return finish(w);
    turn = 'X';
    document.getElementById('st').textContent = 'Your turn (X)';
    draw();
  }
  function findBestMove() {
    for (var p of ['O', 'X']) {
      for (var i=0;i<9;i++) if (!b[i]) {
        b[i] = p; var ok = winner(b) === p; b[i] = '';
        if (ok) return i;
      }
    }
    if (!b[4]) return 4;
    var corners = [0,2,6,8].filter(function(i){return !b[i];});
    if (corners.length) return corners[Math.floor(Math.random()*corners.length)];
    for (var i=0;i<9;i++) if (!b[i]) return i;
    return -1;
  }
  function finish(w) {
    over = true;
    document.getElementById('st').textContent = w === 'DRAW' ? "It's a Draw!" : (vsAi ? (w==='X' ? 'You Win!' : 'AI Wins!') : ('Player ' + w + ' Wins!'));
    draw();
  }
  function draw() {
    var el = document.getElementById('board'); el.innerHTML = '';
    b.forEach(function(v, i){
      var c = document.createElement('div');
      c.className = 'cell' + (v==='X' ? ' x' : v==='O' ? ' o' : '');
      c.textContent = v;
      c.onclick = function(){ tap(i); };
      el.appendChild(c);
    });
  }
  reset();
</script>
</body>
</html>
""".trimIndent()
}
