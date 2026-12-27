"""Efeitos dos golpes de suporte e dos campos (climas e santuários) para a Rinha.

Gera, em galetocraft/src/main/resources/galetocraft_dados/:
  campos.json    climas e santuários, lidos do banco vigente (environmental_fields + regras universais)
  suportes.json  efeito estruturado de cada golpe de suporte (e do Revide das Marés)

O banco descreve os efeitos dos suportes só em texto (efeito_canonico_para_integracao). A tradução para efeitos
estruturados está na tabela EFEITOS abaixo, golpe a golpe, com os números do texto. Cada entrada guarda um trecho do
texto ("confere"): se o banco mudar a descrição, o exportador avisa "REVER" e a entrada precisa ser conferida de novo.

Desde o grande balanceamento (29/11) os golpes dos galetos do jogo vêm de ferramentas/balanceamento.py (efeitos e
regras novos); as tabelas EFEITOS e ATAQUES abaixo ficam para os golpes que o balanceamento não cobre (espécies que
ainda não estão no jogo).

Uso: python ferramentas/exportar_suportes.py
"""
import json
import sqlite3
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
BANCO = Path(r"C:/Users/rafae/Desktop/Galetocraft_Acervo/base/Galetocraft/Base_Atual/Galetocraft.sqlite")
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
sys.path.insert(0, str(RAIZ / "ferramentas"))
import balanceamento  # noqa: E402  grande balanceamento (29/11): os golpes dele vêm de lá, não das tabelas abaixo
ESPECIES_NO_JOGO = [1, 2, 3, 4, 5]

ATR = {"ATF": "ATAQUE_FISICO", "ATM": "ATAQUE_MAGICO", "DFF": "DEFESA_FISICA", "DFM": "DEFESA_MAGICA", "VEL": "VELOCIDADE"}


def atrs(**kw):
    return {ATR[k]: v for k, v in kw.items()}


def mod(alvo, acoes, **kw):
    """Bônus (+) ou redutor (−) de atributo em %, por N ações do afetado (0 = até sair de campo)."""
    return {"tipo": "mod", "alvo": alvo, "acoes": acoes, "atributos": atrs(**kw)}


def campo(cid, se_substituir=None, entao=None):
    e = {"tipo": "campo", "campo": cid}
    if se_substituir:
        e["se_substituir"] = se_substituir
        e["entao"] = entao
    return e


