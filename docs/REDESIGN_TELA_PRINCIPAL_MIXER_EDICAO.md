# Redesenho da tela principal — Mixer e edição integrada

**Branch de trabalho:** `ui/redesign-mixer-editor-2027-01`  
**Base:** `master`  
**Escopo:** interface Android, organização visual, navegação e ergonomia.  
**Idioma dos documentos e da interface:** português do Brasil.

## 1. Objetivo

Reorganizar a experiência principal em um mixer multicanal que ocupa toda a área central. A edição do canal ocorre em janela modal acionada exclusivamente pelo botão `...` de cada faixa. A identidade visual preserva a paleta atual, com hierarquia clara entre seleção, nível, Mute, Solo e alertas.

A implementação deve aproveitar os componentes, controladores e estados já existentes. Não duplicar regras de negócio nem criar controles que aparentem funcionar sem estarem conectados ao estado real do aplicativo.

## 2. Paleta visual

| Elemento | Cor |
|---|---|
| Fundo geral | `#080D14` |
| Superfície/cartões | `#111926` |
| Borda de superfície | `#243244` |
| Canal selecionado | `#192E4A` |
| Destaque de seleção | `#3A96DD` |
| Texto primário | `#E6EDF3` |
| Texto secundário | `#8A9BB0` |
| Títulos de seção | `#D9A441` |
| Preenchimento de fader | `#C47A2C` |
| Mute ativo | fundo `#4A1C24`, borda `#C94A58` |
| Solo ativo | fundo `#463B14`, borda `#D4A024` |
| Alerta de erro | `#D9534F` |

Os botões M e S devem manter formato, contorno e área de toque também quando inativos. As cores fortes representam exclusivamente o estado ativo. Vermelho não deve ser usado como decoração ou seleção.

## 3. Estrutura da tela em paisagem

A tela principal deve conter três zonas persistentes:

- **Zona A — barra superior:** SF2/Master, identificação do canal selecionado com atividade MIDI e setas de navegação e Panic.
- **Zona B — mixer:** oito canais visíveis por banco, com alternância entre canais 1–8 e 9–16. Cada faixa possui instrumento, Mute, Solo, fader vertical e botão `Controles`.
- **Zona C — navegação inferior:** acesso às telas Mixer/Edição e Ajustes.

O editor de canal não ocupa espaço permanente no mixer. O botão `Controles` abre uma janela modal com as áreas Timbre, FX e CS-80, preservando o estado da tela principal. O botão FX da barra superior e a aba CS-80 da navegação inferior são removidos.

A navegação inferior permanece fixa e respeita as áreas de gesto do Android. O acesso a FX e CS-80 fica dentro do painel modal `Controles`, aberto a partir da faixa.

## 4. Zona A — barra superior

- Transporte compacto com teclado/piano, Play e Stop.
- Display de posição musical, compasso e BPM; edição por toque somente se houver suporte real no modelo de transporte.
- Cartão de contexto com canal selecionado, nome completo do instrumento e botão SF2 para abrir a biblioteca.
- Setas para canal anterior/próximo.
- Indicador de atividade MIDI no LED do canal selecionado e atalhos para biblioteca SF2 e Panic.
- Evitar truncar o nome do instrumento; permitir redução moderada da fonte e até duas linhas quando necessário.

## 5. Zona B — mixer multicanal

- Seletor segmentado de bancos 1–8 e 9–16, com indicador de canais ativos.
- Oito tiras verticais compactas em paisagem.
- Cada tira contém: número/nome do canal, indicador de atividade, instrumento em até duas linhas, panorama, botões M/S, fader vertical e menu de opções.
- O toque no cabeçalho ou no nome do instrumento seleciona o canal.
- Arrastar o fader ou tocar M/S não altera o canal em edição.
- Canal selecionado: superfície azul-ardósia e indicador lateral azul.
- Canal mutado ou excluído pelo Solo: opacidade reduzida, sem confundir esse estado com seleção.
- Mostrar o valor de volume em cada faixa, com fader vertical ampliado e escala de ticks.
- Toque duplo no fader restaura 100%.
- O menu rápido deve oferecer apenas ações já implementadas. Ações futuras podem ser apresentadas como indisponíveis, nunca como funcionais.

