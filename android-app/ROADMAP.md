# Plano de validação — FluidSynth Player para Android

**Atualizado em:** 24/12/2026  
**Estado:** PRs #106–#112 integradas à `master`. A auditoria final de código e a limpeza documental estão em andamento; os testes físicos da versão atual serão a última etapa.

## Fases implementadas

- [x] Estabilidade do ciclo de vida do motor e tratamento de desconexões.
- [x] Separação de JNI, AudioTrack e thread de renderização.
- [x] Roteamento MIDI comum para USB e BLE, com rastreamento por origem.
- [x] Roteamento multitimbral Java: uma entrada pode acionar vários instrumentos e cada instrumento pode receber várias entradas.
- [x] Filtros independentes de Program Change e Control Change por instrumento.
- [x] Integridade MIDI, Program Change, Bank Select, Aftertouch e gestão de SoundFonts.
- [x] Tela MIDI e seleção de instrumentos por canal.
- [x] Mixer: Mute, Solo, volume master e volume individual.
- [x] Gestão de bibliotecas SF2 e persistência.
- [x] Importação SF2 com limite de tamanho, verificação de espaço livre e validação estrutural RIFF/sfbk.
- [x] Proteção contra exclusão de SoundFonts atribuídos a canais legados ou partes multitimbral; exclusão bloqueada se os dados de atribuição não puderem ser verificados.
- [x] Proteção de callbacks USB/BLE após desconexão e sincronização do encerramento BLE.
- [x] Migração do projeto para compileSdk/targetSdk 36 (Android 16).
- [x] Regressão automatizada para troca de rota com nota sustentada e CC121 entre fontes MIDI.
- [x] Efeitos globais Reverb e Chorus com presets.
- [x] Interface responsiva, rotação e painel de efeitos.
- [x] Acabamento de navegação e acessibilidade.

## Testes físicos históricos — APK #258

O usuário confirmou que todos os testes realizados com o APK #258 foram aprovados. Esses resultados são históricos e não validam automaticamente a versão atual:

- [x] Instalação e inicialização.
- [x] Importação de bibliotecas SF2 e seleção de presets.
- [x] 16 canais independentes e reprodução simultânea.
- [x] Entrada USB MIDI.
- [x] Entrada BLE MIDI, inclusive no canal 10.
- [x] Ausência de atrasos perceptíveis e de notas presas.
- [x] Mute, Solo e volumes individuais.
- [x] Volume master; sem controle global de Velocity no cabeçalho.
- [x] Reverb, Chorus e presets.
- [x] Rotação retrato/paisagem.
- [x] Painel responsivo de efeitos.
- [x] Persistência após fechar e reabrir o aplicativo.

## Builds de referência

