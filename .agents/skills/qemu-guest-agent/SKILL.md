---
name: qemu-guest-agent
description: >-
  Automate and manage QEMU/KVM virtual machines via libvirt and QEMU Guest Agent (QGA): verified command execution, file transfer, VM lifecycle, and Linux/Windows VM CI automation. Use when interacting with KVM/QEMU VMs or QGA.
---

# QEMU Guest Agent

## Regra obrigatória
A VM local do ChatGPT é apenas plano de controle. Não instale, execute, procure binários ou teste QEMU, QGA, libvirt, virsh, KVM ou TCG nela; a inviabilidade local já foi estabelecida. Não use sudo, containers locais ou alterações de permissões como alternativa.

1. Identifique um mecanismo externo autorizado para criar/operar uma VM de trabalho Linux.
2. Provisione essa VM externa e verifique sua identidade, permissões e capacidade de virtualização.
3. Somente nela, instale QEMU/libvirt. Crie a VM guest e instale QGA no guest, não na VM do ChatGPT.
4. Valide o canal QGA e execute testes somente no ambiente externo autorizado, com limites, integridade e limpeza segura.
5. Se não houver mecanismo autorizado, responda BLOCKED_EXTERNAL_VM; não tente a alternativa local, não alegue execução e não contrate recursos pagos.

Antes de qualquer operação real, leia o [guia completo](references/workflow.md) e as referências pertinentes. Se não conseguir carregar estas instruções ou referências necessárias, informe BLOCKED_SKILL_LOAD e não execute operações QEMU. Testes offline de texto e mocks são permitidos. Para um teste de carregamento, confirme apenas a regra de ambiente, sem comandos de infraestrutura.
