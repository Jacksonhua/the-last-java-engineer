# Use one task per feature branch with human approval gates

> 中文版本：[0008-human-gated-task-branches.zh-CN.md](0008-human-gated-task-branches.zh-CN.md)

The project delivers each milestone as a sequence of independently reviewable tasks. Each task uses its own feature branch and pull request created from the latest `origin/main`; all task branches are pushed, and merged remote branches are retained by default.

Implementation may be delegated to subagents, but the main agent performs technical review and the human provides the final approval. Work stops after every task. The next task cannot begin, and the feature branch cannot merge into `main`, until the human explicitly approves it. Milestone-level long-lived feature branches are not the normal delivery unit.

The existing `phase-0-foundation` branch predates this decision. The human explicitly approved completing M0 on that branch as a one-time milestone exception. It must not be used for M1 or later milestones; from M1 onward, every task uses its own feature branch and pull request.

Phase 1 is an explicit automatic execution exception: each task keeps its own branch and pull request, but after independent main-agent review and successful hosted Java 8 CI, the main agent may merge the task and continue immediately. The exception ends when Phase 1 is complete; human approval gates resume before Phase 2.
