# Checklist de validação física — FluidSynth Player para Android

Esta bateria deve ser executada **somente depois** de todos os testes unitários, Android Lint e build APK passarem no GitHub Actions. Os resultados do APK histórico #258 não substituem esta validação da versão atual.

## Identificação do teste

Registrar antes de começar:
- Commit da `master` usado para gerar o APK.
- Número/link da execução do GitHub Actions e nome do artefato.
- Modelo do aparelho e versão do Android.
- Controladores MIDI conectados e tipo de conexão.

## 1. Instalação e permissões

- [ ] Instalar o APK atual em instalação limpa.
- [ ] Abrir o aplicativo sem encerramento inesperado.
- [ ] Conceder as permissões Bluetooth/notificações solicitadas e confirmar que a recusa não causa falha.
- [ ] Fechar e reabrir o aplicativo; confirmar que as configurações e SoundFonts permanecem.

## 2. Áudio, foco e segundo plano

- [ ] Carregar um SF2, iniciar reprodução MIDI e confirmar saída estéreo.
- [ ] Apagar a tela e manter reprodução por pelo menos 10 minutos; desbloquear e confirmar continuidade sem travamentos ou notas presas.
- [ ] Testar Play, Pause e Stop na notificação.
- [ ] Interromper o áudio com outro aplicativo/uma chamada e verificar pausa e retomada após o foco retornar.
- [ ] Desconectar fones com fio ou Bluetooth durante a reprodução; confirmar pausa automática e que o som não migra inesperadamente para o alto-falante.
- [ ] Reconectar os fones e retomar manualmente.
- [ ] Encerrar o aplicativo pela interface do sistema e confirmar liberação correta do áudio e do serviço.

## 3. MIDI USB, BLE e multitimbral

- [ ] Testar o Yamaha P95b por USB.
- [ ] Testar o M‑Vave Pad Pocket por BLE MIDI.
- [ ] Quando disponível, testar também o controlador/interface USB MIDI HiFing.
- [ ] Manter duas fontes MIDI conectadas simultaneamente e confirmar que ambas tocam.
- [ ] Enviar a mesma nota pelas duas fontes; soltar uma fonte e confirmar que a outra continua sustentando sua nota.
- [ ] Desconectar uma fonte enquanto ela mantém notas e Sustain; confirmar liberação apenas das notas dessa fonte.
- [ ] Manter Sustain ativo em duas fontes; desconectar uma e confirmar que o pedal da outra continua ativo até sua própria liberação.
- [ ] Roteie a mesma entrada MIDI para dois instrumentos diferentes e confirmar reprodução em camadas simultâneas.
- [ ] Carregue um instrumento em um canal; confirme que canais sem parte atribuída continuam silenciosos mesmo ao receber Note On e CC7.
- [ ] Roteie um instrumento para mais de um canal MIDI de entrada.
- [ ] Manter uma nota pressionada, alterar a rota e soltar a nota; confirmar Note Off no destino original.
- [ ] Testar CC1, CC7, CC10, CC11, CC64, CC71, CC74, CC91 e CC93 e confirmar alteração audível dos parâmetros correspondentes.
- [ ] Testar Program Change habilitado/desabilitado por parte.
- [ ] Enviar Bank Select MSB sem LSB e confirmar que o LSB anterior não é reutilizado.
- [ ] Testar CC120 (All Sound Off), CC121 (Reset All Controllers), CC123 (All Notes Off) e Panic; confirmar que uma fonte não interrompe notas pertencentes a outra.
- [ ] Confirmar que Program Change fica bloqueado quando desativado e só é encaminhado para instrumentos autorizados.
- [ ] Confirmar que os filtros CC por instrumento funcionam e que CC102–117 permanecem reservados ao editor CS‑80.

## 4. Mixer e persistência

- [ ] Ativar Mute em mais de um canal e confirmar independência entre eles.
- [ ] Ativar Solo em um canal; confirmar que somente um Solo pode ficar ativo.
- [ ] Mudar Solo para outro canal; confirmar que o primeiro deixa de estar isolado.
- [ ] Confirmar que um canal mutado não volta a tocar apenas por receber Solo.
- [ ] Desativar Solo e confirmar restauração dos canais que não estão mutados.
- [ ] Reiniciar o aplicativo e confirmar persistência de Mute, SoundFonts, presets, rotas e filtros.
- [ ] Confirmar que CCs de canal e faixa de Pitch Bend restauram os valores persistidos após a inicialização.

## 5. Biblioteca SoundFont

- [ ] Importar SF2 válido pequeno e SF2 válido grande.
- [ ] Importar novamente o mesmo arquivo e confirmar deduplicação.
- [ ] Tentar importar arquivo que não seja SF2 e arquivo RIFF/SFBK truncado; confirmar rejeição sem corromper a biblioteca.
- [ ] Tentar importar arquivo acima do limite configurado de 512 MiB; confirmar rejeição.
- [ ] Simular espaço livre insuficiente para manter a margem de 16 MiB; confirmar rejeição sem alterar a biblioteca anterior.
- [ ] Carregar uma biblioteca em canais diferentes e confirmar que o som continua disponível.
- [ ] Enquanto um SF2 grande é carregado, manter áudio tocando e observar travamentos, ruídos ou interrupções.
- [ ] Abrir a lista de presets de SF2 grandes e confirmar que a memória não sofre pico que encerre o aplicativo.
- [ ] Tentar excluir uma biblioteca atribuída a canal legado, parte multitimbral e parte desativada; confirmar bloqueio.
- [ ] Excluir uma biblioteca sem atribuições; confirmar remoção e atualização da lista.
- [ ] Reiniciar o aplicativo e confirmar que as atribuições e a biblioteca restante continuam corretas.