| PR | Alteração validada por CI | Execução |
|---|---|---|
| [#106](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/106) | Corridas de desconexão USB/BLE, limite/validação de importação SF2 e ativação da MediaSession | [51428665832](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51428665832) |
| [#107](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/107) | Migração para Android 16 / API 36 | [51461531904](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51461531904) |
| [#108](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/108) | Teste de nota sustentada durante troca de rota MIDI | [51677488280](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51677488280) |
| [#109](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/109) | CC121 não cancela Sustain mantido por outra fonte | [51680172843](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51680172843) |
| [#110](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/110) | Exclusão de SF2 considera partes multitimbral e falha de leitura | [51680518032](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51680518032) |
| [#111](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/111) | Segurança da migração e snapshots de atribuição SF2 | [51681451543](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51681451543) |
| `master` | Build pós-mesclagem de #111 | [51681684389](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51681684389) |


| Build | Commit | Resultado |
|---|---|---|
| [#258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627) | `e07c7fa1156480539f0324c475adb54e22aa09ea` | APK usado nos testes físicos; todos aprovados pelo usuário |
| [#44775429211](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44775429211) | `788699cf3fe4061cb9e60ed162e5e4a7d6dc4b96` | Build de integração concluído com sucesso após preservar a acessibilidade dos knobs |

O build #44775429211 comprova a compilação da árvore consolidada. O APK #258 é o registro da rodada de testes físicos completa. Mudanças futuras que afetem comportamento devem receber novos testes de regressão.

## Cobertura automatizada adicionada em dezembro de 2026

- [x] Uma nota sustentada recebe Note Off no destino original mesmo após a rota mudar.
- [x] CC121 de uma fonte não cancela o Sustain que outra fonte ainda mantém no mesmo destino.
- [x] CC121 continua sendo encaminhado quando não há outro proprietário de Sustain.
- [x] Exclusão de SF2 detecta atribuições legadas e partes personalizadas, inclusive desativadas.
- [x] Exclusão é bloqueada quando os dados de partes ou canais legados não podem ser inspecionados.

## Validação multitimbral pendente

- [ ] Uma entrada MIDI aciona dois instrumentos distintos simultaneamente.
- [ ] Cada instrumento mantém volume, Mute/Solo, preset e edição independentes.
- [ ] Um instrumento responde a mais de um canal de entrada.
- [ ] Note Off, Sustain, CC120/121/123 e desconexão não deixam notas presas.
- [ ] Program Change permanece bloqueado por padrão e funciona somente quando autorizado para a parte.
- [ ] Filtros CC por instrumento respeitam CC 102–117 reservados ao CS-80.
- [ ] As rotas e filtros persistem após fechar e reabrir o aplicativo.

## Refatoração e validação de arquitetura — 15/12/2026

As etapas de extração dos controladores de navegação, SoundFonts, canais, entradas MIDI, áudio, efeitos, layout, diagnósticos, roteamento, restauração, inicialização e encerramento foram integradas à branch de trabalho. A etapa mais recente é o PR #76, que centraliza o encerramento coordenado da Activity. Os workflows correspondentes executaram testes unitários, build Debug e upload do APK com sucesso. Isso comprova a compilação, não a validação física de todos os fluxos após as refatorações.

## Verificações não físicas concluídas nesta rodada

- [x] Revisão da exclusão de SoundFonts contra partes multitimbral e canais legados.
- [x] Bloqueio de exclusão quando os dados de atribuição estão ausentes, incompletos ou ilegíveis.
- [x] Serialização entre listagem/carregamento SF2 e exclusão do arquivo.
- [x] Remoção do protótipo Kotlin obsoleto que não pertence ao módulo Gradle ativo.
- [x] Atualização do README, arquitetura, baseline e inventário de arquivos do repositório.

## Próximas verificações recomendadas

- Testar no Galaxy A54 a reprodução com tela apagada, pausa/retomada por foco de áudio e controles da notificação.
- Desconectar/reconectar USB e BLE durante notas e Sustain; repetir com duas fontes simultâneas.
- Alterar rotas com notas e pedal sustentados; validar CC120, CC121, CC123 e Panic.
- Importar SF2 grande, arquivo inválido, arquivo truncado e arquivo duplicado; confirmar mensagens e integridade da biblioteca.
- Tentar excluir SF2 usado em canal legado, parte personalizada, parte desativada e biblioteca sem atribuições.
- Verificar a migração de instalações anteriores e a persistência das rotas após atualização.

- Repetir os testes físicos de áudio em segundo plano, foco, notificação e fones.
- Repetir os testes físicos de USB/BLE, múltiplas fontes, Sustain, CC120/121/123 e Panic.
- Validar fisicamente o roteamento de uma entrada para dois instrumentos e a persistência das rotas.
- Validar fisicamente importação, duplicação, uso, exclusão e migração de bibliotecas SF2.
- Verificar a ação de acessibilidade dos knobs com TalkBack/controle de acessibilidade.

## Critério de estabilidade

Não considerar uma alteração pronta apenas porque compilou. Registrar separadamente o resultado do build e os testes físicos. Preservar o motor FluidSynth, o mutex de sincronização e a renderização estável; não remover proteções sem uma solução técnica demonstrada.

## Decisão sobre Velocity

- O controle global Velocity do cabeçalho e sua persistência foram removidos após a retirada do teclado virtual.
- A Velocity original dos eventos Note On recebidos por USB/BLE continua sendo encaminhada ao sintetizador.
- As curvas de resposta por canal permanecem independentes e não são confundidas com um controle global.