## 6. Master e efeitos globais

- Coluna fixa à direita, separada do mixer por divisor sutil.
- Cartões de Reverb, Chorus, Delay e Compressor com estado visual inequívoco.
- Toque simples liga/desliga apenas quando o efeito existir e estiver conectado ao processamento.
- Controles de intensidade podem ser expandidos inline.
- Fader master vertical, escala, valor e medidor estéreo com indicador de clip.

**Regra de integridade funcional:** a presença visual de Delay, Compressor, Drive ou qualquer outro efeito não autoriza simular processamento. Antes de habilitar um controle, confirmar se há implementação e persistência correspondentes. Se não houver, registrar como pendência e manter o controle oculto ou claramente indisponível.

## 7. Editor modal do canal

Acesso: botão `Controles` no rodapé de cada faixa. Ao abrir, selecionar o canal correspondente e exibir janela modal inferior com título `CONTROLES — CANAL NN · instrumento`, botão X e áreas Timbre, FX e CS-80. O toque fora ou um gesto de arrastar para baixo no cabeçalho fecha a janela. O mixer permanece montado e conserva seu estado.

Módulos previstos:

1. **Voz/Síntese:** operador/ratio, índice de modulação, detune, brilho/timbre e mix.
2. **Filtro:** cutoff, ressonância, quantidade de envelope e modo LP/HP/BP.
3. **Envelope:** Attack, Decay, Sustain e Release.
4. **LFO/Modulação:** rate, depth, pitch modulation e forma de onda.
5. **Envios de efeitos:** Reverb, Chorus, Delay e Drive.
6. **MIDI/Roteamento:** entrada/saída, banco/programa, velocidade, transposição e oitava.

Os módulos devem rolar horizontalmente quando a largura não permitir exibição integral. Em tablets, priorizar exibição simultânea sem rolagem.

**Mapeamento obrigatório:** cada controle deve ser ligado ao estado/controlador existente ou acompanhado de uma implementação funcional específica, com persistência e testes. Não criar parâmetros fictícios para preencher o layout. Controles sem suporte atual devem ser identificados no planejamento como pendentes.

## 8. Navegação inferior

Abas previstas:

- Mixer/Edição
- Roteamento
- Teclado/Pads
- Ajustes

A navegação inferior mantém Mixer/Edição e Ajustes. O CS-80 fica disponível dentro da área `Controles` de cada faixa.

## 9. Responsividade e ergonomia

- Paisagem em telefone: oito tiras no banco atual; inspector com rolagem horizontal por módulos.
- Tablet: ampliar módulos e exibir o máximo possível sem rolagem.
- Retrato: reorganizar as zonas sem reduzir áreas de toque abaixo de dimensões acessíveis; manter navegação inferior e rolagem independente.
- Seleção de canal separada das ações de fader, Mute e Solo.
- LEDs de atividade devem refletir atividade real e audibilidade, não apenas animação decorativa.
- Respeitar insets, barra de gestos e áreas seguras do sistema.

## 10. Estratégia de implementação

1. Mapear a hierarquia atual de `MainActivity`, `MidiScreen`, `MainScreenLayoutController`, `MainScreenNavigationController`, `ResponsiveLayoutController`, `VisualTheme` e componentes de canal.
2. Definir a nova composição visual em componentes menores, evitando concentrar tudo em `MainActivity`.
3. Aplicar primeiro paleta, superfícies, tipografia, cartões e navegação.
4. Reorganizar o mixer em oito tiras e implementar a alternância de bancos sem alterar o modelo de 16 canais.
5. Integrar a seleção do canal ao cabeçalho superior e ao inspector.
6. Integrar módulos existentes de timbre e efeitos, sem alterar o motor nativo nesta etapa.
7. Tratar funcionalidades ainda não existentes como pendências explícitas, sem criar comportamento simulado.
8. Adaptar retrato, paisagem e tablets.
9. Executar testes unitários, Lint e compilação do APK. Testes físicos ficam para a etapa final.

