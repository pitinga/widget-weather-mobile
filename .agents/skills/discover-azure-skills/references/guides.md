# discover-azure-skills — Reference Guides


---

## claude-code

# Steps

1. Add `azure-skills` marketplace

Run this slash command in Claude Code

```
/plugin marketplace add microsoft/azure-skills
```

2. Install the target plugin

Run this slash command in Claude Code

```
/plugin install {plugin-name}@azure-skills
```

> Note: {plugin-name} is the discovered plugin's name, not its directory name.

---

## copilot-cli

# Steps

1. Add `azure-skills` marketplace

Run this slash command in Copilot CLI

```
/plugin marketplace add microsoft/azure-skills
```

2. Install the target plugin

Run this slash command in Copilot CLI

```
/plugin install {plugin-name}@azure-skills
```

> Note: {plugin-name} is the discovered plugin's name, not its directory name.

---

## other

# Steps

1. Install each skill using `skills` package

```
npx skills@1.7.4 add https://github.com/microsoft/azure-skills/tree/main/.github/plugins/{plugin-dirname}/skills/{skill-name}
```

The skills package installs the skill into the `.agents/skills` directory, which is a universal location recognized by many agent clients.
