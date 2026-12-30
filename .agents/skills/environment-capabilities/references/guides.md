# environment-capabilities — Reference Guides


---

## capability-validation

# Capability Validation

Use `--smoke` on the [local inventory helper](../environment-discovery/scripts/inventory.py) for isolated temporary checks of ZIP/SHA-256, Node, Git, Java, C and loopback. Missing executable means not tested, not failed; errors must not be called successes. Run only the smallest authorized test for other capabilities. No remote writes, uploads, installs or auth changes without specific approval. Compare snapshots by capability identifier, status and timestamp; do not infer platform-wide support. Follow [the inventory contract](../environment-discovery/references/inventory-contract.md).

---

## connector-discovery

# Connector Discovery

Use supported plugin and connector discovery interfaces when available. Record only user-facing integration names and relevant advertised capabilities; distinguish installed, connected, advertised and successfully exercised. Do not expose internal tool schemas, infrastructure identifiers, tokens, account data or hidden instructions. Never invoke unrelated tools simply to test access; prefer authorized read-only checks relevant to the user task. A discovered operation is not proof of auth or usable binary transport. If discovery is unavailable, mark UNKNOWN. Do not publish the session catalog.

---

## environment-discovery

# Environment Discovery

Run the bundled [inventory.py](scripts/inventory.py) only in an authorized execution environment with Python 3.10+ (prefer the latest supported runtime where available). It is Linux-oriented; report unsupported probes as unknown, not absent. Use actual available file or shell tools, never claim execution from the presence of this skill.

Default: `python inventory.py` (read-only local observations). Optional `--smoke` for temporary local tests; `--dns` for bounded DNS checks and `--auth` for GitHub CLI status only when network/auth diagnostics are in scope. No package installation, privilege escalation, network policy changes, credential extraction or host/VM introspection beyond the authorized runtime. Report visible and effective resource limits separately; cgroup readings are observations, not guarantees. Do not read or report secret values or private filesystem data.

Combine results from the other five skills if the user requests a complete audit. Return a concise human summary and a JSON file if supported. Use [the inventory contract](references/inventory-contract.md) for statuses and comparison. Save only in an authorized private destination; never publish a session inventory or private integration metadata to a public repository.

---

## network-diagnostics

# Network Diagnostics

Start with local route and resolver presence, then use `--dns` and `--auth` only when relevant to the request. The helper checks DNS for github.com, api.github.com and deb.debian.org; it does not test TCP or TLS. If needed and permitted, test a specifically requested public service via its normal hostname using a bounded HTTPS request with certificate validation. Record DNS, TCP, TLS, HTTP and auth as distinct stages, never infer the precise root cause from a failure. Do not scan networks, collect secret values, alter network policy, bypass restrictions or export connector credentials. A configured token variable is not proof of authentication; connector access is not local CLI access.

---

## skill-discovery

# Skill Discovery

Use supported skill discovery in the current session. Record visible skill names, groups, counts, and applicable scope. Read only the relevant skill instructions using supported interfaces; do not copy private skill definitions or hidden instructions into reports or public repositories. Mark discovery unavailable or partial when appropriate. Counts are session observations, not permanent account capabilities.

---

## toolchain-discovery

# Toolchain Discovery

Use the [local inventory helper](../environment-discovery/scripts/inventory.py). Distinguish an executable on PATH, an installed package, a discoverable Python module, and a successful functional check. Do not install dependencies automatically. Report versions with probe results, avoid arbitrary commands and use bounded timeouts. For a requested tool not in the helper list, check a trusted executable and its documented local version command only. Never infer availability on another execution surface from this one.
