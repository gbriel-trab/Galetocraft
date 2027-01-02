"""Completa os dados de jogo das 24 espécies (galetocraft_dados/*.json).

O banco vigente exportado para o mod (rev. 3) não trazia os golpes do #023, a grafia nova "Quetzalcocó", nem nada do
#024; os golpes de quem ainda não estava no jogo não tinham efeito; e a grade de aprendizado parava no #012. Este script
escreve essas partes por cima dos JSON. Pode rodar de novo à vontade (o resultado é o mesmo) e deve rodar DEPOIS de
exportar_dados_jogo.py, exportar_aprendizado.py e exportar_suportes.py, que recriam os arquivos.

Origem de cada parte:
- passivas de #006 a #018: ficha oficial de cada espécie (banco vigente, passiva_json), com os números de lá.
- #019 a #022: textos oficiais dos golpes e das passivas (banco, gc161); os números que o balanceamento de 29/11/2026
  mudou ficam como estão.
- #023: ficha V2 de 16/11/2026 (golpes originais homologados e passiva Soberania dos Ventos Eternos).
- suportes e ataques compartilhados sem efeito no jogo: textos oficiais do banco, com os números de lá (sem balancear). O
  que o combate de 1 contra 1 não comporta foi adaptado e está marcado com "adaptado".
- grade de #013 a #018 e #023: proposta de aprendizado aprovada (ferramentas/grade_013_018_023.json).
- grade de #019 a #022: PROPOSTA PROVISÓRIA, no mesmo molde (GRADE_PROVISORIA).
- habitats de #019 a #023: tabela B2 e item H das decisões de 18/11/2026.
- #024 Wukocó, #026 Karakanto, #027 Alvorante, #030 Cisnevão e #031 Corvéu: fichas do dono (FICHA_*.md), fechadas em
  27/12/2026; #032 Alectarion, em 28/12/2026. Os números são dele: o que sair da faixa no simulador volta para ele decidir;
- #033 Cinerim a #040 Corvino, as primeiras formas dos oito iniciais: tiradas da forma adulta (PRIMEIRAS_FORMAS), com a raridade e os atributos
  de Raro que o dono pediu em 29/12/2026 (primeiras_formas.py).

Uso: python3 ferramentas/completar_dados.py
"""
import json
from pathlib import Path

import primeiras_formas

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados"


def ler(nome):
    return json.loads((DADOS / nome).read_text(encoding="utf-8"))


def gravar(nome, dados):
    """Mesmo formato dos arquivos exportados, para o git mostrar só o que mudou."""
    fim = "\n" if nome in ("habitats.json", "aprendizado.json") else ""
    (DADOS / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=1) + fim, encoding="utf-8")


# ---------------------------------------------------------------- passivas (texto curto, o que o jogo faz)
PASSIVAS = {
    2: "Reduz em 10% todo dano direto recebido (15% na Chuva). Ao sobreviver a um ataque, recupera 20 de fôlego (30 na Chuva). "
       "Na Chuva, recupera 5% do Vigor no fim de cada rodada em campo.",
    6: "Quando os dois golpes elétricos de uma ação acertam, o adversário fica em Choque. Causa +30% de dano a quem está em "
       "Choque.",
    7: "+10% de Defesa Física. Uma vez por rodada, tem 20% de chance de bloquear 30% do dano de um ataque físico (não soma com "
       "a Guarda do Tatu).",
    8: "Guarda 25% do dano que recebe (35% na Chuva) e se cura com ele no começo da próxima ação: até 8% do Vigor (10% na "
       "Chuva).",
    9: "Cada golpe usado guarda 1 pulso (até 2). Na troca voluntária, quem entra ganha +10% de Agilidade por pulso, por 2 "
       "ações. Com 2 pulsos, o primeiro golpe que ele receber causa 20% menos dano.",
    10: "Ao entrar em campo, marca o adversário como Presa Localizada por 3 rodadas: ele não esquiva e recebe +19% de dano, "
        "até dos estados. Vale para o bando inteiro.",
    11: "Cada golpe físico recebido fere quem bateu (5% do Vigor dele) e deixa espinhos no lado do adversário: quem entrar por "
        "troca perde 6% do Vigor por espinho. Os espinhos somam e ficam até serem limpos.",
    12: "Cada golpe recebido tem 20% de chance de deixar Chamusca em quem bateu.",
    13: "Golpes mágicos de Terra e de Elétrico causam +8% de dano.",
    14: "Depois de um golpe físico com dano, 40% de chance de reduzir a Defesa Física do adversário em 10% até ele sair de "
        "campo. No Cerco das Pinças, testa a cada acerto.",
    15: "Entra na Rinha com 1 Carga Termoelétrica: o próximo golpe mágico de Fogo ou Elétrico causa +30% e devolve 10 de fôlego. "
        "Recarrega ao levar um golpe, ou ao atacar com esses elementos sem carga.",
    16: "Depois de um golpe de suporte que custe 25 de fôlego ou mais, recupera 8.",
    17: "Ao sobreviver a um golpe mágico, ganha +17% de Defesa Mágica por 2 ações.",
    18: "Recupera 12 de fôlego ao causar dano com Fogo mágico em quem está Envenenado, ou com Planta mágica em quem está com "
        "Chamusca.",
    19: "Cura 20% mais em si e 30% mais nos aliados. No fim de cada rodada em campo, recupera 9% do Vigor.",
    20: "Quanto mais remendado, mais forte: +15% de Defesa Física até 75% do Vigor, +15% de Ataque Físico até 50% e "
        "+15% de Defesa Mágica até 25%. Uma vez por Rinha, ao cair para 25% ou menos, ganha um escudo de 14% do Vigor.",
    21: "O Sussurro do Assoalho deixa o Selo da Cabana por 2 rodadas: o adversário se cura 45% menos e perde 3,5% do "
        "Vigor por rodada.",
    22: "Cada golpe é uma nota (+5 de fôlego): Água mágica é Dó, Ar mágico é Ré, suporte é Mi. Três notas formam uma "
        "melodia: Dó-Ré-Mi (próximo golpe mágico +30%), Ré-Dó-Mi (tira 25 de fôlego do adversário) ou Mi-Dó-Ré (−30% de "
        "dano recebido por 2 ações). Duas melodias diferentes preparam o Grande Finale (+40%).",
    23: "Ao entrar em campo pela primeira vez, chama uma Ventania sem fim. Na Ventania, +50% de Ataque Mágico, e os "
        "golpes de Planta dele não enfraquecem.",
}

# ---------------------------------------------------------------- golpes de ataque e de suporte (regras do motor)
ATAQUES = {
    "gc019o004": {"nome": "Investida das Três Caudas",
                  "texto": "Marca o adversário com a Brasa Regeneradora: o próximo golpe físico diferente que acertar cura "
                           "10% do Vigor.",
                  "especial": True},
    "gc020o004": {"nome": "Curto Galvânico",
                  "texto": "Trava os circuitos: o próximo ataque do adversário gasta mais fôlego (+10 a +25, quanto mais "
                           "ferido o Frankocó).",
                  "especial": True},
    "gc020o005": {"nome": "Coração da Última Tempestade",
                  "texto": "Se levou um golpe desde a última ação: +20% de dano e um escudo de 10% do Vigor.",
                  "especial": True},
    "gc021o003": {"nome": "Sussurro do Assoalho",
                  "texto": "Maldição: aplica o Selo da Cabana. Se o adversário já estiver Envenenado, o veneno avança 2 "
                           "estágios; senão, 30% de Envenenamento.",
                  "apos_dano": [{"tipo": "veneno_avanca", "estagios": 2, "se": {"alvo_estado": "Envenenamento"}}],
                  "especial": True},
    "gc021o005": {"nome": "Veredito da Porta Fechada",
                  "texto": "Contra um adversário com o Selo da Cabana e cercado: +20% de dano, 25% de chance de Tontura, e o "
                           "Selo se desfaz.",
                  "especial": True},
    "ORIG_ARPEJO": {"nome": "Arpejo da Ressaca",
                    "texto": "Deixa o Eco Submerso no adversário por 2 rodadas: o próximo golpe mágico de Ar causa +12%.",
                    "especial": True},
    "ORIG_CONTRAPONTO": {"nome": "Contraponto dos Ventos",
                         "texto": "Reduz o Ataque Mágico do adversário em 12% por 2 ações (15% se usar o Eco Submerso).",
                         "especial": True},
    "gc023o003": {"nome": "Cataclismo Celeste",
                  "texto": "Rompe o céu: na Ventania, o primeiro acerto ignora 10% da Defesa Mágica.",
                  "ignora_defesa_se": {"se": {"clima": "ventania"}, "fracao": 0.1}},
    "gc023o004": {"nome": "Eclosão das Mil Coroas",
                  "texto": "Ao causar dano, invoca o Santuário das Raízes por 4 rodadas.",
                  "apos_dano": [{"tipo": "campo", "campo": "santuario_raizes", "rodadas": 4}]},
    "gc023o005": {"nome": "Ascensão",
                  "texto": "Sobe de plano: +50% de Ataque Mágico e de Agilidade a cada uso, até sair de campo.",
                  "apos_acao": [{"tipo": "ascensao"}]},
}
SUPORTES = {
    "gc019o003": {"nome": "Alvorada Purificadora",
                  "texto": "Alvorada que limpa o estado negativo do bando inteiro e cura 20% do Vigor do aliado mais ferido.",
                  "exige": {},
                  "efeitos": [{"tipo": "cura_estado_bando"}, {"tipo": "cura", "alvo": "aliado", "fracao": 0.2}]},
    "gc019o005": {"nome": "Juramento da Fênix",
                  "texto": "Uma vez por Rinha: traz de volta um aliado caído com 25% do Vigor, ao custo de metade do Vigor do "
                           "Renacocó.",
                  "exige": {},
                  "efeitos": [{"tipo": "ressuscita", "fracao": 0.25, "custo": 0.5}]},
    "ORIG_ARIA": {"nome": "Ária da Maré Eterna",
                  "texto": "Escudo Harmônico de 20% do Vigor por 2 rodadas (25% e +10 de fôlego se fechar uma melodia).",
                  "exige": {},
                  "efeitos": [{"tipo": "escudo", "fracao": 0.2, "rodadas": 2}]},
}

# ---------------------------------------------------------------- golpes compartilhados que não tinham efeito
def mod(alvo, acoes, **kw):
    e = {"tipo": "mod", "alvo": alvo, "acoes": acoes}
    atributos = {k: v for k, v in kw.items() if k.isupper()}
    if atributos:
        e["atributos"] = atributos
    e.update({k: v for k, v in kw.items() if not k.isupper()})
    return e


def sup(nome, texto, *efeitos, exige=None):
    return {"nome": nome, "texto": texto, "exige": exige or {}, "efeitos": list(efeitos)}


