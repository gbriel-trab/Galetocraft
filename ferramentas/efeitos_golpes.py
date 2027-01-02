"""O que cada golpe mostra na Rinha: a receita de gestos, a paleta, os miúdos e os sons de cada um dos golpes, e os sinais
(estado, cura, clima...). Uma linha por golpe; nenhum fica sem e não há dois iguais (EfeitosTest confere).

Saída (galetocraft/src/main/resources):
    galetocraft_dados/efeitos.json          as receitas, as paletas e onde fica o bico de cada espécie
    galetocraft_dados/efeitos_modelos.bin   os modelos 3D em cubinhos que elas usam
    (os filmes de cubinhos, efeitos_filmes.bin, saem de efeitos_filmes.py --grava)

A linha: id | paleta miúdo | gestos separados por ";". O vocabulário dos gestos está em client/golpe/Gestos.java; os modelos e as
paletas, em ferramentas/efeitos_modelos.py. Opções: p:paleta m:miúdo n:quantos t:tamanho em:eu|ele|arma dura:ticks ang:graus.
O que vem na batida também aceita antes:ticks e depois:ticks, para os golpes compridos que dão mais de uma pancada; o que vem antes dela
aceita uma:1, para não se repetir a cada pancada. "arte_<espécie>_<golpe>", nos sinais, é o jeito só dela de fazer um golpe de muitos.

Uso: python3 ferramentas/efeitos_golpes.py            grava tudo
     python3 ferramentas/efeitos_golpes.py --conferir  só diz o que falta
"""
import json
import re
import sys
from pathlib import Path

from efeitos_filmes import FAMILIA, SEGUNDA
from efeitos_modelos import GRANDES, MIUDOS, PALETAS, RODAS, grava

RAIZ = Path(__file__).resolve().parents[1]
RECURSOS = RAIZ / "galetocraft/src/main/resources"
DADOS = RECURSOS / "galetocraft_dados"