# Tradução de cada texto do banco. "falta" lista a parte do texto que ainda não tem como existir no jogo.
EFEITOS = {
    # ---------------------------------------------------------------- invocam clima ou santuário
    "G011": {"confere": "Invoca Ensolarado por 4 rodadas",
             "efeitos": [campo("ensolarado", "chuva", [mod("proprio", 1, DFM=10)])]},
    "G067": {"confere": "Invoca Ventania por 4 rodadas",
             "efeitos": [campo("ventania", "tempestade_areia", [mod("proprio", 1, VEL=10)])]},
    "G025": {"confere": "Invoca Chuva por 4 rodadas",
             "efeitos": [campo("chuva", "ensolarado", [{"tipo": "cura", "alvo": "proprio", "fracao": 0.08}])]},
    "G053": {"confere": "Invoca Tempestade de Areia por 4 rodadas",
             "efeitos": [campo("tempestade_areia", "ventania", [mod("proprio", 1, DFF=10)])]},
    "G039": {"confere": "Invoca Santuário das Raízes por 4 rodadas",
             "efeitos": [campo("santuario_raizes")],
             "falta": "a redução de 10% na entrada por troca com armadilha inimiga"},

    # ---------------------------------------------------------------- bônus no próprio galeto
    "G104": {"confere": "Eleva Defesa Mágica própria em 20% por 2 ações",
             "efeitos": [dict(mod("proprio", 2, DFM=20), protege_afogamento=10)]},
    "G102": {"confere": "Eleva Defesa Física do usuário em 22% por 2 ações",
             "efeitos": [mod("proprio", 2, DFF=22)],
             "falta": "a parte do peso acima de 120% (o jogo ainda não tem peso na Rinha)"},
    "G109": {"confere": "Eleva as duas Defesas próprias em 18% por 2 ações",
             "efeitos": [dict(mod("proprio", 2, DFF=18, DFM=18), ignora_reducao_sob="santuario_raizes")]},
    "O01404": {"confere": "Eleva Defesa Física em 25% e Defesa Mágica em 10%",
               "efeitos": [dict(mod("proprio", 2, DFF=25, DFM=10), conta_ativacao=True)]},
    "G116": {"confere": "Eleva Ataque Físico próprio em 35% por 1 ação",
             "efeitos": [mod("proprio", 1, ATF=35, DFM=-12)]},
    "G103": {"confere": "Concede +25% Ataque Mágico por 1 ação",
             "efeitos": [mod("proprio", 1, ATM=25)],
             "falta": "a energia extra sob o Santuário dos Raios"},
    "G143": {"confere": "+50% de Defesa Física e +50% de Defesa Mágica do usuário até sair de campo",
             "efeitos": [mod("proprio", 0, DFF=50, DFM=50)]},
    "G105": {"confere": "Concede +22% Velocidade por 2 ações",
             "efeitos": [dict(mod("proprio", 2, VEL=22),
                              ao_esquivar={"remove": True, "mod": mod("proprio", 1, DFF=12)})]},
    "G108": {"confere": "Eleva Ataque Físico em 18% e Velocidade em 15% por 2 ações",
             "efeitos": [dict(mod("proprio", 2, ATF=18, VEL=15),
                              ao_esquivar={"remove_atributos": [ATR["VEL"]], "cura": 0.06})]},
    "G099": {"confere": "Eleva Velocidade do usuário em 15% por 2 ações",
             "efeitos": [dict(mod("proprio", 2, VEL=15), se_estado_proprio="Paralisia",
                              entao=mod("proprio", 1, DFF=10))]},
    "G068": {"confere": "+8 pontos percentuais de esquiva",
             "efeitos": [dict(mod("proprio", 2), esquiva=8, ao_esquivar={"energia": 12})]},

    # bônus que exigem clima ou santuário
    "G119": {"confere": "Exige Ensolarado ativo; eleva Ataque Físico e Ataque Mágico em 28% por 1 ação",
             "exige": {"clima": "ensolarado"},
             "efeitos": [dict(mod("proprio", 1, ATF=28, ATM=28), recuo_hp=0.08)]},
    "G117": {"confere": "Exige Ensolarado ativo; concede +30% às duas Defesas por 2 ações",
             "exige": {"clima": "ensolarado"},
             "efeitos": [dict(mod("proprio", 2, DFF=30, DFM=30), bloqueia_estado="Queimadura")]},
    "G114": {"confere": "Exige Ventania ativa; concede +25% Velocidade e +15% Ataque Físico por 2 ações",
             "exige": {"clima": "ventania"},
             "efeitos": [mod("proprio", 2, VEL=25, ATF=15)],
             "falta": "ignorar 10% dos bônus de Defesa Física adversária no segundo acerto"},
    "G118": {"confere": "Exige Ventania ativa; eleva Velocidade em 35% e Defesa Mágica em 15% por 2 ações",
             "exige": {"clima": "ventania"},
             "efeitos": [dict(mod("proprio", 2, VEL=35, DFM=15),
                              ao_esquivar={"remove_atributos": [ATR["VEL"]], "energia": 15})]},
    "G113": {"confere": "Exige Santuário das Raízes ativo; concede +22% Ataque Mágico e +15% Defesa Física",
             "exige": {"santuario": "santuario_raizes"},
             "efeitos": [mod("proprio", 2, ATM=22, DFF=15)],
             "falta": "o teto da próxima cura própria"},
    "G111": {"confere": "Exige Tempestade de Areia ativa; concede +25% Defesa Física e +15% Defesa Mágica",
             "exige": {"clima": "tempestade_areia"},
             "efeitos": [mod("proprio", 2, DFF=25, DFM=15)],
             "falta": "a proteção da energia contra armadilhas"},

    # ---------------------------------------------------------------- redutores no adversário
    "G013": {"confere": "Reduz Ataque Físico do alvo em 12% por suas 2 próximas ações",
             "efeitos": [dict(mod("alvo", 2, ATF=-12), se_estado_alvo="Queimadura", entao=mod("alvo", 2, ATF=-18))]},
    "G133": {"confere": "Reduz Defesa Mágica do alvo em 18% por 2 ações",
             "efeitos": [mod("alvo", 2, DFM=-18),
                         {"tipo": "cura", "alvo": "proprio", "fracao": 0.05, "so_sob": "santuario_raizes"}]},
    "G121": {"confere": "Reduz Ataque Físico do alvo em 18% por 2 ações",
             "efeitos": [mod("alvo", 2, ATF=-18)],
             "falta": "a penalidade de 25% só no segundo acerto"},
    "G129": {"confere": "Reduz Ataque Mágico do alvo em 18% por 2 ações",
             "efeitos": [mod("alvo", 2, ATM=-18)],
             "falta": "a redução da recuperação de energia sob Ventania"},
    "G131": {"confere": "Exige Ensolarado ativo; reduz Ataque Mágico do alvo em 25% por 1 ação",
             "exige": {"clima": "ensolarado"},
             "efeitos": [dict(mod("alvo", 1, ATM=-25), se_estado_alvo="Queimadura", entao=mod("alvo", 2, ATM=-12))]},
    "G138": {"confere": "Exige Santuário das Raízes ativo; reduz Velocidade do alvo em 22% por 1 ação",
             "exige": {"santuario": "santuario_raizes"},
             "efeitos": [dict(mod("alvo", 1, VEL=-22), acoes_com_armadilha=2)]},
    "G126": {"confere": "Exige Tempestade de Areia ativa; reduz Defesa Física do alvo em 22% por 1 ação",
             "exige": {"clima": "tempestade_areia"},
             "efeitos": [mod("alvo", 1, DFF=-22)],
             "falta": "a duração maior contra alvo acima de 120% do peso"},
    "G128": {"confere": "Exige alvo com estado negativo persistente; reduz Defesa Física em 25% por 1 ação",
             "exige": {"estado_alvo": True},
             "efeitos": [mod("alvo", 1, DFF=-25)],
             "falta": "bloquear a energia recuperada por golpes nessa ação"},
    "G124": {"confere": "Exige alvo com estado negativo persistente; reduz seu Ataque Físico em 25% e Velocidade em 8%",
             "exige": {"estado_alvo": True},
             "efeitos": [mod("alvo", 1, ATF=-25, VEL=-8)]},
    "G123": {"confere": "Exige que alvo tenha executado golpe físico em sua última ação",
             "exige": {"ultimo_golpe_alvo": "fisico"},
             "efeitos": [mod("alvo", 1, ATF=-28)]},
    "ruido_branco": {"confere": "",
                     "efeitos": [{"tipo": "enfraquece", "pct": 15, "rodadas": 2}],
                     "falta": "os −20% contra alvo marcado"},

    # ---------------------------------------------------------------- curas
    "G014": {"confere": "Cura 18% do HP máximo próprio",
             "efeitos": [{"tipo": "cura", "alvo": "proprio", "fracao": 0.18,
                          "remove_estado": "Queimadura", "remove_estado_sob": "ensolarado"}]},
    "G097": {"confere": "Cura 18% do HP máximo de um aliado vivo",
             "efeitos": [{"tipo": "cura", "alvo": "aliado", "fracao": 0.18, "se_envenenado": 0.22}]},
    "G028": {"confere": "Cura 20% do HP máximo de um aliado vivo",
             "efeitos": [{"tipo": "cura", "alvo": "aliado", "fracao": 0.20, "abaixo_de": 0.30, "bonus_abaixo": 0.05}]},
    "G041": {"confere": "Cura 20% do HP máximo de um aliado vivo",
             "efeitos": [{"tipo": "cura", "alvo": "aliado", "fracao": 0.20,
                          "cura_usuario_se_outro": 0.05, "cura_usuario_sob": "santuario_raizes"}]},
    "elo_regenerativo": {"confere": "",
                         "efeitos": [{"tipo": "cura", "alvo": "proprio_ou_reserva", "fracao": 0.25,
                                      "fracao_reserva": 0.20, "cura_usuario_se_outro": 0.05}]},

    # ---------------------------------------------------------------- proteções
    "G012": {"confere": "Até o próximo ataque físico direto recebido, reduz seu dano em 20%",
             "efeitos": [{"tipo": "protecao", "gatilho": "fisico", "fisico": 20, "consumo": "acao",
                          "devolve_segundo_acerto": 0.25}]},
    "G095": {"confere": "Um aliado recebe 20% menos dano físico e mágico",
             "efeitos": [{"tipo": "protecao", "gatilho": "qualquer", "fisico": 20, "magico": 20, "consumo": "acao"}]},
    "G026": {"confere": "recebe −25% de dano mágico na próxima ação ofensiva recebida",
             "efeitos": [{"tipo": "protecao", "gatilho": "qualquer", "magico": 25, "consumo": "acao",
                          "energia_se_afogado": 12}]},
    "G042": {"confere": "Concede ao aliado selecionado −20% dano mágico na próxima ação ofensiva recebida",
             "efeitos": [{"tipo": "protecao", "gatilho": "qualquer", "magico": 20, "segundo_acerto": 35,
                          "consumo": "acao"}]},
    "G054": {"confere": "Concede a um aliado redução de 30% no próximo dano físico direto recebido",
             "efeitos": [{"tipo": "protecao", "gatilho": "fisico", "fisico": 30, "consumo": "acerto"}],
             "falta": "os 8 de energia preservados sob Tempestade de Areia"},
    "gc016o004": {"confere": "reduz em 25% o dano do próximo acerto mágico direto recebido",
                  "efeitos": [{"tipo": "protecao", "gatilho": "magico", "magico": 25, "consumo": "acerto",
                               "expira_acoes": 2}]},
    "guarda_do_tatu": {"confere": "",
                       "efeitos": [{"tipo": "protecao", "gatilho": "qualquer", "fisico": 35, "magico": 20,
                                    "consumo": "acao", "expira_acoes": 1, "devolve": 0.40}]},
    # contra-ataque original do Cocórrego (núcleo estruturado no banco)
    "revide_das_mares": {"confere": "45% menos dano",
                         "efeitos": [{"tipo": "protecao", "gatilho": "fisico", "fisico": 45, "consumo": "acao",
                                      "expira_acoes": 1, "devolve": 1.0, "sem_esquiva": True, "hp_minimo": 1}]},

    # ---------------------------------------------------------------- trocas com efeito
    "G027": {"confere": "Troca voluntariamente por aliado da reserva; o entrante recupera 8%",
             "efeitos": [{"tipo": "troca", "cura_entrante": 0.08}],
             "falta": "escapar da redução de Agilidade de armadilha nessa entrada"},
    "G056": {"confere": "Troca usuário por aliado da reserva; o entrante recebe +15% de Defesa Física",
             "efeitos": [{"tipo": "troca", "mod_entrante": mod("proprio", 2, DFF=15)}],
             "falta": "ignorar o dano de armadilha sob Tempestade de Areia"},
    "G069": {"confere": "Troca por aliado da reserva, concedendo-lhe +15% de Velocidade",
             "efeitos": [{"tipo": "troca", "mod_entrante": mod("proprio", 2, VEL=15),
                          "se_paralisado": mod("proprio", 2, VEL=10)}]},

    # ---------------------------------------------------------------- armadilhas (pegam quem entra por troca voluntária)
    "G040": {"confere": "Instala armadilha persistente que reduz o Ataque Mágico do entrante voluntário em 12%",
             "efeitos": [{"tipo": "armadilha", "mod": mod("alvo", 2, ATM=-12),
                          "se_estado": "Envenenamento", "entao": mod("alvo", 2, ATM=-18)}]},
    "G055": {"confere": "causa 8% do HP máximo do entrante voluntário",
             "efeitos": [{"tipo": "armadilha", "dano": 0.08}],
             "falta": "os 11% contra entrante acima de 120% do peso"},
    "G070": {"confere": "reduz o Ataque Físico do entrante voluntário em 12% por 2 ações",
             "efeitos": [{"tipo": "armadilha", "mod": mod("alvo", 2, ATF=-12),
                          "sob_clima": "ventania", "entao": mod("alvo", 1, ATF=-15)}]},
    "armadilha_de_cipos": {"confere": "-20% velocidade",
                           "efeitos": [{"tipo": "armadilha", "mod": mod("alvo", 2, VEL=-20)}]},
    "gc017o004": {"confere": "reduz a Velocidade do entrante em 15%",
                  "efeitos": [{"tipo": "armadilha", "mod": mod("alvo", 2, VEL=-15), "cargas": 1}]},
    "G100": {"confere": "Remove integralmente todas as armadilhas",
             "efeitos": [{"tipo": "limpar_armadilhas", "energia": 10}]},
    "gc021o004": {"confere": "impedindo trocas voluntárias",
                  "efeitos": [{"tipo": "confinamento", "turnos": 2}]},
}

