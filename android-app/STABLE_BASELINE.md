# FluidSynth Player para Android — baseline de estabilidade

## Referência física histórica

**APK:** build #258  
**Commit:** `e07c7fa1156480539f0324c475adb54e22aa09ea`  
**Execução:** [GitHub Actions #258](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/44753847627)  
**Artefato:** `fluidsynth-player-debug-apk`

O usuário confirmou que os testes físicos realizados com esse APK foram aprovados. Essa confirmação vale somente para aquela versão; não substitui a regressão física da versão atual.

## Estado da versão atual

A PR [#114 — estabilização MIDI, áudio e carregamento SF2](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/114) contém a revisão adicional após a auditoria anterior.

**CI do commit anterior:** [execução 51694564329](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51694564329) — aprovada. O último commit inclui alterações no motor C++ e aguarda nova validação completa.

A execução anterior concluiu com sucesso:
- Testes unitários JVM.
- Android Lint.
- Compilação do APK Debug.
- Upload do artefato `fluidsynth-player-debug-apk`.

A validação automatizada cobre, entre outros cenários, notas mantidas durante troca de rota, múltiplas fontes MIDI, Sustain compartilhado, CC120/121/123, Panic, proteção de exclusão SF2 e validação de cabeçalho RIFF/SFBK.

## Alterações posteriores à referência física

As seguintes PRs foram integradas depois do APK #258:

- [#106](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/106): proteção de callbacks USB/BLE após desconexão, validação e limite de importação SF2, ativação da MediaSession durante reprodução.
- [#107](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/107): migração para compileSdk/targetSdk 36 (Android 16).
- [#108](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/108): regressão de Note Off após mudança de rota.
- [#109](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/109): propriedade compartilhada de Sustain e CC121.
- [#110](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/110): proteção de exclusão de SoundFonts usados.
- [#111](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/111): bloqueio seguro quando migração ou snapshots de atribuição não podem ser lidos.
- [#112](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/112): atualização do roadmap e baseline.
- [#113](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/113): correção da integração da proteção SF2, serialização de importação/listagem/carregamento/exclusão, compatibilidade API23, limpeza de protótipo e recursos não utilizados, Android Lint no CI e documentação final.
- [#114](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/114): política padrão de CC/Program Change, migração conservadora de filtros antigos, recuperação Stop/Start, restauração dos CCs e Pitch Bend persistidos, Bank Select MSB/LSB, listagem SF2 sem carregar amostras e carregamento fora do mutex de renderização.

## Motor nativo e carregamento de SF2

A revisão #114 altera o motor C++ sem substituir FluidSynth nem alterar os 16 canais internos. A leitura da lista de presets usa somente o chunk `phdr` do RIFF/SF2, evitando instanciar um segundo sintetizador e duplicar a memória das amostras. O carregamento usa um sintetizador de preparação, fora do mutex do motor ativo; o objeto SoundFont é transferido ao sintetizador principal e o loader de preparação permanece vivo até o encerramento do motor, protegendo callbacks de descarregamento adiado. O mutex do motor ativo continua serializando renderização e operações curtas de controle.

## Única etapa pendente: validação física

Após o CI do commit final passar, a versão atual ainda precisará ser testada no aparelho e nos controladores reais. Executar a bateria documentada em [PHYSICAL_VALIDATION_CHECKLIST.md](PHYSICAL_VALIDATION_CHECKLIST.md), incluindo:

- Reprodução com tela apagada, foco de áudio, notificação e desconexão de fones.
- USB e BLE simultâneos, desconexão com notas/Sustain e comandos CC120/121/123/Panic.
- Uma entrada MIDI acionando dois instrumentos e múltiplas entradas chegando ao mesmo instrumento.
- Mute/Solo, filtros e persistência.
- Importação, duplicação, rejeição de arquivos inválidos, espaço insuficiente e exclusão segura de SF2.
- Rotação e acessibilidade dos knobs/faders.

Não declarar a versão atual fisicamente estável até concluir e registrar essa bateria.

## Critério para alterações futuras

Preservar os comportamentos já confirmados. Toda mudança que afete áudio, MIDI, SoundFonts, mixer, efeitos, orientação ou acessibilidade deve passar por testes unitários, Android Lint, build APK e pelos testes físicos correspondentes antes de ser considerada estável.
