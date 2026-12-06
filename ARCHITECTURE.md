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

| Arquivo ou módulo | Responsabilidade atual |
|---|---|
| `MainActivity.java` | Ciclo de vida da Activity, coordenação das telas e integração dos recursos |
| `MidiScreen.java` | Construção da interface MIDI: 16 canais, mixer e acesso ao roteamento multitimbral |
| `SettingsScreen.java` | Interface de Configurações: dispositivos MIDI, polifonia e gestão/importação de bibliotecas SF2 |
| `EffectsScreen.java` | Interface global de Reverb e Chorus, parâmetros e presets |
| `EffectsWorkspaceController.java` | Painel de efeitos em tela inteira ou dividido conforme o espaço disponível |
| `ChannelInstrumentSheet.java` | Seleção da biblioteca SF2 para o canal escolhido |
| `AppUi.java` | Componentes visuais compartilhados, estilos, cores e painéis |
| `ScreenNavigator.java` | Navegação entre as telas principais |
| `ScreenTransitionController.java` | Transição visual sem recriar Views ou reiniciar o áudio |
| `Track.java` / `TrackManager.java` | Estado dos 16 canais, SoundFont/preset por canal, ativação e restauração persistente |
| `ChannelMixController.java` | Estado de Mute e Solo por canal |
| `ChannelVolumeSettingsStore.java` | Persistência dos volumes individuais dos canais |
| `MasterVolumeSettingsStore.java` | Persistência do volume master |
| `SoundFontManager.java` | Importação, validação, carregamento, listagem de presets e descarregamento de SF2 |
| `SoundFontLibraryStore.java` | Disponibilidade e exclusão segura das bibliotecas importadas |
| `PolyphonySettingsStore.java` | Persistência do limite de polifonia |
| `EffectsSettingsStore.java` | Persistência dos parâmetros e estados dos efeitos |
| `UsbMidiInput.java` | Descoberta e recepção de MIDI USB e dispositivos virtuais do serviço MIDI Android |
| `BleMidiInput.java` | Busca, permissões, conexão e recepção BLE MIDI |
| `MidiRouter.java` | Entrada USB/BLE comum, curvas de resposta de Velocity por canal e coordenação do roteamento |
| `MidiPartRouter.java` | Encaminhamento de uma entrada MIDI para várias partes internas, com rastreamento de notas/Sustain por origem e filtros MIDI | 
| `InstrumentPart.java` / `InstrumentPartStore.java` | Modelo imutável e persistência/migração de instrumentos independentes | 
| `MidiInputRoute.java` / `MidiRoutingStore.java` | Persistência das associações entre canais de entrada e partes de destino | 
| `MidiRoutingSheet.java` | Interface para associar instrumentos a cada canal MIDI de entrada | 
| `MidiPartSettingsSheet.java` | Interface de filtros Program Change e Control Change por instrumento |
| `NativeBridge.java` | Declarações JNI e acesso Java ao motor nativo |
| `NativeEngineLifecycle.java` | Contagem de referências e coordenação do ciclo de vida do motor nativo |
| `AudioEngine.java` | AudioTrack, thread de renderização, escrita dos buffers e diagnóstico de underruns |
| `synth_engine.cpp/.h` | Implementação nativa que encapsula as operações do FluidSynth |
| `native_player.cpp` | Funções JNI exportadas e encaminhamento para o motor nativo |

Os arquivos Java ficam em `android-app/app/src/main/java/com/rodolphofriedrich/fluidsynth/`; os arquivos C++ específicos da integração Android ficam em `android-app/app/src/main/cpp/`.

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
- A Velocity recebida por USB/BLE é encaminhada conforme a curva de resposta do canal (linear por padrão); não há controle global de Velocity no cabeçalho.

## Efeitos

Reverb e Chorus são controlados globalmente. `EffectsSettingsStore` persiste parâmetros e estados; os presets preenchem parâmetros já existentes e são aplicados como uma atualização única. Os knobs aplicam os valores ao soltar o controle, evitando chamadas globais repetidas durante o arraste.