# Nestes o mundo em volta escurece por um instante: os de muito poder e, de cada galeto, o golpe que é a marca dele.
PALCO = 1.2
COM_PALCO = set("G010 N013 danca_dos_vendavais palma_celeste gc023o003 gc023o004 gc023o005 gc026o005 G037 diluvio_branquial gc015o005 gc016o005 gc017o005 gc018o005 gc019o004 gc019o005 avalanche prisao_abissal jardim_da_discordia impacto_blindado rele_luminoso colapso_sonoro rajada_de_espinhos G144 O01305 O01403 ORIG_ARIA gc051o003".split())
# Estes, medidos pela cena Claroes, chegavam perto ou passavam de três clarões por segundo numa parte grande da tela. Os desenhos deles trocam
# de quadro mais devagar e têm menos contraste (na Rinha acelerada, os de todos os golpes).
CALMOS = set("gc047o003 gc047o004 gc028o003 gc023o003 gc023o004 gc023o005 G066 G081 G139 G114 G073 N017 ORIG_ARIA danca_dos_vendavais prisao_abissal revide_das_mares gc050o005 gc026o005 gc052o005 arte_pirococo_G011 arte_vesperon_bote_no_breu".split())
GOLPES = """
# ------------------------------------------------------------------ FOGO
G001 | fogo brasa | rastro; golpe bico aperta; estrela t:0.8; gruda brasa dura:12
G002 | fogo brasa | carga pes; golpe espora sobe; corte ang:70; gruda labareda dura:16
G003 | magma brasa | rastro; aura labareda; anel chao; estouro fumo:cinza; racha pedra p:cinza
G004 | magma brasa | arma pata; golpe pata desce; garra; garra ang:-60; gruda labareda dura:22
G005 | fogo rebite | arma martelo p:cobre; golpe martelo desce p:cobre; estrela; espalha faisca n:18 p:eletrico; racha
G142 | fogo brasa | golpe mandibula aperta p:cinza; estouro labareda; prende corrente p:cinza n:1
G144 | magma barro | brota labareda; corre labareda n:3; estouro fumo:cinza; gruda barro dura:26
N001 | fogo brasa | rastro; golpe asa varre; corte; orbita brasa n:6; acende labareda
fogo_fatuo | escuridao sombrinha | orbe alto labareda; atira labareda n:3 p:gelo passo:2; estouro labareda p:gelo; gruda sombrinha
gc019a001 | ouro pena | aura pena; golpe asa desce; corte ang:-90; suga coracao p:ouro n:6
gc019a002 | ouro estrelinha | carga bico; golpe bico estoca; estrela; suga brasa n:10
gc019a006 | fogo brasa | golpe cauda varre; corte ang:0; espalha brasa n:8
gc019a008 | ouro brasa | chicote cauda cauda; estrela; corte ang:160; setas desce em:ele
gc019a010 | fogo brasa | golpe palma estoca; estrela t:0.9; anel frente; acende brasa
gc019o004 | ouro pena | rastro; bando fenix n:3; corte n:3; orbita labareda n:3
gc020a007 | cobre rebite | carga pes; golpe pata varre p:cinza; garra; estrela p:eletrico t:0.8; espalha rebite n:14
gc028o005 | fogo confete | arma lanca p:madeira; rastro; golpe lanca estoca p:madeira; estouro; gruda labareda dura:24; espalha petala n:8
G006 | fogo brasa | atira bola t:0.8 arco:0.4; estrela t:0.6; espalha brasa n:7
G007 | cinza brasa | sopro fumaca; nuvem; espalha brasa n:8 p:fogo
G008 | fogo brasa | circulo em:ele; abre flor roda:0.12; espalha petala n:12; anel chao
G009 | magma brasa | carga peito; orbe peito coracao; atira bola; estouro; coluna labareda
G010 | magma barro | mira sombra:magma; carga corpo; coluna; racha barro; estouro fumo:cinza; chove pedra dura:18
N002 | cinza areia | sopro fumaca p:areia; nuvem t:1.3; chove areia; setas desce em:ele
N004 | ouro brasa | carga bico; feixe jato bico; estrela t:0.8; espalha estrelinha n:10; acende brasa
ave_fenix | fogo pena | aura labareda; circulo; acende labareda em:eu antes:57 dura:16; escudo placa em:eu antes:57 dura:20 p:magma; anel chao em:eu antes:52 t:0.7; anel chao em:eu antes:47 t:0.8; anel chao em:eu antes:43 t:0.9; coluna em:eu antes:38 t:1.25; espalha pena em:eu antes:38 n:18; espalha caquinho em:eu antes:38 n:14 p:magma; anel chao em:eu antes:38 t:1.6; lamina asa_d t:1.5 dura:0; lamina asa_e t:1.5 dura:0; bando fenix n:1 t:1.7 leva:8; estouro labareda t:1.25; coluna t:1.25; racha p:magma t:1.2; espalha pena n:26; gruda labareda dura:26; anel chao t:1.7
cococombustao | fogo brasa | sopro labareda; estouro; gruda labareda dura:26
gc015o004 | cinza brasa | aura fumaca; tornado; nuvem; gira em:eu; espalha brasa p:fogo n:10
gc015o005 | magma brasa | ceu sol p:magma; tornado; gira; prende labareda n:3 p:fogo; anel chao t:1.4
gc018o004 | ouro polen | orbe bico; feixe raio bico torto:0.05; abre clarao dura:8; espalha polen n:16
gc018o005 | fogo petala | brota flor p:magma; abre flor roda:0.05 t:1.3; estouro; chove petala n:2.4; gruda labareda
penas_de_brasa | fogo pena | carga asas; rajada pluma n:7; estrela; estouro t:0.7; espalha brasa n:12; gruda brasa dura:14
# ------------------------------------------------------------------ ÁGUA
G015 | agua gota | carga bico; golpe bico estoca; estrela; ondula; anel frente; espalha gota n:14
G016 | agua gota | golpe cauda varre; corte ang:-20 t:1.2; espalha gota n:14; ondula
G017 | agua gota | rastro; corre onda n:1; estrela p:agua t:1.2; coluna t:0.8; espalha gota n:16
G018 | agua gota | chicote jato peito; corte ang:120; espalha gota n:12; gruda gota
G019 | agua gota | arma bigorna p:madeira; golpe tronco desce p:madeira; coluna; espalha confete p:madeira n:12; ondula
N005 | agua bolha | rastro; golpe punho estoca; anel frente; suga gota n:12
O01403 | agua gota | golpe pinca aperta; estrela t:0.8; ondula; setas desce em:ele
punho_da_fortaleza | agua gota | carga peito; arma punho; golpe punho desce t:1.35; coluna; racha p:agua pedra:sangue_frio; escudo concha n:4
G020 | agua gota | carga bico; atira bola t:0.9 voo:5; estrela; ondula; espalha gota n:12
G021 | agua gota | rajada gota n:6; corte ang:45 t:0.8; corte ang:-45 t:0.8; cura m:gota
G022 | agua bolha | mira sombra:agua; coluna t:1.2; espalha bolha n:12; ondula
G023 | agua gota | mira sombra:agua; gira dura:26 t:1.2; prende jato n:3 dura:24; ondula
G024 | agua bolha | corre onda n:5 t:1.5; estouro bolha; espalha bolha n:20; coluna; ondula
N008 | agua gota | carga bico; feixe jato bico dura:9; estrela; espalha gota n:16
ORIG_ARPEJO | som nota | notas; aneis; rajada nota n:5; prende aro n:3 dura:26; ondula p:agua
diluvio_branquial | agua gota | ceu fumaca p:sangue_frio; chove gota n:4 dura:20; corre onda n:3; coluna
estalo_das_branquias | agua bolha | orbe peito bolha; aneis aro; estouro bolha; anel frente t:1.3
gc016o005 | agua gota | tornado; gira; chove gota n:3; arcos p:ar
gc029o005 | porcelana estrelinha | circulo p:ouro; corre onda n:5 t:1.3 p:ouro; coluna p:ouro; espalha caquinho n:16; gruda estrelinha p:ouro
prisao_abissal | agua bolha | orbe alto bolha; selo bolha t:1.5 dura:26; prende corrente n:2 p:sangue_frio; gruda bolha dura:26
# ------------------------------------------------------------------ PLANTA
G029 | planta folha | carga cauda; chicote cipo; corte ang:150; estrela; espalha folha n:14
G030 | planta espinho | golpe espora estoca p:veneno; estrela t:0.7; gruda polen p:veneno; espalha espinho n:6
G031 | madeira folha | golpe tronco varre; estrela; espalha confete n:12; escudo tronco n:4
G032 | planta folha | arma tesoura; golpe tesoura aperta; corte n:2 ang:-30; espalha folha n:14
G033 | madeira pedra | brota raiz; golpe raiz sobe t:1.2; estrela; racha pedra p:terra; espalha confete n:10
N009 | planta folha | rastro; golpe espora varre; corte ang:-110; espalha espinho n:10
N012 | rosa petala | rastro; golpe flor estoca; abre flor; espalha petala n:16; anel chao p:planta
espinho_venenoso | veneno espinho | atira espinho voo:5 de:peito; estrela t:0.6; gruda polen dura:24
gc026o003 | veneno barro | carga cauda; golpe espora desce; corte ang:-90 p:rosa; estouro fumo:rosa; gruda barro p:rosa dura:26
gc028o003 | cobre folha | golpe espora sobe; corte ang:60 p:cobre; banho p:planta m:folha; espalha estrelinha n:8
G034 | planta folha | atira bola t:0.8 p:madeira arco:0.6; brota flor; espalha folha n:10; suga polen n:12
G035 | rosa petala | sopro fumaca; nuvem; espalha polen n:10 p:veneno
G036 | rosa gota | atira bola arco:0.7; estouro p:rosa; gruda barro; setas desce em:ele
G037 | planta folha | circulo; gira dura:20; prende cipo n:2; espalha folha n:16
G038 | planta folha | ceu fumaca p:planta; chove lanca n:0.9 dura:16; espalha folha n:7
N010 | planta gota | feixe cipo peito dura:7; suga gota n:14; cura
esporos_venenosos | veneno polen | sopro fumaca; nuvem t:1.3; gruda polen dura:28
gc017o005 | terra pedra | brota raiz p:madeira; picos raiz n:7 p:madeira; racha pedra; estouro fumo:areia
gc018o003 | cinza polen | carga bico; sopro fumaca p:ouro; nuvem; gruda labareda p:fogo dura:14
gc021o003 | escuridao sombrinha | brota raiz p:madeira; selo porta t:1.2 p:madeira; estouro fumo:veneno; nuvem p:veneno; gruda sombrinha
gc023o004 | planta petala | circulo em:ele; abre flor t:1.4 dura:24; picos raiz n:10 t:0.55 longe:4.2; arena petala sobe limpa:1; espalha petala n:18
rajada_de_espinhos | planta espinho | carga corpo; rajada espinho n:12; estrela; picos espinho n:6 t:0.8; espalha espinho n:14
# ------------------------------------------------------------------ TERRA
G043 | terra pedra | golpe pata varre; corte ang:10; estrela; estouro fumo:areia; espalha pedra n:18
G044 | lodo barro | arma martelo; golpe martelo desce; espalha barro n:18; gruda barro; setas desce em:ele
G045 | terra pedra | rastro; golpe pedra_grande estoca t:0.8 p:cinza; estrela; racha pedra p:cinza
G046 | terra pedra | golpe pata pisa t:1.3; racha pedra; anel chao t:1.5; anel chao t:0.9
G047 | escuridao cristal | arma lanca; golpe lanca estoca t:1.25; estrela; espalha cristal n:14; corte ang:180 t:0.8
N013 | cinza pedra | mira; golpe bigorna pisa t:1.2; racha pedra t:1.3; anel chao; nuvem p:areia
N015 | terra rebite | golpe lanca desce p:sangue_frio; corte ang:-90 t:0.7; espalha rebite n:8 p:cinza; setas desce em:ele
O01303 | cristal cristal | rajada cristal n:8; estrela t:1.1; corte ang:30 t:0.8; espalha cristal n:14
O01405 | terra pedra | golpe pinca aperta; estrela t:0.7; espalha pedra n:6
gc017o003 | madeira gota | atira pedra_grande arco:0.5 t:0.8 p:terra; estrela; gruda gota p:planta; suga gota p:planta n:10
gc019a004 | areia areia | rastro; golpe pata estoca; anel chao; escudo placa n:4 p:areia; espalha areia n:14
gc020a001 | cinza pedra | carga alto; arma martelo; golpe martelo desce t:1.2; estrela; picos pico n:5; espalha pedra n:10
gc020a003 | cinza pedra | golpe pata pisa; racha rebite; prende corrente em:eu n:1; escudo engrenagem n:3
gc020a006 | areia pedra | rastro; estrela t:1.1; estouro fumo:areia; espalha pedra n:18 p:cinza
gc020a009 | terra pedra | rastro; cai pedra_grande n:3; estouro pedra_grande fumo:terra; racha pedra t:1.3
gc020o003 | cobre faisca | chicote fio; brota pico p:terra; corte n:3 ang:80 t:0.7; racha faisca p:terra pedra:eletrico
gc024o003 | ouro estrelinha | orbe alto bastao; golpe bastao varre t:1.3; corte ang:-10 t:1.3; anel frente; espalha estrelinha n:14
gc024o005 | ouro pedra | ceu fumaca p:ouro; cai bastao t:1.4; coluna p:ouro t:0.7; racha pedra p:terra t:1.5; anel chao t:1.8; estouro fumo:areia
gc025o003 | sangue_frio faisca | arma lanca; golpe lanca estoca alto:0.1; estrela t:0.8; espalha faisca n:8; escudo lanca n:5
gc025o005 | ouro pena | notas; bando galo n:5; estouro fumo:areia; estrela; anel chao t:1.5; espalha pena n:18
gc026o005 | rosa petala | ceu espelho p:ouro; prende fio n:4; cai flor n:3; corte n:2 ang:20; chove petala n:3; estouro
gc032o003 | cristal pena | golpe pluma desce t:1.2; corte ang:-60 t:1.2; espalha pena n:12; orbita cristal n:8 em:eu dura:16
gc032o005 | cristal estrelinha | orbe alto circulo; circulo; golpe lanca desce t:1.4; corte n:3 ang:-90 t:1.3; estouro; coluna p:cristal; espalha cristal n:20
impacto_blindado | terra pedra | rastro; golpe placa estoca t:1.2; estrela; anel frente t:1.2; escudo placa n:6
prisao_das_areias | areia areia | mira sombra:areia; gira dura:18; prende cauda n:3 dura:28; chove areia
punho_das_dunas | areia areia | arma punho; golpe punho estoca t:1.2; estrela t:1.2; espalha areia n:20; nuvem
sepultamento_do_deserto | areia areia | mira; coluna p:areia; racha pedra; prende cauda n:2; chove areia n:4 dura:22; arena areia vento
G048 | terra pedra | atira pedra t:1.3 arco:0.3; estouro fumo:areia t:0.8; espalha areia n:16 p:areia
G049 | lodo barro | feixe jato bico dura:8; estrela t:0.6; espalha barro n:14; gruda barro dura:26
G050 | terra pedra | corre pico n:3; brota pico; anel chao; espalha pedra n:12
G051 | terra pedra | mira; brota racha; racha pedra t:1.5; coluna t:0.7 p:areia; nuvem p:areia
G052 | cristal cristal | mira sombra:cristal; carga corpo; picos pico n:9 t:1.2; estouro; coluna; racha cristal; espalha cristal n:24
N016 | cinza pedra | orbe alto pedra_grande; atira pedra_grande voo:6 gira:1 t:1.3; estrela p:terra; racha pedra; estouro fumo:cinza; espalha pedra n:12
O01305 | cristal cristal | tornado; gira; rajada cristal n:8; arena cristal vento
gc029o003 | porcelana caquinho | orbe peito caco; atira caco n:3 gira:1; espalha caquinho n:14; corte ang:40 t:0.8 p:ouro
# ------------------------------------------------------------------ AR
G057 | ar pena | golpe asa varre; corte ang:-15; espalha pena n:5
G058 | ar pena | atira pluma t:1.6 voo:5; corte ang:90 t:1.15; espalha pena n:8
G059 | ar risco | golpe bico estoca; gira dura:12; estrela t:0.8
G060 | ar pena | golpe asa sobe; corte ang:60 t:1.2; gira em:eu dura:12
G061 | ar pena | ceu fumaca p:ar em:eu; golpe pata pisa t:1.2; garra; anel chao; espalha pena n:16
N020 | ar risco | rastro; golpe asa desce; corte n:2 ang:10; setas sobe
danca_dos_vendavais | ar pena | orbita pena n:8; tornado; corte n:3 ang:0; espalha pena n:14; setas sobe
gc016o003 | sangue_frio risco | rastro; golpe asa varre lado:-1; corte ang:200 t:1.2; arcos p:ar
gc019a003 | ouro pena | rastro; bando fenix n:1 p:ouro; corte ang:0 t:0.9; setas desce em:ele
gc019a009 | ar risco | golpe pata sobe t:1.1; estrela; corte ang:90 t:0.9; espalha risco n:10
gc024o004 | ouro risco | carga pes; rastro; golpe pata pisa; racha pedra; corte ang:-45; anel chao; estouro t:0.8
gc027o003 | ouro estrelinha | arma lanca; golpe lanca estoca t:1.1; corte ang:0 t:0.8; corte ang:90 t:0.8; espalha estrelinha n:12
julgamento_dos_ceus | ar pena | ceu sol p:ar; circulo em:ele; cai lanca n:3 t:1.2; coluna; corte n:3 ang:-90; anel chao t:1.6; espalha pena n:18
laminas_de_vento | ar risco | carga asas; rajada corte n:5; corte n:3 ang:-45; anel frente; espalha risco n:10
G062 | ar risco | sopro redemoinho t:1.5; estrela t:0.8; gira dura:10; anel frente
G063 | som nota | notas; aneis aro p:ar; estrela t:0.6; espalha risco n:8 p:ar
G064 | ar risco | carga bico; atira espinho t:1.6 voo:4; estrela; anel frente; anel frente t:0.6; espalha risco n:14
G065 | escuridao risco | sopro aro p:ar; orbe alto clarao; suga risco p:ar n:12; estouro p:ar; anel frente t:1.4
G066 | ouro estrelinha | ceu sol; feixe jato ceu dura:8; coluna p:ouro; espalha estrelinha n:18; banho m:estrelinha
N017 | ar pena | atira pluma n:3 passo:1; corte ang:30 t:0.8; nuvem; espalha pena n:6
N019 | som pena | atira pluma t:1.4; anel frente; ondula; orbita nota n:3 em:ele dura:22
ORIG_CONTRAPONTO | som nota | notas; aneis aro p:ar; atira nota n:3 t:1.3; gira p:ar; prende aro n:2 dura:18; setas desce em:ele
colapso_sonoro | som nota | carga peito; aneis; aneis aro p:rosa; estouro; anel frente t:1.6; arcos p:som
gc023o003 | ar pena | ceu fumaca p:sangue_frio; tornado; raio n:2 p:ar; gira dura:10 t:1.3; espalha pena n:20 p:planta; anel chao t:1.5
gc023o005 | ouro pena | aura pena p:planta; circulo p:planta; bando fenix n:2 p:planta; corte n:2 ang:-45; estrela; coluna p:ouro; setas sobe
# ------------------------------------------------------------------ ELÉTRICO
G071 | eletrico faisca | golpe bico estoca; estrela t:0.8; arcos dura:8
G072 | cobre faisca | golpe espora sobe; corte ang:80; arcos p:eletrico; espalha rebite n:5
G073 | eletrico faisca | rastro; aura faisca; estrela; anel chao; suga faisca n:9
G074 | eletrico faisca | cai raio n:3; espalha faisca n:12; arcos dura:8
choque_estatico | eletrico faisca | carga corpo; golpe palma estoca; estrela; arcos dura:20; anel chao; espalha faisca n:12
gc020a002 | cobre faisca | orbe bico engrenagem; golpe bico aperta; estrela t:0.8 p:eletrico; espalha faisca n:8 p:eletrico; acende faisca p:eletrico
gc020a004 | cobre rebite | rastro; estrela p:eletrico; espalha rebite n:16; arcos p:eletrico dura:12; anel frente p:eletrico
gc020a008 | eletrico faisca | golpe ima aperta p:sangue_frio; prende raio n:2; arcos; setas desce em:ele
gc020o004 | eletrico faisca | golpe punho estoca p:cobre; estrela; arcos dura:16; nuvem p:cinza; espalha faisca n:14
gc020o005 | eletrico faisca | orbe peito coracao; ceu fumaca p:sangue_frio; golpe punho desce p:cobre t:1.2; raio n:3; estouro; escudo placa n:5; arcos dura:18
rele_luminoso | eletrico faisca | rastro; golpe asa estoca; corte ang:0; espalha faisca n:10; gira em:eu dura:5
G076 | eletrico faisca | feixe raio bico torto:0.12 dura:5; estrela t:0.6; suga faisca n:6
G077 | eletrico faisca | carga peito; aneis aro; anel frente t:1.2; arcos dura:8; setas sobe
G078 | eletrico faisca | circulo em:ele; prende raio n:3 dura:16; anel chao; arcos
G079 | eletrico faisca | atira rede t:1.5 gira:1 arco:0.6; selo rede t:1.3 dura:14; arcos dura:18
G080 | eletrico faisca | carga alto; feixe raio alto torto:0.2 dura:8; raio n:3; estouro; racha faisca p:cinza pedra:eletrico
O01304 | cristal faisca | orbe alto pedra_grande; rajada cristal n:5; arcos p:eletrico; espalha faisca n:12 p:eletrico
estalo_voltaico | eletrico faisca | carga bico; rajada faisca n:6; estrela; anel frente t:0.8; arcos dura:14
gc015o003 | gelo faisca | feixe fio bico p:eletrico dura:10; feixe raio bico torto:0.08 dura:6; arcos p:eletrico; setas desce em:ele
julgamento_dos_raios | eletrico faisca | ceu fumaca p:sangue_frio; circulo em:ele; raio n:5 t:1.3; estouro; racha faisca p:cinza pedra:eletrico; anel chao t:1.8; arcos dura:22
# ------------------------------------------------------------------ GELO
espora_de_granizo | gelo cristal | carga pes; golpe espora estoca; rajada cristal n:4; estrela; garra; espalha floco n:14
avalanche | gelo floco | corre fumaca n:5 t:1.3; cai pedra_grande n:3; racha floco p:gelo; nuvem; espalha floco n:18
estalactite | gelo cristal | mira sombra:gelo; cai pico t:1.3; estrela; picos pico n:4 t:0.7; espalha cristal n:10
gc030o003 | gelo pena | ceu floco em:eu; bando cisne n:1; corte ang:0; espalha floco n:14; espalha pena n:6
gc041o003 | gelo floco | lamina dura:30; carga arma; rastro; anel frente; estrela t:1.1; picos pico n:5 t:0.8; espalha floco n:12; corte ang:78 t:1.3 depois:20; estouro depois:20 t:0.8; espalha cristal n:18 depois:20
gc030o005 | gelo estrelinha | circulo; orbe peito cristal; ceu sol p:gelo; feixe jato peito dura:9; bando cisne n:1 t:1.3; picos pico n:8; coluna; espalha cristal n:20
lasca_de_gelo | gelo cristal | atira cristal t:1.4 voo:4; estrela t:1.1; racha p:gelo; espalha cristal n:14
sopro_polar | gelo floco | sopro fumaca; nuvem; espalha floco n:12; setas desce em:ele
# ------------------------------------------------------------------ ESCURIDÃO
bote_no_breu | escuridao sombrinha | rastro; selo olho t:0.8 alto:1.2 laco:1; golpe pata desce; garra; nuvem
carta_na_manga | escuridao sombrinha | atira carta gira:1 voo:5 t:1.4; corte ang:35 t:1.2; estrela p:ouro t:0.8; espalha estrelinha n:12 p:ouro
gc031o004 | escuridao pena | rastro; bando corvo n:1; corte ang:0 t:1.2; espalha pena n:12
gc031o005 | escuridao pena | ceu lua eclipse:sim; bando corvo n:7; corte n:3 ang:-30; espalha pena n:20; estouro; nuvem
gc041o005 | escuridao sombrinha | lamina p:gelo dura:16; aura fumaca; picos cristal vez:1 p:gelo n:4 t:0.6; anel chao vez:1 t:0.8; espalha cristal vez:1 p:gelo n:10; racha pedra vez:2 t:0.9 p:gelo; picos cristal vez:2 p:gelo n:6 t:0.85; anel chao vez:2 t:1.1; espalha cristal vez:2 p:gelo n:14; estouro vez:3 fumo:escuridao; racha pedra vez:3 t:1.4 p:gelo; picos cristal vez:3 n:9 p:gelo; coluna vez:3; anel chao vez:3 t:1.7; espalha sombrinha vez:3 n:16
luz_apagada | escuridao sombrinha | selo vela t:0.7 alto:1.3 p:madeira; golpe asa varre; corte ang:-20; nuvem t:1.2; nuvem em:eu t:0.8
rasante_ressonante | escuridao risco | carga asas; rastro; aneis aro p:som; golpe asa desce; corte ang:-70; estrela p:som; anel frente p:som
gc021o005 | escuridao sombrinha | circulo em:ele; golpe porta aperta p:madeira t:1.4; estrela; racha confete p:escuridao pedra:madeira; prende corrente n:3; nuvem
gc027o005 | escuridao sombrinha | ceu lua t:1.3 eclipse:sim; mira; cai lanca n:4 p:ouro; coluna t:1.2; anel chao t:1.8 p:ouro; estouro; espalha estrelinha n:14 p:ouro
troco_no_escuro | escuridao sombrinha | carga corpo; atira bola n:2; estouro; suga sombrinha n:8; garra ang:-40
vela_soprada | madeira brasa | sopro fumaca p:cinza; selo vela alto:0.8 dura:20 p:madeira; nuvem p:escuridao; espalha brasa n:5 p:fogo
vulto_na_janela | escuridao sombrinha | orbe alto olho; selo olho dura:22 t:1.2 laco:1; nuvem; setas desce em:ele
# ------------------------------------------------------------------ NEUTRO
G085 | neutro estrelinha | golpe bico estoca; estrela t:0.75; espalha estrelinha n:5
G086 | neutro areia | golpe pata varre; corte ang:-10 t:0.9; nuvem p:areia t:0.7; setas desce em:ele
G087 | neutro estrelinha | rastro; estrela t:1.15; anel frente; espalha areia n:10 p:areia
G088 | neutro risco | golpe espora varre; corte n:3 ang:0 t:0.9; gira em:eu dura:10; espalha risco n:8
G089 | neutro estrelinha | rastro; carga peito; estrela t:1.3; anel frente t:1.3; anel chao; espalha estrelinha n:12
G090 | terra pedra | rastro; aura fumaca p:areia; estrela t:1.3 p:neutro; estouro fumo:areia; racha pedra; espalha pedra n:14
G091 | neutro caquinho | golpe punho sobe; estrela; selo placa dura:12; espalha caquinho n:12; setas desce em:ele
garra_afiada | neutro risco | carga pes; golpe pata desce; garra t:1.2; anel chao t:0.8; espalha risco n:10
gc019a005 | rosa pena | golpe asa varre p:fogo; corte ang:-20 t:1.1 p:neutro; espalha pena n:8 p:fogo; escudo asa n:4 p:fogo
gc019a007 | ouro brasa | golpe pata desce; garra p:ouro; corte ang:45 t:0.8; acende estrelinha p:ouro
gc020a005 | cobre rebite | golpe asa varre p:cinza t:1.1; corte ang:-20 p:neutro; espalha rebite n:12; orbita engrenagem n:3 em:eu dura:12 gira:1
gc020a010 | cobre rebite | golpe punho estoca; estrela p:neutro; espalha rebite n:9; escudo engrenagem n:4
G092 | som nota | notas; selo galo em:eu t:0.7 alto:1.4 p:ouro; aneis; espalha nota n:8
G093 | som nota | orbe bico galo; notas; aneis; aneis aro p:ouro; estouro nota; anel frente t:1.5; anel chao t:1.5
crina_poderosa | neutro risco | carga peito; aura risco; sopro redemoinho t:1.1; estrela t:1.1; anel frente; espalha risco n:10
palma_celeste | ar estrelinha | arma palma; golpe palma pisa t:1.4; estrela t:1.2; coluna; anel chao t:1.5; espalha estrelinha n:14
# ------------------------------------------------------------------ SUPORTES sem elemento
G097 | rosa pena | circulo; banho m:pena; cura m:estrelinha; orbita pena n:6 p:neutro
G098 | ouro nota | notas; selo galo em:ele p:fogo t:1.1; aneis aro p:fogo; anel chao p:fogo; prende aro n:1 p:fogo
G099 | terra pedra | golpe pata pisa em:eu; banho m:estrelinha p:neutro; anel chao em:eu; setas sobe
G100 | neutro folha | circulo p:ouro; anel chao t:2.4 em:eu; gira t:1.4 em:eu; espalha folha n:14 p:planta em:eu; banho p:neutro m:risco
concentracao | ouro polen | carga corpo; banho desce; anel frente em:eu p:ouro
coro_das_dunas | areia nota | notas; ceu sol p:areia; arena areia vento; setas sobe; orbita nota n:5
elo_regenerativo | planta coracao | circulo; prende cipo n:2 em:eu dura:22; cura m:folha; orbita coracao n:4
guarda_do_tatu | terra pedra | carga corpo; escudo placa n:7 t:1.2 p:cobre; racha em:eu p:terra; orbita pedra n:7 t:1.3; anel chao em:eu
jardim_da_discordia | veneno petala | brota flor; arena petala sobe limpa:1; abre flor t:1.3 dura:20; gruda polen dura:26; setas desce em:ele
polen_revigorante | ouro polen | carga alto; chove polen n:3 em:eu dura:18; cura m:polen
revide_das_mares | agua gota | orbe peito concha; escudo concha n:5; gira em:eu dura:16; ondula em:eu
# ------------------------------------------------------------------ SUPORTES de Ar
G067 | ar risco | notas; arena risco vento n:3; gira t:1.4 em:eu; anel chao em:eu
G068 | ar pena | aura risco; gira em:eu dura:22; orbita pena n:4
G069 | ar risco | tornado; coluna em:eu p:ar; gira em:eu t:1.2; espalha pena n:8 em:eu
G070 | ar pena | carga asas; armadilha redemoinho n:4 gira:1 t:1.3; orbita pena n:12 em:ele dura:20
G105 | ar risco | carga pes; aura risco; setas sobe; anel chao em:eu; espalha risco n:10 em:eu
G108 | ar pena | selo olho em:eu alto:1.3 t:0.6 p:ouro; selo aro t:1.5 p:fogo; carga pes; setas sobe p:ouro
G114 | sangue_frio risco | aura fumaca; orbe peito redemoinho; gira em:eu; arcos em:eu p:ar; setas sobe
G118 | ar pena | circulo; orbita pena n:9 t:1.2; gira em:eu dura:18; setas sobe p:ouro
G123 | ar risco | orbe bico galo; aneis; prende aro n:1; setas desce em:ele; nuvem
G129 | som nota | aneis aro p:rosa; aneis; rajada nota n:6; orbita estrelinha n:5 em:ele p:ouro
G135 | escuridao risco | orbe alto aro; gira p:ar; selo aro t:1.8 dura:20; suga risco p:ar n:10; setas desce em:ele
N018 | ar folha | aura folha; gira em:eu t:1.3; espalha folha n:12 em:eu p:planta; coluna em:eu p:ar; banho m:risco
gc019a017 | ar petala | aura petala; arena petala vento n:2 dura:16; banho m:petala; cura m:estrelinha p:ouro
gc019a022 | ar pena | carga asas; orbita fumaca n:6 t:1.2; escudo asa n:5; setas sobe
gc027o004 | ouro estrelinha | ceu sol em:eu; circulo; escudo placa n:6; anel frente em:eu t:1.4; orbita estrelinha n:6
# ------------------------------------------------------------------ SUPORTES Elétricos
G081 | eletrico faisca | circulo; raio n:4; arena faisca sobe; arcos em:eu
G082 | eletrico faisca | carga peito; orbe peito coracao; arcos em:eu dura:18; setas sobe; anel frente em:eu
G083 | eletrico faisca | carga bico; armadilha faisca n:7 t:1.3; arcos dura:8
G084 | eletrico faisca | carga peito; escudo placa n:6; arcos em:eu; anel chao em:eu
G103 | eletrico faisca | carga bico; orbe bico clarao; selo aro em:eu t:1.2; arcos em:eu dura:10
G110 | eletrico faisca | feixe raio alto torto:0.1; acende faisca; orbita faisca n:2 t:1.6; setas sobe
G115 | eletrico faisca | circulo; coluna em:eu; raio n:1; arcos em:eu dura:24; setas sobe p:ouro
G125 | cobre rebite | sopro fumaca p:cobre; gruda rebite; nuvem p:cobre; setas desce em:ele
G132 | escuridao faisca | atira faisca p:eletrico; selo vela p:cinza; nuvem; arcos p:eletrico dura:8; suga faisca p:eletrico ele n:1
G139 | eletrico faisca | circulo em:ele; selo rede dura:22 t:1.3; prende raio n:2; setas desce em:ele
cortina_cintilante | eletrico estrelinha | aura estrelinha p:ouro; chove estrelinha n:4 em:eu p:ouro; coluna em:eu; espalha faisca n:14 em:eu
gc020a014 | cobre faisca | arma ima; escudo ima n:3; suga faisca p:eletrico n:6; arcos em:eu p:eletrico
gc020a015 | cobre faisca | orbe alto engrenagem; armadilha engrenagem n:4 em:eu; arcos em:eu p:eletrico dura:10; espalha rebite em:eu n:8
gc020a017 | sangue_frio rebite | orbe peito ima; escudo ima n:4 p:sangue_frio; orbita rebite n:7
gc020a018 | cobre faisca | orbe alto engrenagem; orbita engrenagem n:3 t:0.8; arcos em:eu p:eletrico; cura m:faisca p:eletrico
gc020a020 | eletrico faisca | carga corpo; raio n:1 em:eu; banho; espalha faisca n:12 em:eu
gc020a022 | cobre estrelinha | selo sino em:eu alto:1.4 t:0.7 p:ouro; aneis aro p:ouro; setas sobe p:eletrico; orbita engrenagem n:3 gira:1
gc020a023 | eletrico risco | feixe raio peito torto:0.25 dura:10; selo rede dura:14; arcos; setas desce em:ele
gc020a025 | sangue_frio faisca | orbe alto ima; escudo ima n:5 t:1.1; anel frente em:eu p:eletrico; orbita faisca n:5 p:eletrico
# ------------------------------------------------------------------ SUPORTES de Escuridão
cai_a_noite | escuridao sombrinha | ceu lua p:ouro t:1.2; arena sombrinha sobe; nuvem em:eu t:1.2; orbita estrelinha n:7 em:eu p:ouro
fumaca_e_espelhos | escuridao sombrinha | orbe alto espelho p:sangue_frio; orbita espelho n:4 p:sangue_frio; nuvem em:eu t:1.3; nuvem
gc021o004 | madeira sombrinha | circulo em:ele p:escuridao; picos tronco n:7; racha pedra p:terra; prende corrente n:2 p:cinza dura:26; selo tranca dura:20 p:ouro t:0.8
gc031o003 | escuridao pena | bando corvo n:3; orbita corvo n:3 t:1.2; selo olho em:eu alto:1.4 t:0.7 laco:1; nuvem em:eu
gc041o004 | escuridao sombrinha | lamina p:gelo dura:4; ceu lua p:gelo t:1.2; picos cristal em:arma antes:44 p:gelo n:5 t:0.5 longe:0.8; espalha cristal em:arma antes:44 p:gelo n:8; suga sombrinha eu antes:30 n:14; anel chao em:eu t:1.8; ondula em:eu; coluna em:eu t:1.2; arena sombrinha sobe; orbita sombrinha n:8 em:eu dura:26; nuvem em:eu t:1.3; setas sobe
ruido_branco | cinza sombrinha | aneis aro p:neutro; selo olho p:cinza dura:14; nuvem p:cinza; setas desce em:ele; ondula p:neutro
truque_trocado | escuridao estrelinha | orbe alto carta; orbita carta n:4 gira:1; nuvem em:eu t:1.2; espalha estrelinha n:12 em:eu p:ouro
# ------------------------------------------------------------------ SUPORTES de Fogo
G011 | ouro brasa | notas; ceu sol em:eu t:1.2; arena brasa sobe n:3; anel chao em:eu
G012 | cinza brasa | aura fumaca; escudo placa n:5 p:cinza; orbita brasa n:6 p:fogo
G013 | cinza brasa | atira fumaca n:3 arco:0.6; nuvem; gruda labareda dura:24 p:fogo
G014 | fogo brasa | carga peito; acende labareda t:1.2; cura; coluna em:eu t:0.7
G106 | cobre faisca | arma martelo; estrela em:eu p:fogo; espalha faisca n:14 em:eu p:fogo; setas sobe; escudo espora n:4
G117 | fogo brasa | aura labareda; escudo labareda n:6; orbita labareda n:3; anel chao em:eu
G119 | fogo coracao | orbe peito coracao; orbita labareda n:2 t:1.4; acende labareda; setas sobe
G131 | cinza areia | atira fumaca arco:0.3 voo:5; selo olho dura:16 p:cinza; nuvem; suga nota p:ouro n:7
G143 | magma brasa | carga corpo; escudo espora n:7 p:magma; acende brasa; anel frente em:eu
N003 | cobre brasa | orbe peito labareda; escudo tronco n:5 p:cobre; anel chao em:eu p:fogo; acende brasa p:fogo
gc019a011 | fogo brasa | aura brasa; selo ninho em:eu alto:0.15 t:1.2 p:madeira dura:26; acende labareda; cura m:brasa
gc019a013 | ouro pena | circulo; escudo asa n:6 p:ouro; abre fenix em:eu roda:0 p:ouro; orbita pena n:5
gc019a014 | fogo brasa | carga peito; acende labareda; cura m:brasa; escudo labareda n:4 dura:20
gc019a015 | fogo brasa | aura brasa; selo ninho em:eu alto:0.1 t:1.3 dura:30 p:madeira; cura; nuvem em:eu p:cinza; gruda labareda em:eu
gc019a016 | ouro brasa | orbe alto clarao; selo ninho em:eu alto:0.15 p:ouro dura:22; escudo placa n:8; espalha brasa em:eu n:8
gc019a018 | fogo brasa | banho desce; atira labareda n:2; gruda labareda; cura m:brasa p:ouro
gc019a019 | fogo coracao | orbe peito coracao p:rosa; orbita coracao n:6 p:rosa; acende brasa; anel chao em:eu; espalha coracao em:eu n:8 p:rosa
gc019a020 | ouro nota | notas; orbita labareda n:3 p:fogo; aneis aro p:ouro; cura m:nota; anel chao em:eu t:1.5
gc019a021 | ouro brasa | circulo; orbita estrelinha n:7; setas sobe p:ouro; cura m:brasa p:fogo
gc019a023 | ouro pena | aura pena; escudo asa n:4; banho m:pena; anel chao em:eu
gc019a024 | ouro estrelinha | ceu sol em:eu t:0.8; escudo placa n:7; banho m:estrelinha; anel frente em:eu
gc019o003 | ouro estrelinha | ceu sol em:eu t:1.2; arena estrelinha sobe n:4; banho; cura p:fogo m:brasa
gc019o005 | fogo pena | circulo t:1.4; aura labareda; abre fenix em:eu roda:0 t:1.5 dura:24; coluna em:eu t:1.2; cura p:ouro; espalha pena n:16 em:eu
gc028o004 | ouro confete | notas; selo galo em:eu alto:1.4 p:fogo t:0.8; espalha confete n:26 em:eu; setas sobe; anel chao em:eu t:1.6
# ------------------------------------------------------------------ SUPORTES de Gelo
espelho_de_gelo | gelo floco | orbe alto espelho; escudo espelho n:5; espalha floco n:10 em:eu; anel frente em:eu
gc030o004 | gelo pena | ceu cisne em:eu; escudo asa n:6; picos pico n:5 em:eu t:0.6; orbita floco n:7
primeira_neve | gelo floco | ceu fumaca p:gelo; arena floco cai n:9; picos pico n:4 em:eu t:0.6; ondula em:eu
inverno_nos_ossos | gelo floco | carga bico; feixe jato bico; selo pico t:1.5 dura:24; picos pico n:5 t:0.8; nuvem; espalha floco n:14
# ------------------------------------------------------------------ SUPORTES Neutros
G094 | neutro pena | rastro; gira em:eu p:neutro; espalha pena n:12 em:eu; espalha confete n:10 em:eu p:ouro
G095 | neutro pena | ceu pena em:eu; anel chao em:eu; nuvem em:eu p:areia t:0.8; cura; espalha confete n:8 em:eu p:ouro
G101 | fogo risco | aura risco; selo olho em:eu alto:1.3 t:0.7; estrela em:eu p:fogo; setas sobe; acende brasa
G136 | sangue_frio risco | atira tranca voo:8; selo tranca dura:24; prende corrente n:1; anel frente
G141 | cristal estrelinha | circulo em:ele; suga estrelinha n:14 p:ouro; setas desce em:ele; setas sobe p:ouro; anel frente
gc019a012 | rosa pena | aura pena; escudo asa n:5 p:rosa; cura m:pena; orbita pena n:4 p:fogo
gc019a025 | cinza pena | aura fumaca; arena fumaca cai n:2; ondula; ondula em:eu; setas desce em:ele; setas desce em:eu
gc020a016 | cobre rebite | orbe alto engrenagem; orbita engrenagem n:5 gira:1 t:1.2; espalha rebite n:14 em:eu; setas desce em:eu p:neutro; cura m:faisca p:eletrico
# ------------------------------------------------------------------ SUPORTES de Planta
G039 | planta folha | notas; circulo t:1.3; picos raiz n:7 em:eu; arena folha sobe
G040 | veneno polen | carga peito; armadilha flor n:4; nuvem t:0.8
G041 | planta folha | ceu sol p:ouro em:eu; feixe jato ceu dura:4 em:eu; cura m:folha; orbita folha n:6
G042 | madeira folha | carga peito; escudo tronco n:6; orbita folha n:7 p:planta; anel chao em:eu p:planta
G109 | planta gota | aura gota p:ouro; prende cipo n:3 em:eu; escudo placa n:5 p:cinza; setas sobe
G113 | rosa petala | notas; orbita petala n:10; abre flor em:eu t:0.8; setas sobe; cura
G121 | ouro barro | atira bola t:0.6 n:4 arco:0.5; gruda barro dura:28 p:ouro; prende jato n:1 p:ouro; setas desce em:ele
G127 | planta espinho | chicote cipo; chicote cipo bico; espalha caquinho n:12 p:neutro; setas desce em:ele; prende cipo n:1
G133 | veneno polen | rajada polen n:9; nuvem p:rosa; gruda polen; setas desce em:ele
G138 | planta folha | brota raiz; prende cipo n:3; suga gota n:12; gruda folha
N011 | planta folha | brota cipo; escudo folha n:7 t:1.2; prende cipo n:2 em:eu
armadilha_de_cipos | planta folha | aura folha; armadilha raiz n:5; prende cipo n:1 dura:16; anel chao
gc017o004 | planta folha | circulo; picos flor n:6 em:eu t:0.8; cura m:petala p:rosa; orbita folha n:4
gc026o004 | rosa petala | arma espelho p:ouro; prende fio n:5; armadilha tesoura n:3 p:sangue_frio; chove petala
# ------------------------------------------------------------------ SUPORTES de Terra
G053 | areia areia | selo tambor em:eu alto:1.3 p:madeira t:0.8; aneis; arena areia vento n:8; anel chao em:eu t:1.6
G054 | terra pedra | aura areia p:areia; picos pico n:7 em:eu t:0.9; racha em:eu; nuvem em:eu p:areia
G055 | terra pedra | carga pes; armadilha pedra_grande n:5; racha t:0.8
G056 | terra pedra | orbe alto pedra_grande; coluna em:eu p:areia; orbita pedra n:7; espalha pedra n:8 em:eu
G102 | terra pedra | carga corpo; escudo pedra_grande n:5; anel chao em:eu; setas sobe
G111 | terra pedra | circulo; picos pico n:9 em:eu; racha em:eu; coluna em:eu p:areia t:0.8; setas sobe p:ouro; escudo placa n:5
G116 | magma faisca | arma bigorna p:cinza; golpe martelo desce em:eu p:cobre; estrela em:eu; espalha faisca n:18 em:eu; setas sobe; acende brasa
G124 | terra areia | golpe pata pisa; anel chao; nuvem p:areia; setas desce em:ele
G126 | areia areia | sopro areia; gruda areia; orbita engrenagem n:3 em:ele p:cinza; setas desce em:ele
G128 | terra pedra | brota racha; racha pedra t:1.2; setas desce em:ele; espalha caquinho n:10 p:cinza
G134 | cristal cristal | circulo em:ele; picos pico n:5 t:0.8; anel chao t:1.4; ondula; setas desce em:ele
N014 | cinza pedra | mira em:eu; coluna tronco em:eu p:cinza; escudo pedra_grande n:4; prende corrente n:1 em:eu; anel chao em:eu
O01404 | lodo barro | carga corpo; gruda barro em:eu dura:26; escudo barro n:8 t:1.3; setas desce em:eu
gc020a011 | cobre barro | aura barro; gruda barro em:eu p:cobre; escudo placa n:8 p:cobre; anel chao em:eu
gc020a012 | cinza rebite | arma martelo; escudo placa n:6 p:cinza; espalha faisca n:12 em:eu p:eletrico; orbita rebite n:8
gc020a013 | cinza pedra | aura pedra; escudo pedra_grande n:3 p:terra; setas sobe; espalha pedra n:8 em:eu
gc020a019 | cobre rebite | orbe alto tranca; prende corrente n:3 em:eu dura:26; escudo tranca n:3 p:cobre; anel frente em:eu
gc020a021 | terra pedra | aura pedra; armadilha racha n:4; orbita estrelinha n:4 em:ele p:ouro; nuvem p:areia
gc020a024 | cinza rebite | atira tranca p:cinza; prende fio n:3 p:rosa; selo tesoura p:cinza dura:18; setas desce em:ele
gc025o004 | ouro nota | notas; selo galo em:eu alto:1.5 p:ouro; aneis; aneis aro p:fogo; anel chao em:ele t:1.6; prende aro n:2; setas sobe
gc029o004 | porcelana estrelinha | orbe peito caco; escudo caco n:6; orbita estrelinha n:6 p:ouro; banho p:ouro
gc032o004 | cristal pena | circulo t:1.3; orbe alto circulo; orbita cristal n:8 t:1.2; banho m:pena; suga estrelinha n:8
# ------------------------------------------------------------------ SUPORTES de Água
G025 | agua gota | notas; ceu fumaca em:eu p:sangue_frio t:1.4; arena gota cai n:9; ondula em:eu
G026 | sangue_frio gota | sopro fumaca; nuvem em:eu t:1.4; escudo bolha n:5; ondula em:eu
G027 | agua gota | corre onda n:3; coluna em:eu; ondula em:eu; cura
G028 | agua gota | orbe alto gota; chove gota n:4 em:eu; cura m:bolha; ondula em:eu
G104 | agua gota | orbe alto gota; escudo gota n:8 t:1.2; ondula em:eu; orbita gota n:6
G107 | agua bolha | circulo; orbe alto bolha; orbita bolha n:5; setas sobe; ondula em:eu
G137 | lodo barro | corre barro n:3; gruda barro dura:24; prende cauda n:2 p:lodo; setas desce em:ele; ondula
N006 | agua bolha | orbe peito bolha; armadilha redemoinho n:3 gira:1; gira dura:12 t:0.8; ondula
N007 | agua bolha | orbe alto bolha; chove bolha n:1 em:eu; banho desce m:gota; cura; ondula em:eu
ORIG_ARIA | som nota | notas; circulo p:agua; escudo concha n:6 p:som; orbita nota n:7; anel chao em:eu
gc016o004 | agua gota | orbe peito bolha; selo bolha em:eu t:2 dura:28; banho m:gota; ondula em:eu
# ------------------------------------------------------------------ os galetos do mar e o Nidhárok: cada hora é a da coreografia do corpo
G122 | agua bolha | circulo em:ele; corre onda n:2 t:0.9; gira dura:20; gruda bolha dura:26; setas desce em:ele
G130 | sangue_frio gota | carga bico; sopro fumaca; nuvem t:1.35; gruda gota dura:16; setas desce em:ele
gc042o003 | terra pedra | gira vento p:areia em:eu antes:11 dura:10 t:0.8; rastro p:areia; corte ang:0 t:1.25; estrela t:1.1; anel chao t:1.2; racha t:0.75; espalha pedra n:12; espalha gota p:agua n:10; gira vento p:areia em:eu depois:2 dura:8 t:0.7
gc042o004 | agua gota | orbe peito concha; escudo concha n:6 t:1.1; banho m:gota; anel chao em:eu t:1.2; espalha bolha n:8 em:eu
gc042o005 | agua gota | carga corpo; corre onda n:6 t:1.35; rastro; estrela t:1.2; coluna t:1.15; ondula t:1.2; espalha gota n:22; suga gota n:10
gc043o003 | agua bolha | circulo; nuvem em:eu antes:39 p:planta t:0.8; espalha folha em:eu antes:39 p:planta n:12; orbita folha em:eu antes:36 p:planta n:5 dura:18; nuvem em:eu antes:20 p:rosa t:0.8; espalha petala em:eu antes:20 p:rosa n:12; orbita petala em:eu antes:18 p:rosa n:5 dura:16; anel frente em:eu t:1.1; espalha gota n:16 em:eu; espalha estrelinha n:8 em:eu p:ouro; setas sobe
gc043o004 | escuridao barro | carga bico; feixe jato bico dura:6; estouro fumo:escuridao; nuvem t:1.1; gruda barro dura:24; espalha barro n:12
gc043o005 | agua gota | mira sombra:agua uma:1; tornado uma:1; gira dura:12 t:1.1; corte ang:0 vez:1; corte ang:90 vez:2; corte ang:-45 vez:3; prende jato n:3 dura:20 vez:4; coluna vez:4 t:1.1; ondula vez:4; espalha gota n:9
gc044o003 | agua espinho | carga bico m:bolha; anel frente em:eu t:1.25; espalha espinho n:14 em:eu p:areia; escudo bolha n:5 t:1.1; orbita bolha n:6 dura:30; nuvem em:eu p:ar t:0.6 depois:30; espalha bolha n:10 em:eu depois:30
gc044o004 | areia espinho | rajada espinho n:9; estrela t:0.85; espalha espinho n:8; espalha gota p:agua n:6; gruda polen p:veneno dura:12
gc044o005 | agua espinho | aura bolha; orbe peito bolha; rastro; estouro bolha t:1.25; estrela t:1.1; anel frente t:1.35; espalha espinho p:areia n:18; espalha gota n:16; ondula t:1.2
gc045o003 | terra pedra | lamina bico p:areia t:1.7 dura:5; gira vento p:areia em:eu antes:17 dura:12 t:0.7; rastro p:areia; estrela t:1.25; racha t:1.25; anel chao t:1.4; picos pedra_grande n:5 t:0.7; espalha pedra n:20; orbita estrelinha em:ele n:4 p:ouro dura:20
gc045o004 | areia areia | circulo p:ouro t:1.5; aneis p:ouro; arena areia vento n:6; anel chao em:eu t:1.8 p:ouro; selo galo p:fogo t:0.8 dura:22; setas sobe p:fogo
gc045o005 | agua gota | aura gota; rastro; golpe punho sobe t:1.25; corte ang:80 t:1.25; coluna t:1.05; estrela p:ouro t:1.1; espalha gota n:18; espalha estrelinha p:ouro n:9
gc046o003 | gelo cristal | aura floco; racha pedra em:eu antes:6 t:1.35; anel chao em:eu antes:6 t:1.6; nuvem em:eu antes:6; espalha floco em:eu antes:6 n:12; brota pico leva:6; estrela t:1.1; picos pico n:7 t:0.95; espalha cristal n:18; nuvem
gc046o004 | gelo pedra | carga corpo; picos pico em:eu n:9 t:1.15 longe:1.5; escudo pico n:6; anel chao em:eu t:1.3; nuvem em:eu; espalha floco n:12 em:eu; setas desce em:ele p:agua
gc046o005 | porcelana cristal | carga bico p:gelo; golpe lanca desce lado:0.6; corte ang:75 p:gelo t:1.05; estrela p:agua t:0.9; espalha gota p:agua n:10; espalha cristal p:gelo n:9; garra ang:-85 vez:2 p:gelo; ondula vez:2 p:agua
gc047o003 | eletrico faisca | lamina asa_d t:1.3 dura:3; lamina asa_e t:1.3 dura:3; gira em:eu antes:32 dura:12 p:agua t:0.9; orbita bolha em:eu antes:32 n:4 dura:30 p:agua; arcos em:eu antes:16 dura:8; feixe raio alto torto:0.08 dura:6; raio n:2 t:1.1; arcos dura:8; anel chao t:1.3; espalha faisca n:18; espalha bolha n:8 p:agua
gc047o004 | rosa bolha | circulo p:agua; gira em:eu dura:20 p:agua t:0.9; orbita bolha n:7 dura:30 p:agua; anel chao em:eu t:1.2; espalha petala n:10 em:eu; setas sobe
gc047o005 | agua bolha | ceu sol p:cristal t:0.9; circulo em:ele p:cristal; corre onda n:4 t:1.2; coluna t:1.05; prende jato dura:20; espalha bolha n:14; espalha estrelinha p:cristal n:8; ondula t:1.1
gc048o003 | escuridao sombrinha | orbe isca clarao p:som t:0.7; nuvem em:eu antes:22 t:0.9; rastro; golpe mandibula aperta p:porcelana t:1.3; estrela; garra ang:-80; nuvem t:1.1; espalha sombrinha n:12; gruda sombrinha dura:14
gc048o004 | som estrelinha | orbe isca clarao t:0.8; abre clarao em:eu t:0.7; suga estrelinha ele n:9; orbita estrelinha em:ele n:5 dura:28; prende corrente n:2 p:escuridao dura:26; selo olho em:ele laco:1 t:0.7 alto:1.3; nuvem p:escuridao
gc048o005 | agua sombrinha | orbe bico redemoinho p:escuridao t:1.2; suga gota para:bico antes:16 n:12; golpe mandibula aperta p:escuridao t:1.5; estouro fumo:escuridao; gira dura:14; espalha gota n:16; suga sombrinha p:escuridao n:10; nuvem p:escuridao
gc049o003 | gelo cristal | mira sombra:gelo; aura floco; racha t:1.2; picos pico n:9 t:1.25 longe:0.9; coluna t:1.1; estouro t:0.9; espalha cristal n:20; escudo pico n:4 em:eu
gc049o004 | agua nota | notas; aneis; circulo p:planta; escudo concha n:5; cura m:nota; ondula em:eu t:1.3; orbita nota n:6 p:som; arena bolha sobe n:3
gc049o005 | agua floco | circulo; coluna em:eu antes:8 t:1.2; ondula em:eu antes:8 t:1.3; anel chao em:eu antes:8 t:1.9; nuvem em:eu antes:8 p:gelo; espalha gota em:eu antes:8 n:18; corre onda leva:8 n:6 t:1.3; estouro t:1.2; picos pico p:gelo n:7; espalha floco p:gelo n:16; espalha gota n:16; nuvem p:gelo t:1.1
gc050o003 | agua gota | lamina cauda p:fogo t:2 dura:6; rastro; corte ang:-90 t:1.5 p:fogo; racha p:magma t:1.25; anel chao t:1.5; coluna t:0.95; estrela p:fogo t:1.2; espalha gota n:16; espalha brasa p:fogo n:12
gc050o004 | magma brasa | circulo em:ele; aneis; aura fumaca p:cinza; anel chao em:ele t:1.4; prende corrente n:2 p:cinza dura:26; selo martelo t:0.9 dura:22 p:fogo; arena brasa sobe n:4; setas desce em:ele
gc050o005 | fogo brasa | carga corpo; acende labareda em:eu antes:22 dura:18; anel chao em:eu antes:12 t:0.9; coluna em:eu p:neutro t:1.25; nuvem em:eu p:neutro t:1.6; anel chao em:eu p:neutro t:2.2; estouro fumo:neutro t:1.2; coluna t:0.95; nuvem p:neutro t:1.2; gruda brasa dura:22; espalha brasa n:14; espalha gota p:agua n:10; ondula p:agua
gc051o003 | escuridao sombrinha | carga bico; orbe bico redemoinho t:1.2; suga sombrinha para:bico antes:30 n:14; suga sombrinha para:bico antes:18 n:14; nuvem antes:26 t:0.9; golpe mandibula aperta t:1.5; estrela p:fogo t:1.1; estouro fumo:escuridao; garra ang:-80 t:1.1; suga brasa para:bico p:magma n:10; nuvem t:1.2; acende sombrinha em:eu depois:22 dura:16; setas sobe p:magma depois:34
gc051o004 | escuridao sombrinha | mira; ceu lua eclipse:sim p:magma t:1.3; anel chao em:eu antes:46 p:areia t:1.2; nuvem em:eu antes:46 p:areia; anel chao em:eu antes:35 p:areia t:1.4; nuvem em:eu antes:35 p:areia; anel chao em:eu antes:25 p:areia t:1.6; nuvem em:eu antes:25 p:areia; coluna t:1.45; racha p:magma t:1.7 pedra:cinza; anel chao t:2.2; estouro fumo:escuridao t:1.3; picos cristal n:9 t:1.1 longe:1.4; espalha pedra p:cinza n:20; espalha sombrinha n:16; coluna depois:6 p:magma t:0.95; ondula depois:4 p:magma t:1.5
gc052o003 | agua gota | lamina arma dura:3; rastro; golpe pinca aperta t:1.25; estrela t:0.9; prende corrente n:2 p:sangue_frio dura:26; suga gota n:10; corte ang:-90 vez:2 t:1.2; coluna vez:2 t:0.95; racha pedra vez:2 t:1.1; anel chao vez:2 t:1.4; ondula vez:2 t:1.1; espalha gota vez:2 n:16
gc052o004 | escuridao gota | aneis; aporta navio cedo:20 dura:46; anel chao em:eu antes:18 p:agua t:1.7; ondula em:eu antes:18 p:agua t:1.5; espalha gota em:eu antes:18 p:agua n:14; anel chao em:eu t:1.5; selo leme em:eu p:ouro alto:1.1 t:0.85 dura:22; orbita ancora n:3 em:eu p:sangue_frio dura:30; espalha sombrinha em:eu n:12; setas sobe
gc052o005 | escuridao sombrinha | palco dura:76; suga gota eu antes:52 p:agua n:14; suga gota eu antes:42 p:agua n:14; anel chao em:eu antes:34 p:agua t:1.3; gira em:eu antes:33 dura:26 p:agua t:1.15; coluna em:eu antes:30 p:agua t:1.2; orbita bolha em:eu antes:32 n:6 dura:26 p:agua; corre onda leva:8 n:6 t:1.4 p:agua; cai ancora p:sangue_frio t:1.3; estouro fumo:escuridao t:1.2; coluna p:agua t:1.4; racha pedra t:1.4 p:cinza; anel chao t:2; ondula p:agua t:1.5; espalha gota p:agua n:18; espalha sombrinha n:14; prende jato dura:22 p:agua; gira depois:5 dura:18 t:1.1
gc051o005 | magma brasa | palco; carga bico uma:1; orbe bico clarao uma:1 t:1.3; anel chao em:eu antes:33 t:1.1; racha em:eu antes:33 t:0.9 pedra:cinza; suga brasa para:bico antes:28 n:14; suga areia para:bico antes:18 n:12 p:areia; varredura cedo:3 dura:27 espera:8; estouro vez:1 t:0.9; estouro vez:2; estouro vez:3 t:1.3 fumo:cinza; coluna vez:3 t:1.35; racha vez:3 t:1.5 pedra:cinza; gruda brasa vez:3 dura:26; espalha brasa n:12
"""

