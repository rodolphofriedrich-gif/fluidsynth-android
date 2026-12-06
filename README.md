# FluidSynth Player para Android

Aplicativo de sintetizador de áudio para **Android**, baseado no motor nativo FluidSynth 2.6.3 e compatível com bibliotecas SoundFont 2 (SF2).

> **Plataforma do aplicativo: somente Android.** Este projeto não oferece versões do aplicativo para Windows, Linux, macOS ou iOS. O fato de o código-fonte original do FluidSynth ser multiplataforma não significa que este aplicativo também seja.

O build Android compila o FluidSynth upstream 2.6.3 a partir do submódulo fixado em `vendor/fluidsynth`. A cópia do código-fonte em `src/` e `include/` é mantida como referência e para a configuração CMake não Android; não é a fonte usada pelo APK Android.

## Recursos

- Motor FluidSynth 2.6.3 nativo, integrado ao Android por JNI e compilado estaticamente dentro de `libplayer.so`.
- Até 16 partes/instrumentos independentes, cada uma com SoundFont, preset, volume, Mute/Solo e parâmetros próprios.
- Roteamento multitimbral: um canal MIDI de entrada pode acionar vários instrumentos; cada instrumento também pode receber mais de um canal de entrada. O limite atual é de 16 canais internos simultâneos.
- Importação de bibliotecas SF2 em Configurações, com validação inicial e progresso de cópia.
- Ativação, desativação e exclusão de bibliotecas não utilizadas por canais.
- Persistência das bibliotecas, instrumentos, presets e configurações.
- Entrada MIDI por USB, dispositivos virtuais do serviço MIDI Android e BLE MIDI.
- Roteamento MIDI comum para USB e BLE, com rastreamento de notas, Sustain e desconexões por origem.
- Filtros MIDI independentes por instrumento para Program Change e Control Change (CC).
- Mute/ativação e Solo por canal.
- Volume individual por canal e volume master.
- Controle de polifonia.
- Efeitos globais Reverb e Chorus, com presets.
- Interface responsiva: canais em grade 2 × 8 no retrato e 4 × 4 na paisagem.
- Painel de efeitos em tela inteira em telas estreitas e painel dividido em telas maiores.
- Saída de áudio estéreo pelo Android usando `AudioTrack`.

USB MIDI e BLE MIDI são entradas para o aplicativo. A saída de áudio do sintetizador é produzida no próprio Android. O projeto não deve ser descrito como um roteador de saída MIDI para instrumentos externos.

## Roteamento multitimbral

A tela **Roteamento MIDI** permite escolher um canal de entrada (CH 1–16) e associar um ou vários instrumentos carregados. Assim, por exemplo, uma única entrada MIDI pode tocar piano e strings simultaneamente em partes internas diferentes. Um instrumento também pode responder a vários canais de entrada.

Cada instrumento continua associado a um dos 16 canais internos existentes e mantém seus controles independentes. Program Change fica desativado por padrão em cada instrumento; os filtros de CC e a autorização para troca de preset podem ser configurados individualmente. Ao alterar uma rota, o aplicativo libera as notas e o Sustain pendentes antes de atualizar o encaminhamento.

A implementação atual não amplia a capacidade nativa além de 16 canais internos. A expansão de canais do motor é uma etapa separada e não está incluída nesta fase Java.

## Requisitos Android

- Android 6.0 (API 23) ou superior.
- Para MIDI USB: aparelho com USB host/OTG e controlador reconhecido pelo serviço MIDI do Android.
- Para BLE MIDI: Bluetooth LE e controlador compatível com o perfil BLE MIDI.
- Android 12 ou superior: permissões Bluetooth Scan e Connect.
- Android 6 a 11: permissão de localização precisa para busca BLE.

USB e BLE são recursos opcionais. A compatibilidade depende do aparelho, da versão do Android, do controlador e dos serviços de sistema disponíveis. O aplicativo solicita modo de baixa latência quando disponível, mas isso não garante a mesma latência em todos os dispositivos.

## Gerar o APK de teste

O fluxo de compilação é **Build Android APK**, executado pelo GitHub Actions. O runner pode usar Ubuntu como ambiente de compilação; o artefato produzido continua sendo um APK Android.

1. Abra a aba **Actions** deste repositório.
2. Selecione **Build Android APK**.
3. Execute **Run workflow** ou abra uma execução concluída com sucesso.
4. Na seção **Artifacts**, baixe `fluidsynth-player-debug-apk`.
5. Extraia o ZIP para obter `app-debug.apk`.

O APK de depuração não é uma versão de lançamento assinada para distribuição comercial.

### Compilação manual

