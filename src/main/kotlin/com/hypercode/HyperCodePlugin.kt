package com.hypercode

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity

class HyperCodePlugin : StartupActivity.Background {
    override fun runActivity(project: Project) {
        println("[yaozhi-code] Plugin started")
    }
}