SINAIS = """
queimadura | fogo brasa | gruda labareda dura:18; espalha brasa n:8
envenenamento | veneno polen | gruda polen dura:22; nuvem t:0.7
afogamento | agua bolha | gruda bolha dura:22; ondula; espalha gota n:8
tontura | ouro estrelinha | orbita estrelinha n:5 dura:28 t:1.1; orbita nota n:2 p:som
paralisia | eletrico faisca | arcos dura:18; espalha faisca n:9
congelamento | gelo floco | selo pico t:1.3 dura:26; nuvem t:0.7; espalha floco n:12
gelo_quebrou | gelo cristal | estrela t:0.9; espalha cristal n:18; espalha floco n:8
derreteu | agua gota | gruda gota dura:20; nuvem p:neutro t:0.7
cura | planta coracao | cura
buff | ouro estrelinha | setas sobe; anel chao
debuff | escuridao sombrinha | setas desce; nuvem t:0.6
protecao | sangue_frio estrelinha | escudo placa n:6 dura:22
energia | ouro polen | banho; espalha polen n:8
armadilha | neutro caquinho | estrela; espalha caquinho n:10; anel chao
falha | cinza sombrinha | nuvem t:0.7; setas desce
tranco | neutro estrelinha | estrela t:0.7; espalha estrelinha n:5
quebrou | sangue_frio caquinho | estrela; selo placa dura:10; espalha caquinho n:18
ilusao | escuridao sombrinha | estouro; espalha sombrinha n:16; selo espelho dura:12 p:sangue_frio
embalo | ouro confete | coluna t:0.8; espalha confete n:22; espalha estrelinha n:10; anel chao t:1.5; setas sobe
treino | cristal estrelinha | banho; orbita estrelinha n:6
furia | areia areia | gira vento p:areia t:0.8 dura:14; espalha areia n:12; setas sobe
cinzas | cinza brasa | gruda brasa p:fogo dura:18; nuvem depois:20 t:1.1; espalha caquinho depois:20 n:10; anel chao depois:20 t:0.8; nuvem depois:27 t:0.8
selo | escuridao sombrinha | selo porta p:madeira t:0.8 dura:14; gruda sombrinha dura:16
dreno | planta folha | prende cipo n:1 dura:14; gruda folha dura:14
eco | som nota | ondula; anel frente t:0.9; espalha nota n:6
campo_ensolarado | ouro brasa | ceu sol; arena brasa sobe; anel chao t:1.4
campo_chuva | agua gota | ceu fumaca p:sangue_frio; arena gota cai n:9; ondula
campo_ventania | ar risco | arena risco vento n:7; gira t:1.3
campo_tempestade_areia | areia areia | arena areia vento n:8; gira t:1.2
campo_santuario_raizes | planta folha | picos raiz n:6; arena folha sobe
campo_santuario_raios | eletrico faisca | raio n:3; arena faisca sobe
campo_nevasca | gelo floco | ceu fumaca p:gelo; arena floco cai n:9; anel chao t:1.3
campo_santuario_sombras | escuridao sombrinha | ceu lua p:ouro; arena sombrinha sobe
pancada_fogo | fogo brasa | estrela; anel frente t:0.9; estouro labareda t:0.55; espalha brasa n:12
pancada_agua | agua gota | estrela; ondula; espalha gota n:14; espalha bolha n:5
pancada_planta | planta folha | estrela p:ouro; anel frente t:0.9; espalha folha n:12; espalha petala n:5 p:rosa
pancada_terra | terra caquinho | estrela p:ouro; anel chao; racha t:0.55; espalha pedra n:9
pancada_ar | ar risco | estrela; gira vento t:0.6 dura:10; anel frente; espalha pena n:6
pancada_eletrico | eletrico faisca | estrela; anel frente t:0.8; espalha faisca n:16; espalha estrelinha n:5
pancada_gelo | gelo floco | estrela; anel frente t:0.9; espalha cristal n:9; espalha floco n:9
pancada_escuridao | escuridao sombrinha | estrela p:rosa; estouro t:0.5; espalha sombrinha n:12
pancada_neutro | ouro estrelinha | estrela; anel frente t:0.9; espalha estrelinha n:10; espalha pena n:5
peca_batida | madeira caquinho | espalha caquinho n:5 t:0.7 v:0.45; espalha areia n:4 t:0.7 v:0.35; espalha estrelinha n:2 p:ouro t:0.8 v:0.5
obra_prima | ouro estrelinha | estrela t:1.2; anel chao t:1.4; coluna t:0.8; espalha confete n:22; espalha estrelinha n:12
item_broa_de_fuba | areia caquinho | cura p:areia; espalha caquinho n:10
item_caldo_de_cana | planta gota | banho m:gota; espalha gota n:8
item_cha_de_boldo | planta folha | nuvem p:neutro t:0.6; orbita folha n:4 dura:18
item_angu_reforcado | ouro caquinho | setas sobe; espalha caquinho n:9
item_pimenta_malagueta | fogo labareda | acende dura:16; espalha brasa n:12; setas sobe
item_rapadura | madeira caquinho | banho p:ouro m:caquinho; espalha caquinho n:10
item_guizo | ouro nota | ondula p:som; espalha nota n:5; espalha estrelinha n:5
item_chapeu_de_palha | areia folha | escudo pluma p:areia n:4 dura:14; espalha folha n:6
item_lenco_no_pescoco | fogo petala | anel frente t:0.7; espalha petala n:9
item_botina | terra caquinho | anel chao t:0.9; espalha pedra n:8
item_matraca | madeira confete | ondula p:madeira; espalha confete n:16; anel frente p:ouro t:0.8
item_laco_do_ninho | rosa coracao | orbita coracao n:4 dura:22; setas sobe p:rosa
item_caneleira | cobre estrelinha | anel chao p:cobre t:0.7; orbita estrelinha n:3 dura:18
item_cofrinho | ouro estrelinha | espalha estrelinha n:16; orbita estrelinha n:4 dura:18
item_cantil | areia gota | banho p:agua m:gota; espalha gota n:12 p:agua; ondula p:agua
item_taiko | som nota | anel chao p:fogo t:1.5; ondula p:fogo; espalha nota n:8; setas sobe p:fogo
item_espelho_de_obsidiana | escuridao caco | selo espelho dura:16 p:cristal; espalha caquinho n:12 p:cristal; anel frente p:escuridao
item_chifre_de_banquete | ouro confete | banho p:ouro; cura p:ouro; espalha confete n:14
item_antolhos | cobre risco | anel frente p:cobre t:1.1; arena risco vento n:5 dura:12
item_poncho | rosa confete | escudo pluma p:rosa n:6 dura:22; espalha confete n:12
item_ampulheta | areia areia | gira vento p:areia t:0.8 dura:18; orbita polen n:7 p:ouro dura:22; anel chao p:ouro t:1.3
item_sombrinha | fogo petala | escudo sol p:fogo n:3 dura:18; espalha petala n:10; espalha gota n:8 p:agua
item_luneta | cobre estrelinha | selo olho dura:16 p:ouro; anel frente p:ouro t:0.6
item_oculos_de_aviador | sangue_frio risco | anel frente t:0.9; orbita estrelinha n:4 p:sangue_frio dura:18; setas sobe p:sangue_frio
item_domino | porcelana caquinho | estrela p:porcelana; espalha caquinho n:18; racha t:0.6 p:porcelana
item_bumerangue | cobre risco | corte ang:20 p:cobre; estrela t:0.8 p:ouro; espalha risco n:9
item_mascara_de_baile | cristal confete | anel frente p:cristal t:0.9; orbita pluma n:5 p:rosa dura:20; espalha confete n:12
item_caixinha_de_musica | rosa nota | orbita nota n:7 p:rosa dura:26; banho p:ouro; espalha nota n:7 p:cristal
item_bombinhas | fogo confete | estouro t:0.8; estrela p:ouro t:1.1; espalha faisca n:22 p:eletrico; espalha confete n:16
item_gongo | ouro nota | ondula p:ouro; anel chao p:ouro t:1.9; anel frente p:ouro t:1.4; espalha nota n:4
item_catavento | ar pena | gira vento t:0.9 dura:16; espalha pena n:8; orbita confete n:6 p:rosa dura:16
item_ancora | sangue_frio gota | racha t:0.7 pedra:sangue_frio; anel chao p:agua t:1.2; espalha gota n:12 p:agua
item_cuia | planta folha | nuvem p:planta t:0.5; cura p:planta m:folha
item_trevo | planta estrelinha | orbita folha n:4 dura:24; espalha estrelinha n:12 p:ouro; espalha folha n:6
item_pedra_de_amolar | cinza faisca | espalha faisca n:20 p:fogo; anel frente p:cinza t:0.7; setas sobe p:cinza
item_moeda_de_duas_caras | ouro estrelinha | anel chao p:ouro t:0.8; abre clarao t:0.6; espalha estrelinha n:9
item_pipa | ar petala | gira vento t:0.7 dura:14; orbita petala n:6 p:fogo dura:20; setas sobe p:ar
item_sais_de_cheiro | cristal coracao | nuvem p:cristal t:0.7; cura p:rosa; coluna p:cristal t:0.7
item_sopa_de_pedra | cobre folha | nuvem p:neutro t:0.6; cura p:fogo m:folha; espalha folha n:7 p:planta
item_disco_riscado | som nota | selo aro dura:20 p:som; ondula; orbita nota n:5 dura:24; arcos p:eletrico dura:8
item_limao_em_conserva | eletrico gota | espalha gota n:18 p:eletrico; setas desce p:planta; setas sobe p:rosa; anel frente p:planta
item_quebra_queixo | cobre barro | gruda barro p:cobre dura:26; prende fio n:2 p:cobre dura:20; espalha caquinho n:8
item_tinta_de_lula | escuridao barro | estouro fumo:escuridao; nuvem p:escuridao t:0.9; gruda barro p:escuridao dura:24
item_gengibre | ouro folha | banho p:ouro m:folha; anel frente p:areia t:0.6; espalha faisca n:8 p:ouro
encantado | som nota | ondula p:som; orbita nota n:6 p:ouro dura:24; nuvem p:rosa t:0.6; espalha nota n:6 p:agua
passiva_casca_grossa | terra pedra | escudo placa dura:22; espalha pedra n:8; anel chao t:0.7
passiva_espinhos | planta espinho | picos espinho n:9 t:1.4; estrela; espalha espinho n:16
passiva_sangue_quente | fogo brasa | acende labareda dura:20; estouro t:0.55; setas sobe; anel chao t:1.1; espalha brasa n:16
passiva_pequeno_valente | ouro estrelinha | setas sobe; orbita estrelinha n:5 dura:22; abre clarao t:0.7; anel chao p:sangue_frio t:1.2
passiva_oportunista | escuridao risco | selo olho p:fogo dura:22 alto:1.5 t:0.6; anel frente p:fogo t:1.1; corte ang:30 p:fogo t:0.8; espalha risco n:9 p:fogo
passiva_bicada_dupla | ar pena | anel frente t:0.7; estrela t:0.8 p:ouro; orbita pena n:4 dura:16; espalha pena n:8
passiva_cura_ligeira | rosa bolha | cura p:rosa; gira p:agua t:0.9 dura:14; orbita coracao n:3 p:rosa dura:24; espalha bolha n:8 p:agua
passiva_osso_duro | porcelana caquinho | escudo placa p:porcelana dura:24; abre clarao t:0.75; anel chao t:1.1; espalha caquinho n:14; espalha coracao n:5 p:rosa
passiva_pirococo | fogo brasa | palco dura:50; escudo placa p:magma dura:21; anel chao depois:4 t:0.7; anel chao depois:10 t:0.85; anel chao depois:15 t:1; abre fenix depois:21 dura:26; coluna depois:21 t:1.25; anel chao depois:21 t:1.8; espalha caquinho depois:21 n:14 p:magma; espalha pena depois:21 n:18; espalha brasa depois:21 n:22; acende labareda depois:21 dura:22
passiva_cocorrego | agua gota | gira t:0.9 dura:12; coluna t:0.8; ondula t:1.2; orbita gota n:5 dura:20; espalha gota n:14
passiva_esporoco | veneno polen | suga polen eu n:12; ondula t:0.6
passiva_cocorak | areia areia | racha t:0.8 pedra:terra; anel chao t:1.4; gira vento p:areia t:0.85 dura:16; orbita pedra n:5 t:0.5 dura:22; setas sobe p:fogo; espalha pedra n:14
passiva_cocorion | ar pena | gira t:1.1 dura:14; orbita pluma n:5 gira:sim dura:22; espalha pena n:9; anel chao t:1.1
passiva_cocorvolt | eletrico faisca | nuvem p:cinza t:0.9; raio n:2 t:0.9; arcos dura:20; anel chao; espalha faisca n:12
passiva_renacoco | fogo coracao | cura p:fogo; orbita labareda n:3 dura:22; anel chao t:0.8
passiva_frankoco | eletrico rebite | raio; cura p:eletrico; arcos dura:24; escudo placa p:cobre dura:26; espalha rebite n:10 p:cobre
passiva_cabacoco | escuridao sombrinha | selo porta p:madeira t:0.9 dura:18; prende corrente n:2 dura:18; suga sombrinha eu n:8; nuvem t:0.6
passiva_sirenoco | agua nota | anel chao p:som t:1.3; coluna t:0.8; orbita nota n:6 p:ouro dura:24; ondula
passiva_quetzalcoco | ar pluma | gira t:1.5 dura:22; orbita pluma n:6 p:planta dura:26; anel chao t:1.8; espalha pena n:14
passiva_wukoco | ouro estrelinha | orbita bastao n:2 gira:sim dura:20; setas sobe; racha t:0.7 pedra:terra; anel chao t:1.2
passiva_karakanto | veneno gota | prende barro p:rosa t:0.9 dura:16; nuvem t:0.7; gruda gota dura:18; espalha gota n:12
passiva_alvorante | ouro estrelinha | palco p:escuridao dura:24; ceu lua p:escuridao eclipse:sim; coluna t:1.1; anel chao t:1.8; abre clarao t:0.8; espalha sombrinha p:escuridao n:12
passiva_kintsugema | porcelana caquinho | abre clarao p:ouro t:0.75; orbita caco p:ouro n:5 dura:22; arcos p:ouro dura:12; espalha caquinho n:8
passiva_cisnevao | gelo floco | picos pico n:6 t:0.65; nuvem t:0.7; prende floco n:1 dura:18; espalha floco n:10
passiva_corveu | escuridao pena | anel chao t:1.2; estouro t:0.55; espalha pena n:22; orbita corvo n:3 dura:22; setas sobe
passiva_alectarion | ouro estrelinha | palco p:cristal dura:22; escudo cristal p:cristal dura:24; banho; orbita cristal n:5 p:cristal dura:22; abre clarao t:0.7
passiva_vesperon | escuridao sombrinha | orbita sombrinha n:7 dura:24; nuvem t:0.8; escudo pico p:gelo dura:20; anel chao p:gelo t:1.1
passiva_abissario | agua gota | palco p:escuridao dura:26; selo leme p:ouro t:0.85 dura:24; gira t:1.1 dura:16; ondula t:1.3; anel chao p:escuridao t:1.2; orbita bolha n:5 dura:22; espalha gota n:16
asa_caida | escuridao sombrinha | lamina asa_e t:1.5 dura:10; garra ang:-80; estouro t:0.8 fumo:escuridao; racha pedra t:0.8 p:gelo; nuvem t:0.9; espalha sombrinha n:12; espalha floco n:6 p:gelo
arte_vesperon_bote_no_breu | escuridao sombrinha | lamina p:gelo dura:6; lamina asa_e t:1.5 dura:10; ondula em:eu antes:24 p:gelo; espalha floco em:eu antes:22 p:gelo n:12; nuvem em:eu antes:14 t:0.9; racha pedra t:1.1; estouro; garra ang:-80; nuvem t:1.2; prende sombrinha n:3 dura:18; espalha sombrinha n:14
arte_pirococo_G009 | magma brasa | palco; lamina asa_d p:fogo t:1.8 dura:2; lamina asa_e p:fogo t:1.8 dura:2; circulo p:fogo; carga peito; orbe peito coracao; acende labareda em:eu antes:14 dura:10; anel chao em:eu antes:14 t:1.1; anel chao em:eu antes:4 t:1.5; atira bola de:asas voo:4 arco:0 t:1.5; estouro t:1.3; coluna t:1.15; racha t:1.1; gruda labareda dura:26; espalha brasa n:26; anel chao t:1.5; ondula p:fogo
arte_pirococo_G010 | magma barro | palco; lamina asa_d p:fogo t:1.9 dura:10; mira sombra:magma; racha barro em:eu antes:21 t:1.35; anel chao em:eu antes:21 t:1.5; espalha brasa em:eu antes:21 n:16; nuvem em:eu antes:21 p:cinza; brota racha leva:14; coluna em:eu t:0.95 p:fogo; coluna t:1.5; estouro fumo:cinza t:1.25; racha barro t:1.4; chove pedra dura:18 p:cinza; espalha barro n:20; corte ang:90 t:1.1 p:fogo; anel chao t:1.7
arte_pirococo_G011 | ouro brasa | palco p:fogo; lamina asa_d p:fogo t:1.7 dura:2; lamina asa_e p:fogo t:1.7 dura:2; circulo t:1.5; orbe alto sol t:1.6; anel chao em:eu antes:26 t:0.9; anel chao em:eu antes:8 t:1.1; abre clarao em:eu t:1.3; coluna em:eu t:1.3; anel chao em:eu t:2.3; arena brasa sobe; espalha estrelinha em:eu n:18; banho; setas sobe
arte_pirococo_cococombustao | fogo brasa | palco; orbe asa_d clarao t:0.45; atira faisca de:asa_d voo:3 arco:0.05 t:0.6; estouro t:1.45; coluna t:1.2; racha p:magma t:1.1; anel chao t:1.7; gruda labareda dura:30; espalha brasa n:28; estouro depois:5; coluna depois:9 t:0.9; nuvem depois:9 p:cinza t:1.2
arte_pirococo_penas_de_brasa | fogo pena | lamina asa_d t:1.5 dura:3; lamina asa_e t:1.5 dura:3; rajada pluma n:5 de:asas; corte ang:70 vez:1; corte ang:-15 vez:2; estouro vez:3 t:1.1; coluna vez:3; anel chao vez:3 t:1.4; gruda brasa dura:12; espalha pena n:10
arte_nidharok_luz_apagada | escuridao sombrinha | palco dura:46; lamina asa_e p:magma t:2.4 dura:12; circulo em:ele p:magma; corte ang:-88 t:1.7 p:magma; racha pedra t:1.6 p:magma; estrela p:fogo t:1.25; anel chao t:1.8; estouro fumo:escuridao t:1.1; espalha sombrinha n:18; nuvem t:1.3; corte ang:8 depois:20 t:1.2 p:magma; nuvem depois:20 p:areia
arte_nidharok_bote_no_breu | escuridao sombrinha | palco; lamina cauda p:magma t:2.2 dura:8; corte ang:0 antes:34 t:1.7 p:magma; nuvem antes:34 p:areia t:1.1; espalha pedra antes:34 p:cinza n:12; nuvem em:eu antes:18 t:0.9; estrela p:fogo t:1.35; garra ang:-88 t:1.2 p:magma; racha pedra t:1.5 p:magma; coluna t:1.1; estouro fumo:escuridao; prende sombrinha n:3 dura:18; espalha sombrinha n:16; nuvem t:1.2
evolui_fogo | fogo brasa | circulo; aura labareda; orbe alto labareda t:0.7
evolui_agua | agua gota | circulo; aura bolha; orbe alto bolha t:0.7
evolui_planta | planta folha | circulo; aura folha; orbe alto flor t:0.7
evolui_terra | terra pedra | circulo; aura pedra; orbe alto pedra_grande t:0.6
evolui_ar | ar pena | circulo; aura pluma; orbe alto redemoinho t:0.7
evolui_eletrico | eletrico faisca | circulo; aura faisca; orbe alto raio t:0.6
evolui_gelo | gelo floco | circulo; aura floco; orbe alto pico t:0.6
evolui_escuridao | escuridao sombrinha | circulo; aura sombrinha; orbe alto lua t:0.6
evoluiu_fogo | fogo brasa | coluna t:1.2; abre fenix t:1.1 dura:24; anel chao t:1.6; espalha brasa n:26; espalha estrelinha p:ouro n:12
evoluiu_agua | agua gota | coluna t:1.2; ondula t:1.3; anel chao t:1.6; espalha gota n:24; orbita bolha n:6 dura:30; espalha estrelinha p:ouro n:10
evoluiu_planta | planta folha | picos raiz n:7; abre flor t:1.1 dura:24; anel chao t:1.6; espalha petala p:rosa n:22; espalha folha n:14
evoluiu_terra | terra pedra | racha t:1.2 pedra:terra; picos pedra_grande n:7 t:0.8; anel chao t:1.7; espalha pedra n:18; espalha estrelinha p:ouro n:12
evoluiu_ar | ar pena | gira t:1.3 dura:24; orbita pluma n:6 gira:sim dura:30; anel chao t:1.8; espalha pena n:24; espalha estrelinha p:ouro n:8
evoluiu_eletrico | eletrico faisca | raio n:4 t:1.1; arcos dura:30; abre clarao t:0.9; anel chao t:1.6; espalha faisca n:24
evoluiu_gelo | gelo floco | picos pico n:9 t:0.9; nuvem t:1.1; anel chao t:1.6; espalha floco n:26; orbita cristal n:5 dura:30
evoluiu_escuridao | escuridao sombrinha | estouro; orbita corvo n:4 dura:30; anel chao t:1.7; espalha pena n:22; espalha estrelinha p:ouro n:12
ambiente_ensolarado | ouro brasa | arena brasa sobe n:0.4 dura:18 leve:1
ambiente_chuva | agua gota | arena gota cai n:2 dura:18 leve:1
ambiente_ventania | ar risco | arena risco vento n:1 dura:18 leve:1
ambiente_tempestade_areia | areia areia | arena areia vento n:1.4 dura:18 leve:1
ambiente_santuario_raizes | planta folha | arena folha sobe n:0.5 dura:18 leve:1
ambiente_santuario_raios | eletrico faisca | arena faisca sobe n:0.6 dura:18 leve:1
ambiente_nevasca | gelo floco | arena floco cai n:2 dura:18 leve:1
ambiente_santuario_sombras | escuridao sombrinha | arena sombrinha sobe n:0.5 dura:18 leve:1
"""

