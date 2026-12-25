# FluidSynth Player para Android

Aplicativo de sintetizador para Android baseado no motor nativo FluidSynth e em bibliotecas SoundFont 2 (SF2).

**Plataforma do produto: Android.** O código-fonte do motor FluidSynth preservado neste repositório é multiplataforma, mas o aplicativo desenvolvido aqui é destinado ao Android.

## Recursos

- 16 partes/canais internos independentes, com SoundFont, preset, volume, Mute e Solo.
- Roteamento multitimbral: um canal MIDI de entrada pode acionar vários instrumentos simultaneamente.
- Entrada MIDI por USB e BLE MIDI.
- Rastreamento de notas e Sustain por origem, com proteção contra notas presas em desconexões e mudanças de rota.
- Filtros Program Change e Control Change por instrumento.
- Biblioteca SF2 com importação, validação, deduplicação, ativação e proteção contra exclusão de arquivos em uso.
- Efeitos globais Reverb e Chorus, presets e edição de timbre/CS-80.
- Reprodução estéreo por AudioTrack e serviço de áudio em segundo plano.
- Mixer responsivo: grade 2 × 8 no retrato e 4 × 4 na paisagem.
- Interface em português brasileiro.

O aplicativo recebe MIDI por USB/BLE e gera áudio no próprio dispositivo Android. Não é um roteador de saída MIDI para instrumentos externos.

## Requisitos

- Android 6.0 (API 23) ou superior.
- Android SDK Platform 36 e Build Tools 36.0.0.
- JDK 17 e Gradle 8.11.1.
- Android Gradle Plugin 8.9.1.
- Android NDK 27.2.12479018 e CMake 3.22.1.
- USB MIDI depende de USB host/OTG e do suporte do dispositivo.
- BLE MIDI depende de Bluetooth LE e de um controlador compatível.

O projeto define `compileSdk 36` e `targetSdk 36`. Permissões e disponibilidade de MIDI/Bluetooth variam conforme a versão do Android e o hardware.

## Compilar e testar

O workflow **Build Android APK** executa testes unitários, Android Lint, compila o APK Debug e publica o artefato `fluidsynth-player-debug-apk`.

1. Abra [Actions](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions).
2. Execute **Build Android APK** ou abra uma execução concluída com sucesso.
3. Baixe o artefato `fluidsynth-player-debug-apk` na seção Artifacts.
4. Extraia o ZIP para obter `app-debug.apk`.

Para compilar localmente, instale as versões indicadas acima e execute:

```bash
cd android-app
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:lintDebug
gradle --no-daemon :app:assembleDebug
```

O APK será criado em:

```
android-app/app/build/outputs/apk/debug/app-debug.apk
```

O repositório não inclui Gradle Wrapper; use Gradle 8.11.1 instalado no ambiente. O APK Debug é destinado a desenvolvimento e validação, não é uma versão de lançamento assinada.

## Organização do repositório

| Caminho | Conteúdo |
|---|---|
| `android-app/` | Projeto Android ativo: interface, áudio, MIDI, SoundFonts, persistência e testes unitários. |
| `android-app/app/src/main/java/` | Código Java da aplicação. |
| `android-app/app/src/main/cpp/` | Integração JNI e ponte para o motor. |
| `android-app/app/src/test/` | Testes unitários JVM. |
| `src/` e `include/` | Código e cabeçalhos do motor FluidSynth usados na compilação nativa. |
| `android/` | Arquivos de configuração e binding Android exigidos pelo CMake do motor. |
| `CMakeLists.txt` | Compila o motor FluidSynth e a biblioteca JNI do aplicativo. |
| `docs/UI_LAYOUT_RULES.md` | Regras de layout e responsividade que devem ser preservadas. |
| `ARCHITECTURE.md` | Arquitetura e limites técnicos do aplicativo. |
| `android-app/ROADMAP.md` | Etapas concluídas e validações pendentes. |
| `android-app/STABLE_BASELINE.md` | Histórico de referência e estado de estabilidade. |

