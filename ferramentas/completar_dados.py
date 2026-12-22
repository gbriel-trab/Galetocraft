"""Completa os dados de jogo das 24 espécies (galetocraft_dados/*.json).

O banco vigente exportado para o mod (rev. 3) não trazia os golpes do #023, a grafia nova "Quetzalcocó", nem nada do
#024; os golpes de quem ainda não estava no jogo não tinham efeito; e a grade de aprendizado parava no #012. Este script
escreve essas partes por cima dos JSON. Pode rodar de novo à vontade (o resultado é o mesmo) e deve rodar DEPOIS de
exportar_dados_jogo.py, exportar_aprendizado.py e exportar_suportes.py, que recriam os arquivos.

Origem de cada parte:
- #019 a #022: textos oficiais dos golpes e das passivas (banco, gc161); os números que o balanceamento de 29/11/2026
  mudou ficam como estão.
- #023: ficha V2 de 16/11/2026 (golpes originais homologados e passiva Soberania dos Ventos Eternos).
- suportes e ataques compartilhados sem efeito no jogo: textos oficiais do banco, com os números de lá (sem balancear). O
  que o combate de 1 contra 1 não comporta foi adaptado e está marcado com "adaptado".
- grade de #013 a #018 e #023: proposta de aprendizado aprovada (ferramentas/grade_013_018_023.json).
- habitats de #019 a #023: tabela B2 e item H das decisões de 18/11/2026.
- #024 Wukocó: PROPOSTA PROVISÓRIA (não existe ficha dele). Elementos, atributos, passiva, golpes, peso e habitat
  esperam a aprovação do dono; tudo está na seção WUKOCÓ, no fim deste arquivo.

Uso: python3 ferramentas/completar_dados.py
"""
import json
from pathlib import Path

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados"


def ler(nome):
    return json.loads((DADOS / nome).read_text(encoding="utf-8"))


def gravar(nome, dados):
    """Mesmo formato dos arquivos exportados, para o git mostrar só o que mudou."""
    fim = "\n" if nome in ("habitats.json", "aprendizado.json") else ""
    (DADOS / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=1) + fim, encoding="utf-8")