# Golpes de ATAQUE com regra além de dano e estado (texto do banco). "poder_se": poder no lugar do nominal quando a
# condição vale (a primeira que valer); "apos_dano": efeitos depois de pelo menos um acerto com dano, uma vez por ação,
# com condição ("se") e chance; "ignora_bonus_defesa": fração dos bônus temporários de defesa do alvo ignorada.
# Condições: clima, sem_clima, santuario, alvo_estado, usuario_estado, alvo_bonus, alvo_sem_bonus, velocidade
# (maior/menor), velocidade_razao, alvo_energia_menor, alvo_usou_suporte, usuario_sofreu_dano_estado,
# usuario_sofreu_dano_armadilha, usuario_esquivou, usuario_entrou_por_troca, nao (negação de outra condição).
# Os que têm núcleo estruturado no banco (Prisão das Areias, Sepultamento, Lâminas de Vento, Julgamento dos Céus,
# Impacto Blindado) são lidos direto do golpes.json pelo motor e não entram aqui.
def energia(alvo, quanto, **se):
    e = {"tipo": "energia", "alvo": alvo, "quanto": quanto}
    if se:
        e["se"] = se
    return e


def se(efeito, **cond):
    return dict(efeito, se=cond)


ATAQUES = {
    # ---------------------------------------------------------------- Cocórak (#004)
    "G044": {"confere": "Após dano reduz Velocidade em 15% por 2 ações",
             "apos_dano": [se(mod("alvo", 2, VEL=-15), sem_clima="tempestade_areia"),
                           se(mod("alvo", 1, VEL=-15, DFF=-8), clima="tempestade_areia")]},
    "G045": {"confere": "Poder 105 em vez de 85 contra alvo com bônus positivo de Defesa Física",
             "poder_se": [{"se": {"alvo_bonus": ATR["DFF"]}, "poder": 105}]},
    "G087": {"confere": "Se o usuário entrou por troca voluntária neste turno, poder 90",
             "poder_se": [{"se": {"usuario_entrou_por_troca": True}, "poder": 90}]},
    "G046": {"confere": "se o alvo já estiver Tonto, em vez de tentar novo estado reduz sua energia em 12",
             "apos_dano": [energia("alvo", -12, alvo_estado="Tontura")]},
    "G047": {"confere": "Ignora 20% de bônus temporários de Defesa Física",
             "ignora_bonus_defesa": 0.20,
             "poder_se": [{"se": {"usuario_sofreu_dano_estado": True}, "poder": 135}]},
    "G003": {"confere": "Se o usuário sofreu dano de armadilha desde sua última ação, poder 105",
             "poder_se": [{"se": {"usuario_sofreu_dano_armadilha": True}, "poder": 105}]},
    "G004": {"confere": "remove apenas o bônus mais recente",
             "apos_dano": [{"tipo": "remove_bonus", "atributo": ATR["DFF"]}]},
    "G005": {"confere": "ignora 30% da parcela positiva de bônus temporários de Defesa Física",
             "ignora_bonus_defesa": 0.30,
             "apos_dano": [energia("proprio", 10, alvo_sem_bonus=ATR["DFF"])]},
    "gc017o003": {"confere": "25% de chance de reduzir a Velocidade do alvo em 10%",
                  "apos_dano": [dict(mod("alvo", 2, VEL=-10), chance=0.25)]},
    "G043": {"confere": "peso atual superior a 120%", "falta": "a regra de peso (o jogo ainda não tem peso na Rinha)"},
    "gc020o003": {"confere": "Marca de Sutura", "falta": "a Marca de Sutura"},
    # ---------------------------------------------------------------- dos dois (Mestre)
    "G002": {"confere": "se o alvo já estiver Queimado, reduz sua Defesa Física em 8%",
             "apos_dano": [se(mod("alvo", 2, DFF=-8), alvo_estado="Queimadura")]},
    "G088": {"confere": "Após dano, reduz Defesa Física do alvo em 10% por 1 ação",
             "apos_dano": [mod("alvo", 1, DFF=-10)]},
    "G091": {"confere": "Reduz Ataque Físico inimigo em 15% por 2 ações",
             "apos_dano": [mod("alvo", 2, ATF=-15)]},
    # ---------------------------------------------------------------- Cocórion (#005)
    "G057": {"confere": "Se a Velocidade do usuário superar a do alvo, poder 50",
             "poder_se": [{"se": {"velocidade": "maior"}, "poder": 50}]},
    "G058": {"confere": "Após dano reduz Defesa Física do alvo em 10% por 1 ação",
             "apos_dano": [se(mod("alvo", 1, DFF=-10), nao={"usuario_esquivou": True}),
                           se(mod("alvo", 1, DFF=-15), usuario_esquivou=True)]},
    "G059": {"confere": "Se o alvo usou Suporte na última ação dele, poder 100",
             "poder_se": [{"se": {"alvo_usou_suporte": True}, "poder": 100}],
             "apos_dano": [energia("proprio", 5, clima="ventania", nao={"alvo_usou_suporte": True})]},
    "G072": {"confere": "se o alvo já estiver Tonto, concede +8 de energia ao usuário",
             "apos_dano": [energia("proprio", 8, alvo_estado="Tontura")]},
    "G060": {"confere": "se a Velocidade do usuário for menor que a do alvo, poder 115",
             "poder_se": [{"se": {"velocidade": "menor"}, "poder": 115}]},
    "G061": {"confere": "pelo menos 50% mais veloz que o alvo, poder 140",
             "poder_se": [{"se": {"velocidade_razao": 1.5}, "poder": 140}]},
    "G071": {"confere": "Se o alvo estiver Paralisado, poder 50",
             "poder_se": [{"se": {"alvo_estado": "Paralisia"}, "poder": 50}]},
    "G074": {"confere": "Após dano reduz Defesa Física em 12% por 2 ações",
             "apos_dano": [se(mod("alvo", 2, DFF=-12), nao={"santuario": "santuario_raios"}),
                           se(mod("alvo", 1, DFF=-16), santuario="santuario_raios"),
                           energia("proprio", 5, santuario="santuario_raios")]},
    "G073": {"confere": "Contra alvo com menos de 30 de energia, poder 100",
             "poder_se": [{"se": {"alvo_energia_menor": 30}, "poder": 100}]},
    "G086": {"confere": "Após causar dano reduz Velocidade do alvo em 8% por 2 ações",
             "poder_se": [{"se": {"usuario_estado": "Paralisia"}, "poder": 65}],
             "apos_dano": [se(mod("alvo", 2, VEL=-8), nao={"usuario_estado": "Paralisia"}),
                           se(mod("alvo", 1, VEL=-8), usuario_estado="Paralisia")]},
    "gc016o003": {"confere": "25% de chance de reduzir Ataque Mágico do alvo em 10%",
                  "apos_dano": [dict(mod("alvo", 2, ATM=-10), chance=0.25)]},
    "rasante_ressonante": {"confere": "", "falta": "a marca de alvo (defesa a 90% contra alvo marcado)"},
    "colapso_sonoro": {"confere": "", "falta": "a marca de alvo (poder 95 contra alvo marcado)"},

    # ---------------------------------------------------------------- Pirococó (#001)
    "G006": {"confere": "Se Ensolarado estiver ativo, o projétil básico tem 15% de chance de reduzir Ataque Mágico",
             "apos_dano": [dict(se(mod("alvo", 1, ATM=-8), clima="ensolarado"), chance=0.15)]},
    "G007": {"confere": "Acertar inimigo sob Chuva causa poder 80 em vez de 65",
             "poder_se": [{"se": {"clima": "chuva"}, "poder": 80}],
             "estado_regras": [{"se": {"clima": "chuva"}, "chance": 0}]},
    "G063": {"confere": "Após causar dano reduz Ataque Mágico em 8% por 2 ações",
             "apos_dano": [se(mod("alvo", 2, ATM=-8), nao={"alvo_protegido": True}),
                           se(mod("alvo", 1, ATM=-12), alvo_protegido=True)]},
    "G009": {"confere": "se o usuário tiver menos de 50 de energia, recebe +10% de Defesa Mágica",
             "apos_dano": [se(mod("proprio", 1, DFM=10), usuario_energia_menor=50)]},
    "G093": {"confere": "Após causar dano reduz Ataque Mágico em 12% por 1 ação",
             "apos_dano": [se(mod("alvo", 1, ATM=-12), sem_clima="ventania"),
                           se(mod("alvo", 2, ATM=-8), clima="ventania")]},
    "G010": {"confere": "Se Ensolarado estiver ativo, tem 25% de chance de Queimadura",
             "estado_regras": [{"se": {"clima": "ensolarado"}, "chance": 0.25}, {"chance": 0}],
             "apos_dano": [energia("alvo", -10, sem_clima="ensolarado")]},
    "G008": {"confere": "Se o alvo tiver bônus positivo de Ataque Mágico",
             "falta": "o texto fala do Ataque Mágico do alvo, que não entra no dano que ele recebe (conferir no banco)"},
    "G076": {"confere": "Sob Santuário dos Raios, ataque básico tem poder 50",
             "poder_se": [{"se": {"santuario": "santuario_raios"}, "poder": 50}]},
    "G092": {"confere": "Se o alvo estiver Tonto, poder 50",
             "poder_se": [{"se": {"alvo_estado": "Tontura"}, "poder": 50}]},
    "G064": {"confere": "Se uma esquiva completa do usuário ocorreu no turno anterior, poder 105",
             "poder_se": [{"se": {"usuario_esquivou": True}, "poder": 105}]},
    "G077": {"confere": "se o alvo já estiver Paralisado, não tenta Tonto e drena 10 de energia",
             "apos_dano": [energia("alvo", -10, alvo_estado="Paralisia")]},
    "G062": {"confere": "Quando Ventania estiver ativa, projétil básico tem poder 55",
             "poder_se": [{"se": {"clima": "ventania"}, "poder": 55}]},
    "gc015o004": {"confere": "ao final da ação cria proteção que reduz em 35% o dano do próximo acerto direto recebido",
                  "apos_acao": [{"tipo": "protecao", "gatilho": "qualquer", "fisico": 35, "magico": 35, "consumo": "acerto",
                                 "expira_acoes": 2}]},
    "gc015o005": {"confere": "15% de chance de Queimadura",
                  "estado_regras": [{"estado": "Queimadura", "chance": 0.15}]},
    "gc018o004": {"confere": "25% de chance de aplicar Queimadura",
                  "estado_regras": [{"estado": "Queimadura", "chance": 0.25}]},
    "gc018o005": {"confere": "o primeiro acerto válido que cause dano recebe +12% de dano",
                  "dano_extra": [{"se": {"alvo_estado": "Envenenamento"}, "pct": 12, "so_primeiro": True}]},

    # ---------------------------------------------------------------- Cocórrego (#002)
    "G020": {"confere": "Se o usuário recebeu cura desde sua ação anterior, poder 55",
             "poder_se": [{"se": {"usuario_curado": True}, "poder": 55}]},
    "G016": {"confere": "Após causar dano, reduz Velocidade do alvo em 12% por 2 ações",
             "apos_dano": [se(mod("alvo", 2, VEL=-12), sem_clima="chuva"),
                           se(mod("alvo", 2, VEL=-8), clima="chuva"),
                           energia("proprio", 10, clima="chuva")]},
    "G017": {"confere": "Se o alvo entrou voluntariamente neste turno, poder sobe de 80 para 100",
             "poder_se": [{"se": {"alvo_entrou_por_troca": True}, "poder": 100}],
             "apos_dano": [se(dict(mod("proprio", 1), ignora_reducao_de=ATR["VEL"]),
                              nao={"alvo_entrou_por_troca": True})]},
    "G022": {"confere": "se o usuário possuir bônus temporário de Defesa Mágica, a chance cai para 10%, mas poder sobe para 95",
             "poder_se": [{"se": {"usuario_bonus": ATR["DFM"]}, "poder": 95}],
             "estado_regras": [{"se": {"usuario_bonus": ATR["DFM"]}, "chance": 0.10}]},
    "G018": {"confere": "se o alvo já estava Afogado, em vez de tentar aplicar o estado drena 12 de energia",
             "apos_dano": [energia("alvo", -12, alvo_estado="Afogamento")]},
    "G019": {"confere": "Contra alvo com mais de 70 de energia, poder 135",
             "poder_se": [{"se": {"alvo_energia_maior": 70}, "poder": 135}],
             "falta": "bloquear bônus de Velocidade do usuário depois do golpe"},
    "G021": {"confere": "Após causar dano, se Chuva estiver ativa recupera 8 de energia",
             "apos_dano": [energia("proprio", 8, clima="chuva"), se(mod("alvo", 1, DFM=-6), sem_clima="chuva")]},
    "G024": {"confere": "Sob Chuva, poder 145 em vez de 130",
             "poder_se": [{"se": {"clima": "chuva"}, "poder": 145}],
             "apos_dano": [dict(se(mod("alvo", 1, VEL=-15), sem_clima="chuva"), chance=0.15)]},
    "G023": {"confere": "Se o inimigo já tiver Ataque Físico reduzido, poder 115",
             "poder_se": [{"se": {"alvo_reducao": ATR["ATF"]}, "poder": 115}],
             "apos_dano": [se(mod("alvo", 2, ATF=-12), nao={"alvo_reducao": ATR["ATF"]})]},
    "O01403": {"confere": "30% de chance de reduzir Ataque Físico do alvo em 10%",
               "apos_dano": [dict(mod("alvo", 2, ATF=-10), chance=0.30)]},
    "gc016o005": {"confere": "20% de chance de Afogamento. Se Ventania já estiver ativa na resolução, a chance será 30%",
                  "estado_regras": [{"se": {"clima": "ventania"}, "estado": "Afogamento", "chance": 0.30},
                                    {"estado": "Afogamento", "chance": 0.20}]},

    # ---------------------------------------------------------------- Esporocó (#003)
    "G034": {"confere": "Se Santuário das Raízes estiver ativo, concede 5 de energia",
             "apos_dano": [energia("proprio", 5, santuario="santuario_raizes")]},
    "G035": {"confere": "se o alvo estiver sob Santuário das Raízes e já Envenenado",
             "apos_dano": [se(mod("alvo", 1, ATM=-8), santuario="santuario_raizes", alvo_estado="Envenenamento")]},
    "G036": {"confere": "Após causar dano reduz Defesa Mágica em 12% por 2 ações",
             "apos_dano": [dict({"tipo": "remove_bonus", "atributo": ATR["DFM"]}, se={"alvo_bonus": ATR["DFM"]}),
                           se(mod("alvo", 2, DFM=-12), alvo_sem_bonus=ATR["DFM"])]},
    "G037": {"confere": "Se o usuário curou um aliado da reserva desde sua última ação, poder 120",
             "poder_se": [{"se": {"usuario_curou_reserva": True}, "poder": 120}],
             "apos_dano": [energia("proprio", 8, santuario="santuario_raizes", nao={"usuario_curou_reserva": True})]},
    "G038": {"confere": "se já estiver Envenenado, transfere uma redução temporária de Ataque Mágico do usuário",
             "apos_dano": [{"tipo": "transfere_reducao", "atributo": ATR["ATM"], "se": {"alvo_estado": "Envenenamento"}}]},
    "G029": {"confere": "Se o alvo estiver Envenenado, poder 50",
             "poder_se": [{"se": {"alvo_estado": "Envenenamento"}, "poder": 50}]},
    "gc017o005": {"confere": "o primeiro acerto válido tem poder 110 em vez de 95",
                  "poder_se": [{"se": {"alvo_reducao": ATR["VEL"]}, "poder": 110, "so_primeiro": True}]},
    "gc018o003": {"confere": "30% de chance de aplicar Envenenamento",
                  "estado_regras": [{"estado": "Envenenamento", "chance": 0.30}]},
    "gc021o003": {"confere": "20% de chance de Envenenamento",
                  "estado_regras": [{"estado": "Envenenamento", "chance": 0.20}],
                  "falta": "a maldição do Selo da Cabana"},
}
ESPECIES_ATAQUES = [1, 2, 3, 4, 5]
# Núcleo estruturado no banco, lido direto pelo motor (não precisa de tradução).
ATAQUES_NO_NUCLEO = {"prisao_das_areias", "sepultamento_do_deserto", "laminas_de_vento", "julgamento_dos_ceus",
                     "impacto_blindado", "punho_da_fortaleza", "estalo_das_branquias", "G144", "prisao_abissal",
                     "diluvio_branquial", "espinho_venenoso"}

