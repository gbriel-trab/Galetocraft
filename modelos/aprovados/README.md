# Galetocraft · Galetário 3D

24 Cocorídeos de #001 a #024 · Seleção de 31 de dezembro de 2026

[Manifesto com versões e hashes](manifesto.json) · [Verificador local](validar.py) · [Instruções para o Claude](PROMPT_CLAUDE.txt)

A seleção contém uma versão por espécie para uso no Claude. A aprovação visual é independente do teste no Minecraft.

## Padrão de modelagem do Galetário

Para cada modelo novo ou revisado, coloque o personagem lado a lado com o [Renacocó V7.1](Renacoco_V7_1.glb) durante a criação e na prévia de aprovação. Use a mesma escala, câmera, iluminação e linha de chão. Preserve as proporções da arte 2D de cada espécie.

O [Alectarion V7.5](Alectarion_V7_5.md) exemplifica o acabamento aprovado. Agrupe as penas em volumes simples, use a pintura em pixels para separar as camadas e mantenha suaves as transições entre elas. Confira a silhueta com as asas em repouso e em movimento. Sirenocó e Wukocó continuam como referências complementares.

[Comparação lado a lado com o Renacocó e as duas versões do Alectarion](Alectarion_V7_5_Comparacao.png)

## #001 · Pirococó V10 · Visual aprovado

A V10 é a base para as próximas animações. O modelo mede 2 blocos com a escala atual do renderizador e tem 159 peças, 55 ossos e textura de 128 × 128 pixels. As três penas da cauda são independentes. A abertura das asas nas prévias é uma pose estática.

[Blockbench](Pirococo_V10.bbmodel) · [Geometria GeckoLib](Pirococo_V10.geo.json) · [Textura](Pirococo_V10.png)

[Vista em três quartos](Pirococo_V10_Retrato.png) · [Frente, perfil e costas](Pirococo_V10_Vistas.png) · [Asas abertas](Pirococo_V10_Asas.png) · [Comparação V9 e V10](Pirococo_V10_Comparacao.png)

O manifesto de #001 a #024 mantém a V8 animada até a conclusão das animações e da validação da V10 no jogo.

## #001 · Pirococó V8

O Galo-Fênix mede 2 blocos das garras ao topo da crista na pose neutra. A versão V8 tem 14 animações, 44 ossos e 12 gotas na cauda tripla. A V7.4 fica como referência histórica.

[Quatro vistas](Pirococo_V8_Celular.jpg) · [Comparação com Renacocó e V7.4](Pirococo_V8_Comparacao.jpg) · [Rinha e brilho](Pirococo_V8_Rinha.jpg) · [Vídeo dos 14 movimentos](Pirococo_V8_Movimentos.mp4)

- [Blockbench para o mod](Pirococo_V8.bbmodel) · [Blockbench em escala direta](Pirococo_V8_2_Blocos.bbmodel) · [GLB](Pirococo_V8.glb)
- [Pacote para o Claude](Galetocraft_Pirococo_V8_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Pirococo_V8_MC1.21.11.zip)

Os recursos do manifesto usam a escala de trabalho do renderizador atual, com 63,9 unidades e fator `32f / 63.9f`. A cópia de 32 unidades serve para edição sem redução. Aplicar o fator nessa cópia reduziria a altura duas vezes. O código do jogo continua inalterado. A ligação dos novos movimentos aos controladores, incluindo a corrida e o ataque simples, e o teste no cliente ficam para a integração.

## Niten V2 · O Mestre dos Cinco Anéis

O Niten é um Cocorídeo mítico de Ar e Terra. O modelo aprovado tem 147 cubos, 32 ossos e textura de 256 × 256 pixels. As cinco penas da cauda e as duas penas-lâminas têm articulações independentes. A guarda é uma pose estática. As animações ficam para a próxima etapa.