## 6. Interface e acessibilidade

- [ ] Em retrato, confirmar duas colunas por banco e alternância entre 1–8 e 9–16.
- [ ] Em paisagem, confirmar oito tiras por banco; em telefones estreitos, validar a rolagem horizontal sem cortar controles.
- [ ] Alternar os dois bancos e confirmar que os 16 canais permanecem acessíveis e que o canal selecionado é preservado.
- [ ] Tocar no cabeçalho e no nome do instrumento; confirmar seleção do canal sem abrir automaticamente o seletor de SoundFont.
- [ ] Tocar em M/S e arrastar o fader; confirmar que o foco de edição não muda.
- [ ] Usar o botão SF2 para abrir a biblioteca e trocar o instrumento do canal selecionado.
- [ ] Confirmar que M e S mantêm formato e contorno nos estados ativo e inativo.
- [ ] Confirmar destaque azul no canal selecionado, vermelho somente no Mute ativo e âmbar no Solo ativo.
- [ ] Confirmar opacidade reduzida dos canais mutados ou excluídos pelo Solo.
- [ ] Confirmar que o valor do volume aparece em todas as faixas.
- [ ] Confirmar escala de ticks, fader vertical ampliado e toque duplo para restaurar 100%.
- [ ] Enviar notas MIDI para canais audíveis e confirmar o LED temporário; repetir com canal mutado e fora do Solo e confirmar que o LED não acende.
- [ ] Confirmar que o mixer ocupa toda a área central, sem painel de edição inferior fixo.
- [ ] Tocar em `Controles` de cada faixa e confirmar abertura do painel correspondente, com canal e instrumento corretos.
- [ ] Alternar entre as áreas Timbre, FX e CS-80 dentro do mesmo painel, confirmando que todas abrem e respondem.
- [ ] Fechar o editor pelo X, por toque fora e arrastando o cabeçalho para baixo; confirmar que banco, seleção, Mute, Solo e volumes do mixer permanecem intactos.
- [ ] Confirmar que a janela modal permite rolagem dos controles sem deslocar o mixer ao fundo.
- [ ] Testar setas anterior/próximo no cartão superior e confirmar alternância entre os 16 canais e bancos.
- [ ] Confirmar LED de atividade no cartão superior somente quando o canal selecionado recebe MIDI.
- [ ] Ajustar os módulos de timbre em retrato e paisagem; confirmar que os sliders verticais permanecem acessíveis e não se sobrepõem.
- [ ] Confirmar que Timbre, FX/MIDI e CS-80 usam o mesmo slider vertical, trilho escuro e fader laranja.
- [ ] Confirmar que o azul de destaque é consistente nos estados ativos, botões e seletores das três áreas.
- [ ] Confirmar que a área Timbre reúne afinação do sample, filtro, ADSR e LFO, sem cartão separado para envios de Reverb/Chorus.
- [ ] Confirmar que FX Global exibe Reverb e Chorus simultaneamente, sem alternar entre páginas individuais.
- [ ] Confirmar que os envios CC 91/93 aparecem uma única vez na área FX/MIDI e continuam persistindo e alterando o som.
- [ ] Confirmar que a área MIDI reúne CCs, Sustain, Pitch Bend e curva de velocidade.
- [ ] Confirmar que CS-80 usa o canal selecionado no mixer, sem seletor de canal duplicado.
- [ ] Confirmar que a barra superior não apresenta mais o botão FX e a navegação inferior não apresenta mais a aba CS-80.
- [ ] Alternar Reverb e Chorus e trocar presets durante a reprodução; confirmar efeito audível sem interrupções ou notas presas.
- [ ] Ativar/desativar o processamento CS-80, ajustar parâmetros e alternar entre as áreas do painel; confirmar que não há processamento duplicado nem conflito de controles.
- [ ] Confirmar que botões M/S não ficam cortados nem sobrepostos.
- [ ] Ajustar sliders e faders por toque e por TalkBack/ações de acessibilidade.
- [ ] Alternar retrato/paisagem durante uso e confirmar que o estado não se perde.

## Registro de resultado

Para cada item, registrar **Aprovado**, **Reprovado** ou **Não aplicável**, com observação e evidência quando houver. Se algum item falhar, registrar o comportamento, reproduzir, corrigir e executar novamente os testes automatizados antes de gerar outro APK.


## Revisão visual — paleta roxa e navegação superior (2027-01-02)

- Fundo base: `#080D16`; superfícies: `#111927`; superfícies elevadas: `#172233`; bordas: `#243247`.
- Acento ciano: `#38A6F0`; preenchimento dos faders: `#8B5CF6`; trilho: `#1B2436`; tampa metálica: `#CBD5E1`.
- Títulos de seção em lavanda `#B79CFF`; âmbar reservado ao estado Solo; erro em `#F87171`.
- Navegação inferior removida. O acesso às configurações fica na barra superior, junto ao botão SF2, e a própria barra permanece disponível para retornar ao mixer.
- Botão Panic identificado por texto; modal sem margens horizontais duplicadas e com área inferior segura.
- FX Global mantém Reverb e Chorus em grade compacta 2×2; MIDI/Roteamento permanece em área separada.
- Timbre reorganizado em cartões distintos de afinação, filtro, envelope ADSR e LFO/vibrato, com até três colunas e rótulos limitados a duas linhas.
- A validação física deve confirmar recortes, gesture bar, legibilidade e distribuição real em retrato/paisagem.
