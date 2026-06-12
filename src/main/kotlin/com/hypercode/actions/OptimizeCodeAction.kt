package com.hypercode.actions

class OptimizeCodeAction : BaseCodeAction(
    actionName = "优化代码",
    promptTemplate = """
优化以下 {language} 代码。

```{language}
{code}
```

格式：
1. 先简要说明优化了哪些方面（性能/可读性/健壮性等）
2. 给出优化后的完整代码
3. 关键改动处用 # 注释说明为什么这样改
"""
)
