# Regras permanentes de layout

Estas regras fazem parte dos requisitos de produto e devem ser preservadas em toda refatoração de interface, navegação ou responsividade.

## Painel de configuração/seleção de SoundFont

O seletor de SoundFont associado ao canal MIDI deve seguir sempre esta regra:

- **Celular em retrato:** abrir como tela cheia.
- **Celular em paisagem:** abrir como painel lateral retrátil à direita, mantendo a tela MIDI visível ao fundo.
- **Tablet, em qualquer orientação:** abrir como painel lateral retrátil à direita, mantendo a tela principal visível.
- O painel deve permitir rolagem própria, fechar/cancelar e retornar ao contexto do canal selecionado.
- Não substituir esse comportamento por bottom sheet ou diálogo centralizado.

## Responsividade

- A navegação inferior permanece fixa.
- Conteúdos roláveis reservam espaço inferior suficiente para que o último item fique totalmente visível.
- Em celulares em paisagem, dividir a área principal entre MIDI à esquerda e efeitos à direita, com rolagem independente.
- Em tablets, manter a divisão proporcional entre MIDI e efeitos em qualquer orientação, sem sobreposição.
- Em telefones, evitar controles excessivamente largos e preservar áreas de toque acessíveis.

## Controles MIDI

- Todos os controles contínuos de CC na página MIDI usam knobs no padrão visual dos knobs de Reverb/Chorus.
- Preservar os valores por canal, envio MIDI, persistência e liberação de Sustain ao trocar de canal ou sair da página.


## Mixer principal e edição modal por canal

A tela principal deve manter o mixer e a edição do canal no mesmo espaço de trabalho:

- Em paisagem, exibir oito tiras por banco e alternar entre os canais 1–8 e 9–16. Em telefones estreitos, usar rolagem horizontal para preservar áreas de toque; em telas maiores, mostrar as oito tiras simultaneamente.
- Em retrato, organizar os canais em duas colunas, mantendo acesso aos 16 canais.
- Manter o mixer ocupando a área central completa. A edição de canal deve abrir em janela modal acionada pelo botão `...` da faixa, sem desmontar o mixer nem perder seleção, banco ou valores.
- O cabeçalho ou nome do instrumento seleciona o canal. Mute, Solo e fader não alteram o foco.
- A troca de instrumento deve ser uma ação separada e explícita.
- Mostrar o valor de volume em cada faixa; o fader vertical deve possuir escala de ticks e toque duplo para restaurar 100%.
- Aplicar opacidade reduzida aos canais mutados ou excluídos pelo Solo.
- O indicador de atividade MIDI deve refletir eventos reais e não acender em canais inaudíveis.

### Paleta padrão

| Elemento | Cor |
|---|---|
| Fundo | `#080D14` |
| Cartões | `#111926` |
| Bordas | `#243244` |
| Canal selecionado | `#192E4A` |
| Destaque azul | `#3A96DD` |
| Texto principal | `#E6EDF3` |
| Texto secundário | `#8A9BB0` |
| Títulos de seção | `#D9A441` |
| Fader | `#C47A2C` |
| Mute ativo | fundo `#4A1C24`, borda `#C94A58` |
| Solo ativo | fundo `#463B14`, borda `#D4A024` |
| Erro real | `#D9534F` |

Os botões M e S devem conservar formato de botão, contorno e área de toque nos estados ativo e inativo. Não usar vermelho como decoração nem confundir seleção com Mute.


## Painel Controles por canal

- O botão `Controles` em cada faixa abre uma única janela modal com as áreas Timbre, FX e CS-80.
- Não exibir botão FX na barra superior nem aba CS-80 na navegação inferior.
- Reutilizar os painéis e controladores existentes; não duplicar processamento, estado ou persistência.
- Fechar o modal deve preservar seleção, banco, Mute, Solo, volume e estado dos efeitos.


## Padrão dos controles de síntese e efeitos

- Valores contínuos nas áreas Timbre, FX/MIDI e CS-80 usam sliders verticais padronizados.
- Fader laranja, trilho escuro, fundo grafite, bordas ardósia e azul de destaque devem ser compartilhados; não criar paleta exclusiva para FX ou CS-80.
- Reverb e Chorus globais aparecem juntos na área FX Global; controles MIDI ficam agrupados na área MIDI.
- Envios CC 91/93 aparecem uma única vez, na área FX/MIDI, com persistência compartilhada.
- Não duplicar seleção de canal/instrumento dentro de subáreas do modal; usar o contexto do canal selecionado no mixer.
- Botões e seletores permanecem apenas para ações discretas, como ligar/desligar, presets e curva de velocidade.


## Revisão visual — paleta roxa e navegação superior (2027-01-02)

- Fundo base: `#080D16`; superfícies: `#111927`; superfícies elevadas: `#172233`; bordas: `#243247`.
- Acento ciano: `#38A6F0`; preenchimento dos faders: `#8B5CF6`; trilho: `#1B2436`; tampa metálica: `#CBD5E1`.
- Títulos de seção em lavanda `#B79CFF`; âmbar reservado ao estado Solo; erro em `#F87171`.
- Navegação inferior removida. O acesso às configurações fica na barra superior, junto ao botão SF2, e a própria barra permanece disponível para retornar ao mixer.
- Botão Panic identificado por texto; modal sem margens horizontais duplicadas e com área inferior segura.
- FX Global mantém Reverb e Chorus em grade compacta 2×2; MIDI/Roteamento permanece em área separada.
- Timbre reorganizado em cartões distintos de afinação, filtro, envelope ADSR e LFO/vibrato, com até três colunas e rótulos limitados a duas linhas.
- A validação física deve confirmar recortes, gesture bar, legibilidade e distribuição real em retrato/paisagem.
