# FluidSynth Player para Android

Aplicativo de sintetizador de áudio para **Android**, baseado no motor nativo FluidSynth e compatível com bibliotecas SoundFont 2 (SF2).

> **Plataforma do aplicativo: somente Android.** Este projeto não oferece versões do aplicativo para Windows, Linux, macOS ou iOS. O fato de o código-fonte original do FluidSynth ser multiplataforma não significa que este aplicativo também seja.

O repositório mantém parte do código-fonte e dos arquivos de referência do FluidSynth original para compilar o motor utilizado pelo aplicativo. Os documentos identificados como upstream descrevem o projeto de origem, não outros destinos de distribuição do aplicativo.

## Preservação dos presets SF2 e carregamento de bibliotecas

Os controles de filtro, envelope e LFO usam offsets relativos aos valores neutros do editor. Sem alterações do usuário, os offsets são zero e o preset SoundFont mantém seus próprios geradores. O carregamento de um SF2 é preparado em uma instância auxiliar persistente do FluidSynth, fora do mutex do sintetizador ativo; somente a transferência e a seleção do instrumento ocorrem sob esse mutex, reduzindo o tempo de bloqueio da renderização. A instância auxiliar permanece viva para manter válidos os callbacks de arquivo usados pelas bibliotecas transferidas. A transferência restaura as seleções dos canais já carregados.

## Recursos

- Motor FluidSynth nativo integrado ao Android por JNI.
- 16 canais MIDI, com seleção de SoundFont e preset por canal.
- Importação de bibliotecas SF2 em Configurações, com validação inicial e progresso de cópia.
- Ativação, desativação e exclusão de bibliotecas não utilizadas por canais.
- Persistência das bibliotecas, instrumentos, presets e configurações.
- Entrada MIDI por USB, dispositivos virtuais do serviço MIDI Android e BLE MIDI.
- Roteamento MIDI comum para USB e BLE, com rastreamento de notas e sustain por origem.
- Mute/ativação e Solo por canal.
- Volume individual por canal e volume master.
- Controle de Velocity para a configuração de intensidade MIDI.
- Controle de polifonia.
- Efeitos globais Reverb e Chorus, com presets.
- Editor CS-80 em aba principal dedicada, com edição em tempo real e parâmetros persistidos por canal:
  - Envelope VCA: Delay e Hold.
  - Envelope de modulação: Delay, Hold, Attack, Decay, Sustain e Release.
  - Destinos de modulação para filtro e pitch.
  - LFO principal: Delay e modulação de filtro/volume.
  - Vibrato independente: Delay, frequência e profundidade de pitch.
  - Matriz de modulação com quatro rotas por canal: Velocity, Key, Aftertouch, Pitch Wheel e CC1/2/4/11/74 para Cutoff, Pitch, Pan e Attenuation.
  - Intensidade ajustável de -100% a +100%, ativação independente e persistência por canal.
- Interface responsiva: canais em grade 2 × 8 no retrato e 4 × 4 na paisagem.
- Aba CS-80 com área de conteúdo dedicada e rolagem vertical dos parâmetros.
- Painel de processamento de áudio em tela inteira em telas estreitas e painel dividido em telas maiores.
- Saída de áudio estéreo pelo Android usando `AudioTrack`.

A matriz de modulação reserva internamente os MIDI CC 102–117 para isolar as quatro rotas em cada um dos 16 canais; esses CCs não são encaminhados dos controladores externos.

O teclado virtual na tela foi removido. O aplicativo recebe notas de controladores MIDI externos por USB ou BLE e produz a saída de áudio no próprio Android.

USB MIDI e BLE MIDI são entradas para o aplicativo. A saída de áudio do sintetizador é produzida no próprio Android. O projeto não deve ser descrito como um roteador de saída MIDI para instrumentos externos.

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
- `MainActivity.java`: coordenação das telas e integração dos recursos.
- `MidiScreen.java`: interface MIDI, 16 canais, Velocity e controles do mixer.
- `Cs80Screen.java`: aba principal dedicada ao editor CS-80 e seleção do canal em edição.
- `TimbreScreen.java`: construção dos controles de edição de timbre reutilizados pelo editor CS-80.
- `SettingsScreen.java`: dispositivos MIDI, polifonia e gestão/importação de bibliotecas SF2.
- `EffectsScreen.java` e `EffectsWorkspaceController.java`: processamento de áudio e comportamento responsivo do painel.
- `AppUi.java`: estilos e componentes visuais compartilhados.
- `android-app/app/src/main/cpp/`: bridge JNI e integração nativa com FluidSynth.
- `src/` e `include/`: código e cabeçalhos do motor FluidSynth.
- `android/`: arquivos de suporte à compilação Android do motor.

O motor deve permanecer isolado da interface e dos adaptadores MIDI. Sempre que possível, cada responsabilidade deve ficar em seu próprio arquivo. Alterações no motor só devem ocorrer quando houver necessidade técnica demonstrada e avaliação específica.

## Estado e validação

- PR [#52 — CS-80: envelopes e modulação](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/52): integrado.
- PR [#53 — CS-80: LFO e vibrato](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/53): integrado.
- PR [#54 — Editor CS-80 em aba dedicada](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/54): integrado no commit `1b16e5afdb50d358a9acea9d373c577cc48bb0da`.
- GitHub Actions [build #422](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47583631971): `:app:assembleDebug` concluído com sucesso; artefato `fluidsynth-player-debug-apk` disponível.

Build bem-sucedido comprova a compilação, não substitui os testes físicos. O histórico de validação e as limitações conhecidas estão em [android-app/ROADMAP.md](android-app/ROADMAP.md) e [android-app/STABLE_BASELINE.md](android-app/STABLE_BASELINE.md).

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
