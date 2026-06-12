package com.hypercode.actions

class ExplainCodeAction : BaseCodeAction(
    actionName = "解释代码",
    promptTemplate = """
请详细解释以下 {language} 代码的功能和逻辑：

```{language}
{code}
```

格式要求：
1. 先用自然语言详细描述整体功能和逻辑流程
2. 然后逐段解释关键代码，使用 # 注释放在对应代码行的下一行
3. 注释要简洁核心（一两行即可），文字描述可以详细
"""
)
