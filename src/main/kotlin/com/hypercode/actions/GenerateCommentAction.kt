package com.hypercode.actions

class GenerateCommentAction : BaseCodeAction(
    actionName = "生成注释",
    promptTemplate = """
为以下 {language} 代码生成注释。直接用 # 在每行代码下方添加简洁注释，然后简要说明函数/类的用途。

```{language}
{code}
```

格式：保留原代码不变，每行代码下方用 # 添加一行注释，说明该行的作用。
"""
)