[Blockbench](Niten_V2.bbmodel) · [Geometria GeckoLib](Niten_V2.geo.json) · [Textura](Niten_V2.png) · [GLB](Niten_V2.glb)

[Repouso](Niten_V2_Principal.png) · [Comparação V1 e V2](Niten_V2_Comparacao.png) · [Guarda das duas lâminas](Niten_V2_Guarda.png)

## Abissário V1 · O Capitão dos Naufrágios

O Abissário é um Cocorídeo mítico de Água e Escuridão. Mede 2 blocos em repouso e tem 15 animações. O modelo aprovado fica fora da seleção numerada de #001 a #024.

[Ficha 3D](Abissario_V1.md) · [Quatro vistas](Abissario_V1_Vistas.jpg) · [Comparação com Renacocó e Vésperon](Abissario_V1_Comparacao.jpg) · [Rinha e brilho](Abissario_V1_Rinha.jpg) · [Vídeo dos movimentos](Abissario_V1_Movimentos.mp4)

[Blockbench](Abissario_V1.bbmodel) · [GLB](Abissario_V1.glb) · [Pacote para o Claude](Galetocraft_Abissario_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Abissario_V1_MC1.21.11.zip)

## Glacibala e Orcarrasco · Marinhos V1

Os dois épicos têm 13 animações cada e manifestos próprios no pacote para o Claude. Eles ficam fora da numeração #001 a #024.

| Espécie | Elementos | Ação visual de Rinha | Arquivos |
|---|---|---|---|
| Glacibala · A Ilha Errante | Água e Gelo | Maré glacial | [BBMODEL](Glacibala_V1.bbmodel) · [GLB](Glacibala_V1.glb) · [Textura](Glacibala_V1.png) · [Máscara](Glacibala_V1_glowmask.png) · [Ficha](Glacibala_V1_Celular.jpg) |
| Orcarrasco · O Executor dos Mares | Água e Fogo | Erupção de vapor | [BBMODEL](Orcarrasco_V1.bbmodel) · [GLB](Orcarrasco_V1.glb) · [Textura](Orcarrasco_V1.png) · [Máscara](Orcarrasco_V1_glowmask.png) · [Ficha](Orcarrasco_V1_Celular.jpg) |

[Comparação com o Renacocó](Glacibala_Orcarrasco_V1_Comparacao.jpg) · [Gelo e magma](Glacibala_Orcarrasco_V1_Gelo_e_Magma.jpg) · [Vídeo dos 26 movimentos](Glacibala_Orcarrasco_V1.mp4)

[Pacote para o Claude](Galetocraft_Glacibala_Orcarrasco_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Glacibala_Orcarrasco_V1_MC1.21.11.zip)

Extraia o pacote completo da dupla e execute `python3 Glacibala/validar.py` e `python3 Orcarrasco/validar.py`. A geometria GeckoLib já está dimensionada. O registro das entidades e o teste no cliente ficam para a integração.

## Medusíria e Abissolume · Marinhos V1

Os dois Cocorídeos raros têm 13 animações cada. A Medusíria gira com seis tentáculos articulados. O Abissolume balança a isca luminosa antes da mordida.

| Espécie | Elementos | Movimento de Rinha | Arquivos |
|---|---|---|---|
| Medusíria · A Bailarina das Marés | Água e Elétrico | Dança Voltaica | [BBMODEL](Medusiria_V1.bbmodel) · [GLB](Medusiria_V1.glb) · [Textura](Medusiria_V1.png) · [Máscara de brilho](Medusiria_V1_glowmask.png) · [Ficha](Medusiria_V1_Celular.jpg) |
| Abissolume · A Luz do Abismo | Água e Escuridão | Mordida Abissal | [BBMODEL](Abissolume_V1.bbmodel) · [GLB](Abissolume_V1.glb) · [Textura](Abissolume_V1.png) · [Máscara de brilho](Abissolume_V1_glowmask.png) · [Ficha](Abissolume_V1_Celular.jpg) |

