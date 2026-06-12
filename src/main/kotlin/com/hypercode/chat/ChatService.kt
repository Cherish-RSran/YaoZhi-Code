package com.hypercode.chat

import com.hypercode.api.ChatMessage
import com.hypercode.api.ProviderFactory
import com.hypercode.settings.SettingsState
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.wm.ToolWindowManager
import kotlinx.coroutines.*
import java.awt.Desktop
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.swing.JOptionPane

data class ChatSession(val title: String, val messages: List<Pair<ChatMessage, ChatMessage?>>, val time: String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")))

@Service(Service.Level.PROJECT)
class ChatService(val project: Project) : Disposable {
    private val wv = ChatWebView(project)
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val pairs = mutableListOf<Pair<ChatMessage, ChatMessage?>>()
    // msgId → Pair(prompt, response?)
    private val actions = mutableMapOf<String, Pair<String, String?>>()
    private val sessions = mutableListOf<ChatSession>()
    private var job: Job? = null
    private var cfgId = ""
    val component: javax.swing.JComponent get() = wv.component

    init {
        val s = SettingsState.instance
        cfgId = s.activeChatModelId.ifBlank { s.chatModels.firstOrNull()?.id ?: "" }
        wv.onSendMessage = { handleSend(it) }; wv.onClearChat = { newSession() }; wv.onNewSession = { newSession() }
        wv.onModelChange = { id -> cfgId = id; s.activeChatModelId = id }; wv.onRegenerate = { regenerate(it) }
        wv.onExportChat = { export() }; wv.onInsertCode = { insert(it, false) }; wv.onInsertAll = { insert(it, true) }
        wv.onOpenSettings = { ApplicationManager.getApplication().invokeLater { com.intellij.openapi.options.ShowSettingsUtil.getInstance().showSettingsDialog(project, com.hypercode.settings.SettingsConfigurable::class.java) } }
        wv.onHistory = { openHistory() }
        scope.launch { delay(200); withContext(Dispatchers.Main) { push() } }
    }

    fun newSession() {
        val all = pairs.toMutableList()
        actions.forEach { (_, v) -> val r = v.second; if (r != null) all.add(ChatMessage("user", v.first) to ChatMessage("assistant", r)) }
        if (all.isNotEmpty()) sessions.add(ChatSession(all.firstOrNull()?.first?.content?.take(40) ?: "对话", all))
        job?.cancel(); pairs.clear(); actions.clear(); wv.clear()
    }
    fun show() { ApplicationManager.getApplication().invokeLater { push(); ToolWindowManager.getInstance(project).getToolWindow("yaozhi-code Chat")?.show() } }
    fun refreshModels() { ApplicationManager.getApplication().invokeLater { push() } }

    fun actionRequest(prompt: String) {
        val aid = "a${System.currentTimeMillis()}"; actions[aid] = prompt to null
        ApplicationManager.getApplication().invokeLater { wv.addMsg("ast", "", aid) }
        scope.launch {
            try { val r = ProviderFactory.createChatProvider(SettingsState.instance.getActiveChatModel()).chat(listOf(ChatMessage("user", prompt)), SettingsState.instance.systemPrompt); actions[aid] = prompt to r; withContext(Dispatchers.Main) { wv.addMsg("ast", r, aid) } }
            catch (e: CancellationException) {} catch (e: Exception) { withContext(Dispatchers.Main) { wv.error(e.message ?: "错误") } }
        }
    }

    private fun push() { val s = SettingsState.instance; val mj = buildString { append("["); s.chatModels.forEachIndexed { i, m -> if (i > 0) append(","); append("{\"id\":\"${m.id}\",\"name\":\"${m.name}\",\"provider\":\"${m.provider}\"}") }; append("]") }; wv.loadModelList(mj, cfgId); wv.loadPhrases(s.quickPhrases) }
    private fun handleSend(userMsg: String) { val idx = pairs.size + 1; pairs.add(ChatMessage("user", userMsg) to null); val aid = "a$idx"; wv.addMsg("ast", "", aid); job?.cancel(); job = scope.launch { doStream(buildMsgs(), idx, aid) } }

    private fun regenerate(msgId: String) {
        val a = actions[msgId]
        if (a != null) { val na = "a${System.currentTimeMillis()}"; actions[na] = a.first to null; ApplicationManager.getApplication().invokeLater { wv.addMsg("ast", "", na) }; job?.cancel(); job = scope.launch { try { val p = ProviderFactory.createChatProvider(SettingsState.instance.getActiveChatModel()); val buf = StringBuilder(); p.chatStream(listOf(ChatMessage("user", a.first + "\n\n请换一种风格重新回答。")), SettingsState.instance.systemPrompt) { t -> buf.append(t); ApplicationManager.getApplication().invokeLater { wv.addToken(t) } }; withContext(Dispatchers.Main) { wv.done() } } catch (e: CancellationException) {} catch (e: Exception) { withContext(Dispatchers.Main) { wv.error(e.message ?: "错误") } } }; return }
        val idx = msgId.removePrefix("a").substringBefore("_").toIntOrNull() ?: return; if (idx < 1 || idx > pairs.size) return
        val pair = pairs[idx - 1]; pairs[idx - 1] = pair.first to null; val aid = "a${idx}_r"; wv.addMsg("ast", "", aid); job?.cancel()
        val prompt = mutableListOf<ChatMessage>(); for (i in 0 until idx - 1) { prompt.add(pairs[i].first); pairs[i].second?.let { prompt.add(it) } }; prompt.add(ChatMessage("user", pair.first.content + "\n\n请换一种风格重新回答。"))
        job = scope.launch { try { val p = ProviderFactory.createChatProvider(SettingsState.instance.getActiveChatModel()); val buf = StringBuilder(); p.chatStream(prompt, SettingsState.instance.systemPrompt) { t -> buf.append(t); ApplicationManager.getApplication().invokeLater { wv.addToken(t) } }; if (buf.isNotBlank()) pairs[idx - 1] = pair.first to ChatMessage("assistant", buf.toString()); withContext(Dispatchers.Main) { wv.done() } } catch (e: CancellationException) {} catch (e: Exception) { withContext(Dispatchers.Main) { wv.error(e.message ?: "错误") } } }
    }

    private suspend fun doStream(msgs: List<ChatMessage>, idx: Int, aid: String) { try { val p = ProviderFactory.createChatProvider(SettingsState.instance.getActiveChatModel()); val buf = StringBuilder(); p.chatStream(msgs, SettingsState.instance.systemPrompt) { t -> buf.append(t); ApplicationManager.getApplication().invokeLater { wv.addToken(t) } }; if (buf.isNotBlank()) pairs[idx - 1] = pairs[idx - 1].first to ChatMessage("assistant", buf.toString()); withContext(Dispatchers.Main) { wv.done() } } catch (e: CancellationException) {} catch (e: Exception) { withContext(Dispatchers.Main) { wv.error(e.message ?: "错误") } } }
    private fun buildMsgs() = mutableListOf<ChatMessage>().also { l -> pairs.forEach { (u, a) -> l.add(u); a?.let { l.add(it) } } }

    private fun openHistory() {
        val all = sessions.toList()
        ApplicationManager.getApplication().invokeLater {
            if (all.isEmpty()) { com.intellij.openapi.ui.Messages.showInfoMessage("暂无历史会话", "yaozhi-code"); return@invokeLater }
            val names = all.mapIndexed { i, s -> "${i + 1}. ${s.title} (${s.time})" }.toTypedArray()
            val c = JOptionPane.showInputDialog(null, "选择会话:", "历史记录", JOptionPane.QUESTION_MESSAGE, null, names, names.lastOrNull()) as? String
            if (c != null) { val idx = names.indexOf(c); if (idx >= 0 && idx < all.size) { job?.cancel(); pairs.clear(); actions.clear(); pairs.addAll(all[idx].messages); wv.clear(); pairs.forEach { (u, a) -> wv.addMsg("user", u.content); if (a != null) wv.addMsg("ast", a.content) } } }
        }
    }

    private fun export() {
        val sb = StringBuilder("# yaozhi-code\n> ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}\n\n")
        pairs.forEach { (u, a) -> sb.appendLine("## 👤").appendLine().appendLine(u.content).appendLine(); if (a != null) sb.appendLine("## yaozhi-code").appendLine().appendLine(a.content).appendLine(); sb.appendLine("---").appendLine() }
        val f = File(project.basePath ?: System.getProperty("user.home"), "yaozhi-code-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.md"); f.writeText(sb.toString())
        ApplicationManager.getApplication().invokeLater { LocalFileSystem.getInstance().refreshAndFindFileByIoFile(f)?.let { vf -> FileEditorManager.getInstance(project).openFile(vf, true) } ?: try { Desktop.getDesktop().open(f) } catch (_: Exception) {} }
    }

    private fun insert(text: String, replaceSelection: Boolean) {
        ApplicationManager.getApplication().invokeLater {
            val ed = FileEditorManager.getInstance(project).selectedTextEditor ?: return@invokeLater
            WriteCommandAction.runWriteCommandAction(project) {
                val doc = ed.document; val sel = ed.selectionModel
                val ln = doc.getLineNumber(if (sel.hasSelection()) sel.selectionStart else ed.caretModel.offset)
                val ls = doc.getLineStartOffset(ln); val le = doc.getLineEndOffset(ln)
                val indent = doc.getText(com.intellij.openapi.util.TextRange(ls, minOf(le, doc.textLength))).takeWhile { it == ' ' || it == '\t' }
                var t = text; if (indent.isNotEmpty()) t = text.lines().joinToString("\n") { if (it.isBlank()) it else indent + it }
                if (sel.hasSelection()) { doc.replaceString(sel.selectionStart, sel.selectionEnd, t) } else { val ct = ed.caretModel.offset; if (ct > 0 && doc.charsSequence[ct - 1] != '\n') t = "\n$t"; doc.insertString(ct, t) }
            }
        }
    }

    override fun dispose() { scope.cancel(); wv.dispose() }
    companion object { fun getInstance(p: Project) = p.getService(ChatService::class.java) }
}
