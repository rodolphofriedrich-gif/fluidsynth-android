# Arquitetura do FluidSynth Player para Android

## Escopo de plataforma

O produto deste repositório é um aplicativo **exclusivamente Android**. O código em `src/` e `include/` contém o motor FluidSynth de origem, que é multiplataforma; isso não significa que exista um aplicativo deste projeto para Windows, Linux, macOS ou iOS.

O build do aplicativo é feito pelo módulo Gradle em `android-app/`, com integração nativa por Android NDK/CMake.

## Princípios obrigatórios

1. Cada módulo deve ter uma responsabilidade clara e, sempre que possível, permanecer em arquivo próprio.
2. A interface não deve conter a implementação do motor nem o processamento de áudio.
3. USB e BLE devem encaminhar eventos por uma camada MIDI comum.
4. O motor FluidSynth não deve conhecer Activity, Views ou componentes visuais.
5. Alterações devem ser pequenas, isoladas e testáveis.
6. O motor de áudio estável não deve ser alterado por conveniência durante mudanças de interface.
7. Uma compilação verde não substitui testes físicos em aparelhos e controladores reais.

## Fluxo de áudio e MIDI

```
USB MIDI ────────┐
BLE MIDI ────────┴──> MidiRouter ──> MidiPartRouter ──> NativeBridge ──> SynthEngine / FluidSynth
                                                       v
AudioEngine <──────────── renderização nativa <────────┘
      │
      v
AudioTrack (Android)
```

O `MidiRouter` centraliza USB e BLE. Quando o modo multitimbral está ativo, `MidiPartRouter` resolve cada canal de entrada para uma ou mais partes internas e rastreia notas por origem, canal de entrada e canal de destino. Isso preserva Note Off, Sustain e liberação ao desconectar mesmo quando várias entradas compartilham o mesmo instrumento. Program Change e CC são filtrados por parte. Sem dispatcher, o `MidiRouter` mantém o caminho legado 1:1.

## Módulos implementados

Os arquivos Java ficam em `android-app/app/src/main/java/com/rodolpho/fluidsynth/`; os arquivos C++ específicos da integração Android ficam em `android-app/app/src/main/cpp/`.

| Área | Arquivos principais | Responsabilidade |
|---|---|---|
| Activity e composição | `MainActivity.java`, `MainScreenLayoutController.java`, `MainScreenNavigationController.java`, `MainScreenInteractionController.java`, `MainActivityShutdownController.java` | Ciclo de vida da Activity, composição e navegação das telas, integração de interações e encerramento coordenado |
| Telas | `MidiScreen.java`, `SettingsScreen.java`, `EffectsScreen.java`, `TimbreScreen.java`, `Cs80Screen.java` | Construção programática das interfaces do Mixer, Configurações, Efeitos, Timbre e CS-80 |
| Layout e componentes visuais | `AppUi.java`, `VisualTheme.java`, `NavigationTabFactory.java`, `ResponsiveLayoutController.java`, `SystemInsetsController.java`, `EffectsWorkspaceController.java` | Estilos compartilhados, navegação visual, áreas seguras e adaptação retrato/paisagem |
| Canais e instrumentos | `Track.java`, `TrackManager.java`, `TrackStateInitializationController.java`, `TrackRestoreController.java`, `ChannelAssignmentController.java`, `ChannelControlsController.java`, `ChannelStripInteractionController.java` | Estado dos 16 canais, inicialização/restauração, atribuição de instrumentos e controles do Mixer |
| SoundFonts | `SoundFontManager.java`, `SoundFontLibraryStore.java`, `SoundFontWorkflowController.java`, `SoundFontImportController.java`, `ChannelInstrumentSheet.java` | Importação, biblioteca, seleção de presets e fluxo de instrumentos por canal |
| MIDI | `UsbMidiInput.java`, `BleMidiInput.java`, `MidiInputCoordinator.java`, `MidiDeviceSelectionController.java`, `BleMidiSearchController.java`, `MidiRouter.java`, `MidiRoutingController.java`, `MidiPartRouter.java` | Entradas USB/BLE, ciclo de vida das conexões, roteamento comum e encaminhamento multitimbral |
| Persistência e roteamento | `InstrumentPart.java`, `InstrumentPartStore.java`, `MidiInputRoute.java`, `MidiRoutingStore.java`, `MidiRoutingSheet.java`, `MidiPartSettingsSheet.java` | Modelo de partes, associação dos canais de entrada, persistência e edição de rotas/filtros |
| Áudio e motor | `NativeBridge.java`, `NativeEngineLifecycle.java`, `AudioLifecycleController.java`, `AudioEngine.java`, `AudioDiagnosticsController.java`, `synth_engine.cpp/.h`, `native_player.cpp` | Fronteira JNI, ciclo de vida nativo, saída AudioTrack, renderização e diagnóstico |
| Mixer e efeitos | `ChannelMixController.java`, `MasterVolumeController.java`, `PolyphonyController.java`, `EffectsInteractionController.java`, `EffectsSettingsController.java`, `TimbreSettingsController.java` | Interações de volume, polifonia, Mute/Solo, efeitos e parâmetros de timbre |
| Estado e utilitários | Classes `*SettingsStore.java`, `MidiSettingsUtils.java`, `ControlValueUtils.java`, `OperationStatusController.java`, `MidiPanicController.java` | Persistência das preferências, validação de valores, mensagens de status e Panic MIDI |

