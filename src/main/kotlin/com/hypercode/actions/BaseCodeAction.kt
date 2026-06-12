package com.hypercode.actions

import com.hypercode.chat.ChatService
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.wm.ToolWindowManager

abstract class BaseCodeAction(
    private val actionName: String,
    private val promptTemplate: String
) : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val project = e.project ?: return
        val selected = editor.selectionModel.selectedText ?: ""
        if (selected.isBlank()) return

        val file = FileDocumentManager.getInstance().getFile(editor.document)
        val lang = when { file?.name?.endsWith(".kt") == true -> "Kotlin"; file?.name?.endsWith(".java") == true -> "Java"; file?.name?.endsWith(".py") == true -> "Python"; else -> "" }

        val chat = ChatService.getInstance(project)
        // 打开对话窗口
        ApplicationManager.getApplication().invokeLater {
            ToolWindowManager.getInstance(project).getToolWindow("yaozhi-code Chat")?.show { chat.show() }
        }
        // 静默发送 API 请求，结果回显在对话窗口
        chat.actionRequest(promptTemplate.replace("{code}", selected).replace("{language}", lang))
    }

    override fun update(e: AnActionEvent) { e.presentation.isEnabled = e.getData(CommonDataKeys.EDITOR)?.selectionModel?.hasSelection() == true }
}
