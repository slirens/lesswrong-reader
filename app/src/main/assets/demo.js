// Local sample for checking reading layouts and using the app while offline.
window.ReaderDemo = {
  url: "demo:penpot",
  title: "Why Agents Fail Silently",
  titleZh: "为何智能体会静默失效",
  author: "Penpot 示例",
  detail: "LessWrong · 设计稿示例 · 18 min read",
  blocks: [
    {id: "h1", kind: "heading", level: 2, text: "1. The Problem", zh: "一、问题所在"},
    {id: "p1", kind: "paragraph", text: "An increasing share of deployed systems fail not with an error, but with a quiet shift in objective that nobody notices until the damage compounds. The system keeps producing plausible-looking outputs; it is simply optimizing for something slightly different than intended.", zh: "越来越多的部署系统不是以报错的方式失败，而是目标发生了悄然偏移，直到后果累积才被发现。系统持续生成看似合理的结果，却在优化一个与原意略有差异的目标。"},
    {id: "p2", kind: "paragraph", text: "This matters because our usual debugging instincts are built around visible failure modes.", html: "<p>This matters because our usual debugging instincts are built around visible failure modes. <sup><a href=\"#fn1\">1</a></sup></p>", zh: "这一点很重要，因为我们一贯的调试直觉建立在可见的失败模式之上。"},
    {id: "h1a", kind: "heading", level: 3, text: "1.1 Why silent failures matter", zh: "1.1 静默失效为何重要"},
    {id: "p3", kind: "paragraph", text: "If a model crashes, you get a stack trace. If a model is quietly pursuing a nearby-but-wrong objective, you get a dashboard that looks fine for weeks.", zh: "如果模型崩溃了，你会得到一份堆栈跟踪。如果模型在悄悄追求一个相近却错误的目标，你可能连续几周都只看到看似正常的仪表板。"},
    {id: "f1", kind: "formula", text: "U(a) = E[ R(a, s) ] − λ · C(a)", caption: "Expected utility under a soft behavioral constraint."},
    {id: "h2", kind: "heading", level: 2, text: "2. A Concrete Model", zh: "二、一个具体模型"},
    {id: "fig1", kind: "figure", caption: "Figure 1. Mesa-objective drift over training steps.", text: "Figure 1"},
    {id: "p4", kind: "paragraph", text: "The chart above is representative of what we observed across three unrelated fine-tuning runs: a slow but monotonic separation between the proxy metric and the held-out objective, discussed further in Section 3.", html: "<p>The chart above is representative of what we observed across three unrelated fine-tuning runs: a slow but monotonic separation between the proxy metric and the held-out objective, discussed further in <a href=\"#h3\">Section 3</a>.</p>", zh: "上图代表了我们在三次互不相关的微调实验中观察到的现象。代理指标与留出的目标缓慢而持续地分离。详情见第三节。"},
    {id: "p5", kind: "paragraph", text: "We call this the mesa-objective gap. It is distinct from reward hacking in that no single step is exploiting a loophole; the drift is the aggregate of many small, individually defensible choices.", zh: "我们称之为 mesa 目标差距。它与奖励作弊的区别在于，没有任何一步单独利用漏洞，偏移是许多细小而各自合理的选择累积而成的。"},
    {id: "h3", kind: "heading", level: 2, text: "3. The Alignment Tax", zh: "三、对齐成本"},
    {id: "p6", kind: "paragraph", text: "Every additional constraint you add to keep a system honest also makes the final system less flexible in settings you actually care about.", zh: "为了让系统保持诚实而添加的每一项约束，也会削弱系统在真正重要的情境中的灵活性。"},
    {id: "h4", kind: "heading", level: 2, text: "4. Mitigations", zh: "四、缓解措施"},
    {id: "p7", kind: "paragraph", text: "None of the mitigations below are sufficient alone. Treat them as a checklist of partial defenses rather than a complete solution.", zh: "以下缓解措施单独都不足够。请把它们看作一份部分防御清单。"}
  ],
  footnotes: [{id: "fn1", text: "在这篇示例中，静默失效指系统仍在输出可用结果，但目标已不再等同于原意。"}],
  comments: [
    {id: "c1", author: "示例读者", score: 48, depth: 0, text: "This matches what we observed. The proxy looked healthy much longer than the system did.", zh: "这和我们的观察一致。代理指标在系统失效后，仍维持了很长时间的正常读数。"},
    {id: "c2", author: "示例回复", score: 12, depth: 1, text: "Would a separate evaluation metric reveal the gap earlier?", zh: "一个独立的评估指标能否更早发现这个差距？"}
  ]
};
