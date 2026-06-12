package com.hypercode.actions

class GenerateTestAction : BaseCodeAction(
    actionName = "生成单元测试",
    promptTemplate = """
为以下 {language} 代码生成全面的单元测试。

```{language}
{code}
```

要求：
- 使用 {language} 标准测试框架
- 覆盖正常路径、边界条件、异常情况
- 测试代码中关键位置用 # 添加简要注释
- 先简要说明测试覆盖范围，再给出代码
"""
)
