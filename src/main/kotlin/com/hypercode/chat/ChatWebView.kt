package com.hypercode.chat

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefJSQuery
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import javax.swing.JComponent

class ChatWebView(private val project: Project) {

    private val browser = JBCefBrowser()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Suppress("DEPRECATION") private val jsQuery = JBCefJSQuery.create(browser)
    val component: JComponent get() = browser.component

    var onSendMessage: ((String) -> Unit)? = null; var onClearChat: (() -> Unit)? = null
    var onNewSession: (() -> Unit)? = null; var onModelChange: ((String) -> Unit)? = null
    var onRegenerate: ((String) -> Unit)? = null; var onExportChat: (() -> Unit)? = null
    var onOpenSettings: (() -> Unit)? = null; var onInsertCode: ((String) -> Unit)? = null
    var onInsertAll: ((String) -> Unit)? = null; var onHistory: (() -> Unit)? = null

    init {
        jsQuery.addHandler { msg ->
            try {
                val obj = json.parseToJsonElement(msg).jsonObject
                when (obj["action"]?.jsonPrimitive?.contentOrNull) {
                    "send_message" -> onSendMessage?.invoke(obj["content"]?.jsonPrimitive?.contentOrNull ?: "")
                    "clear_chat" -> onClearChat?.invoke(); "new_session" -> onNewSession?.invoke()
                    "model_change" -> onModelChange?.invoke(obj["modelId"]?.jsonPrimitive?.contentOrNull ?: "")
                    "regenerate" -> onRegenerate?.invoke(obj["msgId"]?.jsonPrimitive?.contentOrNull ?: "")
                    "export" -> onExportChat?.invoke(); "settings" -> onOpenSettings?.invoke()
                    "insert_code" -> onInsertCode?.invoke(obj["code"]?.jsonPrimitive?.contentOrNull ?: "")
                    "insert_all" -> onInsertAll?.invoke(obj["text"]?.jsonPrimitive?.contentOrNull ?: "")
                    "history" -> onHistory?.invoke()
                }
            } catch (_: Exception) {}
            null
        }
        val bg = try { val c=com.intellij.openapi.editor.colors.EditorColorsManager.getInstance().globalScheme.defaultBackground; "rgb(${c.red},${c.green},${c.blue})" } catch (_:Exception) { "rgb(30,30,46)" }
        browser.loadHTML(buildHtml(bg))
    }

    fun loadModelList(j: String, a: String) { exec("loadModels('${esc(j)}','${esc(a)}');") }
    fun loadPhrases(p: List<String>) { exec("loadPhrases([${p.joinToString(","){"'${esc(it)}'"}}]);") }
    fun addMsg(role: String, content: String, id: String = "") { exec("addMsg('$role','${esc(content)}','$id');") }
    fun addToken(t: String) { exec("addToken('${esc(t)}');") }
    fun done() { exec("doneStream();") }; fun error(m: String) { exec("showErr('${esc(m)}');") }
    fun clear() { exec("clearMsgs();") }; fun dispose() { jsQuery.dispose(); browser.dispose() }

    private fun exec(c: String) { ApplicationManager.getApplication().invokeLater { browser.cefBrowser.executeJavaScript(c, browser.cefBrowser.url, 0) } }
    private fun esc(s: String) = s.replace("\\","\\\\").replace("'","\\'").replace("\n","\\n").replace("\r","\\r")