# ---------------------------------------------------------------- passivas (texto curto, o que o jogo faz)
PASSIVAS = {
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
    "gc023o005": {"nome": "Ascensão do Nexo",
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


def atq(nome, **regras):
    return {"nome": nome, **regras}


def energia(alvo, quanto, **se):
    return {"tipo": "energia", "alvo": alvo, "quanto": quanto, **({"se": se} if se else {})}


def se(efeito, **cond):
    return {**efeito, "se": cond}


# os textos destes ataques já estão certos no banco: aqui só entra a regra. Ficam de fora as condições de peso (o jogo não
# varia o peso dos galetos): G031, G051, N013 e N017 valem o poder nominal.
ATAQUES_GERAIS = {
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
    {"id": "gc023o005", "nome": "Ascensão do Nexo", "elemento": "Nexo", "categoria": "magico", "poder": 40, "energia": 60},
]

# ---------------------------------------------------------------- habitats (18/11/2026, tabela B2 e item H)
# (21/11/2026: o dono pediu 1 ou 2 lugares por galeto)
# "encontro": não entra na lista de animais do bioma. O jogo sorteia por minuto, perto de cada jogador, quando o clima e o
# horário batem (br.galetocraft.spawn.Encontros).
HABITATS = {
    "renacoco": {
        "descricao": "Ave das três chamas: vive no Nether, entre almas e basalto. Encontro raro.",
        "biomas": ["minecraft:soul_sand_valley", "minecraft:basalt_deltas"], "peso": 1, "grupo": [1, 1], "chance": 1.0,
        "horario": "qualquer", "ceu_aberto": False, "perto_de_agua": 0, "distancia_minima_mesma_especie": 160,
        "encontro": {"chance_por_minuto": 0.06}},
    "frankoco": {
        "descricao": "Remendado por um raio: aparece em montanhas e planaltos, só durante tempestades.",
        "biomas": ["#minecraft:is_mountain", "minecraft:savanna_plateau"],
        "peso": 1, "grupo": [1, 1], "chance": 1.0, "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0,
        "distancia_minima_mesma_especie": 128, "encontro": {"chance_por_minuto": 0.2, "clima": "tempestade"}},
    "cabacoco": {
        "descricao": "A cabana que anda: ronda a floresta escura e o Jardim Pálido à noite.",
        "biomas": ["minecraft:dark_forest", "minecraft:pale_garden"], "peso": 4, "grupo": [1, 1], "chance": 0.35,
        "horario": "noite", "ceu_aberto": False, "perto_de_agua": 0, "distancia_minima_mesma_especie": 96},
    "sirenoco": {
        "descricao": "Cantora das marés: ouvida no oceano, à noite e com chuva. Encontro raro.",
        "biomas": ["#minecraft:is_ocean", "#minecraft:is_beach"], "peso": 1, "grupo": [1, 1], "chance": 1.0,
        "horario": "noite", "ceu_aberto": True, "perto_de_agua": 12, "distancia_minima_mesma_especie": 160,
        "encontro": {"chance_por_minuto": 0.15, "clima": "chuva", "na_agua": True}},
    "quetzalcoco": {
        "descricao": "Lendário único no mundo: desce sobre selvas e montanhas na tempestade, para quem já tem galetos dos "
                     "6 elementos.",
        "biomas": ["#minecraft:is_jungle", "#minecraft:is_mountain"], "peso": 1, "grupo": [1, 1], "chance": 1.0,
        "horario": "qualquer", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 0,
        "encontro": {"chance_por_minuto": 0.002, "clima": "tempestade", "unico": True, "nivel": 70, "exige_elementos": 6}},
}

# ================================================================ WUKOCÓ (#024): PROPOSTA PROVISÓRIA, sem ficha oficial
WUKOCO = {
    "numero": 24, "id": "wukoco", "nome": "Wukocó", "raridade": "Mítico", "elementos": ["Ar", "Terra"],
    # 550 pontos no nível 50, o total dos Míticos
    "atributos_nivel_50": {"ataque_fisico": 135, "ataque_magico": 45, "defesa_fisica": 85, "defesa_magica": 70, "hp": 105,
                           "velocidade": 110},
    "peso_kg": 24.0, "passiva": "Bastão que Cresce",
    "passiva_descricao": "Cada golpe físico que acerta faz o bastão crescer: +5% de dano físico (até +20%). Volta ao tamanho "
                         "normal ao sair de campo.",
    "ala_principal": None, "ala_secundaria": None, "probabilidade_macho": 0.5,
}
ORIGINAIS_024 = [
    GARRA, CONCENTRACAO,
    {"id": "gc024o003", "nome": "Giro do Bastão Dourado", "elemento": "Terra", "categoria": "fisico", "poder": 85, "energia": 40,
     "estado": "Tontura", "chance_estado": 0.2},
    {"id": "gc024o004", "nome": "Salto da Nuvem Dourada", "elemento": "Ar", "categoria": "fisico", "poder": 75, "energia": 35},
    {"id": "gc024o005", "nome": "Queda da Montanha", "elemento": "Terra", "categoria": "fisico", "poder": 115, "energia": 70},
]
ATAQUES |= {
    "gc024o003": {"nome": "Giro do Bastão Dourado", "texto": "Gira o bastão: 20% de chance de Tontura."},
    "gc024o004": {"nome": "Salto da Nuvem Dourada",
                  "texto": "Cai da nuvem: age antes do adversário e ganha +15 de esquiva por 2 ações.",
                  "prioridade": True,
                  "apos_dano": [{"tipo": "mod", "alvo": "proprio", "acoes": 2, "esquiva": 15}]},
    "gc024o005": {"nome": "Queda da Montanha", "texto": "O bastão desce como uma montanha: +20% de dano contra alvo Tonto.",
                  "dano_extra": [{"se": {"alvo_estado": "Tontura"}, "pct": 20}]},
}
HABITATS["wukoco"] = {
    "descricao": "Rei da nuvem dourada: cruza picos e bambuzais em dias de céu limpo. Encontro raro.",
    "biomas": ["#minecraft:is_mountain", "minecraft:bamboo_jungle"], "peso": 1, "grupo": [1, 1], "chance": 1.0,
    "horario": "dia", "ceu_aberto": True, "perto_de_agua": 0, "distancia_minima_mesma_especie": 160,
    "encontro": {"chance_por_minuto": 0.03, "clima": "limpo"}}
# 25 aprendíveis: 10 de Ar, 9 de Terra e 6 de fora, todos do catálogo que já existe (na proporção dos outros de 2 elementos)
APRENDIVEIS_024 = ["G057", "G058", "G059", "G060", "G061", "G067", "G068", "G070", "G105", "G118",
                   "G043", "G044", "G045", "G046", "G047", "G053", "G054", "G111", "N013",
                   "G086", "G088", "G099", "G087", "G002", "G072"]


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


def main():
    especies = ler("especies.json")
    lista = [e for e in especies["especies"] if e["numero"] != 24]
    for e in lista:
        if e["numero"] in PASSIVAS:
            e["passiva_descricao"] = PASSIVAS[e["numero"]]
        if e["numero"] == 23:
            e["id"], e["nome"] = "quetzalcoco", "Quetzalcocó"
    lista.append(WUKOCO)
    especies["especies"] = sorted(lista, key=lambda e: e["numero"])
    gravar("especies.json", especies)

    elementos = ler("elementos.json")
    if "eficacia_final_quetzacoco" in elementos:
        elementos = {("eficacia_final_quetzalcoco" if k == "eficacia_final_quetzacoco" else k): v for k, v in elementos.items()}
        gravar("elementos.json", elementos)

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
    novos += [golpe(24, i + 1, b, textos, "PROPOSTA_PROVISORIA") for i, b in enumerate(ORIGINAIS_024)]
    novos += [{**por_id[i], "especie": 24, "grupo": "aprendivel", "posicao": n + 1} for n, i in enumerate(APRENDIVEIS_024)]
    ordem = {"original": 0, "aprendivel": 1}
    novos.sort(key=lambda g: (g["especie"], ordem[g["grupo"]], g["posicao"]))
    golpes["golpes"] = novos
    gravar("golpes.json", golpes)

    # grade de aprendizado de #013 a #018 e #023, com a ficha de cada golpe
    for numero, itens in json.loads((Path(__file__).parent / "grade_013_018_023.json").read_text(encoding="utf-8")).items():
        ficha = {g["nome"]: g for g in novos if g["especie"] == int(numero)}
        lista = []
        for i in itens:
            g = ficha[i["nome"]]
            item = {k: g.get(k) for k in ("id", "nome", "elemento", "categoria", "poder", "energia", "descricao", "efeito", "estado",
                                          "chance_estado", "efeito_nucleo")}
            item["exclusivo"] = g["grupo"] == "original" and sum(x["id"] == g["id"] for x in novos) == 1
            item["metodo"] = "nivel" if i["metodo"] == "nivel" else "mestre"
            if i["metodo"] == "nivel":
                item["nivel"] = i["nivel"]
            lista.append(item)
        assert len(lista) == 30, numero
        aprendizado["especies"][numero] = lista
    aprendizado["especies"] = dict(sorted(aprendizado["especies"].items(), key=lambda e: int(e[0])))
    gravar("aprendizado.json", aprendizado)

    habitats = ler("habitats.json")
    habitats["especies"].update(HABITATS)
    habitats["_campos"]["encontro"] = ("se existir, a espécie não entra na lista de animais do bioma: o jogo sorteia por minuto, "
                                       "perto de cada jogador. chance_por_minuto; clima (tempestade, chuva, limpo); na_agua; unico "
                                       "(um por mundo, vai embora com a tempestade); nivel; exige_elementos (quantos dos 6 no bando)")
    gravar("habitats.json", habitats)
    from collections import Counter
    conta = Counter(g["especie"] for g in novos)
    assert all(conta[n] == 30 for n in range(1, 25)), conta
    print(len(especies["especies"]), "espécies,", len(novos), "golpes,", len(habitats["especies"]), "habitats")


if __name__ == "__main__":
    main()