[Comparação com o Renacocó V7.1](Medusiria_Abissolume_V1_Comparacao.jpg) · [Bioluminescência](Medusiria_Abissolume_V1_Bioluminescencia.jpg) · [Animações para celular](Medusiria_Abissolume_V1_Mobile.mp4)

[Pacote para o Claude](Galetocraft_Medusiria_Abissolume_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Medusiria_Abissolume_V1_MC1.21.11.zip)

O pacote para o Claude inclui quatro vistas por espécie, os manifestos e os recursos GeckoLib. Após extrair o ZIP, execute `python3 Medusiria/validar.py` e `python3 Abissolume/validar.py`. Os nomes das ações são provisórios. Os modelos têm aprovação visual e aguardam teste no Minecraft.

## Tartugalo, Martélion e Morsgard · Marinhos V1

Os três modelos têm 13 animações cada, incluindo uma ação própria de Rinha. As fichas mostram quatro vistas e abrem em formato vertical para celular.

| Espécie | Raridade | Elementos | Movimento | Arquivos |
|---|---|---|---|---|
| Tartugalo · O Navegante | Comum | Água e Terra | Giro do casco | [BBMODEL](Tartugalo_V1.bbmodel) · [GLB](Tartugalo_V1.glb) · [Textura](Tartugalo_V1.png) · [Ficha](Tartugalo_V1_Celular.jpg) |
| Martélion · O Gladiador Oceânico | Raro | Água e Terra | Golpe de martelo | [BBMODEL](Martelion_V1.bbmodel) · [GLB](Martelion_V1.glb) · [Textura](Martelion_V1.png) · [Ficha](Martelion_V1_Celular.jpg) |
| Morsgard · O Guardião dos Fiordes | Raro | Água e Gelo | Impacto glacial | [BBMODEL](Morsgard_V1.bbmodel) · [GLB](Morsgard_V1.glb) · [Textura](Morsgard_V1.png) · [Ficha](Morsgard_V1_Celular.jpg) |

[Comparação com o Renacocó V7.1](Tartugalo_Martelion_Morsgard_V1_Comparacao.jpg) · [Animações](Tartugalo_Martelion_Morsgard_V1_Movimentos.mp4) · [Vídeo para celular](Tartugalo_Martelion_Morsgard_V1_Mobile.mp4)

[Pacote para o Claude](Galetocraft_Tartugalo_Martelion_Morsgard_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Tartugalo_Martelion_Morsgard_V1_MC1.21.11.zip)

O pacote para o Claude inclui as vistas em PNG transparente, os arquivos de edição e os recursos GeckoLib. Após extrair o ZIP, execute `python3 Tartugalo/validar.py`, `python3 Martelion/validar.py` e `python3 Morsgard/validar.py`. A aprovação é visual. O teste no Minecraft segue pendente.

## Polvocó e Baiacó · Marinhos V1

Dois Cocorídeos comuns de Água, com 13 animações cada e sem número de catálogo definido.

| Espécie | Ação em Rinha | Modelo | Prancha |
|---|---|---|---|
| Polvocó · O Mestre do Disfarce | Camuflagem de alga e coral | [BBMODEL](Polvoco_V1.bbmodel) · [GLB](Polvoco_V1.glb) | [Vistas e camuflagens](Polvoco_V1_Vistas.png) |
| Baiacó · O Balão Espinhoso | Inflação com espinhos retráteis | [BBMODEL](Baiaco_V1.bbmodel) · [GLB](Baiaco_V1.glb) | [Vistas e inflação](Baiaco_V1_Vistas.png) |

[Prévia da dupla](Polvoco_Baiaco_V1.png) · [Comparação com o Renacocó](Polvoco_Baiaco_V1_Comparacao.png) · [Animações](Polvoco_Baiaco_V1_Movimentos.mp4) · [Vídeo para celular](Polvoco_Baiaco_V1_Mobile.mp4)

