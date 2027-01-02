# Abissário · O Capitão dos Naufrágios

**V1 aprovada · Mítico · Água e Escuridão · 2 blocos em repouso**

![Abissário em três quartos](Abissario_V1_Celular.jpg)

[Quatro vistas](Abissario_V1_Vistas.jpg) · [Comparação com Renacocó V7.1 e Vésperon V5](Abissario_V1_Comparacao.jpg) · [Rinha e brilho](Abissario_V1_Rinha.jpg) · [Giro e movimentos](Abissario_V1_Movimentos.mp4)

## Modelo e animações

O modelo mede 32 unidades do chão ao topo da crista. Tem 339 elementos, 34 ossos e 15 clipes. A textura de 256 × 256 usa 56 cores opacas. A máscara de brilho destaca a fissura da pinça e o redemoinho da cauda.

[Blockbench](Abissario_V1.bbmodel) · [GLB animado](Abissario_V1.glb) · [Textura](Abissario_V1.png) · [Máscara de brilho](Abissario_V1_glowmask.png)

## Integração

[Pacote para o Claude](Galetocraft_Abissario_V1_Opus.zip) · [Recursos para Minecraft Java 1.21.11](Galetocraft_Abissario_V1_MC1.21.11.zip)

Extraia o pacote completo e execute `python3 validar.py` na pasta extraída. O manifesto identifica os arquivos do GeckoLib e seus destinos. A geometria já está na escala de 2 blocos.

Os clipes usam o prefixo `animation.abissario.`. Os seis ciclos são `idle`, `walk`, `corrida`, `briga`, `repouso` e `nado`. As nove ações restantes tocam uma vez. Maré Abissal é o nome provisório da animação `mare_abissal`.

A integração da entidade e o teste no cliente Minecraft continuam pendentes.
