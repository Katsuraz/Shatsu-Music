# ECC agent routing for Shatsu Music

These nine upstream ECC agent definitions are vendored unchanged from [affaan-m/ECC at 4adeee6732a12d1540f49a4d50a38ce8c97f9a53](https://github.com/affaan-m/ECC/tree/4adeee6732a12d1540f49a4d50a38ce8c97f9a53/agents). The upstream MIT notice is in [LICENSE](LICENSE). This directory is documentation only: no hooks, external agents, service, paid model, or shell command is installed or started by these files. ChatGPT with GitHub uses the definitions as sequential review perspectives in the current session; a compatible agent runtime may load them separately if explicitly configured. Never claim independent agents ran if they did not.

## Routing and Fabric adaptations

Read the linked definition before using the role. Apply the root AGENTS.md and current user task first. Treat upstream tool names, model selections, slash commands, example shell commands and framework examples as descriptive, not permission to execute. Use only available tools and user-authorized operations; do not install packages, send repository data to external services, or mutate CI/release settings merely because an upstream example says so.

| Role | Trigger | Fabric-specific output |
| --- | --- | --- |
| [planner](agents/planner.md) | substantial feature, multi-file fix, backport | grouped scope, source evidence, tests, risks, exact target branch |
| [architect](agents/architect.md) | module boundary, rendering/audio/browser architecture | compare alternatives, thread/lifecycle ownership, shared state, compatibility |
| [docs-lookup](agents/docs-lookup.md) | unfamiliar API, mappings, dependencies, port | official Fabric/Loom/Minecraft docs or actual source; cite version and method signature; use Context7 only if available and appropriate |
| [tdd-guide](agents/tdd-guide.md) | feature or bug fix | failing reproduction when feasible, targeted Gradle self-test, relevant edge cases, manual Minecraft checklist |
| [build-error-resolver](agents/build-error-resolver.md) | compile, CI, packaging failure | exact failed job/log and first root diagnostic, minimal Java/Gradle/mappings fix, verify exact new commit; ignore TypeScript-specific examples |
| [java-reviewer](agents/java-reviewer.md) | every Java diff | game/client/render thread, mixin targets, nullability, async lifecycle, resources, version mappings; Spring/Quarkus/JPA advice only if actually relevant |
| [code-reviewer](agents/code-reviewer.md) | every code diff | severity, file/line, reproducible defect and proposed fix; review UI geometry, shared controls, regressions and performance |
| [security-reviewer](agents/security-reviewer.md) | input, browser/network, config, files, auth or dependency change | untrusted URL/path handling, cookies/tokens, origin checks, bounded operations, dependency and license risks; no unapproved scans or external transfers |
| [refactor-cleaner](agents/refactor-cleaner.md) | proven duplication or dead code | prove call sites/mixins/resources/config compatibility before removal; use existing Java tooling, not Node-only cleanup commands |

## Execution order

1. Resolve current target branch and read session state, project state, build configuration and latest CI; if failing, prioritize build-error-resolver. Use planner and docs-lookup where relevant; architect only when a design decision is needed.
2. For implementation, use tdd-guide, make the smallest coherent grouped fix, and verify relevant tests. Use the project Gradle wrapper and actual branch JDK; do not guess mappings or require an unmeasured 80% coverage number.
3. Review the actual diff with java-reviewer (Java changes), code-reviewer (all code changes), and security-reviewer when applicable. Use refactor-cleaner only when justified; rerun relevant tests after edits. Resolve serious findings before claiming readiness.
4. Check exact commit/build evidence and update existing session/project handoffs. Distinguish static review, compilation, automated tests and manual in-game testing. Do not report a role as used without having read and applied its definition; do not report a test or build as passed without evidence. Preserve current release authorization and branch rules.

## Source manifest

Pinned upstream commit: `4adeee6732a12d1540f49a4d50a38ce8c97f9a53`.
Original blob SHAs:
- planner.md — e9e282f54d5ea8dbecae31d00c8647960c089f05
- architect.md — d65bea41b09b14faeb02f1dba606ce9f16933a33
- java-reviewer.md — fbe19bf40d8e69954173af9ae545e3c6490e7da5
- build-error-resolver.md — 23be5e7c9ed26dbf3751f83eb4853c7add5612a0
- tdd-guide.md — d4f6443b8fa3b7e31d469d9b557b658f612f6077
- code-reviewer.md — 884d94ec2d45a51ba091519dbee416c7d563e3d6
- security-reviewer.md — b5c5e38d2d8c389650162afe18cfe3ab24f353ad
- refactor-cleaner.md — 093c8f6478052f3cc78072204fca957ffac82f07
- docs-lookup.md — f018ce4eb09f209760683f2ae52bfb80640f828d
- LICENSE — b832b6f642312312367c07688dc7426db40a82ed
