package com.hypercode.actions

class FindBugsAction : BaseCodeAction(
    actionName = "查找 Bug",
    promptTemplate = """
审查以下 {language} 代码，找出潜在问题和 Bug。

```{language}
{code}
```

格式：
1. 先用文字列出发现的问题，标注严重级别（致命/严重/一般/建议）
2. 对每个问题给出修复建议
3. 对有问题的代码行，用代码块展示修复前后对比
"""
)