[Pacote para o Claude](Galetocraft_Polvoco_Baiaco_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Polvoco_Baiaco_V1_MC1.21.11.zip)

Após extrair o pacote para o Claude, execute `python3 Polvoco/validar.py` e `python3 Baiaco/validar.py`. O renderizador do mod precisa selecionar a [textura de alga](Polvoco_V1_Alga.png) ou [de coral](Polvoco_V1_Coral.png) durante a camuflagem e restaurar a [pintura principal](Polvoco_V1.png) ao encerrar a ação. A inflação e os espinhos do Baiacó já fazem parte do clipe `inflar`. A aprovação é visual. O teste no Minecraft segue pendente.

## Cinco formas iniciais aprovadas · V1

Dunico, Ventisco, Trovim, Cisneve e Corvino têm 13 animações cada, incluindo um especial de Rinha por espécie. Com o trio V2, o Galetário reúne [oito formas iniciais](Oito_Iniciais.png). Os cinco têm identificadores próprios e ficam fora do manifesto numerado de #001 a #024.

| Forma inicial | Elemento | Especial visual | Modelos 3D | Pranchas |
|---|---|---|---|---|
| Dunico | Terra | Espiral de areia | [BBMODEL](Dunico_V1.bbmodel) · [GLB](Dunico_V1.glb) | [Vistas](Dunico_V1_Vistas.png) · [Comparação](Dunico_V1_Comparacao.png) |
| Ventisco | Ar | Corte de vento | [BBMODEL](Ventisco_V1.bbmodel) · [GLB](Ventisco_V1.glb) | [Vistas](Ventisco_V1_Vistas.png) · [Comparação](Ventisco_V1_Comparacao.png) |
| Trovim | Elétrico | Arco elétrico | [BBMODEL](Trovim_V1.bbmodel) · [GLB](Trovim_V1.glb) | [Vistas](Trovim_V1_Vistas.png) · [Comparação](Trovim_V1_Comparacao.png) |
| Cisneve | Gelo | Cisne de gelo | [BBMODEL](Cisneve_V1.bbmodel) · [GLB](Cisneve_V1.glb) | [Vistas](Cisneve_V1_Vistas.png) · [Comparação](Cisneve_V1_Comparacao.png) |
| Corvino | Escuridão | Eclipse | [BBMODEL](Corvino_V1.bbmodel) · [GLB](Corvino_V1.glb) | [Vistas](Corvino_V1_Vistas.png) · [Comparação](Corvino_V1_Comparacao.png) |

[Os cinco iniciais](Cinco_Iniciais_3D_V1.png) · [Comparação com o Renacocó V7.1](Cinco_Iniciais_Renacoco_V1.png) · [Especiais em Rinha](Cinco_Iniciais_V1_Especiais.png)

[Pacote para o Claude](Galetocraft_Cinco_Iniciais_V1_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Cinco_Iniciais_V1_MC1.21.11.zip)

[Galetário 3D interativo](Galetario_Cinco_Iniciais_V1.html) · [Giro em 360°](Cinco_Iniciais_360_V1.mp4) · [Animações e especiais](Cinco_Iniciais_Animacoes_V1.mp4)

Baixe o HTML e abra em um navegador com WebGL. Escolha uma espécie e ative **+ Renacocó** para comparar os modelos na mesma escala. Para integrar os 20 recursos, extraia o pacote para o Claude e siga o arquivo `Prompt_Opus.txt`. Cada pasta de personagem contém seu próprio `manifesto.json` e `validar.py`. A aprovação é visual. Os testes nativos no Blockbench e no Minecraft seguem pendentes.

## Formas iniciais aprovadas · V2

Cinerim, Marulino e Oleana têm 13 animações cada. A V2 foi aprovada com as proporções revisadas. Os três têm identificadores próprios e ficam fora do manifesto numerado de #001 a #024.