SUPORTES |= {
    "G081": sup("Cântico dos Condutores", "Invoca o Santuário dos Raios por 5 rodadas: Elétrico +15% e +10 de fôlego por rodada.",
                {"tipo": "campo", "campo": "santuario_raios", "rodadas": 5}),
    # adaptado: só há um aliado em campo, então a bateria carrega quem a usa
    "G082": sup("Bateria Compartilhada", "Descarrega a bateria no próprio corpo: recupera 60 de fôlego.",
                {"tipo": "energia", "alvo": "proprio", "quanto": 60}),
    "G083": sup("Campo de Centelhas", "Centelhas no chão: quem entrar no lado do adversário perde 12% de Defesa Mágica por 2 ações.",
                {"tipo": "armadilha", "todas_entradas": True, "mod": mod("alvo", 2, DEFESA_MAGICA=-12)}),
    "G084": sup("Escudo Galvânico", "O próximo golpe mágico recebido causa 25% menos dano.",
                {"tipo": "protecao", "gatilho": "magico", "fisico": 0, "magico": 25, "consumo": "acao", "expira_acoes": 3}),
    "G094": sup("Troca Ensaiada", "Troca por um aliado da reserva, que entra com +10% nas duas Defesas por 1 ação.",
                {"tipo": "troca", "mod_entrante": mod("proprio", 1, DEFESA_FISICA=10, DEFESA_MAGICA=10)}),
    "G098": sup("Cocoricó Desafiador", "Provoca o adversário: −8% de Ataque Físico e Mágico por 2 ações (−5% se ele estiver Tonto).",
                {**mod("alvo", 2, ATAQUE_FISICO=-8, ATAQUE_MAGICO=-8), "se_estado_alvo": "Tontura",
                 "entao": mod("alvo", 2, ATAQUE_FISICO=-5, ATAQUE_MAGICO=-5)}),
    "G106": sup("Forja das Esporas", "+20% de Ataque Físico e de Defesa Física por 2 ações (com Chamusca, só +25% de Defesa Física).",
                {**mod("proprio", 2, ATAQUE_FISICO=20, DEFESA_FISICA=20), "se_estado_proprio": "Queimadura",
                 "entao": mod("proprio", 2, DEFESA_FISICA=25)}),
    "G110": sup("Descarga Sináptica", "+18% de Ataque Mágico e +15% de Agilidade por 2 ações. No Santuário dos Raios, ignora a "
                "próxima redução.", mod("proprio", 2, ATAQUE_MAGICO=18, VELOCIDADE=15, ignora_reducao_sob="santuario_raios")),
    "G115": sup("Pico Voltaico", "Exige Santuário dos Raios: +25% de Ataque Mágico e +20% de Agilidade por 2 ações.",
                mod("proprio", 2, ATAQUE_MAGICO=25, VELOCIDADE=20), exige={"santuario": "santuario_raios"}),
    "G125": sup("Ferrugem de Espora", "Enferruja as defesas: −18% de Defesa Física do adversário por 2 ações.",
                mod("alvo", 2, DEFESA_FISICA=-18)),
    "G127": sup("Cipó Descascador", "Arranca um bônus de Defesa Física do adversário e reduz a Defesa Física dele em 8% por 1 ação.",
                {"tipo": "remove_bonus", "atributo": "DEFESA_FISICA"}, mod("alvo", 1, DEFESA_FISICA=-8)),
    "G132": sup("Apagão de Circuitos", "Exige adversário com estado negativo: tira um bônus de Ataque Mágico dele e reduz esse ataque em "
                "26% por 1 ação.", {"tipo": "remove_bonus", "atributo": "ATAQUE_MAGICO"}, mod("alvo", 1, ATAQUE_MAGICO=-26),
                exige={"estado_alvo": True}),
    "G135": sup("Vácuo de Eco", "Exige Ventania: −25% de Defesa Mágica do adversário por 1 ação.", mod("alvo", 1, DEFESA_MAGICA=-25),
                exige={"clima": "ventania"}),
    "G139": sup("Rede de Estática", "Exige Santuário dos Raios: −25% de Agilidade do adversário por 1 ação (−10% se ele estiver em Choque).",
                {**mod("alvo", 1, VELOCIDADE=-25), "se_estado_alvo": "Paralisia", "entao": mod("alvo", 1, VELOCIDADE=-10)},
                exige={"santuario": "santuario_raios"}),
    "G141": sup("Dissipação Absoluta", "Desfaz todos os bônus temporários do adversário.", {"tipo": "remove_bonus_todos"}),
    "N003": sup("Fornalha Resguardada", "Tira a própria Chamusca e ganha +20% de Defesa Mágica por 2 ações.",
                {"tipo": "limpa_estado", "estado": "Queimadura"}, mod("proprio", 2, DEFESA_MAGICA=20)),
    "N006": sup("Redemoinho Exaustivo", "Redemoinho no lado do adversário: quem entrar perde 15 de fôlego.",
                {"tipo": "armadilha", "todas_entradas": True, "energia": -15}),
    "N007": sup("Banho Sereno", "Cura 10% do Vigor e tira o estado negativo do usuário.",
                {"tipo": "cura", "alvo": "proprio", "fracao": 0.1, "remove_estado": True}),
    # adaptado: a "defesa especial" (20% de chance de −75%) não existe no jogo; vale a média dela, sem sorteio
    "N014": sup("Coluna de Guarda", "Firma o corpo como uma coluna: o próximo golpe recebido causa 15% menos dano.",
                {"tipo": "protecao", "gatilho": "qualquer", "fisico": 15, "magico": 15, "consumo": "acao", "expira_acoes": 3}),
    "N018": sup("Vórtice de Passagem", "Troca por um aliado da reserva, que entra sem disparar as armadilhas.",
                {"tipo": "troca", "sem_armadilhas": True}),
    "coro_das_dunas": sup("Coro das Dunas", "Invoca a Tempestade de Areia por 5 rodadas: Terra +25%, Ar −25%.",
                          {"tipo": "campo", "campo": "tempestade_areia", "rodadas": 5}),
    "cortina_cintilante": sup("Cortina Cintilante", "Troca por um aliado da reserva, que entra coberto: −35% de dano recebido por 1 ação.",
                              {"tipo": "troca", "mod_entrante": mod("proprio", 1, recebido=-35)}),
}

# ---------------------------------------------------------------- suportes próprios de #019 e #020, G107 e G136
# Textos oficiais do banco, com os números de lá. Adaptações, porque o jogo é diferente do papel:
# - "Renacocó/Frankocó ou um aliado da reserva": a tela não pergunta em quem; vai para quem mais precisa ("em");
# - quem entra em campo já entra com o fôlego cheio, então "+N de energia" para a reserva vira "o próximo ataque gasta N a
#   menos" (gc019a023, gc020a015, gc020a022);
# - não existe Sono no jogo: a Brisa Despertadora tira o Choque;
# - não existe "defesa especial" no jogo: o Silêncio do Selo fica só com a redução de Defesa Mágica.
def em(quem, *efeitos, **kw):
    return {"tipo": "em", "quem": quem, **kw, "efeitos": list(efeitos)}


def na_entrada(rodadas, **kw):
    # ajuda o próximo aliado que entrar, uma vez
    return {"tipo": "armadilha", "lado": "proprio", "todas_entradas": True, "cargas": 1, "rodadas": rodadas, **kw}


def protecao(gatilho, pct, acoes, **kw):
    return {"tipo": "protecao", "gatilho": gatilho, "fisico": 0 if gatilho == "magico" else pct, "magico": 0 if gatilho == "fisico" else pct,
            "consumo": "acao", "expira_acoes": acoes, **kw}


def cura(alvo, fracao):
    return {"tipo": "cura", "alvo": alvo, "fracao": fracao}


