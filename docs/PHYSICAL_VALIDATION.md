# Validação física — etapa final

Execute em um aparelho Android real após instalar o APK gerado pelo CI.

## Áudio e ciclo de vida
- [ ] Reproduzir áudio com a tela apagada por pelo menos 10 minutos.
- [ ] Pausar e retomar pela notificação; testar Play, Pause e Stop.
- [ ] Interromper por perda de foco e confirmar retomada após o foco retornar.
- [ ] Desconectar e reconectar fones durante reprodução.
- [ ] Encerrar explicitamente e iniciar nova sessão sem reiniciar o aplicativo.

## MIDI e multitimbralidade
- [ ] Conectar USB e BLE simultaneamente; tocar pelos dois dispositivos.
- [ ] Sustentar notas, desconectar uma fonte com notas pressionadas e confirmar que não ficam presas.
- [ ] Testar CC1, CC7, CC10, CC11, CC64, CC71, CC74, CC91, CC93, CC120, CC121 e CC123.
- [ ] Enviar Program Change e Bank Select com MSB/LSB; testar MSB isolado.
- [ ] Roteiar um canal de entrada para duas partes/instrumentos em camada.
- [ ] Reiniciar o app e verificar restauração de SoundFonts, roteamento, CCs e Pitch Bend Range.

## SoundFonts e segurança
- [ ] Importar SF2 válido, duplicado, truncado, inválido e de tamanho elevado.
- [ ] Durante a importação de um SF2 grande, manter áudio em reprodução e verificar ausência de travamento, ruído ou interrupção perceptível.
- [ ] Abrir a lista de presets de vários SF2 grandes e confirmar que a memória não sofre pico que encerre o aplicativo.
- [ ] Excluir SoundFont em uso, não utilizado e atribuído a parte desabilitada; confirmar bloqueios seguros.
- [ ] Reiniciar o app e verificar biblioteca e atribuições persistidas.

Registre modelo do aparelho, versão Android, versão do APK, dispositivo MIDI, arquivo SF2 e resultado de cada item. Não marque como aprovado sem execução física.