# ------------------------------------------------------------------ os sons, todos do próprio Minecraft: (qual, volume, tom)
CARGA = {"fogo": ("item.firecharge.use", .45, 1.3), "magma": ("block.lava.ambient", .8, .8), "agua": ("entity.dolphin.swim", .7, 1), "planta": ("block.azalea_leaves.place", .8, .9),
         "terra": ("block.gravel.place", .8, .7), "ar": ("entity.breeze.inhale", .5, 1.2), "eletrico": ("block.beacon.power_select", .35, 1.8), "gelo": ("block.powder_snow.place", .9, .8),
         "escuridao": ("entity.phantom.ambient", .4, .7), "neutro": ("entity.player.attack.nodamage", .5, .8), "ouro": ("block.amethyst_block.chime", .9, 1.2), "areia": ("block.sand.place", .9, .7),
         "veneno": ("block.brewing_stand.brew", .7, 1.2), "lodo": ("block.mud.place", .9, .8), "rosa": ("block.cherry_leaves.place", .9, 1.1), "sangue_frio": ("item.trident.return", .5, .8),
         "cobre": ("block.copper.place", .8, .9), "cinza": ("block.fire.extinguish", .25, .8), "cristal": ("block.amethyst_cluster.place", .9, .9), "porcelana": ("block.decorated_pot.place", .8, 1.2),
         "som": ("block.note_block.bell", .5, 1.3), "madeira": ("block.wood.place", .9, .8)}
