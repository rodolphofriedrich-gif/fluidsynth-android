# Plano de validação — FluidSynth Player para Android

**Atualizado em:** 25/12/2026  
**Estado:** PRs #106–#112 integradas à `master`. O HEAD da PR #114 passou em testes unitários, Android Lint e build/upload do APK na execução [51699760026](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51699760026). Após a integração, restam somente os testes físicos da versão atual.

## Trabalho concluído em código

- [x] Ciclo de vida do motor nativo, AudioTrack, foco de áudio e serviço em segundo plano.
- [x] Tratamento de desconexões USB/BLE e liberação de notas por origem.
- [x] Roteamento multitimbral: uma entrada MIDI pode acionar vários instrumentos e um instrumento pode receber várias entradas.
- [x] Rastreamento de Note On/Off por origem e destino original, mesmo após mudança de rota.
- [x] Sustain compartilhado entre fontes, CC121, CC120, CC123 e Panic.
- [x] Filtros independentes de Program Change e Control Change por instrumento.
- [x] Mixer com Mute independente e Solo exclusivo.
- [x] Gestão e persistência de bibliotecas SF2, importação com limite de 512 MiB, margem de espaço livre e validação RIFF/SFBK.
- [x] Proteção contra exclusão de SF2 atribuído a canais legados ou partes multitimbral, inclusive partes desativadas.
- [x] Bloqueio de exclusão quando os snapshots de atribuição não podem ser lidos.
- [x] Serialização entre importação, listagem, carregamento e exclusão de SF2.
- [x] Limpeza de cópias temporárias de importações abandonadas.
- [x] Migração para compileSdk/targetSdk 36 (Android 16).
- [x] Compatibilidade com API mínima 23 para callbacks MIDI e ações de acessibilidade.
- [x] Otimização de alocações repetidas nos knobs e faders.
- [x] Ícone do aplicativo e regras explícitas para impedir backup/transferência de dados privados.
- [x] Remoção de 33 recursos de texto sem uso e de um protótipo Kotlin abandonado fora do módulo Android ativo.
- [x] README, arquitetura, baseline, roadmap, contribuição e inventário de limpeza atualizados.
- [x] Filtros MIDI padrão e Program Change habilitados para partes legadas, com preservação de filtros personalizados.
- [x] Restauração dos CCs e da faixa de Pitch Bend persistidos após a restauração das partes.
- [x] Reinício de sessão de áudio permitido somente após a limpeza do Stop explícito.
- [x] Bank Select MSB isolado redefine LSB para zero.
- [x] Metadados de presets lidos diretamente do chunk `phdr`, sem carregar as amostras em um segundo sintetizador.
- [x] Carregamento de SF2 realizado em um sintetizador de preparação fora do mutex de renderização; o carregador é mantido vivo até o encerramento do motor para suportar descarregamento adiado.
- [x] Remoção do script Prefab quebrado e proteção dos diretórios upstream opcionais no CMake.

## Cobertura automatizada

- [x] Uma nota sustentada recebe Note Off no destino original mesmo após mudança de rota.
- [x] Um instrumento recebe notas de múltiplos canais de entrada.
- [x] Fontes diferentes não interrompem notas umas das outras.
- [x] Sustain só é liberado quando seu último proprietário o solta ou desconecta.
- [x] CC121 de uma fonte não cancela o Sustain mantido por outra.
- [x] CC120 não silencia notas pertencentes a outra fonte.
- [x] CC123 não interrompe notas pertencentes a outra fonte.
- [x] Panic libera notas e Sustain.
- [x] Exclusão de SF2 considera canais legados e partes multitimbral, inclusive desativadas.
- [x] Exclusão é bloqueada quando os dados de atribuição estão ausentes, incompletos ou ilegíveis.
- [x] Cabeçalhos SF2 RIFF/SFBK inválidos, não-SF2 e truncados são rejeitados.
- [x] Android Lint incorporado ao CI; as correções de API23 e compatibilidade foram validadas.
- [x] O CI do commit anterior executou testes unitários, Android Lint, build Debug e upload do APK com sucesso.
- [x] CI do HEAD final: testes unitários, Android Lint, build Debug e upload do APK aprovados ([execução 51699760026](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51699760026)).