`MainActivity` permanece como ponto de composição da aplicação Android: cria as telas, instancia os controladores na ordem necessária e conecta seus callbacks. As regras específicas de cada fluxo devem permanecer nos controladores e stores correspondentes, não voltar a ser concentradas na Activity.

## Roteamento multitimbral

O aplicativo mantém 16 canais internos FluidSynth. Cada canal interno representa uma parte/instrumento independente e continua sendo controlado pelo `TrackManager`. O roteamento MIDI é uma camada Java: cada canal de entrada (USB/BLE) pode apontar para uma ou mais partes internas, e uma parte pode receber múltiplos canais de entrada.

`InstrumentPartStore` migra de forma não destrutiva os 16 canais legados para partes identificadas como `legacy-channel-N`. `MidiRoutingStore` mantém as associações de entrada separadas da definição do instrumento. O `MidiPartRouter` usa um snapshot em memória dos destinos para não ler/decodificar JSON a cada evento MIDI; a tela atualiza esse snapshot quando instrumentos, filtros ou rotas mudam.

Note On/Off, Sustain e desconexão são rastreados por origem, canal de entrada e canal interno. Program Change e CC são filtrados por instrumento; Program Change é desativado por padrão. A mudança de roteamento executa Panic para evitar notas presas.

**Limite desta etapa:** a capacidade simultânea permanece em 16 partes/canais internos. A ampliação nativa do número de canais e qualquer alteração do motor são etapas posteriores e separadas.

## Mixer e volumes

- Cada canal mantém estado próprio de ativação, Solo e volume.
- O Solo é exclusivo; ao desativá-lo, os estados Mute individuais são restaurados.
- O volume individual é aplicado por MIDI CC7 e persistido por canal.
- O volume master atua na saída `AudioTrack`.
- A Velocity enviada pelo controlador USB/BLE é preservada. As curvas de resposta por canal, quando configuradas, continuam sendo aplicadas de forma independente; não há controle global de Velocity no cabeçalho.

## Efeitos

Reverb e Chorus são controlados globalmente. `EffectsSettingsStore` persiste parâmetros e estados; os presets preenchem parâmetros já existentes e são aplicados como uma atualização única. Os knobs aplicam os valores ao soltar o controle, evitando chamadas globais repetidas durante o arraste.

## Decisões de estabilidade e desempenho

- Todas as declarações JNI estão centralizadas em `NativeBridge.java`.
- `AudioEngine.java` administra a saída `AudioTrack` e sua thread, separadamente da interface.
- `NativeEngineLifecycle` impede que uma Activity antiga encerre o motor enquanto uma nova instância já o utiliza.
- A listagem de presets utiliza uma instância temporária do FluidSynth, separada do sintetizador ativo, para evitar bloquear a renderização durante essa consulta.
- O descarregamento de SoundFonts utiliza `reset_presets=0`, evitando redefinir os presets dos demais canais.
- A carga efetiva de um SF2 ainda utiliza o mutex do motor. Esse bloqueio não foi removido: fazê-lo sem uma estratégia de sincronização segura poderia introduzir corrupção de estado ou falhas de áudio.
- `SoundFontOperationLock` serializa a listagem, ativação, finalização de importação, consulta de presets, carregamento e exclusão de arquivos SF2. A cópia do arquivo ocorre fora da seção crítica; deduplicação e renomeação final são protegidas. A exclusão considera canais legados e partes persistidas e falha de forma segura quando a migração ou qualquer snapshot não pode ser lido. Cópias temporárias de importações interrompidas com mais de 24 horas são removidas na inicialização.
- A saída solicita modo de baixa latência quando disponível e monitora underruns; o resultado depende do hardware e da implementação de áudio do Android.

## Interface responsiva

- A grade de canais usa 2 colunas × 8 linhas em retrato e 4 × 4 em paisagem.
- Volume master e acesso aos efeitos ficam na barra superior da área MIDI.
- Em telas estreitas, os efeitos ocupam a tela inteira.
- Em telas maiores, o painel de efeitos ocupa uma parte da área e permite operar MIDI e efeitos simultaneamente.
- A mudança de orientação reorganiza os componentes sem reiniciar o motor de áudio.

## Limites conhecidos da organização atual

A interface é construída programaticamente em classes próprias. As telas montam suas áreas visuais; controladores especializados cuidam de navegação, layout responsivo, ciclo de vida, roteamento MIDI, SoundFonts, mixer, efeitos e estado dos canais. `MainActivity.java` ainda compõe essas dependências e mantém callbacks de integração. A separação atual não equivale a uma arquitetura MVVM completa nem a uma camada de serviço Android dedicada.

Essas separações podem evoluir em etapas posteriores, desde que não provoquem alterações desnecessárias no motor ou regressões nos recursos já validados.

## Estado

As fases de estabilidade, refatoração, MIDI, efeitos, mixer responsivo e acabamento visual estão integradas à branch principal `master`. As PRs #106–#113 passaram por testes unitários e build; a PR #113 também adiciona Android Lint ao workflow. A execução final [51686940575](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/51686940575) aprovou testes unitários, lint, APK Debug e upload do artefato. Os builds não substituem testes físicos de regressão no aparelho e nos controladores MIDI.

Consulte [android-app/ROADMAP.md](android-app/ROADMAP.md) e [android-app/STABLE_BASELINE.md](android-app/STABLE_BASELINE.md) para o registro dos testes e builds.
