# Plano de validação — FluidSynth Player para Android

**Atualizado em:** 06/12/2026  
**Estado:** interface, roteamento multitimbral Java, remoção do controle global Velocity e atualização do motor FluidSynth 2.6.3 integrados; build #454 aprovado e ELF 16 KB verificado; testes físicos de regressão pendentes.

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
- [x] Efeitos globais Reverb e Chorus com presets.
- [x] Interface responsiva, rotação e painel de efeitos.
- [x] Acabamento de navegação e acessibilidade.

## Testes físicos

O usuário confirmou que todos os testes realizados com o APK #258 foram aprovados:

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

| Build | Commit | Resultado |
|---|---|---|
| [#258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627) | `e07c7fa1156480539f0324c475adb54e22aa09ea` | APK usado nos testes físicos; todos aprovados pelo usuário |
| [#44775429211](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44775429211) | `788699cf3fe4061cb9e60ed162e5e4a7d6dc4b96` | Build de integração concluído com sucesso após preservar a acessibilidade dos knobs |
| [#454](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47716658092) | `c400c3301a9b6b38e6aaab594cb171784f22feaf` | FluidSynth 2.6.3 compilado; segmentos ELF LOAD alinhados em 16 KB nos três ABIs; testes físicos pendentes |

O build #44775429211 comprova a compilação da árvore consolidada. O APK #258 é o registro da rodada de testes físicos completa. Mudanças futuras que afetem comportamento devem receber novos testes de regressão.

## Validação multitimbral pendente

- [ ] Uma entrada MIDI aciona dois instrumentos distintos simultaneamente.
- [ ] Cada instrumento mantém volume, Mute/Solo, preset e edição independentes.
- [ ] Um instrumento responde a mais de um canal de entrada.
- [ ] Note Off, Sustain, CC120/121/123 e desconexão não deixam notas presas.
- [ ] Program Change permanece bloqueado por padrão e funciona somente quando autorizado para a parte.
- [ ] Filtros CC por instrumento respeitam CC 102–117 reservados ao CS-80.
- [ ] As rotas e filtros persistem após fechar e reabrir o aplicativo.

## Próximas verificações recomendadas

- Fazer uma instalação limpa do APK gerado a partir da branch `master`.
- Verificar a ação de acessibilidade dos knobs com TalkBack/controle de acessibilidade.
- Repetir testes de regressão após qualquer alteração em áudio, MIDI, SoundFonts, volumes, efeitos ou ciclo de vida.

## Critério de estabilidade

Não considerar uma alteração pronta apenas porque compilou. Registrar separadamente o resultado do build e os testes físicos. Preservar o motor FluidSynth, o mutex de sincronização e a renderização estável; não remover proteções sem uma solução técnica demonstrada.

## Decisão sobre Velocity

- O controle global Velocity do cabeçalho e sua persistência foram removidos após a retirada do teclado virtual.
- A Velocity original dos eventos Note On recebidos por USB/BLE continua sendo encaminhada ao sintetizador.
- As curvas de resposta por canal permanecem independentes e não são confundidas com um controle global.

## Atualização final do motor

- [x] Integrar upstream FluidSynth 2.6.3 como submódulo fixado em `vendor/fluidsynth`.
- [x] Confirmar build Android para `arm64-v8a`, `armeabi-v7a` e `x86_64` (build #454).
- [x] Inspecionar os segmentos ELF LOAD e confirmar alinhamento de 16 KB nos três ABIs.
- [ ] Testar fisicamente áudio, SoundFonts, MIDI USB/BLE, roteamento multitimbral, Sustain, Note Off, Panic, Reverb, Chorus e persistência.
- A atualização mantém a bridge JNI e a arquitetura da thread de renderização; a validação de comportamento DSP após a troca de versão permanece obrigatória.
