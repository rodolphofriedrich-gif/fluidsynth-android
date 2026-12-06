# Arquitetura do FluidSynth Player para Android

## Preservação dos geradores SF2 e carregamento

`fluid_synth_set_gen()` recebe offsets, não valores absolutos. Os parâmetros de filtro, ADSR e LFO são convertidos em deltas em relação aos valores neutros do editor; os deltas neutros são zero, preservando os valores definidos em cada preset. Ataque, decaimento e liberação usam diferenças em timecents; cutoff e frequência de LFO usam diferenças logarítmicas. O carregamento de bibliotecas ocorre em um sintetizador auxiliar persistente fora do mutex de áudio. O objeto SoundFont é destacado dessa instância e transferido para o sintetizador principal sob lock. A instância auxiliar permanece viva até o encerramento do motor porque os callbacks de arquivo do SoundFont referenciam o loader dela. Como `fluid_synth_add_sfont()` reinicia seleções de programa, os canais anteriormente carregados são explicitamente restaurados e os canais vazios permanecem sem preset.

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
                 ├──> MidiRouter ──> NativeBridge ──> SynthEngine / FluidSynth
BLE MIDI ────────┘                                      │
                                                       v
AudioEngine <──────────── renderização nativa <────────┘
      │
      v
AudioTrack (Android)
```

O teclado virtual na tela não faz parte da interface atual. As notas chegam de controladores externos por USB ou BLE. O `MidiRouter` centraliza eventos das diferentes origens. Ele rastreia notas e sustain por origem e canal para impedir que a soltura de uma origem interrompa uma nota ainda mantida por outra. Também libera notas pendentes ao desconectar uma origem ou encerrar a sessão e trata All Notes Off, All Sounds Off e Reset All Controllers.

## Módulos implementados

| Arquivo ou módulo | Responsabilidade atual |
|---|---|
| `MainActivity.java` | Ciclo de vida da Activity, coordenação das telas e integração dos recursos |
| `MidiScreen.java` | Interface MIDI: 16 canais, Velocity e controles do mixer |
| `Cs80Screen.java` | Aba principal dedicada ao editor CS-80, contexto do canal/instrumento e seleção de canal |
| `Cs80ModulationMatrixPanel.java` | Interface das quatro rotas de modulação, fontes, intensidade e ativação |
| `Cs80ModulationMatrixStore.java` | Persistência das rotas da matriz por canal MIDI |
| `TimbreScreen.java` | Construção dos controles de edição de timbre; fornece o painel CS-80 à tela dedicada |
| `SettingsScreen.java` | Interface de Configurações: dispositivos MIDI, polifonia e gestão/importação de bibliotecas SF2 |
| `EffectsScreen.java` | Interface global de Reverb e Chorus, parâmetros e presets |
| `EffectsWorkspaceController.java` | Painel de processamento de áudio em tela inteira ou dividido conforme o espaço disponível |
| `ChannelInstrumentSheet.java` | Seleção da biblioteca SF2 para o canal escolhido |
| `AppUi.java` | Componentes visuais compartilhados, estilos, cores e painéis |
| `ScreenNavigator.java` | Navegação entre as telas principais |
| `Track.java` / `TrackManager.java` | Estado dos 16 canais, SoundFont/preset por canal, ativação e restauração persistente |
| `ChannelMixController.java` | Estado de Mute e Solo por canal |
| `ChannelVolumeSettingsStore.java` | Persistência dos volumes individuais dos canais |
| `MasterVolumeSettingsStore.java` | Persistência do volume master |
| `SoundFontManager.java` | Importação, validação, carregamento, listagem de presets e descarregamento de SF2 |
| `SoundFontLibraryStore.java` | Disponibilidade e exclusão segura das bibliotecas importadas |
| `PolyphonySettingsStore.java` | Persistência do limite de polifonia |
| `VelocitySettingsStore.java` | Persistência da configuração de Velocity |
| `EffectsSettingsStore.java` | Persistência dos parâmetros e estados dos efeitos |
| `UsbMidiInput.java` | Descoberta e recepção de MIDI USB e dispositivos virtuais do serviço MIDI Android |
| `BleMidiInput.java` | Busca, permissões, conexão e recepção BLE MIDI |
| `MidiRouter.java` | Entrada MIDI comum, rastreamento de notas/sustain e limpeza por origem |
| `NativeBridge.java` | Declarações JNI e acesso Java ao motor nativo |
| `NativeEngineLifecycle.java` | Contagem de referências e coordenação do ciclo de vida do motor nativo |
| `AudioEngine.java` | AudioTrack, thread de renderização, escrita dos buffers e diagnóstico de underruns |
| `synth_engine.cpp/.h` | Implementação nativa que encapsula as operações do FluidSynth |
| `native_player.cpp` | Funções JNI exportadas e encaminhamento para o motor nativo |

Os arquivos Java ficam em `android-app/app/src/main/java/com/rodolphofriedrich/fluidsynth/`; os arquivos C++ específicos da integração Android ficam em `android-app/app/src/main/cpp/`.

## Editor CS-80

O editor CS-80 está em uma aba principal própria. O conteúdo de edição ocupa a área disponível da tela e usa rolagem vertical para os parâmetros. A aba permite selecionar um dos 16 canais MIDI sem sair do editor e exibe o instrumento associado ao canal.

Parâmetros atualmente expostos:

- Envelope VCA: Delay e Hold.
- Envelope de modulação: Delay, Hold, Attack, Decay, Sustain e Release.
- Destinos de modulação para filtro e pitch.
- LFO principal com Delay e modulação de filtro/volume.
- Vibrato independente com Delay, frequência e profundidade de pitch.

Os parâmetros são aplicados ao motor durante a edição e persistidos por canal. A matriz acrescenta quatro rotas com destinos fixos (Cutoff, Pitch, Pan e Attenuation), fontes selecionáveis (Velocity, Key, Key Pressure, Channel Pressure, Pitch Wheel, CC1, CC2, CC4, CC11 e CC74), intensidade bipolar e ativação individual.

A API pública da versão FluidSynth incorporada disponibiliza moduladores default globais. Para manter as rotas isoladas por canal, o aplicativo usa CC 102–117 como gates internos (um por canal). Esses CCs são reservados e filtrados da entrada MIDI externa; após Reset All Controllers (CC121), os gates são restaurados. As alterações de identidade da rota removem o modulador anterior antes de registrar o novo. Quando uma rota muda, o motor registra a atualização pendente e a aplica às vozes já ativas no contexto de síntese, imediatamente antes do próximo bloco de renderização; as notas seguintes recebem a configuração default atualizada. Isso evita chamar a API de manipulação de vozes fora do contexto de síntese e não altera o algoritmo de renderização. A matriz permanece independente por canal MIDI, mas ainda não equivale à edição por parte/instrumento da futura arquitetura multitimbral.

## Mixer e volumes

- Cada canal mantém estado próprio de ativação, Solo e volume.
- O Solo é exclusivo; ao desativá-lo, os estados Mute individuais são restaurados.
- O volume individual é aplicado por MIDI CC7 e persistido por canal.
- O volume master atua na saída `AudioTrack`, sem modificar Velocity.
- A configuração de Velocity não cria um teclado virtual na tela e não deve alterar mensagens recebidas de controladores USB/BLE.

## Efeitos

Reverb e Chorus são controlados globalmente. `EffectsSettingsStore` persiste parâmetros e estados; os presets preenchem parâmetros já existentes e são aplicados como uma atualização única. Os knobs aplicam os valores ao soltar o controle, evitando chamadas globais repetidas durante o arraste.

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
- Volume master, Velocity e acesso ao processamento de áudio ficam na barra superior da área MIDI.
- A aba CS-80 ocupa a área de conteúdo principal, mantendo a navegação inferior.
- Em telas estreitas, o processamento de áudio ocupa a tela inteira.
- Em telas maiores, o painel de processamento ocupa uma parte da área e permite operar MIDI e efeitos simultaneamente.
- A tela de Configurações de SoundFont segue o comportamento responsivo previsto para retrato e paisagem.
- A mudança de orientação reorganiza os componentes sem reiniciar o motor de áudio.

## Limites conhecidos da organização atual

A interface é construída programaticamente em classes próprias. `MidiScreen.java`, `SettingsScreen.java`, `EffectsScreen.java` e `Cs80Screen.java` montam suas áreas; `AppUi.java` centraliza estilos e componentes visuais compartilhados. `MainActivity.java` coordena as telas e conecta os controles à lógica do aplicativo. A separação da construção visual não equivale a uma arquitetura MVVM completa nem a uma camada de serviço Android dedicada.

Essas separações podem evoluir em etapas posteriores, desde que não provoquem alterações desnecessárias no motor ou regressões nos recursos já validados.

## Estado

As fases de estabilidade, MIDI, efeitos, mixer responsivo e acabamento visual foram integradas. O editor CS-80 recebeu duas etapas de parâmetros (envelopes, LFO e vibrato) e uma terceira entrega de navegação em aba exclusiva, integrada pelo PR #54.

- PR [#52](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/52) — envelopes e modulação.
- PR [#53](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/53) — LFO e vibrato.
- PR [#54](https://github.com/rodolphofriedrich-gif/fluidsynth-android/pull/54) — aba dedicada CS-80; merge commit `1b16e5afdb50d358a9acea9d373c577cc48bb0da`.
- Build Android [#422](https://github.com/rodolphofriedrich-gif/fluidsynth-android/actions/runs/47583631971) — concluído com sucesso.

Consulte [android-app/ROADMAP.md](android-app/ROADMAP.md) e [android-app/STABLE_BASELINE.md](android-app/STABLE_BASELINE.md) para o registro de builds e testes.