BATE = {"fogo": ("item.firecharge.use", .7, .8), "magma": ("block.lava.extinguish", .5, .8), "agua": ("entity.player.splash.high_speed", .5, 1.2), "planta": ("block.azalea_leaves.break", 1, .8),
        "terra": ("block.stone.break", 1, .7), "ar": ("entity.wind_charge.wind_burst", .6, 1.1), "eletrico": ("entity.firework_rocket.twinkle", .8, 1.5), "gelo": ("block.glass.break", .7, 1.3),
        "escuridao": ("entity.phantom.bite", .7, .7), "neutro": ("entity.player.attack.strong", .9, 1.1), "ouro": ("block.amethyst_block.resonate", .9, 1), "areia": ("block.sand.break", 1, .7),
        "veneno": ("block.slime_block.break", .8, .9), "lodo": ("block.mud.break", 1, .8), "rosa": ("block.cherry_leaves.break", 1, 1), "sangue_frio": ("item.trident.hit", .7, 1.1),
        "cobre": ("block.copper.break", 1, .9), "cinza": ("block.basalt.break", 1, .8), "cristal": ("block.amethyst_cluster.break", 1, .9), "porcelana": ("block.decorated_pot.shatter", .7, 1.2),
        "som": ("block.note_block.pling", .8, 1), "madeira": ("block.wood.break", 1, .8)}