SUPORTES |= {
    "gc019a011": sup("Ninho das Cinzas", "Ninho por 3 rodadas: no fim de cada uma, quem estiver em campo do seu lado recupera 3% do Vigor. "
                     "Continua depois das trocas.",
                     {"tipo": "armadilha", "lado": "proprio", "todas_entradas": True, "rodadas": 3, "cura_rodada": 0.03}),
    "gc019a012": sup("Refúgio do Manto", "Envolve-se no manto: o próximo golpe recebido em até 2 ações causa 30% menos dano.",
                     protecao("qualquer", 30, 2)),
    "gc019a013": sup("Asas da Vigília", "+20% nas duas Defesas por 2 ações.", mod("proprio", 2, DEFESA_FISICA=20, DEFESA_MAGICA=20)),
    "gc019a014": sup("Fogo de Amparo", "Cura 18% do Vigor do mais ferido do bando e o próximo golpe que ele receber causa 20% menos dano.",
                     em("proprio_ou_reserva", cura("proprio", 0.18), protecao("qualquer", 20, 0))),
    "gc019a015": sup("Descanso na Brasa", "Recupera 16% do Vigor e ganha +15% de Defesa Mágica por 2 ações.",
                     cura("proprio", 0.16), mod("proprio", 2, DEFESA_MAGICA=15)),
    "gc019a016": sup("Ninho de Passagem", "O aliado mais ferido da reserva ganha um escudo de 20% do Vigor dele, que espera ele entrar.",
                     em("reserva", {"tipo": "escudo", "fracao": 0.2, "rodadas": 0})),
    "gc019a017": sup("Brisa Despertadora", "Tira o Choque do Renacocó ou de um aliado da reserva e dá a ele +25% de Agilidade por 2 ações.",
                     em("proprio_ou_reserva", {"tipo": "limpa_estado", "estado": "Paralisia"}, mod("proprio", 2, VELOCIDADE=25),
                        estado="Paralisia", senao="proprio")),
    "gc019a018": sup("Chama Reparadora", "Tira a Chamusca de quem estiver com ela no bando e cura 12% do Vigor dele (sem ninguém "
                     "chamuscado, cura o mais ferido).",
                     em("proprio_ou_reserva", {"tipo": "limpa_estado", "estado": "Queimadura"}, cura("proprio", 0.12), estado="Queimadura")),
    "gc019a019": sup("Brasa Compartilhada", "Dá 15% do próprio Vigor para curar 25% do Vigor do aliado mais ferido da reserva.",
                     {"tipo": "sacrificio", "fracao": 0.15}, em("reserva", cura("proprio", 0.25))),
    "gc019a020": sup("Coro das Três Chamas", "As três caudas brilham: cura 8% do Vigor do bando inteiro.",
                     cura("proprio", 0.08), cura("reserva", 0.08)),
    "gc019a021": sup("Pacto da Retomada", "Se um aliado entrar nas próximas 2 rodadas, o primeiro ataque dele que acertar, em até 2 "
                     "ações, cura 12% do Vigor dele.", na_entrada(2, mod=mod("proprio", 2, cura_ao_acertar=0.12))),
    "gc019a022": sup("Escolta das Nuvens", "O próximo aliado que entrar em até 2 rodadas recupera 12% do Vigor e ganha +10% de Agilidade "
                     "por 2 ações.", na_entrada(2, cura=0.12, mod=mod("proprio", 2, VELOCIDADE=10))),
    "gc019a023": sup("Oração do Retorno", "O aliado mais ferido da reserva entra com +15% de Defesa Mágica por 2 ações, e o primeiro ataque "
                     "dele gasta 15 de fôlego a menos.", em("reserva", mod("proprio", 2, DEFESA_MAGICA=15, desconto=15))),
    "gc019a024": sup("Guarda da Primeira Luz", "Barra o próximo estado negativo, por até 2 ações.", mod("proprio", 2, bloqueia_estado="*")),
    "gc019a025": sup("Cinza da Trégua", "Acalma o adversário: −20% de Ataque Físico e Mágico por 2 ações.",
                     mod("alvo", 2, ATAQUE_FISICO=-20, ATAQUE_MAGICO=-20)),
    "gc020a011": sup("Chassi de Argila", "+20% de Defesa Mágica por 2 ações.", mod("proprio", 2, DEFESA_MAGICA=20)),
    "gc020a012": sup("Rebitagem de Emergência", "Escudo de 12% do Vigor por 2 rodadas.", {"tipo": "escudo", "fracao": 0.12, "rodadas": 2}),
    "gc020a013": sup("Ombreira de Cascalho", "O próximo golpe físico recebido em até 2 ações causa 30% menos dano.", protecao("fisico", 30, 2)),
    "gc020a014": sup("Captador de Faíscas", "O próximo golpe Elétrico recebido em até 2 ações causa 20% menos dano e devolve 20 de fôlego.",
                     protecao("qualquer", 20, 2, elemento="Elétrico", energia=20)),
    "gc020a015": sup("Circuito Auxiliar", "Passa carga para a reserva: o primeiro ataque do próximo aliado que entrar gasta 20 de fôlego a menos.",
                     {**na_entrada(2, mod=mod("proprio", 2, desconto=20)), "rodadas": 0}),
    "gc020a016": sup("Soltura de Engrenagens", "Tira a Tontura do Frankocó ou de um aliado da reserva e dá a ele +15% de Agilidade por 2 ações.",
                     em("proprio_ou_reserva", {"tipo": "limpa_estado", "estado": "Tontura"}, mod("proprio", 2, VELOCIDADE=15),
                        estado="Tontura", senao="proprio")),
    "gc020a017": sup("Ímã de Retenção", "Quem acertar o próximo golpe físico nele, em até 2 ações, perde 20% de Agilidade por 2 ações.",
                     protecao("fisico", 0, 2, mod_atacante=mod("alvo", 2, VELOCIDADE=-20))),
    "gc020a018": sup("Bobina de Reserva", "Guarda carga: no começo da próxima rodada, se ainda estiver em campo, recupera +45 de fôlego.",
                     mod("proprio", 2, folego_rodada=45)),
    "gc020a019": sup("Fivelas de Reserva", "Segura 25% do primeiro golpe forte (que tiraria 15% do Vigor ou mais), em até 2 ações.",
                     protecao("qualquer", 25, 2, dano_minimo=0.15)),
    "gc020a020": sup("Descarga Depuradora", "Tira o estado negativo do Frankocó, com +10 de fôlego, ou de um aliado da reserva.",
                     em("proprio_ou_reserva", {"tipo": "limpa_estado", "estado": "*"}, {"tipo": "energia", "alvo": "proprio", "quanto": 10},
                        estado="*", senao="proprio")),
    "gc020a021": sup("Campo de Fendas", "Fendas no lado do adversário: o próximo que entrar perde 5% do Vigor e 10 de fôlego.",
                     {"tipo": "armadilha", "todas_entradas": True, "cargas": 1, "dano": 0.05, "energia": -10}),
    "gc020a022": sup("Sinal de Revezamento", "O próximo aliado que entrar em até 2 rodadas ganha +15% de Defesa Física por 2 ações, e o "
                     "primeiro ataque dele gasta 10 de fôlego a menos.", na_entrada(2, mod=mod("proprio", 2, DEFESA_FISICA=15, desconto=10))),
    "gc020a023": sup("Arco de Interferência", "Marca o adversário por 2 ações: se ele usar um suporte, perde mais 15 de fôlego (uma vez).",
                     mod("alvo", 2, interferencia=15)),
    "gc020a024": sup("Selo Antissutura", "Marca o adversário por 2 rodadas: a próxima cura que ele receber rende 40% menos.",
                     {"tipo": "marca", "rodadas": 2}),
    "gc020a025": sup("Polaridade de Retorno", "Se levar um golpe mágico em até 2 ações, o próximo ataque físico gasta 20 de fôlego a menos.",
                     protecao("magico", 0, 2, mod_proprio=mod("proprio", 2, desconto=20, desconto_categoria="fisico"))),
    "G107": sup("Maré da Consciência", "+18% de Ataque Mágico e de Defesa Mágica por 2 ações. Na Chuva, o próximo golpe mágico recebido "
                "devolve 10 de fôlego.", mod("proprio", 2, ATAQUE_MAGICO=18, DEFESA_MAGICA=18),
                protecao("magico", 0, 2, energia=10, energia_sob="chuva")),
    "G136": sup("Silêncio do Selo", "Exige adversário com estado negativo: −25% de Defesa Mágica dele por 1 ação.",
                mod("alvo", 1, DEFESA_MAGICA=-25), exige={"estado_alvo": True}),
}

# Grade de aprendizado de #019 a #022: PROPOSTA PROVISÓRIA. O banco traz os 30 golpes de cada um, mas não diz quando
# se aprende. Mesmo molde das espécies que têm grade: dois básicos no nível 1, os três originais nos níveis 17, 37 e 50, dez
# aprendíveis do mais simples ao mais forte nos outros níveis (lista abaixo) e os 15 restantes com os Mestres.
NIVEIS_APRENDIVEIS = [5, 9, 13, 21, 25, 29, 33, 41, 44, 47]
NIVEIS_ORIGINAIS = [1, 1, 17, 37, 50]
GRADE_PROVISORIA = {
    # 22/12: até o nível 12 as outras espécies só têm golpes grátis e um suporte; #019 e #020 saíam com dois golpes pagos (o
    # Renacocó ganhava 93% dos duelos no nível 12). Agora o segundo golpe pago só vem no 13 e o Bico Luminar, que suga, no 21.
    19: ["Corte do Manto", "Guarda da Primeira Luz", "Toque da Brasa", "Bico Luminar", "Ninho das Cinzas", "Garra do Recomeço",
         "Asas da Vigília", "Asa da Aurora", "Chama Reparadora", "Rasante Pacificador"],
    20: ["Bico de Bobina", "Captador de Faíscas", "Punho dos Rebites", "Asa Desparafusadora", "Chassi de Argila", "Trava de Indução",
         "Rebitagem de Emergência", "Pisada de Ancoragem", "Bobina de Reserva", "Ombro de Cascalho"],
    21: ["Perfume Ácido", "Lodo Pressurizado", "Tambor da Areia", "Pedra da Impaciência", "Hino das Raízes", "Armadilha de Pólen",
         "Néctar Corrosivo", "Resina nas Articulações", "Ondulação Rochosa", "Ninho de Pedregulhos"],
    22: ["Gota Disparada", "Sopro Circular", "Orvalho Cortante", "Canto das Nuvens", "Assobio Rasante", "Assobio dos Quatro Ventos",
         "Coluna de Espuma", "Névoa Protetora", "Banho Reparador", "Espinho de Pressão"],
    # a do #024 é a da ficha do dono (FICHA_WUKOCO.md)
    24: ["Asa Riscante", "Chute de Cascalho", "Pluma de Corte", "Marreta de Barro", "Cocoricó Desafiador", "Tambor da Areia",
         "Bicada Turbilhão", "Corrente de Evasão", "Cabeçada de Basalto", "Passo do Peregrino"],
}


def grade_provisoria(numero, golpes):
    niveis = dict(zip(GRADE_PROVISORIA[numero], NIVEIS_APRENDIVEIS))
    itens = []
    for g in golpes:
        nivel = NIVEIS_ORIGINAIS[g["posicao"] - 1] if g["grupo"] == "original" else niveis.pop(g["nome"], None)
        itens.append({"nome": g["nome"], "metodo": "nivel", "nivel": nivel} if nivel else {"nome": g["nome"], "metodo": "mestre"})
    assert not niveis, (numero, "não achei", niveis)
    return sorted(itens, key=lambda i: (i["metodo"] != "nivel", i.get("nivel", 0)))


def atq(nome, **regras):
    return {"nome": nome, **regras}


def energia(alvo, quanto, **se):
    return {"tipo": "energia", "alvo": alvo, "quanto": quanto, **({"se": se} if se else {})}


def se(efeito, **cond):
    return {**efeito, "se": cond}


# os textos destes ataques já estão certos no banco: aqui só entra a regra. Ficam de fora as condições de peso (o jogo não
# varia o peso dos galetos): G031, G051, N013 e N017 valem o poder nominal.
ATAQUES_GERAIS = {
    "N019": atq("Pena de Eco", folego_esquivado=15),
    "G001": atq("Bico de Brasas", dano_extra=[{"se": {"alvo_estado": "Queimadura"}, "pct": 10}]),
    "G015": atq("Bico de Marola", poder_se=[{"se": {"usuario_estado": "Afogamento"}, "poder": 55, "so_primeiro": True}]),
    "G030": atq("Ferrão de Trepadeira", apos_dano=[energia("alvo", -10, alvo_estado="Envenenamento")]),
    "G032": atq("Tesoura de Folhas", apos_dano=[se(mod("alvo", 1, DEFESA_FISICA=-12), alvo_estado="Envenenamento")]),
    "G033": atq("Broca de Raiz", ignora_bonus_defesa=0.25, poder_se=[{"se": {"alvo_protegido": True}, "poder": 125}]),
    "G048": atq("Grão de Pedra", poder_se=[{"se": {"clima": "tempestade_areia"}, "poder": 55}]),
    "G049": atq("Lodo Pressurizado", apos_dano=[se(mod("alvo", 2, DEFESA_MAGICA=-10), sem_clima="chuva"),
                                                se(mod("alvo", 1, DEFESA_FISICA=-10), clima="chuva")]),
    "G050": atq("Ondulação Rochosa", poder_se=[{"se": {"velocidade": "menor"}, "poder": 100}], apos_dano=[energia("alvo", -5)]),
    "G052": atq("Erupção de Geodo", poder_se=[{"se": {"alvo_protegido": True}, "poder": 145}]),
    "G065": atq("Cone de Vácuo", apos_dano=[se(mod("alvo", 2, VELOCIDADE=-12), sem_clima="ventania"),
                                            se(mod("alvo", 1, VELOCIDADE=-8), clima="ventania"),
                                            energia("proprio", 10, clima="ventania")]),
    "G066": atq("Aurora do Zênite", estado_regras=[{"estado": "Tontura", "chance": 0.1}]),
    "G078": atq("Círculo Voltaico", apos_dano=[mod("alvo", 2, ATAQUE_MAGICO=-10), energia("proprio", 8, usuario_energia_menor=40)]),
    "G079": atq("Rede de Relâmpagos", poder_se=[{"se": {"alvo_reducao": "VELOCIDADE"}, "poder": 125}],
                estado_regras=[{"se": {"nao": {"alvo_reducao": "VELOCIDADE"}}, "estado": "Paralisia", "chance": 0.15}]),
    "G080": atq("Ruptura de Alta Tensão", poder_se=[{"se": {"santuario": "santuario_raios"}, "poder": 145}],
                estado_regras=[{"se": {"nao": {"santuario": "santuario_raios"}}, "estado": "Tontura", "chance": 0.15},
                               {"chance": 0}]),
    "O01304": atq("Faíscas do Geodo", estado_regras=[{"estado": "Tontura", "chance": 0.1}]),
    "gc015o003": atq("Fio de Ionização", apos_dano=[{**mod("alvo", 2, DEFESA_MAGICA=-10), "chance": 0.4}]),
    "N001": atq("Brasa de Rebate", poder_se=[{"se": {"usuario_atingido": True}, "poder": 100}]),
    "N002": atq("Cinza Desarmadora", apos_dano=[{"tipo": "remove_bonus", "atributo": "ATAQUE_MAGICO"}]),
    "N004": atq("Brilho de Carvão", apos_dano=[energia("proprio", 15, clima="ensolarado")]),
    "N005": atq("Fôlego de Ressaca", apos_dano=[energia("proprio", 15, alvo_estado="Afogamento")]),
    "N008": atq("Pressão do Manancial", poder_se=[{"se": {"alvo_energia_menor": 41}, "poder": 95}]),
    "N012": atq("Casco de Bromélia", poder_se=[{"se": {"defesa_vence_ataque": 1.2}, "poder": 95}]),
    "N015": atq("Cinzel Quebra-Manto", ignora_bonus_defesa=0.5),
    "N016": atq("Pedra da Impaciência", poder_se=[{"se": {"alvo_usou_suporte": True}, "poder": 100}]),
}