## 11. Limites de escopo e segurança

- Não modificar JNI, C/C++, FluidSynth nativo, ciclo de áudio, transporte MIDI USB/BLE ou permissões sem autorização específica.
- Não alterar contratos de áudio ou roteamento apenas para acomodar o layout.
- Preservar persistência, seleção, Mute/Solo, volume, SoundFonts e funcionamento do CS-80.
- Não remover telas ou funções existentes antes de confirmar que seus fluxos foram incorporados e continuam acessíveis.
- Toda documentação nova ou atualizada deve permanecer em português do Brasil.

## 12. Critérios de aceite visual e funcional

- A branch parte de `master` e não altera a branch estável.
- Oito canais são apresentados por banco e os 16 permanecem acessíveis.
- O mixer ocupa toda a área central, sem editor inferior fixo.
- Cada faixa abre a edição do próprio canal em janela modal e o mixer mantém seu estado ao fechar.
- Seleção de canal não é disparada por M/S ou pelo fader.
- Estado selecionado, Mute e Solo têm distinção visual consistente.
- O nome do instrumento é legível sem truncamento agressivo.
- Mixer, inspector e master/efeitos permanecem utilizáveis em paisagem e tablet.
- Nenhum controle visual aparenta executar uma função que não esteja implementada.
- Testes automatizados, Lint e build do APK passam antes de solicitar validação física.


## 13. Registro da implementação visual

### Implementado nesta etapa

- Tokens de cor atualizados para a paleta azul-marinho, ardósia, ciano, âmbar e laranja.
- Mixer reorganizado em dois bancos de oito canais.
- Paisagem: oito tiras por banco. Em telefones estreitos, o banco usa rolagem horizontal para preservar a largura mínima de cada tira; em telas maiores, as oito tiras ficam visíveis simultaneamente. Retrato: duas colunas.
- Os oito canais do banco atual permanecem visíveis, inclusive os canais ainda sem instrumento.
- Faders de volume dos canais redesenhados na vertical.
- Estados de seleção, Mute e Solo com cores semânticas distintas.
- Canais inaudíveis com opacidade reduzida.
- Valor do fader exibido em todas as oito faixas.
- Fader ampliado para 150 dp, com escala de ticks e toque duplo para restaurar 100%.
- Setas anterior/próximo no cartão superior percorrem os 16 canais e alternam automaticamente o banco.
- Toque no cabeçalho ou nome do instrumento seleciona o canal; o botão SF2 abre o fluxo de biblioteca/troca do canal selecionado.
- Editor de timbre, FX e CS-80 existentes removidos da área permanente do mixer e reunidos em janela modal inferior pelo botão `Controles` de cada faixa.
- A janela modal possui título com canal/instrumento, botão de fechar, abas Timbre/FX/CS-80, conteúdo rolável e fechamento por toque fora. O mixer permanece preservado por trás.
- O mixer usa a altura disponível integral da área central; não há divisão vertical com inspector.
- Indicadores de atividade MIDI usam eventos recebidos e só acendem quando o canal está visível e audível.
- Barra superior e largura mínima das tiras adaptadas para paisagem compacta.
- Mantido o painel existente de processamento global, sem inventar controles de efeitos ainda não implementados.

### Pendências para as próximas etapas