# o que o gesto ou a coisa dele soma: quando, qual, volume, tom
SOM_DO_GESTO = {
    "rastro": ("voa", "entity.breeze.jump", .35, 1.1), "sopro": ("voa", "entity.breeze.shoot", .4, .9), "chicote": ("bate", "entity.fishing_bobber.throw", .8, .6), "corre": ("voa", "entity.breeze.slide", .4, .7),
    "brota": ("voa", "block.rooted_dirt.break", .9, .7), "cai": ("voa", "entity.breeze.shoot", .35, .6), "aneis": ("voa", "block.note_block.chime", .5, .8), "rajada": ("voa", "entity.arrow.shoot", .4, 1.3),
    "atira": ("voa", "entity.snowball.throw", .6, .8), "tornado": ("voa", "entity.breeze.whirl", .5, .8), "bando": ("voa", "entity.phantom.flap", .8, 1.1), "feixe": ("voa", "entity.guardian.attack", .25, 1.7),
    "corte": ("bate", "entity.player.attack.sweep", .7, 1.1), "garra": ("bate", "entity.player.attack.sweep", .8, .8), "estrela": ("bate", "entity.player.attack.strong", .7, 1), "estouro": ("bate", "entity.generic.explode", .28, 1.4),
    "racha": ("bate", "block.deepslate.break", 1, .6), "coluna": ("bate", "entity.breeze.wind_burst", .5, .8), "raio": ("bate", "item.trident.thunder", .35, 1.4), "arcos": ("bate", "block.beacon.deactivate", .3, 2),
    "prende": ("bate", "block.chain.place", .8, .8), "gira": ("bate", "entity.breeze.whirl", .4, 1.1), "suga": ("depois", "entity.experience_orb.pickup", .3, .8), "escudo": ("bate", "item.shield.block", .5, 1.2),
    "cura": ("bate", "block.amethyst_block.chime", 1, 1.3), "banho": ("bate", "block.amethyst_block.chime", .8, 1.6), "armadilha": ("bate", "block.tripwire.click_on", .7, .8), "arena": ("bate", "block.conduit.activate", .5, 1.1),
    "acende": ("bate", "block.fire.ambient", .8, 1.1), "nuvem": ("bate", "block.fire.extinguish", .18, .9), "picos": ("bate", "block.pointed_dripstone.land", .8, .8), "abre": ("bate", "block.big_dripleaf.tilt_down", .8, 1.1),
}
SOM_DA_COISA = {
    "martelo": ("bate", "block.anvil.land", .3, 1.1), "bigorna": ("bate", "block.anvil.land", .4, .8), "engrenagem": ("bate", "block.iron_trapdoor.close", .5, 1.3), "tranca": ("bate", "block.iron_door.close", .5, 1.2),
    "porta": ("bate", "block.wooden_door.close", .9, .7), "vela": ("bate", "block.candle.extinguish", .9, .9), "carta": ("voa", "item.book.page_turn", .9, 1.3), "espelho": ("bate", "block.glass.place", .8, 1.4),
    "sino": ("bate", "block.bell.use", .6, 1.2), "tambor": ("inicio", "block.note_block.basedrum", .9, .7), "concha": ("bate", "block.coral_block.place", .9, .9), "bolha": ("bate", "block.bubble_column.upwards_ambient", .6, 1.2),
    "bico": ("bate", "entity.phantom.bite", .5, 1.4), "mandibula": ("bate", "entity.evoker_fangs.attack", .5, 1.1), "pinca": ("bate", "entity.sheep.shear", .6, .7), "tesoura": ("bate", "entity.sheep.shear", .9, 1),
    "corvo": ("inicio", "entity.phantom.flap", .8, .8), "fenix": ("inicio", "entity.blaze.shoot", .4, .8), "cisne": ("inicio", "entity.phantom.flap", .7, 1.5), "caco": ("bate", "block.decorated_pot.shatter", .5, 1.3),
    "navio": ("voa", "block.bell.use", .8, .5), "ancora": ("bate", "block.anvil.land", .5, .6), "bastao": ("bate", "block.bamboo.break", .9, .6), "lanca": ("bate", "item.trident.hit", .6, 1), "flor": ("bate", "block.spore_blossom.place", .9, 1.1), "nota": ("voa", "block.note_block.harp", .7, 1.2),
}