O código-fonte do FluidSynth em `src/`, `include/` e `android/` não é código de interface, mas é dependência direta do build Android e não deve ser removido como “arquivo sem relação com o app”.

## Estado de validação

Os testes unitários e a compilação do APK são executados pelo GitHub Actions. A referência física histórica é o APK #258, commit `e07c7fa1156480539f0324c475adb54e22aa09ea`. Os testes físicos aprovados naquela versão não validam automaticamente as alterações posteriores.

A versão atual recebeu correções e regressões automatizadas posteriores à referência #258. A última execução de CI, [51686940575](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51686940575), aprovou testes unitários, Android Lint, compilação e publicação do APK. Restam os testes físicos de regressão da versão atual; consulte [ROADMAP](android-app/ROADMAP.md), [STABLE_BASELINE](android-app/STABLE_BASELINE.md) e o [checklist físico](android-app/PHYSICAL_VALIDATION_CHECKLIST.md).

## Documentação

- [Arquitetura](ARCHITECTURE.md)
- [Plano de validação](android-app/ROADMAP.md)
- [Baseline de estabilidade](android-app/STABLE_BASELINE.md)
- [Checklist de validação física final](android-app/PHYSICAL_VALIDATION_CHECKLIST.md)
- [Regras permanentes de layout](docs/UI_LAYOUT_RULES.md)
- [Implementação USB MIDI](android-app/USB_MIDI_IMPLEMENTATION.md)
- [Implementação BLE MIDI](android-app/BLE_MIDI_IMPLEMENTATION.md)
- [Higiene do repositório e arquivos removíveis](REPOSITORY_CLEANUP.md)
- [Contribuição](CONTRIBUTING.md)
- [Licenças de terceiros](LICENSES.md)

## Origem e licença

O motor é baseado no [FluidSynth upstream](https://github.com/FluidSynth/fluidsynth). Preserve os avisos de copyright e as licenças de cada componente. Consulte `LICENSE`, `LICENSES.md` e os arquivos de licença incluídos no repositório.

Os arquivos `README.FLUIDSYNTH.md`, `README.FLUIDSYNTH-CMAKE.md`, `TODO.FLUIDSYNTH.md` e `ChangeLog.old` são documentação/histórico do projeto FluidSynth de origem, não instruções específicas do aplicativo Android.

## MIDI control defaults and audio recovery

The Android application forwards standard MIDI Control Change messages and Program Change by default for legacy channel-backed instrument parts. App-private CC 102–117 remain reserved for the internal CS-80 modulation matrix. Existing legacy parts created with the former restrictive defaults are upgraded conservatively; custom filter configurations are preserved. Playback stop state is scoped to the completed session so the bound service can start a fresh session after cleanup. See the Android roadmap and physical validation checklist for verification status.


## Restauração dos controles MIDI

Após a restauração dos SoundFonts e das partes, os controles MIDI persistidos por canal são reaplicados ao motor: Modulation (CC1), Expression (CC11), Pan (CC10), Reverb (CC91), Chorus (CC93), Cutoff (CC74), Resonance (CC71) e sensibilidade de Pitch Bend via RPN 0,0. A validação automatizada cobre a sequência e a política de roteamento; a confirmação audível continua dependente dos testes físicos descritos em `android-app/PHYSICAL_VALIDATION_CHECKLIST.md`.

## Carregamento e listagem de SoundFonts

A lista de presets é lida diretamente da tabela `phdr` do contêiner RIFF/SF2, sem instanciar outro sintetizador nem carregar novamente as amostras. Para reprodução, o SF2 é carregado em um sintetizador de preparação fora do mutex de áudio e seu objeto é transferido ao motor ativo. Um único sintetizador de preparação mantém o carregador vivo durante toda a sessão, inclusive enquanto o FluidSynth conclui descarregamentos adiados. A transferência final é curta e restaura os programas dos demais canais; o comportamento sob carga ainda deve ser confirmado no aparelho.