    private fun buildHtml(bg: String) = """
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI','Microsoft YaHei',sans-serif;background:${bg};color:#cdd6f4;height:100vh;display:flex;flex-direction:column;font-size:13px;overflow:hidden}
#bar{display:flex;align-items:center;gap:4px;padding:5px 10px;background:rgba(0,0,0,.15);border-bottom:1px solid rgba(255,255,255,.06);flex-shrink:0}
#bar button{background:rgba(255,255,255,.06);color:#a6adc8;border:1px solid rgba(255,255,255,.08);padding:4px 10px;border-radius:4px;cursor:pointer;font-size:11px;white-space:nowrap}
#bar button:hover{background:rgba(255,255,255,.12);color:#cdd6f4}
#bar .sep{width:1px;height:18px;background:rgba(255,255,255,.1);margin:0 4px}
#msgs{flex:1;overflow-y:auto;padding:12px;min-height:60px}
#ft{flex-shrink:0;border-top:1px solid rgba(255,255,255,.06);background:rgba(0,0,0,.15);padding:6px 10px}
#ftr{display:flex;gap:6px;align-items:center;margin-bottom:5px;flex-wrap:wrap}
select{background:rgba(255,255,255,.06);color:#cdd6f4;border:1px solid rgba(255,255,255,.1);padding:4px 8px;border-radius:4px;font-size:12px;cursor:pointer;outline:none}
select option{background:#1e1e2e;color:#cdd6f4}
#msel{min-width:140px}#psel{flex:1;max-width:200px}
select:focus option:checked{background:rgba(137,180,250,.3)}
#ir{display:flex;gap:8px}
#inp{flex:1;background:rgba(255,255,255,.05);color:#cdd6f4;border:1px solid rgba(255,255,255,.1);padding:8px 12px;border-radius:8px;resize:none;min-height:34px;max-height:100px;font-family:inherit;font-size:13px;outline:none}
#inp:focus{border-color:#89b4fa}
#sbtn{background:#89b4fa;color:#1e1e2e;border:none;padding:8px 16px;border-radius:8px;cursor:pointer;font-weight:600;font-size:13px}
#sbtn:hover{background:#74c7ec}#sbtn:disabled{background:rgba(255,255,255,.08);color:#6c7086;cursor:not-allowed}
.msg{margin-bottom:14px;display:flex;flex-direction:column}
.msg.user{align-items:flex-end}
.msg.user .bbl{background:rgba(14,99,156,.5);margin-left:10%;border-radius:12px 4px 12px 12px;color:#fff}
.msg.ast .bbl{background:rgba(45,45,45,.5);margin-right:6%;border-radius:4px 12px 12px 12px;border:1px solid rgba(255,255,255,.06)}
.bbl{padding:10px 14px;line-height:1.55;font-size:13px;word-wrap:break-word;white-space:pre-wrap;max-width:90%}
.acts{display:flex;gap:4px;margin-top:6px;opacity:0;transition:opacity .15s;padding-left:2px}
.msg:hover .acts{opacity:1}
.acts button{background:rgba(255,255,255,.04);color:#a6adc8;border:1px solid rgba(255,255,255,.06);padding:2px 8px;border-radius:3px;cursor:pointer;font-size:10px}
.acts button:hover{background:rgba(255,255,255,.1);color:#cdd6f4}
.err{color:#f38ba8;padding:10px 14px;background:rgba(69,39,58,.8);border-radius:8px;margin-bottom:12px}
.cb{margin:8px 0;background:rgba(0,0,0,.35);border-radius:6px;overflow:hidden;border:1px solid rgba(255,255,255,.06)}
.cbh{display:flex;justify-content:space-between;padding:3px 10px;background:rgba(0,0,0,.25);font-size:10px;color:#888}
.cbh .l{font-weight:600;text-transform:uppercase}
.cbh .bc button{background:rgba(255,255,255,.06);color:#a6adc8;border:none;padding:1px 6px;border-radius:3px;cursor:pointer;font-size:10px;margin-left:4px}
.cbh .bc button:hover{background:rgba(255,255,255,.15);color:#fff}
.cb pre{padding:8px 12px;overflow-x:auto;font-family:'JetBrains Mono','Consolas',monospace;font-size:12px;line-height:1.5}
.cb code{font-family:'JetBrains Mono','Consolas',monospace;font-size:12px}
::-webkit-scrollbar{width:6px}::-webkit-scrollbar-track{background:transparent}::-webkit-scrollbar-thumb{background:rgba(255,255,255,.08);border-radius:3px}
</style></head><body>

<div id="bar">
  <button onclick="newSess()">＋ 新对话</button><span class="sep"></span>
  <button onclick="act('history')">📋 历史</button><span class="sep"></span>
  <button onclick="act('settings')">⚙ 设置</button>
  <button onclick="act('export')">📥 导出</button>
</div>

<div id="msgs"><div class="msg ast"><div class="bbl">👋 <b>YaoZhi</b> AI 编程助手</div></div></div>

<div id="ft">
  <div id="ftr">
    <select id="msel" onchange="onModel()"><option>加载中...</option></select>
    <select id="psel" onchange="onPhrase()"><option value="">💬 常用语</option></select>
  </div>
  <div id="ir">
    <textarea id="inp" placeholder="输入消息... (Enter 发送, Shift+Enter 换行)" rows="1"></textarea>
    <button id="sbtn" onclick="send()">发送</button>
  </div>
</div>

<script>
window.sendToKotlin=function(m){${jsQuery.inject("m")}}
function act(a,d){sendToKotlin(JSON.stringify(d?Object.assign({action:a},d):{action:a}))}
var w=false,ml=[],aid='',lastAid='',mn=0

function loadModels(j,a){try{ml=JSON.parse(j);aid=a;var s=document.getElementById('msel');s.innerHTML='';ml.forEach(function(m){var o=document.createElement('option');o.value=m.id;o.textContent=m.name;if(m.id===aid)o.selected=true;s.appendChild(o)})}catch(e){}}
function onModel(){var v=document.getElementById('msel').value;if(v!==aid)act('model_change',{modelId:v})}
function loadPhrases(p){var s=document.getElementById('psel');s.innerHTML='<option value="">💬 常用语</option>';p.forEach(function(t){s.innerHTML+='<option value="'+t+'">'+t.substring(0,35)+'</option>'})}
function onPhrase(){var s=document.getElementById('psel');if(s.value){document.getElementById('inp').value=s.value;s.value=''}}

function send(){if(w)return;var i=document.getElementById('inp');var m=i.value.trim();if(!m)return;addMsg('user',m);i.value='';i.style.height='auto';w=true;document.getElementById('sbtn').disabled=true;act('send_message',{content:m})}
function newSess(){if(w)return;clearMsgs();act('new_session')}

function addMsg(role,content,id){
    var ms=document.getElementById('msgs')
    var ex=id?document.getElementById(id):null
    if(ex){ex.setAttribute('dr',content);ex.innerHTML=role==='ast'?'<div class="bbl">'+fmt(content)+'</div>'+astActs(id):'';w=false;document.getElementById('sbtn').disabled=false;return}
    var d=document.createElement('div');var nid=id||('m'+ ++mn)
    if(role==='user'){d.className='msg user';d.id=nid;d.innerHTML='<div class="bbl">'+fmt(content)+'</div>';w=false;document.getElementById('sbtn').disabled=false}
    else if(role==='ast'&&content===''){d.className='msg ast';d.id=nid;lastAid=nid;d.innerHTML='<div class="bbl" style="color:#a6adc8;font-style:italic">正在思考...</div>'}
    else{d.className='msg ast';d.id=nid;d.innerHTML='<div class="bbl">'+fmt(content)+'</div>'+astActs(nid);w=false;document.getElementById('sbtn').disabled=false}
    ms.appendChild(d);ms.scrollTop=ms.scrollHeight
}
function astActs(nid){return '<div class="acts"><button onclick="copyMsg(\''+nid+'\')">📋复制</button><button onclick="act(\'regenerate\',{msgId:\''+nid+'\'})">🔄重新生成</button><button onclick="act(\'insert_all\',{text:getMsgText(\''+nid+'\')})">📄插入全部</button></div>'}
function addToken(t){var e=document.getElementById(lastAid);if(!e)return;var raw=e.getAttribute('dr')||'';raw+=t;e.setAttribute('dr',raw);e.innerHTML='<div class="bbl">'+fmt(raw)+'</div>'+astActs(lastAid);w=false;document.getElementById('sbtn').disabled=false;e.parentElement.scrollTop=e.parentElement.scrollHeight}
function doneStream(){w=false;document.getElementById('sbtn').disabled=false}
function showErr(m){var ms=document.getElementById('msgs');var d=document.createElement('div');d.className='err';d.textContent=m;ms.appendChild(d);w=false;document.getElementById('sbtn').disabled=false}
function clearMsgs(){document.getElementById('msgs').innerHTML='';w=false;document.getElementById('sbtn').disabled=false}
function copyMsg(id){var e=document.getElementById(id);if(!e)return;navigator.clipboard.writeText(e.getAttribute('dr')||e.querySelector('.bbl').textContent||'')}
function getMsgText(id){var e=document.getElementById(id);return e?(e.getAttribute('dr')||e.querySelector('.bbl').textContent||''):''}

function fmt(text){
    if(!text)return''
    text=text.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
    text=text.replace(/```(\w*)\n?([\s\S]*?)```/g,function(_,lang,code){var l=lang||'code';var c=code.trim().replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');var esc=code.trim().replace(/\\/g,'\\\\').replace(/'/g,"\\'").replace(/"/g,'&quot;').replace(/\n/g,'\\n');return '<div class="cb"><div class="cbh"><span class="l">'+l+'</span><span class="bc"><button onclick="navigator.clipboard.writeText(\''+esc+'\')">📋复制</button><button onclick="act(\'insert_code\',{code:\''+esc+'\'})">📥插入</button></span></div><pre><code>'+c+'</code></pre></div>'})
    text=text.replace(/`([^`]+)`/g,'<code style="background:rgba(255,255,255,.06);padding:1px 5px;border-radius:3px;font-family:monospace;font-size:12px;color:#fab387">$1</code>')
    text=text.replace(/\n/g,'<br>');return text
}


document.getElementById('inp').onkeydown=function(e){if(e.key==='Enter'&&!e.shiftKey){e.preventDefault();send()}}
document.getElementById('inp').oninput=function(){this.style.height='auto';this.style.height=Math.min(this.scrollHeight,100)+'px'}
// 下拉框在底部时只影响当前点击的select
document.querySelectorAll('select').forEach(function(s){
  s.addEventListener('mousedown',function(e){
    var el=e.target; if(el.tagName!=='SELECT')return
    var rect=el.getBoundingClientRect()
    if(rect.bottom > window.innerHeight * 0.6 && el.options.length > 1){
      el.size=Math.min(el.options.length, 8)
    }
  })
  s.addEventListener('change',function(e){e.target.size=0})
  s.addEventListener('blur',function(e){e.target.size=0})
})
</script></body></html>
""".trimIndent()
}