## Builds de referência

| PR | Alteração | Execução |
|---|---|---|
| [#106](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/106) | Corridas de desconexão USB/BLE, importação SF2 e MediaSession | [51428665832](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51428665832) |
| [#107](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/107) | Migração para Android 16 / API 36 | [51461531904](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51461531904) |
| [#108](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/108) | Nota sustentada durante troca de rota MIDI | [51677488280](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51677488280) |
| [#109](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/109) | CC121 e propriedade de Sustain | [51680172843](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51680172843) |
| [#110](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/110) | Proteção de exclusão de SF2 | [51680518032](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51680518032) |
| [#111](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/111) | Segurança da migração e snapshots de atribuição | [51681451543](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51681451543) |
| [#112](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/112) | Roadmap e baseline de validação | [51681915753](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51681915753) |
| [#113](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/113) | Auditoria final, proteção SF2, API23, lint e limpeza | [51686940575](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51686940575) |
| [#114](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/114) | Filtros MIDI, recuperação de sessão, restauração de CCs e carregamento SF2 fora do mutex | [51699760026](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51699760026) — aprovado |

## Testes físicos históricos — APK #258

O usuário confirmou a aprovação dos testes realizados com o APK #258. Esses resultados são históricos e não validam automaticamente a versão atual:

- [x] Instalação e inicialização.
- [x] Importação de bibliotecas SF2 e seleção de presets.
- [x] 16 canais independentes e reprodução simultânea.
- [x] Entrada USB MIDI e BLE MIDI.
- [x] Ausência de atrasos perceptíveis e de notas presas.
- [x] Mute, Solo, volumes individuais e volume master.
- [x] Reverb, Chorus e presets.
- [x] Rotação retrato/paisagem e painel responsivo.
- [x] Persistência após fechar e reabrir o aplicativo.

Referência: [execução #258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627), commit `e07c7fa1156480539f0324c475adb54e22aa09ea`.

## Testes físicos pendentes — versão atual

Executar a bateria completa no Galaxy A54 e nos controladores disponíveis. O checklist detalhado está em [PHYSICAL_VALIDATION_CHECKLIST.md](PHYSICAL_VALIDATION_CHECKLIST.md).

- [ ] Reprodução com tela apagada, retomada após perda de foco e controles da notificação.
- [ ] Desconexão/reconexão de fones, USB e BLE durante notas e Sustain.
- [ ] Duas fontes MIDI simultâneas, notas compartilhadas e liberação independente.
- [ ] CC120, CC121, CC123 e Panic no aparelho.
- [ ] Uma entrada acionando dois instrumentos; mais de uma entrada para o mesmo instrumento.
- [ ] Mute/Solo, volume, filtros e persistência após reinicialização.
- [ ] Importação de SF2 válido, grande, duplicado, inválido e truncado.
- [ ] Durante a carga de SF2 grande, manter áudio ativo e confirmar ausência de ruído ou interrupção.
- [ ] Listar presets de SF2 grandes e confirmar ausência de pico de memória.
- [ ] Bloqueio de exclusão de bibliotecas em uso e exclusão de bibliotecas livres.
- [ ] Migração de dados de instalações anteriores.
- [ ] Rotação, painel de efeitos e acessibilidade dos knobs/faders com TalkBack.

## Decisão sobre Velocity

- O controle global Velocity do cabeçalho e sua persistência foram removidos após a retirada do teclado virtual.
- A Velocity original dos eventos Note On recebidos por USB/BLE continua sendo encaminhada ao sintetizador.
- As curvas de resposta por canal permanecem independentes e não são confundidas com um controle global.

## Critério de estabilidade

Não considerar uma alteração pronta apenas porque compilou. Registrar separadamente os testes unitários, Android Lint, build APK e testes físicos. Preservar o mutex que serializa chamadas ao sintetizador ativo. Operações demoradas de leitura/carregamento SF2 devem ocorrer no sintetizador de preparação, fora do mutex de renderização; o loader deve permanecer válido até a liberação de amostras pendentes.
