package com.hypercode.settings

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.DialogBuilder
import com.intellij.openapi.ui.DialogPanel
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.*
import kotlinx.coroutines.runBlocking
import javax.swing.*
import java.util.UUID

class SettingsConfigurable : Configurable {

    private var panel: DialogPanel? = null
    private var displayLang: JComboBox<Pair<String, String>>? = null
    private var commentLang: JComboBox<Pair<String, String>>? = null
    private var chatModelsList = mutableListOf<ChatModelConfig>()
    private var activeChatModelId = ""
    private var phrasesField: com.intellij.ui.components.JBTextArea? = null

    override fun getDisplayName() = "yaozhi-code"

    override fun createComponent(): JComponent {
        loadState()
        panel = panel {
            group("常规") {
                row("界面语言:") { displayLang = comboBox(listOf("中文" to "中文", "English" to "English")).component }
                row("生成注释语言:") { commentLang = comboBox(listOf("中文" to "中文", "English" to "English")).component }
            }
            group("对话模型（共 ${chatModelsList.size} 个）") {
                row {
                    if (chatModelsList.isEmpty()) label("暂无模型，请添加")
                    else {
                        val sb = StringBuilder()
                        chatModelsList.forEachIndexed { i, m ->
                            if (m.id == activeChatModelId) sb.append("★ 默认: ") else sb.append("  · ")
                            sb.appendLine("${m.name} | ${m.provider.uppercase()} | ${m.model}")
                        }
                        label(sb.toString())
                    }
                }
                row { button("添加模型") { addModel() }; button("设为默认") { setDefaultModel() }; button("测试") { testChatModel() }; button("删除") { delModel() } }
            }
            group("系统提示词") {
                row { textArea().bindText({ SettingsState.instance.systemPrompt }, { SettingsState.instance.systemPrompt = it }).rows(5).columns(50).comment("定义 AI 助手的行为风格和回答方式") }
            }
            group("常用语（逗号分隔）") {
                row { phrasesField = textArea().bindText({ SettingsState.instance.quickPhrases.joinToString(",") }, { SettingsState.instance.quickPhrases = it.split(",","，").map{ s -> s.trim() }.filter{ s -> s.isNotBlank() }.toMutableList() }).rows(3).columns(50).component }
            }
        }
        reset(); return panel!!
    }

    override fun isModified(): Boolean {
        val s = SettingsState.instance
        return getV(displayLang) != s.displayLanguage || getV(commentLang) != s.commentLanguage
            || activeChatModelId != s.activeChatModelId || modelsChanged() || parsePhrases() != s.quickPhrases
    }
    override fun apply() {
        val s = SettingsState.instance
        s.displayLanguage = getV(displayLang); s.commentLanguage = getV(commentLang)
        s.activeChatModelId = activeChatModelId; s.chatModels.clear(); s.chatModels.addAll(chatModelsList)
        s.quickPhrases = parsePhrases()
        try { com.intellij.openapi.project.ProjectManager.getInstance().openProjects.forEach { p -> com.hypercode.chat.ChatService.getInstance(p).refreshModels() } } catch (_: Exception) {}
    }
    override fun reset() {
        val s = SettingsState.instance
        setV(displayLang, s.displayLanguage); setV(commentLang, s.commentLanguage)
        activeChatModelId = s.activeChatModelId; chatModelsList.clear()
        chatModelsList.addAll(s.chatModels.map { ChatModelConfig(it.id,it.name,it.provider,it.apiKey,it.baseUrl,it.model) })
        phrasesField?.text = s.quickPhrases.joinToString(",")
    }
    override fun disposeUIResources() { panel = null }

    private fun getV(c: JComboBox<Pair<String,String>>?) = (c?.selectedItem as? Pair<*,*>)?.second as? String ?: ""
    private fun setV(c: JComboBox<Pair<String,String>>?, v: String) { c?.let { for(i in 0 until it.itemCount) if(it.getItemAt(i).second==v){it.selectedIndex=i;break} } }
    private fun parsePhrases() = phrasesField?.text.orEmpty().split(",","，").map{it.trim()}.filter{it.isNotBlank()}.toMutableList()
    private fun modelsChanged() = chatModelsList.size != SettingsState.instance.chatModels.size || chatModelsList.zip(SettingsState.instance.chatModels).any{(a,b)->a.name!=b.name||a.provider!=b.provider||a.model!=b.model}

