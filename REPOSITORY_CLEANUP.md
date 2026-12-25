# Higiene do repositório — FluidSynth Player para Android

Este inventário distingue código do aplicativo, código do motor upstream e protótipos que não fazem parte do build ativo.

## Removido nesta rodada

| Caminho | Motivo |
|---|---|
| `app/src/main/java/com/volcanomobile/fluidsynth/FluidSynthEngine.kt` | Protótipo Kotlin antigo, não incluído em nenhum módulo Gradle ativo; usa nome de biblioteca JNI inexistente no build atual e contém declaração Kotlin inválida. |
| `app/src/main/java/com/volcanomobile/fluidsynth/MainActivity.kt` | Protótipo Jetpack Compose incompleto, fora do módulo Android ativo, sem dependências Compose configuradas e sem ligação com a implementação Java atual. |
| `.gitmodules` | Declaração de submódulo `test/manual` cujo caminho não existe na árvore versionada e que não é usado pelo build Android. |
| `android-app/app/src/main/res/values/strings.xml` (33 entradas) | Recursos de texto sem referências no código ou nos layouts, identificados pelo Android Lint; as entradas não utilizadas foram removidas, preservando as mensagens ativas. |

O módulo Android oficial é exclusivamente `android-app/`. O diretório `app/src/` era uma segunda implementação abandonada e não compilada.

## Arquivos que devem ser mantidos

| Caminho | Por que é necessário |
|---|---|
| `android-app/` | Aplicativo Android ativo, recursos, testes e configuração Gradle. |
| `src/` | Implementação do motor FluidSynth compilada pelo CMake Android. |
| `include/` | Cabeçalhos públicos do motor usados pela ponte JNI. |
| `android/config.h` e `android/src/bindings/fluid_cmd.c` | Configuração e binding Android referenciados pelo CMake. |
| `CMakeLists.txt` | Compila FluidSynth e a biblioteca nativa `player` usada pelo aplicativo. |
| `docs/UI_LAYOUT_RULES.md` | Requisitos funcionais de layout, painéis e controles MIDI. |
| `LICENSE`, `LICENSES.md`, `LICENSES/` | Avisos e obrigações de licença do motor e dependências. |

**Não remova `src/`, `include/`, `android/` ou o CMake raiz.** Embora não sejam código de interface, são parte direta da implementação nativa incorporada ao APK.

## Documentação upstream preservada

Os arquivos abaixo descrevem ou registram o projeto FluidSynth de origem, não o aplicativo Android. Permanecem no repositório por proveniência, licença e referência técnica:

- `README.FLUIDSYNTH.md`
- `README.FLUIDSYNTH-CMAKE.md`
- `TODO.FLUIDSYNTH.md`
- `ChangeLog.old`
- `AUTHORS`
- `THANKS`

Não são candidatos a remoção automática enquanto o repositório continuar distribuindo e compilando o código upstream.

## Itens opcionais para revisão futura

| Caminho | Avaliação |
|---|---|
| `.cirrus.yml` | Configuração de CI do projeto upstream. Pode ser removida somente se o repositório não utilizar Cirrus CI e não pretender manter os fluxos upstream. |
| `sonar-project.properties` | Configuração de análise estática. Pode ser removida se não houver análise Sonar configurada externamente. |
| `prefab/` e `prefab_build.sh` | Artefatos/ferramentas de empacotamento Android do upstream. Não são usados diretamente pelo workflow atual, mas devem ser verificados antes de excluir por poderem servir a distribuição futura do motor. |
| `fluidsynth.service.in`, `fluidsynth.tmpfiles.in` | Templates de instalação Linux/systemd do upstream. Não entram no APK Android; mantê-los preserva o espelho do código-fonte original. |
| `README.FLUIDSYNTH-CMAKE.md` e `TODO.FLUIDSYNTH.md` | Referências do upstream; não são guias do build Android do aplicativo. |

## Critério para novas remoções

Antes de excluir qualquer arquivo, verificar referências no CMake, Gradle, workflows, submódulos, scripts e documentação. Arquivos de terceiros e código upstream devem conservar seus avisos de licença. Builds e testes devem passar após cada remoção.


## Itens de manutenção verificados em dezembro de 2026

- `prefab_build.sh`: script de empacotamento legado não executável neste repositório no estado atual; depende de `build_all_android.sh`, que não existe, e contém sintaxe `sed -i ''` específica de macOS/BSD. Removido para evitar anunciar um fluxo quebrado. O empacotamento Android suportado é o Gradle/NDK configurado em `android-app/`.
- `.cirrus.yml`: mantido. Ele descreve o build upstream do FluidSynth em FreeBSD, separado do app Android; não foi removido sem uma decisão explícita de descontinuar esse alvo.
- `android-app/app/src/main/cpp/CMakeLists.txt`: removido após confirmar que o Gradle aponta para o `CMakeLists.txt` da raiz e que esse arquivo raiz compila diretamente `native_player.cpp` e `synth_engine.cpp`. O arquivo removido era uma segunda configuração não utilizada.
- `README.FLUIDSYNTH.md`, `README.FLUIDSYNTH-CMAKE.md`, `TODO.FLUIDSYNTH.md` e `ChangeLog.old`: documentação/histórico upstream preservados por contexto e licenciamento; não são guias do aplicativo Android.
