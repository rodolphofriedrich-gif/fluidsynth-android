# FluidSynth Player para Android — referência funcional

## Histórico de validação anterior

**APK de referência:** build #258  
**Commit testado:** `e07c7fa1156480539f0324c475adb54e22aa09ea`  
**Build:** [GitHub Actions #258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627)  
**Artefato:** `fluidsynth-player-debug-apk`

O usuário confirmou que todos os testes realizados com esse APK foram aprovados. Esse registro permanece como referência histórica da rodada completa de testes físicos; não representa sozinho a validação de todas as funcionalidades adicionadas posteriormente.

## Entregas CS-80 integradas

- [PR #52 — envelopes e modulação](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/52): envelope VCA Delay/Hold, envelope de modulação, destinos de filtro/pitch e LFO.
- [PR #53 — LFO e vibrato](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/53): Delay do LFO principal, Delay independente do Vibrato, frequência e profundidade de pitch.
- [PR #54 — aba dedicada](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/54): aba CS-80 na navegação principal, seleção de canal, identificação do instrumento e área de edição dedicada.

O usuário confirmou os testes das etapas anteriores do editor e aprovou a entrega da aba dedicada antes da mesclagem.

## Build mais recente da aba CS-80

- PR: [#54 — CS-80 editor: dedicated full-screen tab](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/54).
- Branch de implementação: `feature/cs80-dedicated-tab`.
- Commit de merge: `1b16e5afdb50d358a9acea9d373c577cc48bb0da`.
- GitHub Actions: [Build Android APK #422](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47583631971).
- Resultado: **sucesso** (`:app:assembleDebug`).
- Artefato: `fluidsynth-player-debug-apk`.

O build comprova a compilação do APK. A aprovação funcional da aba dedicada foi dada pelo usuário; testes físicos posteriores devem cobrir seleção de canal, edição em tempo real, rolagem e orientação portrait/landscape.

## Comportamento funcional documentado

- O aplicativo recebe notas por USB MIDI e BLE MIDI.
- O teclado virtual na tela foi removido.
- Os 16 canais mantêm seleção de SoundFont/preset e controles de mixer.
- O editor CS-80 está em aba principal própria, com parâmetros persistidos por canal.
- A matriz CS-80 adiciona quatro rotas por canal: Velocity/Key/Aftertouch/Pitch Wheel/CC1/2/4/11/74 para Cutoff/Pitch/Pan/Attenuation. A implementação está em validação no [PR #56](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/56).
- Reverb e Chorus permanecem no painel de processamento de áudio.
- A interface mantém comportamento responsivo entre retrato e paisagem.

## Regra para próximas alterações

Preservar os comportamentos físicos já confirmados. Alterações devem ser pequenas, modulares e acompanhadas de build Android. O motor FluidSynth, a renderização e o roteamento estável não devem ser modificados sem necessidade técnica demonstrada e autorização/planejamento específico.

Uma mudança futura que afete áudio, MIDI, SoundFonts, volumes, efeitos, orientação ou acessibilidade deve receber build e teste de regressão antes de ser considerada estável.