# Suportes sem descrição vigente no banco (só o registro antigo da GalolpeTeca v3, em outra escala): ficam sem efeito.
SEM_DESCRICAO = {"G101", "G112", "G122", "G130", "G137"}
# Já têm efeito próprio no motor da Rinha.
NO_MOTOR = {"concentracao", "jardim_da_discordia", "polen_revigorante"}


def exportar_campos(con):
    universal = json.loads(con.execute(
        "select value_json from combat_rules where id='santuarios_mecanica_universal'").fetchone()[0])
    politica = json.loads(con.execute("select specification_json from environment_invocation_policy").fetchone()[0])
    campos = {}
    for eid, tipo, nome, efeito in con.execute(
            "select effect_id, field_type, official_name, effect_json from environmental_fields order by effect_id"):
        e = json.loads(efeito)
        defesa = {}
        for el, d in e.get("defense_by_species_element", {}).items():
            defesa[el] = {("DEFESA_MAGICA" if k == "magical_defense" else "DEFESA_FISICA"): v for k, v in d.items()}
        campos[eid] = {
            "nome": nome,
            "tipo": tipo,
            "rodadas": e.get("duration") or e.get("duration_rounds") or universal["duration_rounds"],
            "dano_por_elemento_do_golpe": e.get("damage_by_move_element", {}),
            "defesa_por_elemento_da_especie": defesa,
            "energia_inicio_rodada_por_elemento": e.get("extra_energy_by_active_species_element", {}),
            "cura_fim_rodada_por_elemento": e.get("heal_fraction_max_hp_by_active_species_element", {}),
        }
    return {
        "_origem": "Banco vigente: environmental_fields, combat_rules.santuarios_mecanica_universal e "
                   "environment_invocation_policy. Gerado por ferramentas/exportar_suportes.py. Não editar à mão.",
        "regras": {"climas_ao_mesmo_tempo": politica["field_rules"]["climates_max"],
                   "santuarios_ao_mesmo_tempo": politica["field_rules"]["sanctuaries_max"],
                   "novo_substitui": politica["field_rules"]["replacement"],
                   "fica_apos_troca": politica["field_rules"]["remains_after_user_switches"]},
        "campos": campos,
    }


