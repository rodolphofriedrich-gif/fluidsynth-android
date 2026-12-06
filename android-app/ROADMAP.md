# Plano de validação — FluidSynth Player para Android

**Atualizado em:** 05/12/2026  
**Estado:** editor CS-80 em aba dedicada integrado; build Android #422 aprovado.

## Fases implementadas

- [x] Estabilidade do ciclo de vida do motor e tratamento de desconexões.
- [x] Separação de JNI, AudioTrack e thread de renderização.
- [x] Roteamento MIDI comum para USB e BLE.
- [x] Integridade MIDI, Program Change, Bank Select, Aftertouch e gestão de SoundFonts.
- [x] Tela MIDI e seleção de instrumentos por canal.
- [x] Remoção do teclado virtual na tela; entrada de notas por controladores MIDI externos.
- [x] Mixer: Mute, Solo, volume master e volume individual.
- [x] Gestão de bibliotecas SF2 e persistência.
- [x] Efeitos globais Reverb e Chorus com presets.
- [x] Interface responsiva, rotação e painel de processamento de áudio.
- [x] Acabamento de navegação e acessibilidade.
- [x] Editor CS-80: envelope VCA (Delay/Hold), envelope de modulação, destinos de filtro/pitch e LFO.
- [x] CS-80: Delay do LFO principal, Delay independente do Vibrato, frequência e profundidade do Vibrato.
- [x] Aba principal exclusiva para o editor CS-80, com seleção de canal e contexto do instrumento.
- [x] Matriz CS-80 com quatro destinos (Cutoff, Pitch, Pan e Attenuation), fontes selecionáveis, intensidade bipolar e persistência por canal.

## Validação e builds recentes

- PR [#56 — matriz de modulação CS-80](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/56): em validação; quatro rotas por canal e novos moduladores FluidSynth.

| Entrega | Referência | Resultado |
|---|---|---|
| Editor CS-80 — envelopes e modulação | [PR #52](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/52) | Integrado; APK testado pelo usuário e aprovado |
| Editor CS-80 — LFO e vibrato | [PR #53](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/53) | Integrado; APK testado pelo usuário e aprovado |
| Editor CS-80 — aba dedicada | [PR #54](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/54) | Integrado após aprovação do usuário |
| Build Android da aba dedicada | [Actions #422](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47583631971) | `:app:assembleDebug` concluído com sucesso |

O build #422 comprova a compilação da entrega do editor em aba dedicada. A aprovação funcional do usuário e o resultado do build são registros distintos.

## Testes físicos de regressão

Ao validar APKs posteriores, repetir os testes relevantes para cada mudança:

- [ ] Instalação e inicialização.
- [ ] Importação de bibliotecas SF2 e seleção de presets.
- [ ] Reprodução nos 16 canais e troca de instrumentos.
- [ ] Entrada USB MIDI.
- [ ] Entrada BLE MIDI, inclusive no canal 10.
- [ ] Ausência de atrasos perceptíveis e de notas presas.
- [ ] Mute, Solo e volumes individuais.
- [ ] Volume master e Velocity.
- [ ] Reverb, Chorus e presets.
- [ ] Rotação retrato/paisagem.
- [ ] Painel de processamento responsivo.
- [ ] Persistência após fechar e reabrir o aplicativo.
- [ ] Aba CS-80: seleção de canal, atualização do instrumento e parâmetros em tempo real.
- [ ] Aba CS-80: rolagem dos controles e preservação do estado ao alternar telas/rotacionar.

## Próximas etapas técnicas

1. Ampliar a matriz de modulação com rotas/fontes/destinos adicionais, após validar os quatro destinos atuais em hardware.
2. Key Tracking, Velocity e Aftertouch como controles adicionais, usando moduladores personalizados compatíveis com a versão incorporada.
3. Arquitetura multitimbral de partes independentes, permitindo vincular sons a canais/partes e editar cada parte sem compartilhar indevidamente os parâmetros.
4. Avaliação de Ring Modulator e outros processamentos que exijam DSP próprio.
5. Avaliação de osciladores virtuais, PWM e Sub Oscillator, que não devem ser simulados como se fossem parâmetros SF2 nativos.
6. Presets, A/B e Morphing.
7. Auditoria, otimização e testes finais.

## Critério de estabilidade

Não considerar uma alteração pronta apenas porque compilou. Registrar separadamente o resultado do build e os testes físicos. Preservar o motor FluidSynth, o mutex de sincronização e a renderização estável; não remover proteções sem uma solução técnica demonstrada. Alterações de DSP ou do motor devem ser planejadas e revisadas como fase própria.