def linhas(texto):
    for l in texto.strip().splitlines():
        if l.strip() and not l.startswith("#"):
            id_, tinta, gestos = [p.strip() for p in l.split("|")]; pal, miudo = tinta.split(); yield id_, pal, miudo, [g.strip() for g in gestos.split(";")]


def partes(g):
    p = g.split(); return p[0], [x for x in p[1:] if ":" not in x], dict(x.split(":", 1) for x in p[1:] if ":" in x)


def sons(pal, gestos, vira):
    """O começo na voz do elemento, o caminho, a batida do elemento e a do jeito dele; até cinco, e o tom muda de golpe para golpe."""
    s, visto = [], set()
    def por(quando, qual, volume, tom):
        if (quando, qual) not in visto and sum(1 for x in s if x[0] == quando) < {"inicio": 1, "voa": 1, "bate": 3, "depois": 1}[quando]:
            visto.add((quando, qual)); s.append([quando, qual, round(volume, 2), round(max(0.5, min(2, tom * vira)), 2)])
    nomes = [partes(g) for g in gestos]
    if any(n in ANTES for n, _, _ in nomes): por("inicio", *CARGA[pal])
    por("bate", *BATE[pal])
    for n, coisas, _ in nomes:
        for c in coisas:
            if c in SOM_DA_COISA: por(*SOM_DA_COISA[c])
    for n, _, _ in nomes:
        if n in SOM_DO_GESTO: por(*SOM_DO_GESTO[n])
    return s