    private fun loadState() { val s = SettingsState.instance; chatModelsList.clear(); chatModelsList.addAll(s.chatModels.map{ChatModelConfig(it.id,it.name,it.provider,it.apiKey,it.baseUrl,it.model)}); activeChatModelId = s.activeChatModelId }

    private fun setDefaultModel() {
        if (chatModelsList.isEmpty()) { Messages.showWarningDialog("请先添加模型", "yaozhi-code"); return }
        val names = chatModelsList.map{"${it.name} (${it.provider.uppercase()})"}.toTypedArray()
        val c = JOptionPane.showInputDialog(null, "选择默认模型:", "设置默认", JOptionPane.QUESTION_MESSAGE, null, names, names[0]) as? String ?: return
        val idx = names.indexOf(c); if (idx<0) return; activeChatModelId = chatModelsList[idx].id
    }
    private fun testChatModel() {
        if (chatModelsList.isEmpty()) { Messages.showWarningDialog("请先添加模型", "yaozhi-code"); return }
        val names = chatModelsList.map{"${it.name} (${it.provider.uppercase()})"}.toTypedArray()
        val c = JOptionPane.showInputDialog(null, "选择模型:", "测试连接", JOptionPane.QUESTION_MESSAGE, null, names, names[0]) as? String ?: return
        val idx = names.indexOf(c); if (idx<0) return; val cfg = chatModelsList[idx]
        ProgressManager.getInstance().run(object : Task.Modal(null, "测试「${cfg.name}」...", false) {
            override fun run(i: ProgressIndicator) {
                val err = runBlocking { com.hypercode.api.ProviderFactory.testConnection(cfg) }
                if (err == null) com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater { Messages.showInfoMessage("「${cfg.name}」成功！", "yaozhi-code") }
                else com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater { Messages.showErrorDialog("失败: $err", "yaozhi-code") }
            }
        })
    }
    private fun addModel() {
        val cfg = ChatModelConfig(name="",provider="openai",baseUrl="https://api.openai.com",model="")
        val r = showModelEdit("添加模型", cfg); if (r!=null) { chatModelsList.add(r); if(activeChatModelId.isBlank()) activeChatModelId=r.id }
    }
    private fun delModel() {
        if (chatModelsList.size<=1) { Messages.showWarningDialog("至少保留一个", "yaozhi-code"); return }
        val names = chatModelsList.map{"${it.name}"}.toTypedArray()
        val c = JOptionPane.showInputDialog(null,"删除:","删除",JOptionPane.WARNING_MESSAGE,null,names,names[0]) as? String?:return
        val idx = names.indexOf(c); if(idx<0)return; val r = chatModelsList.removeAt(idx)
        if(activeChatModelId==r.id && chatModelsList.isNotEmpty()) activeChatModelId=chatModelsList.first().id
    }
    private fun showModelEdit(title: String, cfg: ChatModelConfig): ChatModelConfig? {
        val nf = JTextField(cfg.name,30); val pc = JComboBox(arrayOf("OpenAI" to "openai","Anthropic" to "anthropic"))
        pc.selectedIndex = if(cfg.provider=="anthropic")1 else 0; val kf = JTextField(cfg.apiKey,30)
        val uf = JTextField(cfg.baseUrl.ifBlank{"https://api.openai.com"},30); val mf = JTextField(cfg.model,30)
        val p = JPanel().apply{layout=BoxLayout(this,BoxLayout.Y_AXIS);border=BorderFactory.createEmptyBorder(10,10,10,10)
            add(JLabel("名称:"));add(nf);add(Box.createVerticalStrut(6));add(JLabel("提供者:"));add(pc);add(Box.createVerticalStrut(6))
            add(JLabel("API Key:"));add(kf);add(Box.createVerticalStrut(6));add(JLabel("Base URL:"));add(uf);add(Box.createVerticalStrut(6))
            add(JLabel("模型名:"));add(mf);minimumSize=java.awt.Dimension(420,320)}
        val db = DialogBuilder(); db.setTitle(title); db.setCenterPanel(p); db.addOkAction(); db.addCancelAction()
        if(!db.showAndGet()) return null
        val n = nf.text.trim(); if(n.isBlank()){Messages.showWarningDialog("名称不能为空","yaozhi-code");return null}
        return ChatModelConfig(id=cfg.id.ifBlank{UUID.randomUUID().toString()},name=n,provider=(pc.selectedItem as? Pair<*,*>)?.second as? String?:"openai",apiKey=kf.text.trim(),baseUrl=uf.text.trim(),model=mf.text.trim())
    }
}