# ---------------------------------------------------------------- #023: os 5 originais homologados
CRINA = {"id": "crina_poderosa", "nome": "Crina Poderosa", "elemento": "Neutro", "categoria": "magico", "poder": 40, "energia": 0}
GARRA = {"id": "garra_afiada", "nome": "Garra Afiada", "elemento": "Neutro", "categoria": "fisico", "poder": 40, "energia": 0}
CONCENTRACAO = {"id": "concentracao", "nome": "Concentração", "elemento": None, "categoria": "suporte", "poder": None, "energia": 0}
ORIGINAIS_023 = [
    CRINA, CONCENTRACAO,
    {"id": "gc023o003", "nome": "Cataclismo Celeste", "elemento": "Ar", "categoria": "magico", "poder": 120, "energia": 65},
    {"id": "gc023o004", "nome": "Eclosão das Mil Coroas", "elemento": "Planta", "categoria": "magico", "poder": 110, "energia": 55},
    {"id": "gc023o005", "nome": "Ascensão", "elemento": "Ar", "categoria": "magico", "poder": 40, "energia": 60},
]

# ---------------------------------------------------------------- habitats (18/11/2026, tabela B2 e item H)
# (21/11/2026: o dono pediu 1 ou 2 lugares por galeto)
# "encontro": não chega de visita (br.galetocraft.spawn.Visitas). O jogo sorteia por minuto, perto de cada jogador, quando o
# clima e o horário batem (br.galetocraft.spawn.Encontros).
HABITATS = {
    "renacoco": {
        "descricao": "Ave das três chamas: vive no Nether, entre almas e basalto. Encontro raro.",
        "biomas": ["minecraft:soul_sand_valley", "minecraft:basalt_deltas"], "peso": 1, "chance": 1.0,
        "horario": "qualquer", "ceu_aberto": False, "perto_de_agua": 0, "distancia_minima_mesma_especie": 160,
        "encontro": {"chance_por_minuto": 0.06}},
    "frankoco": {
        "descricao": "Remendado por um raio: aparece em montanhas e planaltos, só durante tempestades.",
        "biomas": ["#minecraft:is_mountain", "minecraft:savanna_plateau"],
        "peso": 1, "chance": 1.0, "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0,
        "distancia_minima_mesma_especie": 128, "encontro": {"chance_por_minuto": 0.2, "clima": "tempestade"}},
    "cabacoco": {
        "descricao": "A cabana que anda: ronda a floresta escura e o Jardim Pálido à noite.",
        "biomas": ["minecraft:dark_forest", "minecraft:pale_garden"], "peso": 4, "chance": 0.35,
        "horario": "noite", "ceu_aberto": False, "perto_de_agua": 0, "distancia_minima_mesma_especie": 96},
    "sirenoco": {
        "descricao": "Cantora das marés: ouvida no oceano, à noite e com chuva. Encontro raro.",
        "biomas": ["#minecraft:is_ocean", "#minecraft:is_beach"], "peso": 1, "chance": 1.0,
        "horario": "noite", "ceu_aberto": True, "perto_de_agua": 12, "distancia_minima_mesma_especie": 160,
        "encontro": {"chance_por_minuto": 0.15, "clima": "chuva", "na_agua": True}},
    "quetzalcoco": {
        "descricao": "Aparição raríssima: desce sobre selvas e montanhas na tempestade, para quem já tem galetos dos "
                     "6 elementos. Só aceita a Pena depois de vencido.",
        "biomas": ["#minecraft:is_jungle", "#minecraft:is_mountain"], "peso": 1, "chance": 1.0,
        "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 0,
        "encontro": {"chance_por_minuto": 0.02, "clima": "tempestade", "unico": True, "exige_elementos": 6}},
}