- Completar a barra superior com transporte, posição musical e BPM somente quando houver suporte real no modelo de transporte.
- Ajustar o LED de atividade MIDI do cartão superior durante testes físicos.
- Reestruturar a coluna Master/FX para ocupar largura fixa e apresentar medidor estéreo/clip quando houver fonte de medição adequada.
- Confirmar a disponibilidade de panorama por canal antes de criar o knob de Pan.
- Expandir os módulos de timbre apenas com parâmetros realmente suportados e persistidos; mapear FM/Osc, ADSR completo, formas de onda e envios adicionais sem simular processamento.
- Validar proporções, altura dos faders, área de toque e janela modal em dispositivos físicos.
- Validar o tempo de indicação MIDI e a resposta visual durante uso real com controladores.
- Reorganizar a navegação inferior para Roteamento, Teclado/Pads e Ajustes somente quando cada destino tiver fluxo funcional próprio.
- Validar em celular retrato, celular paisagem e tablet; revisar espaçamentos, legibilidade e áreas de toque.

### Estado de validação

A implementação deve passar por testes unitários, Android Lint e compilação do APK no GitHub Actions antes da validação física. A aprovação visual final depende de teste no dispositivo Android real.


## 14. Consolidação do painel Controles

- O botão de cada faixa foi renomeado de `...` para `Controles`.
- A janela modal passou a oferecer três áreas: Timbre, FX e CS-80.
- A área FX contém o painel existente de Reverb, Chorus e controles MIDI já implementados.
- A área CS-80 contém o editor e a ativação/desativação do processamento já existentes.
- O botão FX da barra superior e a aba CS-80 da navegação inferior foram removidos; Ajustes permanece na navegação.
- Os painéis existentes são reutilizados, sem duplicar lógica de processamento nem alterar JNI/C++.
- A validação de navegação entre as três áreas, persistência e processamento permanece obrigatória no dispositivo físico.


## 15. Padronização de Timbre, FX e CS-80

- Os controles contínuos das áreas Timbre, FX/MIDI e CS-80 usam o mesmo componente de slider vertical, com fader laranja e trilho escuro da paleta principal.
- Os destaques e estados ativos usam o azul padrão do aplicativo; o roxo exclusivo de FX foi removido.
- Timbre agrupa afinação de sample, filtro, envelope e LFO. Os envios de Reverb/Chorus foram retirados desta área porque já são controles MIDI CC 91/93 na área FX/MIDI e compartilham a mesma persistência.
- FX Global apresenta Reverb e Chorus juntos na mesma tela, com cartões e controles independentes; a segunda área reúne MIDI por canal, Sustain, Pitch Bend e curva de velocidade.
- CS-80 não repete a seleção de canal/instrumento: o contexto vem da faixa escolhida no mixer e do cabeçalho do modal.
- Os controles categóricos (ativação, presets e curva de velocidade) continuam como botões/seletores, pois não representam valores contínuos e não devem ser convertidos em sliders artificiais.
- Nenhum parâmetro de síntese ou efeito sem suporte confirmado foi adicionado. Os parâmetros existentes cobrem afinação, filtro/ADSR, LFO, Reverb, Chorus, CC MIDI, Pitch Bend e os 16 controles CS-80.


## Revisão visual — paleta roxa e navegação superior (2027-01-02)

- Fundo base: `#080D16`; superfícies: `#111927`; superfícies elevadas: `#172233`; bordas: `#243247`.
- Acento ciano: `#38A6F0`; preenchimento dos faders: `#8B5CF6`; trilho: `#1B2436`; tampa metálica: `#CBD5E1`.
- Títulos de seção em lavanda `#B79CFF`; âmbar reservado ao estado Solo; erro em `#F87171`.
- Navegação inferior removida. O acesso às configurações fica na barra superior, junto ao botão SF2, e a própria barra permanece disponível para retornar ao mixer.
- Botão Panic identificado por texto; modal sem margens horizontais duplicadas e com área inferior segura.
- FX Global mantém Reverb e Chorus em grade compacta 2×2; MIDI/Roteamento permanece em área separada.
- Timbre reorganizado em cartões distintos de afinação, filtro, envelope ADSR e LFO/vibrato, com até três colunas e rótulos limitados a duas linhas.
- A validação física deve confirmar recortes, gesture bar, legibilidade e distribuição real em retrato/paisagem.
