# FluidSynth Player para Android — referência funcional

## Versão fisicamente testada

**APK de referência:** build #258  
**Commit testado:** `e07c7fa1156480539f0324c475adb54e22aa09ea`  
**Build:** [GitHub Actions #258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627)  
**Artefato:** `fluidsynth-player-debug-apk`

O usuário confirmou que todos os testes realizados com esse APK foram aprovados.

## Testes físicos confirmados

- Instalação e inicialização.
- Importação e seleção de bibliotecas SF2.
- Seleção de instrumentos nos 16 canais.
- Reprodução simultânea e troca de presets.
- Entrada MIDI por USB.
- Entrada MIDI por BLE, inclusive no canal 10.
- Reprodução sem atrasos perceptíveis e sem notas presas.
- Mute e Solo.
- Volume individual dos canais.
- Volume master e Velocity.
- Reverb, Chorus e presets de efeitos.
- Rotação entre retrato e paisagem.
- Painel de efeitos responsivo em telas estreitas e largas.
- Persistência após fechar completamente e reabrir o aplicativo.

## Consolidação na branch principal

As alterações do APK testado foram integradas à branch `master` pelo PR #17.

- PR: [#17 — Consolidação da versão Android testada](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/17).
- Commit de merge: `7dc598db550074688eb628b9395a84f1c453cc79`.
- Build de integração: [GitHub Actions #44775429211](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44775429211).
- Resultado do build de integração: **sucesso**.

O build de integração inclui a preservação e correção da ação de acessibilidade dos knobs. O build #258 é o registro dos testes físicos completos; o build #44775429211 comprova a compilação da árvore consolidada.

## Regra para próximas alterações

Preservar os comportamentos físicos já confirmados. Alterações devem ser pequenas, modulares e acompanhadas de build Android. O motor FluidSynth, a renderização e o roteamento estável não devem ser modificados sem necessidade técnica demonstrada.

Uma mudança futura que afete áudio, MIDI, SoundFonts, volumes, efeitos, orientação ou acessibilidade deve receber build e teste de regressão antes de ser considerada estável.


## Alterações posteriores à referência física — 06/12/2026

As etapas seguintes foram compiladas, mas ainda aguardam testes físicos de regressão antes de serem consideradas estáveis:

- PR #56: matriz de modulação CS-80 por canal.
- PR #57: preservação dos presets SF2 com geradores relativos neutros e carregamento de SoundFont fora do mutex principal.
- PR #59: melhorias visuais do Mixer.
- PR #60: alinhamento ELF de 16 KB para as bibliotecas JNI.
- PR #61: remoção do teclado virtual e ocultação de canais vazios.
- PR #62: integração do roteamento multitimbral Java, filtros por instrumento e persistência. Build/testes físicos ainda pendentes nesta versão do documento.

O limite do multitimbral nesta fase permanece em 16 canais internos FluidSynth. Nenhuma alteração de C/C++, JNI ou renderização está incluída na PR #62.


## Atualização de arquitetura — 15/12/2026

Após a referência física #258, foram integradas novas etapas de roteamento multitimbral e refatoração da camada Android. Os controladores de navegação, layout, canais, SoundFonts, entradas MIDI, áudio, efeitos, diagnóstico, restauração, inicialização e encerramento foram separados da Activity. O PR #76 foi mesclado na branch de trabalho após testes unitários e build Debug aprovados no GitHub Actions. Esses resultados não equivalem a novos testes físicos completos. Antes de declarar a versão atual estável, repetir os testes relevantes no aparelho e nos controladores USB/BLE, com atenção especial ao roteamento multitimbral e ao ciclo de vida.


## Estado mais recente do código — 24/12/2026

A versão atual da branch `master` inclui as PRs #106 a #111, posteriores à referência física #258:

- [PR #106](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/106): proteção contra callbacks USB/BLE após desconexão, limites e validação de importação SF2 e ativação da MediaSession durante reprodução.
- [PR #107](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/107): migração para compileSdk/targetSdk 36 (Android 16).
- [PR #108](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/108): teste de regressão para Note Off após mudança de rota.
- [PR #109](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/109): proteção do Sustain compartilhado contra CC121 de outra fonte.
- [PR #110](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/110): proteção de SoundFonts usados por canais legados e partes multitimbral.
- [PR #111](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/111): bloqueio de exclusão quando a migração ou os dados de atribuição não podem ser verificados.

**Commit de referência antes da auditoria final:** `14ffa291dde8e89d4a5cb2a7822577c466fcee2d`.

As correções e a limpeza documental desta rodada serão registradas na próxima PR e neste documento após a integração.

As execuções de CI de todas essas PRs aprovaram testes unitários, compilação do APK Debug e upload do artefato. O build pós-mesclagem da `master` também foi aprovado: [execução 51681684389](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51681684389). Isso não substitui testes físicos na versão atual.

## Regressões físicas ainda necessárias

A confirmação física do APK #258 permanece válida somente para aquele build. Não considerar a versão atual integralmente validada até repetir no Galaxy A54:

- Reprodução em segundo plano com tela apagada e retomada após perda/ganho de foco.
- Notificação de mídia, Pause/Play/Stop e desconexão de fones.
- Duas fontes MIDI simultâneas, Sustain compartilhado, CC121 e desconexão durante notas.
- Roteamento de uma entrada para dois instrumentos e persistência após reiniciar o aplicativo.
- Importação, duplicação, uso e exclusão de bibliotecas SF2 após atualização.