## Motor nativo Android

- O APK Android compila o upstream FluidSynth **2.6.3**, fixado pelo gitlink `vendor/fluidsynth` no commit `cd8b576ae6d33b805378356e5b33ec9f9c5b2e1b`.
- `CMakeLists.txt` compila o FluidSynth como biblioteca estática e o vincula a `libplayer.so`; backends de áudio e integrações de desktop não utilizados pelo aplicativo ficam desativados.
- O linker mantém alinhamento ELF de 16 KB para os segmentos LOAD das bibliotecas nativas Android.
- A atualização do upstream não altera `native_player.cpp`, `synth_engine.cpp/.h`, a API JNI, o `AudioEngine`, a thread de renderização nem a estratégia de sincronização do motor.
- Como a versão upstream pode alterar comportamento padrão de DSP, interpolação e reverb, a validação física de áudio, SoundFonts, MIDI e efeitos continua obrigatória após a atualização.
- O submódulo `vendor/fluidsynth` é a fonte do build Android. `src/` e `include/` na raiz permanecem como cópia de referência para a configuração CMake não Android.

## Decisões de estabilidade e desempenho

- Todas as declarações JNI estão centralizadas em `NativeBridge.java`.
- `AudioEngine.java` administra a saída `AudioTrack` e sua thread, separadamente da interface.
- `NativeEngineLifecycle` impede que uma Activity antiga encerre o motor enquanto uma nova instância já o utiliza.
- A listagem de presets utiliza uma instância temporária do FluidSynth, separada do sintetizador ativo, para evitar bloquear a renderização durante essa consulta.
- O descarregamento de SoundFonts utiliza `reset_presets=0`, evitando redefinir os presets dos demais canais.
- A carga efetiva de um SF2 ainda utiliza o mutex do motor. Esse bloqueio não foi removido: fazê-lo sem uma estratégia de sincronização segura poderia introduzir corrupção de estado ou falhas de áudio.
- A saída solicita modo de baixa latência quando disponível e monitora underruns; o resultado depende do hardware e da implementação de áudio do Android.

## Interface responsiva

- A grade de canais usa 2 colunas × 8 linhas em retrato e 4 × 4 em paisagem.
- Volume master e acesso aos efeitos ficam na barra superior da área MIDI.
- Em telas estreitas, os efeitos ocupam a tela inteira.
- Em telas maiores, o painel de efeitos ocupa uma parte da área e permite operar MIDI e efeitos simultaneamente.
- A mudança de orientação reorganiza os componentes sem reiniciar o motor de áudio.

## Limites conhecidos da organização atual

A interface é construída programaticamente em classes próprias. `MidiScreen.java`, `SettingsScreen.java` e `EffectsScreen.java` montam suas áreas; `AppUi.java` centraliza estilos e componentes visuais compartilhados. `MainActivity.java` coordena as telas e conecta os controles à lógica do aplicativo. A separação da construção visual não equivale a uma arquitetura MVVM completa nem a uma camada de serviço Android dedicada.

Essas separações podem evoluir em etapas posteriores, desde que não provoquem alterações desnecessárias no motor ou regressões nos recursos já validados.

## Estado

As fases de estabilidade, refatoração, MIDI, efeitos, mixer responsivo, acabamento visual, roteamento multitimbral e atualização para FluidSynth 2.6.3 foram integradas à branch principal. Os testes físicos do APK de referência #258 foram confirmados como aprovados pelo usuário. O build #454 do motor 2.6.3 concluiu com sucesso e a inspeção ELF confirmou alinhamento de 16 KB nos três ABIs; os testes físicos de regressão do novo motor e do multitimbral ainda estão pendentes.

Consulte [android-app/ROADMAP.md](android-app/ROADMAP.md) e [android-app/STABLE_BASELINE.md](android-app/STABLE_BASELINE.md) para o registro dos testes e builds.
