package com.hypercode.chat

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory

/**
 * 聊天工具窗口工厂
 */
class ChatToolWindowFactory : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val chatService = ChatService.getInstance(project)
        val content = ContentFactory.getInstance().createContent(chatService.component, "Chat", false)
        toolWindow.contentManager.addContent(content)
        // 每次窗口被选中时推送模型列表
        toolWindow.addContentManagerListener(object : com.intellij.ui.content.ContentManagerListener {
            override fun selectionChanged(event: com.intellij.ui.content.ContentManagerEvent) {
                if (event.operation == com.intellij.ui.content.ContentManagerEvent.ContentOperation.add) {
                    chatService.show()
                }
            }
        })
        chatService.show()
    }
}