# ================================================================ WUKOCÓ (#024): a ficha do dono (FICHA_WUKOCO.md), de 27/12/2026
WUKOCO = {
    "numero": 24, "id": "wukoco", "nome": "Wukocó", "raridade": "Lendário", "elementos": ["Ar", "Terra"],
    # 700 pontos no nível 50, o total das Lendas
    "atributos_nivel_50": {"ataque_fisico": 175, "ataque_magico": 45, "defesa_fisica": 110, "defesa_magica": 95, "hp": 130,
                           "velocidade": 145},
    "peso_kg": 24.0, "passiva": "Bastão Indomável", "passiva_descricao": None,  # o texto é da revisão (revisao_golpes.py)
    "ala_principal": None, "ala_secundaria": None, "probabilidade_macho": 0.5,
}
ORIGINAIS_024 = [
    GARRA, CONCENTRACAO,
    {"id": "gc024o003", "nome": "Giro do Bastão Dourado", "elemento": "Terra", "categoria": "fisico", "poder": 85, "energia": 40,
     "estado": "Tontura", "chance_estado": 0.2},
    {"id": "gc024o004", "nome": "Salto da Nuvem Dourada", "elemento": "Ar", "categoria": "fisico", "poder": 75, "energia": 35},
    {"id": "gc024o005", "nome": "Queda da Montanha", "elemento": "Terra", "categoria": "fisico", "poder": 115, "energia": 70},
]
# os dois iniciais novos (27/12/2026): o frio de verdade e a mata fechada ainda não tinham dono. O lugar é provisório
HABITATS["cisnevao"] = {
    "descricao": "O Guardião da Aurora: espinhos de gelo e encostas nevadas, a céu aberto.",
    "biomas": ["minecraft:ice_spikes", "minecraft:snowy_slopes"], "peso": 1, "chance": 0.35,
    "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 128}
HABITATS["corveu"] = {
    "descricao": "O Senhor dos Corvos: taiga antiga, entre os pinheiros altos, à noite.",
    "biomas": ["minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga"], "peso": 1, "chance": 0.35,
    "horario": "noite", "ceu_aberto": False, "perto_de_agua": 0, "distancia_minima_mesma_especie": 128}
# o General das Oito Voltas: a ficha é do dono (FICHA_ALECTARION.md, 28/12/2026), com a frase dele
HABITATS["alectarion"] = {
    "descricao": "General de olhos cobertos: cada pancada gira a coroa de pedra, e nenhuma o pega duas vezes do mesmo jeito.",
    "biomas": ["minecraft:windswept_gravelly_hills", "minecraft:eroded_badlands"], "peso": 1, "chance": 0.35,
    "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 128}
# o Cavaleiro da Asa Caída: a ficha é do dono (FICHA_VESPERON.md, 30/12/2026), com a frase dele. Só ele mora nesses dois lugares
HABITATS["vesperon"] = {
    "descricao": "O Cavaleiro da Asa Caída arrasta a espada pela neve quando o Sol se põe. Uma asa ainda obedece a ele. A outra só obedece à noite.",
    "biomas": ["minecraft:grove", "minecraft:snowy_taiga"], "peso": 1, "chance": 0.35,
    "horario": "noite", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 128}
# os galetos do mar (01/01/2027): cada mar tem os dele. Os dois Épicos e a Lenda estão em lugar provisório, até a ficha do dono
def do_mar(descricao, biomas, raridade, horario="qualquer"):
    peso, chance, longe = {"Comum": (10, 1.0, 24), "Raro": (5, 0.8, 48), "Épico": (4, 0.35, 96)}[raridade]
    return {"descricao": descricao, "biomas": [f"minecraft:{b}" for b in biomas], "peso": peso, "chance": chance, "horario": horario, "ceu_aberto": False,
            "perto_de_agua": 0, "distancia_minima_mesma_especie": longe, "agua": True}


HABITATS |= {
    "tartugalo": do_mar("O Navegante: dá a volta ao mundo sem pressa e sempre volta à praia onde nasceu.", ["beach", "warm_ocean"], "Comum"),
    "polvoco": do_mar("O Mestre do Disfarce: aquela pedra ali pode ser ele. Aquela alga também.", ["ocean", "cold_ocean"], "Comum"),
    "baiaco": do_mar("O Balão Espinhoso: tímido e redondo. Quando leva um susto, fica mais redondo ainda.", ["warm_ocean", "lukewarm_ocean"],
                     "Comum"),
    "martelion": do_mar("O Gladiador Oceânico: desafia quem passa e luta melhor quando está perdendo.", ["ocean", "deep_ocean"], "Raro"),
    "morsgard": do_mar("O Guardião dos Fiordes: nada por ele passa sem pedir licença. Nem o vento.", ["snowy_beach", "frozen_ocean"], "Raro"),
    "medusiria": do_mar("A Bailarina das Marés: dança sozinha no mar quente, e cada volta solta uma faísca.",
                        ["lukewarm_ocean", "deep_lukewarm_ocean"], "Raro"),
    "abissolume": do_mar("A Luz do Abismo: à noite ele sobe com a luzinha acesa. Não vá atrás dela.", ["deep_cold_ocean", "deep_ocean"], "Raro",
                         "noite"),
    "glacibala": do_mar("A Ilha Errante: o iceberg que você viu ontem não está mais lá.", ["frozen_ocean", "deep_frozen_ocean"], "Épico"),
    "orcarrasco": do_mar("O Executor dos Mares: onde a água ferve no mar frio, ele está por perto.", ["cold_ocean", "deep_cold_ocean"], "Épico"),
    "nidharok": {
        "descricao": "O Devorador do Abismo: dorme enterrado no fundo do Nether e acorda com fome.",
        "biomas": ["minecraft:nether_wastes", "minecraft:crimson_forest"], "peso": 1, "chance": 1.0, "horario": "qualquer", "ceu_aberto": False,
        "perto_de_agua": 0, "distancia_minima_mesma_especie": 0, "encontro": {"chance_por_minuto": 0.01, "unico": True, "exige_nivel": 50}},
    "abissario": {
        "descricao": "O Capitão dos Naufrágios ronda os costões onde os navios batem. Nas noites de neblina ele volta para buscar a tripulação.",
        "biomas": ["minecraft:snowy_beach", "minecraft:stony_shore"], "peso": 1, "chance": 0.35, "horario": "noite", "ceu_aberto": True,
        "perto_de_agua": 0, "distancia_minima_mesma_especie": 128},
}
# os textos daqui são só de partida: a regra e a frase que valem são da revisão
ATAQUES |= {i: {"nome": n, "texto": n} for i, n in (("gc024o003", "Giro do Bastão Dourado"), ("gc024o004", "Salto da Nuvem Dourada"),
                                                    ("gc024o005", "Queda da Montanha"))}
HABITATS["wukoco"] = {
    "descricao": "Rei da nuvem dourada: quando a tempestade vai embora, ele desce para ver se sobrou alguém à altura.",
    "biomas": ["#minecraft:is_mountain", "minecraft:bamboo_jungle"], "peso": 1, "chance": 1.0,
    "horario": "dia", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 0,
    "encontro": {"clima": "fim_da_tempestade", "chance_por_tempestade": 0.1, "unico": True, "exige_nivel": 50}}
# 25 aprendíveis: os 10 por nível da GRADE_PROVISORIA e os 15 dos Mestres
APRENDIVEIS_024 = ["G057", "G043", "G058", "G044", "G098", "G053", "G059", "G068", "G045", "gc019a004",
                   "G060", "G061", "G070", "G105", "G118", "G046", "G047", "G111", "G086", "G099", "G087", "G002", "G072", "G067", "G054"]


def golpe(especie, posicao, base, regras, status):
    texto = regras.get(base["id"], {}).get("texto")
    padrao = {"garra_afiada": "Golpe físico básico, sem elemento. Não gasta energia: bom para atacar enquanto a energia recupera.",
              "crina_poderosa": "Golpe mágico básico, sem elemento. Não gasta energia: bom para atacar enquanto a energia recupera.",
              "concentracao": "Não gasta energia. Recupera +35 de energia, tem 40% de chance de curar um estado negativo e cria a "
                              "Pena de Ritmo da equipe (se ainda não houver uma)."}
    descricao = texto or padrao[base["id"]]
    return {"especie": especie, "grupo": "original", "posicao": posicao, "id": base["id"], "nome": base["nome"],
            "elemento": base["elemento"], "categoria": base["categoria"], "poder": base["poder"], "energia": base["energia"],
            "efeito": descricao, "descricao": descricao, "estado": base.get("estado"), "chance_estado": base.get("chance_estado"),
            "efeito_nucleo": {"cura_status_negativo_chance": 0.4, "sob_tontura_falha_chance": 0.3} if base["id"] == "concentracao" else {},
            "status": status}


# Gelo e Escuridão (27/12/2026, pedido do dono): não estão no banco, entram aqui. São o espelho um do outro: quem o Gelo vence,
# vence a Escuridão, e o contrário. Assim cada um dos seis de antes ganha uma vantagem e uma desvantagem, e todos ficam com
# 3 e 3. A escolha e as contas estão no COMBATE.md, em "Quem vence quem".
GELO_VENCE = ("Água", "Planta", "Ar")
ESCURIDAO_VENCE = ("Fogo", "Terra", "Elétrico")


def com_gelo_e_escuridao(elementos):
    """A matriz com os dois elementos novos. Pode rodar de novo à vontade."""
    matriz = elementos["matriz"]

    def vence(forte, fraco):
        matriz.setdefault(forte, {})[fraco] = 2.0
        matriz.setdefault(fraco, {})[forte] = 0.5

    for e in GELO_VENCE:
        vence("Gelo", e)
        vence(e, "Escuridão")
    for e in ESCURIDAO_VENCE:
        vence("Escuridão", e)
        vence(e, "Gelo")
    for a, b in (("Gelo", "Gelo"), ("Gelo", "Escuridão"), ("Escuridão", "Gelo"), ("Escuridão", "Escuridão")):
        matriz[a][b] = 1.0
    antes = [e for e in elementos["ordem"] if e not in ("Gelo", "Escuridão")]
    elementos["ordem"] = antes + ["Gelo", "Escuridão"]
    return elementos


def sem_nexo(elementos):
    """O Nexo, que era só do #023, saiu do jogo em 28/12/2026, a pedido do dono. O banco ainda o traz. Sem ele, o #023 é Ar e Planta e
    segue a conta de todos os que têm dois elementos: a eficácia escrita à mão para ele também sai."""
    matriz = elementos["matriz"]
    matriz.pop("Nexo", None)
    for linha in matriz.values():
        linha.pop("Nexo", None)
    elementos["ordem"] = [e for e in elementos["ordem"] if e != "Nexo"]
    return {k: v for k, v in elementos.items() if not k.startswith("eficacia_final_")}


# Os de Escuridão (27/12/2026, pedido do dono): em três ela entra como o segundo elemento; no Cabacocó, no lugar da Terra.
DE_ESCURIDAO = (9, 10, 21, 27)
SEM_TERRA = (21,)
# golpes que já eram deles e passam a ser de Escuridão
GOLPES_DE_ESCURIDAO = ("rasante_ressonante", "ruido_branco", "gc027o005", "gc021o004", "gc021o005")
# os novos, por espécie e nível: (id, nome, categoria). Os dois do Vagaló enchem os níveis 33 e 44, que estavam vazios; os três do
# Cabacocó entram no lugar dos golpes de Terra que ele aprendia nesses níveis
NOVOS_DE_ESCURIDAO = {9: {21: ("bote_no_breu", "Bote no Breu", "fisico"), 44: ("luz_apagada", "Luz Apagada", "fisico")},
                      21: {9: ("vulto_na_janela", "Vulto na Janela", "magico"), 21: ("vela_soprada", "Vela Soprada", "magico"),
                           44: ("troco_no_escuro", "Troco no Escuro", "magico")}}
# os de Terra que o Cabacocó aprendia por nível. O Tambor da Areia dá a vez ao Ruído Branco, que já existia
SAEM_DA_GRADE = {21: ("G049", "G053", "N016", "G050")}
JA_EXISTEM = {21: {13: "ruido_branco"}}
# o Bote no Breu entra cedo, no nível em que o Vagaló aprendia um golpe de Ar, que passa para o 33
NIVEIS_NOVOS = {9: {"G068": 33}}


def com_os_de_escuridao(especies, golpes, aprendizado):
    """O elemento deles, os golpes e quem os aprende. Pode rodar de novo à vontade. Os números dos golpes são da revisão."""
    for e in especies:
        if e["numero"] in SEM_TERRA:
            e["elementos"] = [x for x in e["elementos"] if x != "Terra"]
        if e["numero"] in DE_ESCURIDAO and "Escuridão" not in e["elementos"]:
            e["elementos"].append("Escuridão")
    for g in golpes + [i for l in aprendizado.values() for i in l]:
        if g["id"] in GOLPES_DE_ESCURIDAO:
            g["elemento"] = "Escuridão"

    for n in DE_ESCURIDAO:
        saem, niveis = SAEM_DA_GRADE.get(n, ()), NIVEIS_NOVOS.get(n, {})
        grade = [i for i in aprendizado[str(n)] if i["metodo"] != "nivel" or i["id"] not in saem]
        for i in grade:
            if i["metodo"] == "nivel" and i["id"] in niveis:
                i["nivel"] = niveis[i["id"]]
        for nivel, (gid, nome, categoria) in NOVOS_DE_ESCURIDAO.get(n, {}).items():
            if all(i["id"] != gid for i in grade):
                grade.append({"id": gid, "nome": nome, "elemento": "Escuridão", "categoria": categoria, "poder": None, "energia": None,
                              "descricao": None, "efeito": None, "estado": None, "chance_estado": None, "efeito_nucleo": {},
                              "exclusivo": False, "metodo": "nivel", "nivel": nivel, "banco": None})
        for nivel, gid in JA_EXISTEM.get(n, {}).items():
            if all(i["id"] != gid for i in grade):
                ficha = next(i for l in aprendizado.values() for i in l if i["id"] == gid)
                grade.append({**ficha, "metodo": "nivel", "nivel": nivel})
        grade.sort(key=lambda i: i.get("nivel") or 999)
        aprendizado[str(n)] = grade

    # a regra de sempre: golpe que não é assinatura entra no treino de quem tem o elemento dele. Quem já treinava um destes continua
    # com ele (o Cocórion, os dois do Morcegalo; o Cocórak e o Taturico, o Pátio Sem Saída): tirar apagaria o golpe de quem já aprendeu.
    fichas = {i["id"]: i for n in DE_ESCURIDAO for i in aprendizado[str(n)] if i["elemento"] == "Escuridão" and not i["exclusivo"]}
    for n in DE_ESCURIDAO:
        sabe = {i["id"] for i in aprendizado[str(n)]}
        aprendizado[str(n)] += [{**{k: v for k, v in i.items() if k != "nivel"}, "metodo": "mestre"} for gid, i in fichas.items() if gid not in sabe]


# ================================================================ AS FICHAS DO DONO: Karakanto (#026), Alvorante (#027), Cisnevão (#030), Corvéu (#031),
# Alectarion (#032) e Vésperon (#041). Fechadas com o dono de 27 a 30/12/2026, uma por uma (FICHA_*.md). Aqui moram os atributos, quem aprende o quê e quando; os números, os
# textos dos golpes, as passivas e os hábitos são da revisão (revisao_golpes.py).
# Galetos do mar (01/01/2027). Os modelos são do dono. Nos Comuns e nos Raros ele deu liberdade na criação: a ficha deles nasceu aqui. Glacibala,
# Orcarrasco e Nidhárok esperam a ficha dele: atributos, golpes, lugar e peso são PROVISÓRIOS, e a passiva fica em branco.
SEM_FICHA = ("Passiva a escolher", "Este galeto ainda não tem passiva: ela vai ser escolhida.")
SO_DAS_FICHAS = [
    {"numero": 30, "id": "cisnevao", "nome": "Cisnevão", "raridade": "Mítico", "elementos": ["Gelo"],
     "atributos_nivel_50": {"ataque_fisico": 48, "ataque_magico": 148, "defesa_fisica": 106, "defesa_magica": 84, "hp": 104,
                            "velocidade": 60},
     "peso_kg": 7.4, "passiva": "Zero Absoluto", "passiva_descricao": None, "ala_principal": "Couraçados", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 31, "id": "corveu", "nome": "Corvéu", "raridade": "Mítico", "elementos": ["Escuridão"],
     "atributos_nivel_50": {"ataque_fisico": 128, "ataque_magico": 74, "defesa_fisica": 61, "defesa_magica": 83, "hp": 82,
                            "velocidade": 122},
     "peso_kg": 5.4, "passiva": "Ilusão de Penas", "passiva_descricao": None, "ala_principal": "Arcanos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 32, "id": "alectarion", "nome": "Alectarion", "raridade": "Mítico", "elementos": ["Terra"],
     "atributos_nivel_50": {"ataque_fisico": 90, "ataque_magico": 30, "defesa_fisica": 130, "defesa_magica": 105, "hp": 150,
                            "velocidade": 45},
     "peso_kg": 64.0, "passiva": "Adaptação", "passiva_descricao": None, "ala_principal": "Colossais", "ala_secundaria": "Couraçados",
     "probabilidade_macho": 0.5},
    # números refeitos em 01/01/2027, a pedido do dono: vencia 94% dos duelos no nível 12 e 90% no 25 (ver FICHA_VESPERON.md)
    {"numero": 41, "id": "vesperon", "nome": "Vésperon", "raridade": "Mítico", "elementos": ["Escuridão", "Gelo"],
     "atributos_nivel_50": {"ataque_fisico": 160, "ataque_magico": 70, "defesa_fisica": 80, "defesa_magica": 70, "hp": 120,
                            "velocidade": 50},
     "peso_kg": 38.0, "passiva": "Asa Caída", "passiva_descricao": None, "ala_principal": "Couraçados", "ala_secundaria": "Arcanos",
     "probabilidade_macho": 0.5},
    # do mar, com a criação livre. Só dois têm segunda ala: a turma de um quadro vai até dez (e os Hidromorfos já são dez com eles)
    {"numero": 42, "id": "tartugalo", "nome": "Tartugalo", "raridade": "Comum", "elementos": ["Água", "Terra"],
     "atributos_nivel_50": {"ataque_fisico": 75, "ataque_magico": 30, "defesa_fisica": 100, "defesa_magica": 65, "hp": 75, "velocidade": 25},
     "peso_kg": 14.0, "passiva": "Osso Duro", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": "Couraçados",
     "probabilidade_macho": 0.5},
    {"numero": 43, "id": "polvoco", "nome": "Polvocó", "raridade": "Comum", "elementos": ["Água"],
     "atributos_nivel_50": {"ataque_fisico": 25, "ataque_magico": 85, "defesa_fisica": 45, "defesa_magica": 60, "hp": 70, "velocidade": 85},
     "peso_kg": 4.5, "passiva": "Bicada Dupla", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 44, "id": "baiaco", "nome": "Baiacó", "raridade": "Comum", "elementos": ["Água"],
     "atributos_nivel_50": {"ataque_fisico": 50, "ataque_magico": 65, "defesa_fisica": 80, "defesa_magica": 50, "hp": 95, "velocidade": 30},
     "peso_kg": 6.0, "passiva": "Espinhos", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 45, "id": "martelion", "nome": "Martélion", "raridade": "Raro", "elementos": ["Água", "Terra"],
     "atributos_nivel_50": {"ataque_fisico": 110, "ataque_magico": 25, "defesa_fisica": 75, "defesa_magica": 50, "hp": 85, "velocidade": 85},
     "peso_kg": 24.0, "passiva": "Sangue Quente", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 46, "id": "morsgard", "nome": "Morsgard", "raridade": "Raro", "elementos": ["Água", "Gelo"],
     "atributos_nivel_50": {"ataque_fisico": 75, "ataque_magico": 65, "defesa_fisica": 85, "defesa_magica": 70, "hp": 100, "velocidade": 35},
     "peso_kg": 58.0, "passiva": "Osso Duro", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 47, "id": "medusiria", "nome": "Medusíria", "raridade": "Raro", "elementos": ["Água", "Elétrico"],
     "atributos_nivel_50": {"ataque_fisico": 60, "ataque_magico": 80, "defesa_fisica": 50, "defesa_magica": 85, "hp": 80, "velocidade": 75},
     "peso_kg": 9.0, "passiva": "Cura Ligeira", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": "Arcanos",
     "probabilidade_macho": 0.0},
    {"numero": 48, "id": "abissolume", "nome": "Abissolume", "raridade": "Raro", "elementos": ["Água", "Escuridão"],
     "atributos_nivel_50": {"ataque_fisico": 120, "ataque_magico": 15, "defesa_fisica": 65, "defesa_magica": 65, "hp": 90, "velocidade": 75},
     "peso_kg": 16.0, "passiva": "Oportunista", "passiva_descricao": None, "ala_principal": "Hidromorfos", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    # à espera da ficha do dono: números provisórios
    {"numero": 49, "id": "glacibala", "nome": "Glacibala", "raridade": "Épico", "elementos": ["Água", "Gelo"],
     "atributos_nivel_50": {"ataque_fisico": 60, "ataque_magico": 95, "defesa_fisica": 100, "defesa_magica": 85, "hp": 135, "velocidade": 30},
     "peso_kg": 240.0, "passiva": SEM_FICHA[0], "passiva_descricao": SEM_FICHA[1], "ala_principal": "Colossais", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 50, "id": "orcarrasco", "nome": "Orcarrasco", "raridade": "Épico", "elementos": ["Água", "Fogo"],
     "atributos_nivel_50": {"ataque_fisico": 135, "ataque_magico": 25, "defesa_fisica": 85, "defesa_magica": 70, "hp": 115, "velocidade": 75},
     "peso_kg": 150.0, "passiva": SEM_FICHA[0], "passiva_descricao": SEM_FICHA[1], "ala_principal": "Colossais", "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    {"numero": 51, "id": "nidharok", "nome": "Nidhárok", "raridade": "Lendário", "elementos": ["Escuridão", "Fogo"],
     "atributos_nivel_50": {"ataque_fisico": 170, "ataque_magico": 90, "defesa_fisica": 125, "defesa_magica": 110, "hp": 150, "velocidade": 55},
     "peso_kg": 320.0, "passiva": SEM_FICHA[0], "passiva_descricao": SEM_FICHA[1], "ala_principal": None, "ala_secundaria": None,
     "probabilidade_macho": 0.5},
    # o modelo, o nome, o título e os elementos são do dono (02/01/2027); o resto é provisório, até a ficha dele
    {"numero": 52, "id": "abissario", "nome": "Abissário", "raridade": "Mítico", "elementos": ["Água", "Escuridão"],
     "atributos_nivel_50": {"ataque_fisico": 120, "ataque_magico": 80, "defesa_fisica": 95, "defesa_magica": 85, "hp": 110, "velocidade": 60},
     "peso_kg": 42.0, "passiva": SEM_FICHA[0], "passiva_descricao": SEM_FICHA[1], "ala_principal": "Hidromorfos", "ala_secundaria": "Arcanos",
     "probabilidade_macho": 0.5},
]
# os que já tinham ficha no banco: só mudam os atributos
ATRIBUTOS_DO_DONO = {
    26: {"ataque_fisico": 88, "ataque_magico": 62, "defesa_fisica": 112, "defesa_magica": 72, "hp": 95, "velocidade": 76},
    27: {"ataque_fisico": 124, "ataque_magico": 118, "defesa_fisica": 64, "defesa_magica": 71, "hp": 78, "velocidade": 95},
}
# id: (nome, elemento, categoria). Os que têm número de espécie no id são só dela; os outros qualquer galeto pode vir a aprender
GOLPES_DAS_FICHAS = {
    "gc030o003": ("Voo Glacial", "Gelo", "magico"), "gc030o004": ("Guarda da Aurora", "Gelo", "suporte"),
    "gc030o005": ("Aurora de Diamante", "Gelo", "magico"),
    "gc031o003": ("Presságio", "Escuridão", "suporte"), "gc031o004": ("Voo Noturno", "Escuridão", "fisico"),
    "gc031o005": ("Revoada do Eclipse", "Escuridão", "fisico"),
    "gc032o003": ("Pena-Lâmina", "Terra", "fisico"), "gc032o004": ("Véu de Penas", "Terra", "suporte"),
    "gc032o005": ("Oitava Volta", "Terra", "fisico"),
    "gc041o003": ("Estocada do Inverno", "Gelo", "fisico"), "gc041o004": ("Uivo da Véspera", "Escuridão", "suporte"),
    "gc041o005": ("Três Quedas", "Escuridão", "fisico"),
    "gc042o003": ("Giro do Casco", "Terra", "fisico"), "gc042o004": ("Casco Fechado", "Água", "suporte"),
    "gc042o005": ("Maré do Navegante", "Água", "fisico"),
    "gc043o003": ("Camuflagem", "Água", "suporte"), "gc043o004": ("Jato de Tinta", "Água", "magico"),
    "gc043o005": ("Redemoinho de Oito Braços", "Água", "magico"),
    "gc044o003": ("Inflar", "Água", "suporte"), "gc044o004": ("Espirro de Espinhos", "Água", "fisico"),
    "gc044o005": ("Estouro do Balão", "Água", "fisico"),
    "gc045o003": ("Golpe de Martelo", "Terra", "fisico"), "gc045o004": ("Desafio da Arena", "Terra", "suporte"),
    "gc045o005": ("Virada do Gladiador", "Água", "fisico"),
    "gc046o003": ("Impacto Glacial", "Gelo", "fisico"), "gc046o004": ("Muralha do Fiorde", "Gelo", "suporte"),
    "gc046o005": ("Presas do Fiorde", "Água", "fisico"),
    "gc047o003": ("Dança Voltaica", "Elétrico", "magico"), "gc047o004": ("Passo de Balé", "Água", "suporte"),
    "gc047o005": ("Último Ato das Marés", "Água", "magico"),
    "gc048o003": ("Mordida Abissal", "Escuridão", "fisico"), "gc048o004": ("Luz que Chama", "Escuridão", "suporte"),
    "gc048o005": ("Boca do Abismo", "Água", "fisico"),
    # provisórios, até a ficha do dono: os nomes acompanham as animações que já estão prontas
    "gc049o003": ("Dorso de Iceberg", "Gelo", "magico"), "gc049o004": ("Canto da Ilha", "Água", "suporte"),
    "gc049o005": ("Maré Glacial", "Água", "magico"),
    "gc050o003": ("Execução", "Água", "fisico"), "gc050o004": ("Sentença", "Fogo", "suporte"),
    "gc050o005": ("Erupção de Vapor", "Fogo", "fisico"),
    "gc051o003": ("Devorador de Trevas", "Escuridão", "fisico"), "gc051o004": ("Queda do Abismo", "Escuridão", "fisico"),
    "gc051o005": ("Ruína Abissal", "Fogo", "magico"),
    "gc052o003": ("Pinça do Capitão", "Água", "fisico"), "gc052o004": ("Ordem de Abordagem", "Escuridão", "suporte"),
    "gc052o005": ("Maré Abissal", "Escuridão", "fisico"),
    "lasca_de_gelo": ("Lasca de Gelo", "Gelo", "magico"), "sopro_polar": ("Sopro Polar", "Gelo", "magico"),
    "estalactite": ("Estalactite", "Gelo", "magico"), "avalanche": ("Avalanche", "Gelo", "magico"),
    "espora_de_granizo": ("Espora de Granizo", "Gelo", "fisico"), "espelho_de_gelo": ("Espelho de Gelo", "Gelo", "suporte"),
    "inverno_nos_ossos": ("Inverno nos Ossos", "Gelo", "suporte"),
    "carta_na_manga": ("Carta na Manga", "Escuridão", "fisico"), "fumaca_e_espelhos": ("Fumaça e Espelhos", "Escuridão", "suporte"),
    "truque_trocado": ("Truque Trocado", "Escuridão", "suporte"), "fogo_fatuo": ("Fogo-Fátuo", "Fogo", "fisico"),
}
# número: (os cinco da ficha, {nível: golpe}, treino de Mestre)
GRADE_DAS_FICHAS = {
    26: (["garra_afiada", "concentracao", "gc026o003", "gc026o004", "gc026o005"],
         {5: "G029", 9: "G043", 13: "G121", 17: "gc026o003", 21: "G030", 25: "G040", 29: "armadilha_de_cipos", 33: "G032",
          37: "gc026o004", 41: "G138", 44: "G046", 47: "G055", 50: "gc026o005"},
         ["G031", "G039", "G041", "G044", "G047", "G054", "G091", "G109", "G126", "G127", "G141", "espinho_venenoso", "G042", "G124",
          "G033"]),
    27: (["garra_afiada", "concentracao", "gc027o003", "gc027o004", "gc027o005"],
         {5: "G057", 9: "G062", 13: "G067", 17: "gc027o003", 21: "G063", 25: "G068", 29: "G058", 33: "G064", 37: "gc027o004",
          41: "G060", 44: "vulto_na_janela", 47: "G066", 50: "gc027o005"},
         ["G011", "G059", "G061", "G065", "G069", "G070", "G087", "G093", "G105", "G114", "G118", "G123", "G129", "G135",
          "rasante_ressonante", "bote_no_breu", "luz_apagada", "ruido_branco", "vela_soprada", "troco_no_escuro"]),
    30: (["crina_poderosa", "concentracao", "gc030o003", "gc030o004", "gc030o005"],
         {5: "lasca_de_gelo", 9: "G095", 13: "sopro_polar", 17: "gc030o003", 21: "estalactite", 25: "espelho_de_gelo", 29: "avalanche",
          33: "G099", 37: "gc030o004", 41: "G097", 44: "inverno_nos_ossos", 47: "gc019a012", 50: "gc030o005"},
         ["G022", "G093", "G092", "espora_de_granizo", "gc019a005", "G091", "guarda_do_tatu", "elo_regenerativo", "G100", "gc019a025",
          "G094", "G098", "G101", "G136", "G141"]),
    31: (["garra_afiada", "concentracao", "gc031o003", "gc031o004", "gc031o005"],
         {5: "carta_na_manga", 9: "ruido_branco", 13: "bote_no_breu", 17: "gc031o003", 21: "fogo_fatuo", 25: "fumaca_e_espelhos",
          29: "rasante_ressonante", 33: "luz_apagada", 37: "gc031o004", 41: "truque_trocado", 44: "G144", 47: "G101", 50: "gc031o005"},
         ["G002", "G005", "G013", "G131", "vulto_na_janela", "vela_soprada", "troco_no_escuro", "G085", "G090", "G091", "gc019a007",
          "G087", "G098", "G136", "G141"]),
    # um golpe físico de cada outro elemento com os Mestres: ele aprendeu com todos. Nenhum golpe dele cura
    32: (["garra_afiada", "concentracao", "gc032o003", "gc032o004", "gc032o005"],
         {5: "G043", 9: "G086", 13: "impacto_blindado", 17: "gc032o003", 21: "G054", 25: "G098", 29: "gc020a003", 33: "gc020a011",
          37: "gc032o004", 41: "gc020a006", 44: "guarda_do_tatu", 47: "gc020a009", 50: "gc032o005"},
         ["G002", "G016", "G030", "G058", "G072", "espora_de_granizo", "bote_no_breu", "G044", "G046", "G047", "G045", "G053", "G102",
          "N014", "G091"]),
    # fora de propósito: Rasante Ressonante e Instinto de Briga (com a asa acordada bateriam demais), os mágicos, as curas e os outros elementos
    41: (["garra_afiada", "concentracao", "gc041o003", "gc041o004", "gc041o005"],
         {5: "carta_na_manga", 9: "ruido_branco", 13: "gc019a005", 17: "gc041o003", 21: "G099", 25: "G087", 29: "espora_de_granizo",
          33: "bote_no_breu", 37: "gc041o004", 41: "luz_apagada", 44: "fumaca_e_espelhos", 47: "G090", 50: "gc041o005"},
         ["cai_a_noite", "truque_trocado", "primeira_neve", "espelho_de_gelo", "inverno_nos_ossos", "G085", "G091", "G088", "G089", "G094",
          "G141", "G136", "G100", "G098", "guarda_do_tatu"]),
    # os galetos do mar
    42: (["garra_afiada", "concentracao", "gc042o003", "gc042o004", "gc042o005"],
         {5: "G043", 9: "G016", 13: "G054", 17: "gc042o003", 21: "G017", 25: "N007", 29: "impacto_blindado", 33: "G026", 37: "gc042o004",
          41: "G102", 44: "N013", 47: "G019", 50: "gc042o005"},
         ["G015", "G018", "G044", "G045", "G025", "G053", "G028", "G055", "G056", "N014", "guarda_do_tatu", "G099", "G100", "gc020a003",
          "G089"]),
    43: (["crina_poderosa", "concentracao", "gc043o003", "gc043o004", "gc043o005"],
         {5: "G020", 9: "G021", 13: "N006", 17: "gc043o003", 21: "G022", 25: "G136", 29: "N008", 33: "G027", 37: "gc043o004", 41: "G107",
          44: "G023", 47: "G122", 50: "gc043o005"},
         ["G024", "G025", "G026", "G028", "N007", "G104", "G092", "G093", "G094", "G095", "G097", "G099", "G100", "G141", "G130"]),
    44: (["garra_afiada", "concentracao", "gc044o003", "gc044o004", "gc044o005"],
         {5: "G015", 9: "G086", 13: "G026", 17: "gc044o003", 21: "G016", 25: "guarda_do_tatu", 29: "G018", 33: "N007", 37: "gc044o004",
          41: "G098", 44: "G017", 47: "G089", 50: "gc044o005"},
         ["G019", "N005", "N006", "G025", "G027", "G028", "G122", "G087", "G088", "G091", "G101", "gc019a012", "gc019a005",
          "elo_regenerativo", "G104"]),
    45: (["garra_afiada", "concentracao", "gc045o003", "gc045o004", "gc045o005"],
         {5: "G043", 9: "G016", 13: "G091", 17: "gc045o003", 21: "N005", 25: "G054", 29: "G045", 33: "G101", 37: "gc045o004", 41: "G018",
          44: "G046", 47: "N015", 50: "gc045o005"},
         ["G015", "G017", "G019", "G044", "G047", "G025", "G026", "G053", "G055", "G116", "G124", "G087", "G090", "G098", "G141"]),
    46: (["garra_afiada", "concentracao", "gc046o003", "gc046o004", "gc046o005"],
         {5: "G015", 9: "G087", 13: "espelho_de_gelo", 17: "gc046o003", 21: "G017", 25: "primeira_neve", 29: "espora_de_granizo", 33: "G026",
          37: "gc046o004", 41: "G091", 44: "N005", 47: "inverno_nos_ossos", 50: "gc046o005"},
         ["G016", "G018", "G019", "G027", "G028", "N007", "G025", "G088", "G089", "G098", "guarda_do_tatu", "G099", "G100", "gc019a005",
          "gc019a007"]),
    47: (["crina_poderosa", "concentracao", "gc047o003", "gc047o004", "gc047o005"],
         {5: "G076", 9: "G020", 13: "G084", 17: "gc047o003", 21: "G021", 25: "G025", 29: "G077", 33: "G083", 37: "gc047o004", 41: "G078",
          44: "G103", 47: "G023", 50: "gc047o005"},
         ["G022", "G024", "N008", "G026", "G028", "N007", "G107", "G079", "G080", "G081", "G110", "G139", "G132", "G092", "G097"]),
    48: (["garra_afiada", "concentracao", "gc048o003", "gc048o004", "gc048o005"],
         {5: "carta_na_manga", 9: "G016", 13: "ruido_branco", 17: "gc048o003", 21: "N005", 25: "bote_no_breu", 29: "N006",
          33: "fumaca_e_espelhos", 37: "gc048o004", 41: "rasante_ressonante", 44: "G018", 47: "luz_apagada", 50: "gc048o005"},
         ["cai_a_noite", "truque_trocado", "G017", "G019", "G022", "G023", "G015", "G026", "G122", "vela_soprada", "vulto_na_janela", "G085",
          "G091", "G101", "G141"]),
    # provisórias, até a ficha do dono
    49: (["crina_poderosa", "concentracao", "gc049o003", "gc049o004", "gc049o005"],
         {5: "lasca_de_gelo", 9: "G020", 13: "G026", 17: "gc049o003", 21: "sopro_polar", 25: "primeira_neve", 29: "G021", 33: "G028",
          37: "gc049o004", 41: "avalanche", 44: "G023", 47: "inverno_nos_ossos", 50: "gc049o005"},
         ["estalactite", "espelho_de_gelo", "espora_de_granizo", "G022", "G024", "N008", "G025", "G027", "N007", "G104", "G107", "G097", "G099",
          "G093", "G100"]),
    50: (["garra_afiada", "concentracao", "gc050o003", "gc050o004", "gc050o005"],
         {5: "G001", 9: "G015", 13: "G012", 17: "gc050o003", 21: "G016", 25: "G011", 29: "G002", 33: "G098", 37: "gc050o004", 41: "N005",
          44: "G004", 47: "G018", 50: "gc050o005"},
         ["G003", "G005", "G017", "G019", "G025", "G013", "G106", "N001", "N006", "G026", "G087", "G091", "G101", "G141", "G119"]),
    51: (["garra_afiada", "concentracao", "gc051o003", "gc051o004", "gc051o005"],
         {5: "carta_na_manga", 9: "G001", 13: "ruido_branco", 17: "gc051o003", 21: "bote_no_breu", 25: "G013", 29: "G002", 33: "cai_a_noite",
          37: "gc051o004", 41: "luz_apagada", 44: "G004", 47: "G101", 50: "gc051o005"},
         ["vela_soprada", "troco_no_escuro", "vulto_na_janela", "fumaca_e_espelhos", "truque_trocado", "G005", "G009", "N004", "G007", "G011",
          "G012", "G003", "G098", "G136", "G141"]),
    52: (["garra_afiada", "concentracao", "gc052o003", "gc052o004", "gc052o005"],
         {5: "G015", 9: "ruido_branco", 13: "G016", 17: "gc052o003", 21: "bote_no_breu", 25: "N006", 29: "N005", 33: "G017",
          37: "gc052o004", 41: "fumaca_e_espelhos", 44: "luz_apagada", 47: "G019", 50: "gc052o005"},
         ["cai_a_noite", "truque_trocado", "carta_na_manga", "rasante_ressonante", "vulto_na_janela", "G018", "G022", "G025", "G026", "G027",
          "G122", "G085", "G091", "G101", "G141"]),
}


def com_as_fichas_do_dono(especies, golpes, aprendizado):
    """Os atributos, os golpes e a grade dos seis. Pode rodar de novo à vontade. Os números dos golpes são da revisão."""
    novos = {e["numero"] for e in SO_DAS_FICHAS}
    especies = sorted([e for e in especies if e["numero"] not in novos] + SO_DAS_FICHAS, key=lambda e: e["numero"])
    for e in especies:
        if e["numero"] in ATRIBUTOS_DO_DONO:
            assert sum(ATRIBUTOS_DO_DONO[e["numero"]].values()) == sum(e["atributos_nivel_50"].values()), e["nome"]
            e["atributos_nivel_50"] = ATRIBUTOS_DO_DONO[e["numero"]]
    fichas = {}
    for i in [i for l in aprendizado.values() for i in l] + golpes:
        if i["id"] not in GOLPES_DAS_FICHAS:
            fichas.setdefault(i["id"], i)
    campos = ("id", "nome", "elemento", "categoria", "poder", "energia", "descricao", "efeito", "estado", "chance_estado", "efeito_nucleo")

    def ficha(gid):
        if gid in GOLPES_DAS_FICHAS:
            nome, elemento, categoria = GOLPES_DAS_FICHAS[gid]
            return {**dict.fromkeys(campos), "id": gid, "nome": nome, "elemento": elemento, "categoria": categoria, "efeito_nucleo": {}, "banco": None}
        return {**{k: fichas[gid].get(k) for k in campos}, "banco": fichas[gid].get("banco")}

    golpes = [g for g in golpes if g["especie"] not in GRADE_DAS_FICHAS]
    for n, (originais, por_nivel, mestre) in GRADE_DAS_FICHAS.items():
        niveis = [(1, g) for g in originais[:2]] + sorted(por_nivel.items())
        aprendizado[str(n)] = [{**ficha(g), "exclusivo": g.startswith(f"gc{n:03d}"), "metodo": "nivel", "nivel": nivel} for nivel, g in niveis] + [
            {**ficha(g), "exclusivo": False, "metodo": "mestre"} for g in mestre]
        # os de Escuridão que o Alvorante ganhou por ser do elemento vêm além dos 30 da ficha (com_os_de_escuridao)
        extras = ("bote_no_breu", "luz_apagada", "ruido_branco", "vela_soprada", "troco_no_escuro") if n in DE_ESCURIDAO else ()
        resto = [g for _, g in niveis if g not in originais] + [g for g in mestre if g not in extras]
        assert len(originais) + len(resto) == 30, n
        for grupo, ids in (("original", originais), ("aprendivel", resto)):
            # do #042 em diante os golpes não são do dono: os Comuns e Raros ele deixou por nossa conta, e a ficha dos outros três ainda vem
            golpes += [{"especie": n, "grupo": grupo, "posicao": p + 1, **ficha(g), "status": "FICHA_DO_DONO" if n < 42 else "PROVISORIO"} for p, g in enumerate(ids)]
    return especies, sorted(golpes, key=lambda g: g["especie"])


# ================================================================ AS PRIMEIRAS FORMAS (28/12/2026): só os modelos são do dono
# Ele aprovou o modelo, o nome e o elemento dos oito (três na V2, cinco na V1). A ficha ainda não veio: até lá, cada um é a forma adulta em ponto pequeno, por
# conta e sem nada inventado. Atributos: 60%, de 5 em 5. Peso: a metade. Golpes: os mesmos, menos os três que são só do adulto. Mora
# onde ele mora e é mais raro no mato (resposta do dono de 28/12). Sem passiva e sem hábito. Quando a ficha chegar, ela entra em
# SO_DAS_FICHAS e em GRADE_DAS_FICHAS, e a linha dela sai daqui.
PRIMEIRAS_FORMAS = [(33, "cinerim", "Cinerim", "pirococo"), (34, "marulino", "Marulino", "cocorrego"), (35, "oleana", "Oleana", "esporoco"),
                    (36, "dunico", "Dunico", "cocorak"), (37, "ventisco", "Ventisco", "cocorion"), (38, "trovim", "Trovim", "cocorvolt"),
                    (39, "cisneve", "Cisneve", "cisnevao"), (40, "corvino", "Corvino", "corveu")]
CHANCE_NO_MATO = 0.1
SEM_PASSIVA = ("Ainda pequeno", "A passiva dele chega quando ele evolui, no nível 20.")


def com_as_primeiras_formas(especies, golpes, aprendizado, habitats):
    """As oito, tiradas da forma adulta de cada uma. Pode rodar de novo à vontade."""
    delas = {n for n, *_ in PRIMEIRAS_FORMAS}
    especies = [e for e in especies if e["numero"] not in delas]
    golpes = [g for g in golpes if g["especie"] not in delas]
    por_id = {e["id"]: e for e in especies}
    for n, id_, nome, adulta in PRIMEIRAS_FORMAS:
        a = por_id[adulta]
        especies.append({
            "numero": n, "id": id_, "nome": nome, "raridade": primeiras_formas.RARIDADE, "elementos": list(a["elementos"]), "forma_adulta": adulta,
            "atributos_nivel_50": primeiras_formas.na_proporcao(a["atributos_nivel_50"], primeiras_formas.base(especies)),
            "peso_kg": round(a["peso_kg"] / 2, 1), "passiva": SEM_PASSIVA[0], "passiva_descricao": SEM_PASSIVA[1],
            "ala_principal": a["ala_principal"], "ala_secundaria": None, "probabilidade_macho": a["probabilidade_macho"]})
        so_dele = {i["id"] for i in aprendizado[str(a["numero"])] if i["exclusivo"]}
        assert len(so_dele) == 3, adulta
        aprendizado[str(n)] = [dict(i) for i in aprendizado[str(a["numero"])] if i["id"] not in so_dele]
        golpes += [{**g, "especie": n, "status": "PROVISORIO"} for g in golpes if g["especie"] == a["numero"] and g["id"] not in so_dele]
        casa = habitats[adulta]
        habitats[id_] = {**casa, "descricao": f"Primeira forma d{'a' if a['probabilidade_macho'] == 0 else 'o'} {a['nome']}: mora nos mesmos lugares e é "
                         "mais difícil de achar.", "chance": CHANCE_NO_MATO}
    return especies, sorted(golpes, key=lambda g: g["especie"])


def main():
    especies = ler("especies.json")
    lista = [e for e in especies["especies"] if e["numero"] != 24]
    for e in lista:
        if e["numero"] in PASSIVAS:
            e["passiva_descricao"] = PASSIVAS[e["numero"]]
        if e["numero"] == 23:
            e["id"], e["nome"], e["elementos"] = "quetzalcoco", "Quetzalcocó", ["Ar", "Planta"]
    lista.append(WUKOCO)
    especies["especies"] = sorted(lista, key=lambda e: e["numero"])
    gravar("especies.json", especies)

    elementos = ler("elementos.json")
    gravar("elementos.json", com_gelo_e_escuridao(sem_nexo(elementos)))

    ataques, suportes = ler("ataques.json"), ler("suportes.json")
    golpes, aprendizado = ler("golpes.json"), ler("aprendizado.json")
    todos = golpes["golpes"] + [i for l in aprendizado["especies"].values() for i in l]
    ataques["golpes"].update(ATAQUES)
    for i, regras in ATAQUES_GERAIS.items():
        texto = next(g["descricao"] for g in todos if g["id"] == i)
        ataques["golpes"][i] = {"nome": regras["nome"], "texto": texto, **regras}
    suportes["golpes"].update(SUPORTES)
    gravar("ataques.json", ataques)
    gravar("suportes.json", suportes)

    # a descrição que o jogador lê é o que o golpe faz no jogo
    for g in todos:
        if g["id"] in SUPORTES:
            g["descricao"] = SUPORTES[g["id"]]["texto"]
    textos = {**ataques["golpes"], **suportes["golpes"]}
    por_id = {}
    for g in golpes["golpes"]:
        if g["especie"] < 23 and g["id"]:
            por_id.setdefault(g["id"], g)
    novos = []
    for g in golpes["golpes"]:
        if g["especie"] == 24 or (g["especie"] == 23 and g["grupo"] == "original"):
            continue
        if g["especie"] == 23:  # aprendíveis: a mesma ficha das outras espécies (vinham sem categoria nem números)
            g = {**por_id[g["id"]], "especie": 23, "grupo": "aprendivel", "posicao": g["posicao"]}
        elif g["grupo"] == "original" and g["id"] in textos and g["especie"] in (19, 20, 21, 22):
            g["descricao"] = textos[g["id"]]["texto"]
        novos.append(g)
    novos += [golpe(23, i + 1, b, textos, "OFICIAL_DOCUMENTAL") for i, b in enumerate(ORIGINAIS_023)]
    novos += [golpe(24, i + 1, b, textos, "FICHA_DO_DONO") for i, b in enumerate(ORIGINAIS_024)]
    novos += [{**por_id[i], "especie": 24, "grupo": "aprendivel", "posicao": n + 1} for n, i in enumerate(APRENDIVEIS_024)]
    ordem = {"original": 0, "aprendivel": 1}
    novos.sort(key=lambda g: (g["especie"], ordem[g["grupo"]], g["posicao"]))
    golpes["golpes"] = novos
    gravar("golpes.json", golpes)

    # grade de aprendizado de #013 a #024, com a ficha de cada golpe
    grades = json.loads((Path(__file__).parent / "grade_013_018_023.json").read_text(encoding="utf-8"))
    grades |= {str(n): grade_provisoria(n, [g for g in novos if g["especie"] == n]) for n in GRADE_PROVISORIA}
    for numero, itens in grades.items():
        # sem o " v2" do banco: a revisão do combate tirou essa marca do nome que aparece no jogo
        ficha = {g["nome"].removesuffix(" v2"): g for g in novos if g["especie"] == int(numero)}
        # rodando de novo depois da revisão do combate: os números de origem ("banco") continuam os mesmos
        origem = {i["id"]: i["banco"] for i in aprendizado["especies"].get(numero, []) if "banco" in i}
        lista = []
        for i in itens:
            g = ficha[i["nome"].removesuffix(" v2")]
            item = {k: g.get(k) for k in ("id", "nome", "elemento", "categoria", "poder", "energia", "descricao", "efeito", "estado",
                                          "chance_estado", "efeito_nucleo")}
            item["exclusivo"] = g["grupo"] == "original" and sum(x["id"] == g["id"] for x in novos) == 1
            item["metodo"] = "nivel" if i["metodo"] == "nivel" else "mestre"
            if i["metodo"] == "nivel":
                item["nivel"] = i["nivel"]
            if g["id"] in origem:
                item["banco"] = origem[g["id"]]
            lista.append(item)
        assert len(lista) == 30, numero
        aprendizado["especies"][numero] = lista
    com_os_de_escuridao(especies["especies"], novos, aprendizado["especies"])
    especies["especies"], novos = com_as_fichas_do_dono(especies["especies"], novos, aprendizado["especies"])
    habitats = ler("habitats.json")
    habitats["especies"].update(HABITATS)
    especies["especies"], novos = com_as_primeiras_formas(especies["especies"], novos, aprendizado["especies"], habitats["especies"])
    golpes["golpes"] = novos
    aprendizado["especies"] = dict(sorted(aprendizado["especies"].items(), key=lambda e: int(e[0])))
    gravar("aprendizado.json", aprendizado)
    gravar("golpes.json", golpes)
    gravar("especies.json", especies)

    habitats["_campos"]["encontro"] = ("se existir, a espécie não chega de visita: é encontro raro, sorteado por minuto perto de "
                                       "cada jogador. chance_por_minuto; clima (tempestade, chuva, limpo); na_agua; unico (um por "
                                       "mundo, vai embora um tempo depois); exige_elementos (quantos dos 6 no bando); exige_nivel (o "
                                       "maior do bando). Com clima fim_da_tempestade, o sorteio é um só, quando a tempestade "
                                       "termina (chance_por_tempestade)")
    gravar("habitats.json", habitats)
    from collections import Counter
    conta = Counter(g["especie"] for g in novos)
    assert all(conta[n] == 30 for n in range(1, 25)), conta
    print(len(especies["especies"]), "espécies,", len(novos), "golpes,", len(habitats["especies"]), "habitats")


if __name__ == "__main__":
    main()