| Forma inicial | Elemento | Especial visual | Modelos 3D | Pranchas |
|---|---|---|---|---|
| Cinerim | Fogo | Primeira Chama | [BBMODEL](Cinerim_V2.bbmodel) · [GLB](Cinerim_V2.glb) | [Vistas](Cinerim_V2_Vistas.png) · [Comparação](Cinerim_V2_Comparacao.png) |
| Marulino | Água | Onda | [BBMODEL](Marulino_V2.bbmodel) · [GLB](Marulino_V2.glb) | [Vistas](Marulino_V2_Vistas.png) · [Comparação](Marulino_V2_Comparacao.png) |
| Oleana | Planta | Pólen | [BBMODEL](Oleana_V2.bbmodel) · [GLB](Oleana_V2.glb) | [Vistas](Oleana_V2_Vistas.png) · [Comparação](Oleana_V2_Comparacao.png) |

[Trio V2](Iniciais_3D_V2.png) · [Mesma escala do Renacocó V7.1](Iniciais_Renacoco_V2.png) · [V1 e V2 de frente](Iniciais_V1_V2.png)

[Pacote para o Claude](Galetocraft_Iniciais_V2_Opus.zip) · [Recursos para Minecraft 1.21.11](Galetocraft_Iniciais_V2_MC1.21.11.zip)

[Giro em 360°](Iniciais_V2_360.mp4) · [Animações e especiais](Iniciais_V2_Animacoes.mp4)

Extraia o pacote para o Claude em uma pasta própria. Use o `manifesto.json` e execute o `validar.py` de cada pasta de personagem. O arquivo `Prompt_Opus.txt` orienta a integração dos 12 recursos no mod. No visualizador, use a V1 apenas para comparação. A aprovação é visual. Os testes nativos no Blockbench e no Minecraft seguem pendentes.

## Dez modelos adicionais aprovados

Vésperon V5, Nidhárok V5, Alectarion V7.5, Corvéu V7.5, Cisnevão V7.5, Kintsugema V7.3, Esporacus V7.3, Alvorante V7.2, Garnaparte V7.2 e Karakanto V7.2 têm 134 clipes ao todo. Use o Vésperon V5 com 15 clipes para integração. A [V4 E3](Vesperon_V4_E3.md) fica como histórico. Use o Nidhárok V5 para integração. As versões V2 e V3 ficam como histórico. Para o Cisnevão e o Corvéu, use apenas os arquivos V7.5 indicados na tabela. As versões V7.3 do Cisnevão e V7.4 do Corvéu permanecem disponíveis para comparação. A numeração destas espécies continua em aberto.