def main():
    con = sqlite3.connect(f"file:{BANCO.as_posix()}?mode=ro", uri=True)
    campos = exportar_campos(con)
    (DADOS / "campos.json").write_text(json.dumps(campos, ensure_ascii=False, indent=1), encoding="utf-8")

    # os golpes das espécies (golpes.json) e os ensinados pelos Mestres (só em aprendizado.json)
    golpes = {}
    for g in json.loads((DADOS / "golpes.json").read_text(encoding="utf-8"))["golpes"]:
        golpes.setdefault(g["id"], g)
    aprendizado = json.loads((DADOS / "aprendizado.json").read_text(encoding="utf-8"))
    for lista in aprendizado["especies"].values():
        for g in lista:
            golpes.setdefault(g["id"], g)

    rever, saida = [], {}
    novos = balanceamento.GOLPES
    for gid, b in novos.items():
        if b["tipo"] != "suporte" or not b["efeitos"]:
            continue
        for e in b["efeitos"]:
            if e["tipo"] == "campo":
                assert e["campo"] in campos["campos"], e
        g = golpes[gid]
        saida[gid] = {"nome": g["nome"], "texto": g.get("descricao") or "", "exige": b["exige"], "efeitos": b["efeitos"]}
        if b["prioridade"]:
            saida[gid]["prioridade"] = True
    for gid, ent in EFEITOS.items():
        if gid in novos:
            continue
        g = golpes.get(gid)
        if g is None:
            print(f"AVISO: {gid} não existe em golpes.json")
            continue
        texto = g.get("descricao") or ""
        if ent["confere"] and ent["confere"] not in texto:
            rever.append(gid)
        for e in ent["efeitos"]:
            if e["tipo"] == "campo":
                assert e["campo"] in campos["campos"], e
        saida[gid] = {"nome": g["nome"], "texto": texto, "exige": ent.get("exige", {}), "efeitos": ent["efeitos"]}
        if ent.get("falta"):
            saida[gid]["falta"] = ent["falta"]
    for gid in sorted(SEM_DESCRICAO - set(novos)):
        g = golpes[gid]
        saida[gid] = {"nome": g["nome"], "texto": g.get("descricao") or "", "exige": {}, "efeitos": [],
                      "falta": "o banco não tem a descrição vigente deste golpe"}

    # cobertura: todo golpe sem dano que um galeto do jogo pode aprender precisa de efeito
    sem_efeito = {}
    for esp, lista in aprendizado["especies"].items():
        for g in lista:
            # golpe de ataque (mesmo sem poder no banco, como o Cerco das Pinças) não é suporte
            ataque = g.get("categoria") in ("fisico", "magico")
            if ataque or g["id"] in saida or g["id"] in NO_MOTOR:
                continue
            sem_efeito.setdefault(g["id"], set()).add(int(esp))
    no_jogo = {k: v for k, v in sem_efeito.items() if v & set(ESPECIES_NO_JOGO)}

    (DADOS / "suportes.json").write_text(json.dumps({
        "_origem": "Tradução dos textos do banco vigente (efeito_canonico_para_integracao) em efeitos estruturados. "
                   "Gerado por ferramentas/exportar_suportes.py. Não editar à mão.",
        "golpes": saida}, ensure_ascii=False, indent=1), encoding="utf-8")

    # ataques com regra além de dano e estado
    ataques = {}
    for gid, b in novos.items():
        if b["tipo"] != "ataque" or not b["regras"]:
            continue
        g = golpes[gid]
        ataques[gid] = {"nome": g["nome"], "texto": g.get("descricao") or "", **b["regras"]}
        inv = b["regras"].get("invoca")
        assert inv is None or inv["campo"] in campos["campos"], inv
    for gid, ent in ATAQUES.items():
        if gid in novos:
            continue
        g = golpes.get(gid)
        if g is None:
            print(f"AVISO: {gid} não existe")
            continue
        texto = g.get("descricao") or ""
        if ent["confere"] and ent["confere"] not in texto:
            rever.append(gid)
        a = {"nome": g["nome"], "texto": texto}
        for k in ("poder_se", "apos_dano", "apos_acao", "estado_regras", "dano_extra", "ignora_bonus_defesa", "falta"):
            if k in ent:
                a[k] = ent[k]
        ataques[gid] = a
    (DADOS / "ataques.json").write_text(json.dumps({
        "_origem": "Regras dos golpes de ataque que o banco descreve só em texto (efeito_canonico_para_integracao), "
                   "traduzidas golpe a golpe. Gerado por ferramentas/exportar_suportes.py. Não editar à mão.",
        "golpes": ataques}, ensure_ascii=False, indent=1), encoding="utf-8")

    # cobertura: golpe de ataque com texto além de "Golpe físico de X. N% de chance de Y." precisa estar na tabela
    import re
    simples = re.compile(r"^(Golpe (físico|mágico)( básico)?,?( sem elemento)?( de \w+)?\.( \d+% de chance de causar \w+\.)?"
                         r"( Não gasta energia.*)?|.*sem efeito(s)? (adicional|secundário).*|.*dano direto.*|"
                         r"Bicada neutra simples\.|Avanço físico poderoso, dano direto\.|.*sem efeitos extras.*|"
                         r"Golpe exclusivo do Pirococó.*|Rajada mágica de fogo\..*|Nuvem de esporos.*)$")
    sem_regra = []
    for esp in ESPECIES_ATAQUES:
        for g in aprendizado["especies"][str(esp)]:
            if (g.get("categoria") not in ("fisico", "magico") or g["id"] in ataques or g["id"] in ATAQUES_NO_NUCLEO
                    or g["id"] in novos or g["id"] in balanceamento.MANTIDOS):
                continue
            if g["id"] in ("O01405", "G142", "O01305"):  # sem poder no banco; só a chance de estado; só dano
                continue
            if not simples.match((g.get("descricao") or "").strip()) and g["id"] not in [s[0] for s in sem_regra]:
                sem_regra.append((g["id"], g["nome"]))

    print(f"campos.json: {len(campos['campos'])} campos; suportes.json: {len(saida)} golpes "
          f"({len(SEM_DESCRICAO - set(novos))} sem descrição no banco); ataques.json: {len(ataques)} golpes "
          f"({sum(1 for g in novos if g in saida or g in ataques)} do balanceamento)")
    if sem_regra:
        print("ATAQUES com texto especial fora da tabela:", ", ".join(f"{i} ({n})" for i, n in sem_regra))
    if rever:
        print("REVER (o texto do banco mudou):", ", ".join(rever))
    if no_jogo:
        print("SEM EFEITO, aprendíveis por galetos do jogo:",
              ", ".join(f"{k} ({golpes[k]['nome']})" for k in sorted(no_jogo)))
    outros = len(sem_efeito) - len(no_jogo)
    if outros:
        print(f"{outros} suportes de espécies que ainda não estão no jogo continuam sem efeito.")
    return 1 if rever or no_jogo else 0


if __name__ == "__main__":
    sys.exit(main())