Ambiente utilizado pelo fluxo automatizado:

- JDK 17.
- Gradle 8.9.
- Android SDK Platform 35 e Build Tools 35.0.0.
- CMake 3.22.1.
- Android NDK 27.2.12479018.

Inicialize os submódulos:

```bash
git submodule update --init --recursive
```

Com as ferramentas instaladas, execute:

```bash
cd android-app
gradle --no-daemon :app:assembleDebug
```

O APK será gerado em:

```
android-app/app/build/outputs/apk/debug/app-debug.apk
```

O módulo Android configura os ABIs `arm64-v8a`, `armeabi-v7a` e `x86_64`.

## Organização do código

- `android-app/`: aplicativo Android, interface, integração JNI, áudio, MIDI, SoundFonts e canais.
- `android-app/app/src/main/java/`: módulos Java do aplicativo.
- `MidiScreen.java` e `SettingsScreen.java`: construção independente das telas MIDI e Configurações.
- `MidiRoutingSheet.java` e `MidiPartSettingsSheet.java`: configuração de canais de entrada, instrumentos de destino e filtros MIDI por instrumento.
- `InstrumentPart.java` / `InstrumentPartStore.java`: modelo e persistência das partes de instrumento.
- `MidiInputRoute.java` / `MidiRoutingStore.java`: persistência das rotas entre canais MIDI de entrada e partes.
- `MidiPartRouter.java`: fan-out MIDI por parte, com controle de notas, Sustain, Program Change e CC.
- `EffectsScreen.java` e `EffectsWorkspaceController.java`: interface de efeitos e comportamento responsivo do painel.
- `AppUi.java`: estilos e componentes visuais compartilhados.
- `MainActivity.java`: coordenação das telas e integração dos recursos.
- `android-app/app/src/main/cpp/`: bridge JNI e integração nativa com FluidSynth.
- `vendor/fluidsynth/`: submódulo upstream FluidSynth 2.6.3 usado na compilação Android.
- `src/` e `include/`: cópia de referência do código e cabeçalhos FluidSynth, usada pela configuração CMake não Android.
- `android/`: arquivos de suporte à compilação Android do motor.

O motor deve permanecer isolado da interface e dos adaptadores MIDI. Sempre que possível, cada responsabilidade deve ficar em seu próprio arquivo. A versão upstream Android fica fixada no gitlink do submódulo. A atualização para 2.6.3 mantém a bridge JNI e a arquitetura de renderização existentes; ainda requer regressão física de áudio, SoundFonts, MIDI e efeitos.

## Validação e situação do projeto

O usuário confirmou que todos os testes físicos do APK de referência #258 foram aprovados, incluindo os recursos presentes naquela versão (teclado virtual, canais, SoundFonts, USB, BLE, mixer, efeitos, rotação, painel responsivo e persistência). O teclado virtual foi removido em uma etapa posterior.

A atualização do motor para FluidSynth 2.6.3 foi integrada pela PR #66. O build Android [#454](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47716658092) concluiu com sucesso; os segmentos ELF LOAD de `arm64-v8a`, `armeabi-v7a` e `x86_64` foram inspecionados e confirmados com alinhamento de 16 KB. Os testes físicos de regressão ainda estão pendentes.

A aprovação de um build comprova a compilação do APK; a validação física é registrada separadamente em [android-app/STABLE_BASELINE.md](android-app/STABLE_BASELINE.md).

## Documentação

- [Arquitetura atual](ARCHITECTURE.md)
- [Estado e plano de validação](android-app/ROADMAP.md)
- [Referência funcional](android-app/STABLE_BASELINE.md)
- [Entrada USB MIDI](android-app/USB_MIDI_IMPLEMENTATION.md)
- [Entrada BLE MIDI](android-app/BLE_MIDI_IMPLEMENTATION.md)
- [Como contribuir](CONTRIBUTING.md)
- [Licenças e avisos de terceiros](LICENSES.md)

## Motor de origem e documentos preservados

O motor utilizado é baseado no [FluidSynth original](https://github.com/FluidSynth/fluidsynth), um sintetizador de software multiplataforma. Essa característica pertence ao projeto upstream; o aplicativo deste repositório tem como destino exclusivamente o Android.

- [README original do FluidSynth](README.FLUIDSYNTH.md)
- [Instruções CMake do FluidSynth original](README.FLUIDSYNTH-CMAKE.md)
- [Lista de tarefas histórica do FluidSynth original](TODO.FLUIDSYNTH.md)
- [Documentação oficial do FluidSynth](https://github.com/FluidSynth/fluidsynth/wiki)
- [Documentação da API](https://www.fluidsynth.org/api/)