| Modelo e instruções | Tipo e raridade | Clipes | Modelos 3D | Pacotes |
|---|---|---:|---|---|
| [Alvorante](Alvorante_V7_2.md) | Ar · Mítico | 13 | [BBMODEL](Alvorante_V7_2.bbmodel) · [GLB](Alvorante_V7_2.glb) | [Claude](Galetocraft_Alvorante_V7_2_Opus.zip) · [Minecraft](Galetocraft_Alvorante_V7_2_MC1.21.11.zip) |
| [Garnaparte](Garnaparte_V7_2.md) | Terra · Comum | 12 | [BBMODEL](Garnaparte_V7_2.bbmodel) · [GLB](Garnaparte_V7_2.glb) | [Claude](Galetocraft_Garnaparte_V7_2_Opus.zip) · [Minecraft](Galetocraft_Garnaparte_V7_2_MC1.21.11.zip) |
| [Karakanto](Karakanto_V7_2.md) | Planta e Terra · Épico | 13 | [BBMODEL](Karakanto_V7_2.bbmodel) · [GLB](Karakanto_V7_2.glb) | [Claude](Galetocraft_Karakanto_V7_2_Opus.zip) · [Minecraft](Galetocraft_Karakanto_V7_2_MC1.21.11.zip) |
| [Esporacus](Esporacus_V7_3.md) | Fogo e Planta · Raro | 13 | [BBMODEL](Esporacus_V7_3.bbmodel) · [GLB](Esporacus_V7_3.glb) | [Claude](Galetocraft_Esporacus_V7_3_Opus.zip) · [Minecraft](Galetocraft_Esporacus_V7_3_MC1.21.11.zip) |
| [Kintsugema](Kintsugema_V7_3.md) | Terra e Água · Raro | 13 | [BBMODEL](Kintsugema_V7_3.bbmodel) · [GLB](Kintsugema_V7_3.glb) | [Claude](Galetocraft_Kintsugema_V7_3_Opus.zip) · [Minecraft](Galetocraft_Kintsugema_V7_3_MC1.21.11.zip) |
| [Cisnevão](Cisnevao_V7_5.md) | Gelo · Inicial | 13 | [BBMODEL](Cisnevao_V7_5.bbmodel) · [GLB](Cisnevao_V7_5.glb) | [Claude](Galetocraft_Cisnevao_V7_5_Opus.zip) · [Minecraft](Galetocraft_Cisnevao_V7_5_MC1.21.11.zip) |
| [Corvéu](Corveu_V7_5.md) | Escuridão · Inicial | 14 | [BBMODEL](Corveu_V7_5.bbmodel) · [GLB](Corveu_V7_5.glb) | [Claude](Galetocraft_Corveu_V7_5_Opus.zip) · [Minecraft](Galetocraft_Corveu_V7_5_MC1.21.11.zip) |
| [Alectarion](Alectarion_V7_5.md) | Terra · Raridade em aberto | 14 | [BBMODEL](Alectarion_V7_5.bbmodel) · [GLB](Alectarion_V7_5.glb) | [Claude](Galetocraft_Alectarion_V7_5_Opus.zip) · [Minecraft](Galetocraft_Alectarion_V7_5_MC1.21.11.zip) |
| [Nidhárok](Nidharok_V5.md) | Escuridão e Fogo · Lendário | 14 | [BBMODEL](Nidharok_V5.bbmodel) · [GLB](Nidharok_V5.glb) | [Claude](Galetocraft_Nidharok_V5_Opus.zip) · [Minecraft](Galetocraft_Nidharok_V5_MC1.21.11.zip) |
| [Vésperon](Vesperon_V5.md) | Escuridão e Terra · Raridade em aberto | 15 | [BBMODEL](Vesperon_V5.bbmodel) · [GLB](Vesperon_V5.glb) | [Claude](Galetocraft_Vesperon_V5_Opus.zip) · [Minecraft](Galetocraft_Vesperon_V5_MC1.21.11.zip) |

Extraia cada pacote completo em uma pasta própria e execute o seu `validar.py`. Os manifestos individuais cobrem estes dez modelos. O manifesto e o verificador da seleção #001–024 continuam cobrindo apenas o lote numerado.

## #006 · Cocórvolt V7.1

A versão aprovada tem 12 animações, incluindo Trovoada. A V5.3 é uma versão anterior. Use os caminhos do manifesto para selecionar os modelos atuais.