ANTES = {"carga", "orbe", "circulo", "aura", "rastro", "arma", "mira", "ceu", "notas", "atira", "sopro", "feixe", "chicote", "corre", "brota", "cai", "aneis", "rajada", "golpe", "tornado", "bando", "palco", "lamina", "varredura", "aporta"}
LUGARES = {"ceu", "bico", "peito", "pes", "cauda", "alto", "corpo", "asas", "asa_d", "asa_e", "arma", "isca"}
JEITOS = {"estoca", "desce", "varre", "sobe", "pisa", "aperta", "chao", "frente", "eu", "ele", "vento", "cai"}
NOMES = ANTES | {"estrela", "corte", "garra", "espalha", "anel", "estouro", "racha", "picos", "coluna", "gira", "prende", "raio", "arcos", "gruda", "nuvem", "chove", "selo", "ondula", "suga", "escudo", "setas", "cura",
                 "orbita", "armadilha", "arena", "banho", "acende", "abre"}


def bicos():
    """Onde fica a ponta do bico de cada espécie na pose de briga, em frações da altura: [para cima, para a frente]."""
    import integrar_aprovados as ia
    import numpy as np
    saida = {}
    for m in ia.modelos():
        rig = ia.Rig(ia.ASSETS / f"geckolib/models/entity/{m['id']}.geo.json")
        anims = ia.bedrock.carregar_animacoes(ia.ASSETS / f"geckolib/animations/entity/{m['id']}.animation.json"); am = anims.get("briga", anims["idle"]).amostrar(0)
        def mundo(osso):
            o = rig.ossos[osso]; r, p, s = am.get(osso, ((0, 0, 0), (0, 0, 0), (1, 1, 1))); k = ia._matriz(o["pivo"], [o["rot"][i] + r[i] for i in range(3)], p, s)
            return mundo(o["pai"]) @ k if o["pai"] else k
        n = rig.papel.get("bico_inf") or rig.papel["cabeca"]
        if not rig.ossos[n]["cubos"]: n = rig.papel["cabeca"]
        P = np.array([ia._matriz(c["pivo"], c["rot"]) @ np.array([x, y, z, 1]) for c in rig.ossos[n]["cubos"] for x in (c["de"][0], c["ate"][0]) for y in (c["de"][1], c["ate"][1]) for z in (c["de"][2], c["ate"][2])])
        q = (mundo(n) @ P.T)[:3].T / rig.altura; ponta = q[q[:, 2] < q[:, 2].min() + 0.02]
        saida[m["id"]] = [round(float(ponta[:, 1].mean()), 3), round(float(-q[:, 2].min()), 3)]
    return saida


def main():
    banco = {}
    for g in json.loads((DADOS / "golpes.json").read_text(encoding="utf-8"))["golpes"]: banco.setdefault(g["id"], g)
    receitas = {i: (p, m, g) for i, p, m, g in linhas(GOLPES)}; sinais = {i: (p, m, g) for i, p, m, g in linhas(SINAIS)}
    erros = [f"sem receita: {i} {g['nome']}" for i, g in banco.items() if i not in receitas] + [f"golpe que não existe: {i}" for i in receitas if i not in banco]
    if len(list(linhas(GOLPES))) != len(receitas): erros.append("há golpe repetido na tabela")
    iguais = {}
    for i, r in receitas.items(): iguais.setdefault(json.dumps(r), []).append(i)
    erros += [f"iguais: {v}" for v in iguais.values() if len(v) > 1]
    for i, (p, m, gs) in {**receitas, **sinais}.items():
        if p not in PALETAS or m not in MIUDOS and m not in GRANDES: erros.append(f"{i}: {p} {m}")
        for g in gs:
            n, coisas, o = partes(g)
            if n not in NOMES: erros.append(f"{i}: gesto {n}?")
            for c in coisas:
                if c not in GRANDES and c not in MIUDOS and c not in RODAS and c not in LUGARES and c not in JEITOS: erros.append(f"{i}: {c}?")
            if o.get("p", "fogo") not in PALETAS: erros.append(f"{i}: paleta {o['p']}?")
    erros += [f"calmo que não existe: {i}" for i in CALMOS if i not in receitas and i not in sinais]
    for e in erros: print("  ERRO", e)
    if erros: raise SystemExit(1)
    if "--conferir" in sys.argv: print(f"{len(receitas)} golpes, {len(sinais)} sinais: tudo certo"); return
    def monta(i, r, forca):
        p, m, g = r; g = ["palco", *g] if forca >= PALCO or i in COM_PALCO else g; vira = 0.92 + (sum(map(ord, i)) * 7 % 17) / 100
        return {"p": p, "m": m, "f": forca, "g": g, "s": [] if any("leve:" in x for x in g) else sons(p, g, vira), **({"calmo": True} if i in CALMOS else {})}
    def forca(g): return 1.0 if g["poder"] is None else round(min(1.32, 0.82 + g["poder"] * 0.0036), 2)
    def linha(o): return json.dumps(o, ensure_ascii=False, separators=(", ", ": "))
    def bloco(d): return "{\n" + ",\n".join(f'    "{k}": {linha(v)}' for k, v in d.items()) + "\n  }"
    texto = ('{\n  "_aviso": "Gerado por ferramentas/efeitos_golpes.py. Mude a tabela de lá e rode de novo.",\n  "bicos": ' + bloco(bicos()) + ',\n  "paletas": ' + bloco({p: cores + " " + PALETAS[SEGUNDA[p]] for p, cores in PALETAS.items()}) + ',\n  "familias": ' + bloco(FAMILIA)
             + ',\n  "golpes": ' + bloco({i: monta(i, receitas[i], forca(g)) for i, g in banco.items()}) + ',\n  "sinais": ' + bloco({i: monta(i, r, 1.0) for i, r in sinais.items()}) + "\n}\n")
    (DADOS / "efeitos.json").write_text(texto, encoding="utf-8")
    modelos = [*GRANDES, *MIUDOS]; peso = grava(DADOS / "efeitos_modelos.bin", modelos)
    print(f"{len(receitas)} golpes, {len(sinais)} sinais, {len(modelos)} modelos, {peso // 1024} KB")


if __name__ == "__main__": main()