[Prévia do Cocórvolt](Cocorvolt_V7_1_Vistas.png) · [Pacote de recursos do #006 para Minecraft 1.21.11](Galetocraft_Cocorvolt_V7_1_MC1.21.11.zip)

## Conferência

Na raiz da entrega, com Python 3.9 ou posterior, execute

```sh
python3 modelos/aprovados/validar.py
```

No Windows também é possível usar `py -3 modelos/aprovados/validar.py`. O verificador lê os arquivos locais e confere os 144 hashes, os números de catálogo, os nomes de clipes, os ossos e as dimensões das texturas. A contagem esperada é de 24 projetos Blockbench, 24 prévias GLB, 96 recursos e 196 clipes.

## Escolha das versões

O Pirococó V8 mede 2 blocos em pose neutra com o fator de escala `32f / 63.9f` do renderizador. A Esporocó usa a V5 aprovada. A revisão de olhos V5.1 aparece no estudo de estilo, com aprovação específica ainda sem confirmação. O Cocórak usa a V5.2 de barriga quadrada. O Cocórion usa a crista Vendaval. O Faíscocó Raro substitui a versão do lote V6. O Quetzalcocó e o Wukocó foram confirmados na V7.3.

## Modelos e arquivos de jogo

As origens no manifesto são relativas à pasta deste documento. A pasta [recursos](recursos/) agrupa os 96 arquivos do jogo. Use o campo `destino_sugerido` do manifesto para localizar o caminho de cada arquivo no módulo. O [ZIP completo](Galetocraft_Aprovados_001-024.zip) inclui os mesmos arquivos e um manifesto interno que usa a estrutura de pastas do pacote. Cada espécie possui uma geometria, um arquivo de animações, uma textura e uma máscara de brilho. Confira o módulo, a versão do GeckoLib e os identificadores antes da integração. O mod precisa registrar as entidades e os renderizadores para exibir os modelos.

| Nº | Cocorídeo | Versão | Clipes | Edição e prévia | GeckoLib |
|---|---|---|---:|---|---|
| 001 | Pirococó | V8 | 14 | [BBMODEL](Pirococo_V8.bbmodel) · [GLB](Pirococo_V8.glb) | [Geometria](recursos/pirococo.geo.json) · [Animações](recursos/pirococo.animation.json) |
| 002 | Cocórrego | V6.1 | 6 | [BBMODEL](Cocorrego_V6_1.bbmodel) · [GLB](Cocorrego_V6_1.glb) | [Geometria](recursos/cocorrego.geo.json) · [Animações](recursos/cocorrego.animation.json) |
| 003 | Esporocó | V5 | 8 | [BBMODEL](Esporoco_V5.bbmodel) · [GLB](Esporoco_V5.glb) | [Geometria](recursos/esporoco.geo.json) · [Animações](recursos/esporoco.animation.json) |
| 004 | Cocórak | V5.2 Barriga Quadrada | 7 | [BBMODEL](Cocorak_V5_2_Barriga_Quadrada.bbmodel) · [GLB](Cocorak_V5_2_Barriga_Quadrada.glb) | [Geometria](recursos/cocorak.geo.json) · [Animações](recursos/cocorak.animation.json) |
| 005 | Cocórion | V5.5 Vendaval | 7 | [BBMODEL](Cocorion_V5_5_Vendaval.bbmodel) · [GLB](Cocorion_V5_5_Vendaval.glb) | [Geometria](recursos/cocorion.geo.json) · [Animações](recursos/cocorion.animation.json) |
| 006 | Cocórvolt | V7.1 | 12 | [BBMODEL](Cocorvolt_V7_1.bbmodel) · [GLB](Cocorvolt_V7_1.glb) | [Geometria](recursos/cocorvolt.geo.json) · [Animações](recursos/cocorvolt.animation.json) |
| 007 | Taturico | V6 | 7 | [BBMODEL](Taturico_V6.bbmodel) · [GLB](Taturico_V6.glb) | [Geometria](recursos/taturico.geo.json) · [Animações](recursos/taturico.animation.json) |
| 008 | Axococó | V6 | 7 | [BBMODEL](Axococo_V6.bbmodel) · [GLB](Axococo_V6.glb) | [Geometria](recursos/axococo.geo.json) · [Animações](recursos/axococo.animation.json) |
| 009 | Vagaló | V6 | 7 | [BBMODEL](Vagalo_V6.bbmodel) · [GLB](Vagalo_V6.glb) | [Geometria](recursos/vagalo.geo.json) · [Animações](recursos/vagalo.animation.json) |
| 010 | Morcegalo | V6 | 7 | [BBMODEL](Morcegalo_V6.bbmodel) · [GLB](Morcegalo_V6.glb) | [Geometria](recursos/morcegalo.geo.json) · [Animações](recursos/morcegalo.animation.json) |
| 011 | Espinhocó | V6 | 7 | [BBMODEL](Espinhoco_V6.bbmodel) · [GLB](Espinhoco_V6.glb) | [Geometria](recursos/espinhoco.geo.json) · [Animações](recursos/espinhoco.animation.json) |
| 012 | Salambrasa | V6 | 7 | [BBMODEL](Salambrasa_V6.bbmodel) · [GLB](Salambrasa_V6.glb) | [Geometria](recursos/salambrasa.geo.json) · [Animações](recursos/salambrasa.animation.json) |
| 013 | Quartzaló | V6 | 7 | [BBMODEL](Quartzalo_V6.bbmodel) · [GLB](Quartzalo_V6.glb) | [Geometria](recursos/quartzalo.geo.json) · [Animações](recursos/quartzalo.animation.json) |
| 014 | Carangocó | V6 | 7 | [BBMODEL](Carangoco_V6.bbmodel) · [GLB](Carangoco_V6.glb) | [Geometria](recursos/carangoco.geo.json) · [Animações](recursos/carangoco.animation.json) |
| 015 | Faíscocó | V6.1 Raro | 7 | [BBMODEL](Faiscoco_V6_1_Raro.bbmodel) · [GLB](Faiscoco_V6_1_Raro.glb) | [Geometria](recursos/faiscoco.geo.json) · [Animações](recursos/faiscoco.animation.json) |
| 016 | Libelocó | V6 | 7 | [BBMODEL](Libeloco_V6.bbmodel) · [GLB](Libeloco_V6.glb) | [Geometria](recursos/libeloco.geo.json) · [Animações](recursos/libeloco.animation.json) |
| 017 | Castorocó | V6 | 7 | [BBMODEL](Castoroco_V6.bbmodel) · [GLB](Castoroco_V6.glb) | [Geometria](recursos/castoroco.geo.json) · [Animações](recursos/castoroco.animation.json) |
| 018 | Mariposocó | V6 | 7 | [BBMODEL](Mariposoco_V6.bbmodel) · [GLB](Mariposoco_V6.glb) | [Geometria](recursos/mariposoco.geo.json) · [Animações](recursos/mariposoco.animation.json) |
| 019 | Renacocó | V7.1 | 9 | [BBMODEL](Renacoco_V7_1.bbmodel) · [GLB](Renacoco_V7_1.glb) | [Geometria](recursos/renacoco.geo.json) · [Animações](recursos/renacoco.animation.json) |
| 020 | Frankocó | V6.2 | 8 | [BBMODEL](Frankoco_V6_2.bbmodel) · [GLB](Frankoco_V6_2.glb) | [Geometria](recursos/frankoco.geo.json) · [Animações](recursos/frankoco.animation.json) |
| 021 | Cabacocó | V6.2 | 9 | [BBMODEL](Cabacoco_V6_2.bbmodel) · [GLB](Cabacoco_V6_2.glb) | [Geometria](recursos/cabacoco.geo.json) · [Animações](recursos/cabacoco.animation.json) |
| 022 | Sirenocó | V7.1 | 10 | [BBMODEL](Sirenoco_V7_1.bbmodel) · [GLB](Sirenoco_V7_1.glb) | [Geometria](recursos/sirenoco.geo.json) · [Animações](recursos/sirenoco.animation.json) |
| 023 | Quetzalcocó | V7.3 | 10 | [BBMODEL](Quetzalcoco_V7_3.bbmodel) · [GLB](Quetzalcoco_V7_3.glb) | [Geometria](recursos/quetzalcoco.geo.json) · [Animações](recursos/quetzalcoco.animation.json) |
| 024 | Wukocó | V7.3 | 12 | [BBMODEL](Wukoco_V7_3.bbmodel) · [GLB](Wukoco_V7_3.glb) | [Geometria](recursos/wukoco.geo.json) · [Animações](recursos/wukoco.animation.json) |
