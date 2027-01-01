"""Revisão do combate de 22/12/2026: um gancho por golpe e números fáceis de guardar.

Pedido do dono: reler todos os golpes, tirar redundâncias, deixar cada um mais único e usar números e porcentagens fáceis.
Este script escreve a revisão por cima dos JSON de galetocraft_dados. Pode rodar de novo à vontade (o resultado é o mesmo)
e deve rodar DEPOIS de exportar_*.py e completar_dados.py.

RÉGUA DOS NÚMEROS
- Porcentagens: 10, 25, 50 ou 100. O 5% só aparece no que se repete toda rodada; o veneno sobe 10, 20, 30.
- Fôlego: de 10 em 10. Poder: de 10 em 10 (nos golpes de vários acertos, o poder é o de cada acerto).
- Durações: "os N próximos ataques" (de quem ataca), "os N próximos golpes" (em quem leva) ou "N rodadas".

REGRA DE OURO DO PODER
    poder = fôlego + 50 − preço do efeito (+ extra, só em golpe exclusivo)
Cada efeito tem um preço (campo "preco" abaixo): quem faz mais, bate menos. O poder é calculado, não escrito à mão.

TEXTO = REGRA
Cada pedaço de golpe abaixo devolve a regra que o motor executa E a frase do cartão. A frase nasce da regra, então o cartão
não tem como prometer o que o jogo não faz.

Uso: python3 ferramentas/revisao_combate.py            (aplica)
     python3 ferramentas/revisao_combate.py --tabela   (só mostra a tabela dos golpes em Markdown)
     python3 ferramentas/revisao_combate.py --guia     (atualiza as listas de golpes, passivas e hábitos do COMBATE.md)
"""
import json
import re
import sys
from pathlib import Path

import galetario

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados"
ESTADO = {"chamusca": ("Queimadura", "Chamusca"), "veneno": ("Envenenamento", "Envenenamento"), "afogamento": ("Afogamento", "Afogamento"),
          "tontura": ("Tontura", "Tontura"), "choque": ("Paralisia", "Choque"), "congelamento": ("Congelamento", "Congelamento")}
CLIMA = {"sol": ("clima", "ensolarado", "o Ensolarado", "no Ensolarado"), "chuva": ("clima", "chuva", "a Chuva", "na Chuva"),
         "ventania": ("clima", "ventania", "a Ventania", "na Ventania"),
         "areia": ("clima", "tempestade_areia", "a Tempestade de Areia", "na Tempestade de Areia"),
         "raizes": ("santuario", "santuario_raizes", "o Santuário das Raízes", "no Santuário das Raízes"),
         "raios": ("santuario", "santuario_raios", "o Santuário dos Raios", "no Santuário dos Raios"),
         "nevasca": ("clima", "nevasca", "a Nevasca", "na Nevasca"),
         "sombras": ("santuario", "santuario_sombras", "o Santuário das Sombras", "no Santuário das Sombras")}
RODADAS_DO_CAMPO = 5
# Atributos afinados no torneio de todos contra todos (0.23.0, BALANCEAMENTO.md): a soma é igual para todos da mesma raridade (370, 430,
# 505, 550 e 700), e só muda onde cada um gasta os pontos. Na ordem: ataque físico/mágico, defesa física/mágica, Vigor, Agilidade.
ATRIBUTOS = {
    "vagalo": (55, 15, 45, 50, 60, 145), "morcegalo": (65, 35, 45, 85, 75, 65), "espinhoco": (100, 20, 80, 50, 80, 40),
    "salambrasa": (100, 15, 75, 50, 95, 35), "quartzalo": (40, 80, 60, 65, 80, 45), "libeloco": (35, 84, 50, 70, 66, 65),
    "castoroco": (78, 35, 86, 56, 90, 25), "mariposoco": (40, 95, 45, 60, 65, 65),
    "faiscoco": (30, 115, 55, 60, 75, 95), "kintsugema": (35, 85, 95, 90, 95, 30),
    "frankoco": (115, 20, 115, 85, 135, 35), "karakanto": (98, 42, 112, 72, 105, 76), "cabacoco": (25, 130, 75, 115, 110, 50),
    "cocorvolt": (25, 155, 55, 65, 105, 145), "renacoco": (80, 40, 100, 100, 160, 70), "alectarion": (90, 50, 125, 100, 140, 45),
    "trovim": (20, 120, 45, 50, 80, 115),  # primeira forma: sempre na proporção da adulta (Cocórvolt)
}
SOMA = {"Comum": 370, "Raro": 430, "Épico": 505, "Mítico": 550, "Lendário": 700, "Lendário Original": 700}


class E(dict):
    """Um pedaço de golpe: regra do ataque, efeitos (lista do motor), frase e preço em poder."""

    def __init__(self, frase, preco=0, regra=None, efeitos=None, estado=None, fim=False):
        super().__init__(frase=frase, preco=preco, regra=regra or {}, efeitos=efeitos or [], estado=estado, fim=fim)


def pl(n, um, varios):
    return um if n == 1 else varios.replace("#", str(n))


def cap(f):
    return f[0].upper() + f[1:]


def rod(n):
    return "até sair de campo" if n == 0 else pl(n, "por 1 rodada", "por # rodadas")


CAT = {None: "", "fisico": " físico", "magico": " mágico"}
CATS = {None: "", "fisico": " físicos", "magico": " mágicos"}

# ---------------------------------------------------------------- pedaços dos ataques


def chance(qual, p, preco=None):
    banco, nome = ESTADO[qual]
    return E(f"{nome} garantid{'a' if nome in ('Chamusca', 'Tontura') else 'o'}." if p == 100 else f"{p}% de chance de {nome}.",
             {25: 10, 50: 20, 100: 40}[p] if preco is None else preco, estado=(banco, p / 100))


def garantido(qual, quando, preco=0):
    """O estado do golpe pega com certeza se a condição valer. Ela é vista no começo da ação, antes do que o próprio golpe muda."""
    banco, nome = ESTADO[qual]
    se, frase = CONDICAO[quando]
    a = "a" if nome in ("Chamusca", "Tontura") else "o"
    return E(f"Garantid{a} {frase}.", preco, {"estado_garantido_se": se})


def so_garantido(qual, quando, preco=10):
    """O mesmo, num golpe que sem a condição não deixa estado nenhum."""
    banco, nome = ESTADO[qual]
    se, frase = CONDICAO[quando]
    return E(f"{nome} garantid{'a' if nome in ('Chamusca', 'Tontura') else 'o'} {frase}.", preco, {"estado_garantido_se": se}, estado=(banco, 0))


def chance_por_acerto(qual, p):
    banco, nome = ESTADO[qual]
    return E(f"Cada acerto tem {p}% de chance de {nome}.", 10, {"estado_por_acerto": True}, estado=(banco, p / 100))


def primeiro():
    return E("Age primeiro.", 10, {"prioridade": True})


def por_ultimo():
    return E("Sempre age por último.", -20, {"por_ultimo": True})


def primeiro_no(clima):
    t, cid, _, no = CLIMA[clima]
    return E(f"{cap(no)}, age primeiro.", 10, {"prioridade_sob": cid})


def primeiro_se(quando):
    se, frase = CONDICAO[quando]
    return E(f"Age primeiro {frase}.", 10, {"prioridade_se": se})


def certeiro():
    return E("Não pode ser esquivado.", 10, {"sem_esquiva": True})


def certeiro_se(quando):
    se, frase = CONDICAO[quando]
    return E(f"{cap(frase)}, não pode ser esquivado.", 10, {"sem_esquiva_se": se})


def acertos(n):
    return E(f"Acerta {n} vezes.", 0, {"acertos": n})


def acertos_ate(n, p):
    return E(f"Acerta de 1 a {n} vezes: cada acerto tem {p}% de chance de puxar o próximo.", 0, {"sequencia": [1.0] + [p / 100] * (n - 1)})


def acerto_extra(p):
    return E(f"{p}% de chance de acertar 2 vezes (a 2ª com metade do dano).", 10, {"chance_segundo": p / 100})


def acerta_2_se(quando):
    se, frase = CONDICAO[quando]
    return E(f"Acerta 2 vezes {frase} (a 2ª com metade do dano).", 10, {"segundo_se": se})


CONDICAO = {
    "chamusca": ({"alvo_estado": "Queimadura"}, "em quem está com Chamusca"),
    "veneno": ({"alvo_estado": "Envenenamento"}, "em quem está Envenenado"),
    "afogado": ({"alvo_estado": "Afogamento"}, "em quem está Afogado"),
    "tonto": ({"alvo_estado": "Tontura"}, "em quem está Tonto"),
    "choque": ({"alvo_estado": "Paralisia"}, "em quem está em Choque"),
    "com_estado": ({"alvo_com_estado": True}, "em quem está com um estado negativo"),
    "preso": ({"alvo_preso": True}, "em quem está Preso"),
    "selo": ({"alvo_marca": "Selo da Cabana"}, "em quem tem o Selo da Cabana"),
    "encarecido": ({"alvo_encarecido": True}, "se o próximo ataque do adversário estiver mais caro"),
    "lerdo": ({"alvo_reducao": "VELOCIDADE"}, "em quem perdeu Agilidade"),
    "sem_folego": ({"alvo_energia_menor": 50}, "em quem tem menos de 50 de fôlego"),
    "menos_folego": ({"alvo_menos_folego": True}, "se o adversário tiver menos fôlego que o usuário"),
    "mais_folego": ({"alvo_mais_folego": True}, "se o adversário tiver mais fôlego que o usuário"),
    "usou_suporte": ({"alvo_usou_suporte": True}, "se o último golpe do adversário foi de suporte"),
    "ferido": ({"alvo_vigor_menor": 0.5}, "em quem está abaixo da metade do Vigor"),
    "mais_lento": ({"velocidade": "menor"}, "se o adversário for mais ágil"),
    "bem_mais_agil": ({"velocidade_razao": 1.5}, "se tiver pelo menos 50% mais Agilidade que o adversário"),
    "mais_vigor": ({"usuario_mais_vigor": True}, "se tiver mais Vigor (em %) que o adversário"),
    "menos_vigor": ({"usuario_menos_vigor": True}, "se tiver menos Vigor (em %) que o adversário"),
    "apanhou": ({"usuario_atingido": True}, "se levou um golpe desde a última ação"),
    "curado": ({"usuario_curado": True}, "se recuperou Vigor desde a última ação"),
    "renasceu": ({"usuario_renasceu": True}, "depois de renascer"),
    "estreia": ({"usuario_estreia": True}, "na primeira ação depois de entrar em campo"),
    "combo_eletrico": ({"usuario_ultimo_elemento": "ELETRICO"}, "se o golpe anterior também foi Elétrico"),
    "metade": ({"usuario_vigor_menor": 0.5}, "abaixo da metade do Vigor"),
    "folego_baixo": ({"usuario_energia_menor": 50}, "se o golpe deixar o usuário com menos de 50 de fôlego"),
    "torcida": ({"torcida_minima": 50}, "com 50 ou mais de Torcida"),
    "algum_clima": ({"algum_clima": True}, "se houver um clima ativo"),
    "repetiu": ({"alvo_repetiu": True}, "em quem repetiu o último golpe"),
    "mais_agil": ({"velocidade": "maior"}, "se o adversário for menos ágil"),
    "geada": ({"alvo_marca": "Geada"}, "em quem está com Geada"),
    "depois": ({"alvo_ja_agiu": True}, "se agir depois do adversário"),
    "nao_acertou": ({"usuario_escapou": True}, "se o último ataque do adversário não acertou o usuário"),
    "sem_sol": ({"usuario_sol": False}, "se o Sol não estiver no céu"),
    "eclipse": ({"usuario_eclipse": True}, "no Eclipse Total"),
    "ilusao": ({"usuario_ilusao": True}, "se tiver uma ilusão"),
    "adaptado": ({"usuario_adaptado": True}, "se o adversário for de um elemento a que ele já se adaptou"),
    "bastao_maximo": ({"usuario_bastao": 2}, "com o bastão no tamanho máximo"),
}
for _k, (_t, _id, _o, _no) in CLIMA.items():
    CONDICAO[_k] = ({_t: _id}, _no)


def mais(pct, quando, preco=10, gasta=None):
    """+pct% de dano se a condição valer. ``gasta``: o que some depois ("estado", "clima" ou "marca")."""
    se, frase = CONDICAO[quando]
    r = {"dano_extra": [{"se": se, "pct": pct}]}
    fim = ""
    if gasta:
        r["gasta"] = {"se": se, "o_que": gasta}
        fim = {"estado": f", e {'a Chamusca' if quando == 'chamusca' else 'o Choque'} passa", "clima": ", e o clima acaba",
               "marca": ", e o Selo se desfaz"}[gasta]
    return E(f"+{pct}% de dano {frase}{fim}.", preco, r)


def dreno(p):
    return E(f"Recupera {p}% do dano causado.", {25: 10, 50: 20}[p], {"dreno": p / 100})


def recuo(p):
    return E(f"O usuário perde {p}% do dano que causar.", -20, {"recuo": p / 100})


def custa_vigor(p):
    return E(f"Custa {p}% do Vigor do usuário.", -20, {"custa_vigor": p / 100})


def vigor_perdido(p):
    return E(f"Quanto menos Vigor o usuário tem, mais forte: até +{p}% de dano.", 20, {"vigor_perdido": p})


def usa_defesa():
    return E("Usa a Defesa Física no lugar do Ataque.", 0, {"usa_defesa": 1.0})


def usa_defesa_magica():
    return E("Usa a Defesa Mágica no lugar do Ataque.", 0, {"usa_defesa_magica": 1.0})


def por_aliado(pct, teto, quais):
    """+pct% por aliado do bando de pé na reserva ("de_pe") ou já caído ("caidos")."""
    quem = {"de_pe": "aliado de pé na reserva", "caidos": "aliado caído"}[quais]
    return E(f"+{pct}% de dano por {quem} (até +{teto}%).", 10, {"por_aliado": {"quais": quais, "pct": pct, "teto": teto}})


def gasta_emendas(pct, teto):
    return E(f"Gasta as Emendas de Ouro: +{pct}% de dano por emenda (até +{teto}%).", 10, {"gasta_emendas": {"pct": pct, "teto": teto}})


def solta():
    return E("Tira os redutores do usuário e o solta, se estiver Preso.", 10, efeitos=[{"tipo": "limpa_redutores", "silencioso": True}])


def defesa_fraca():
    return E("Acerta sempre a defesa mais fraca do adversário.", 10, {"defesa_fraca": True})


def ignora_defesa(p, quando=None):
    if quando is None:
        return E(f"Ignora {p}% da defesa do adversário.", 20, {"ignora_defesa_se": {"fracao": p / 100}})
    se, frase = CONDICAO[quando]
    return E(f"{cap(frase)}, ignora {p}% da defesa.", 10, {"ignora_defesa_se": {"se": se, "fracao": p / 100}})


def atravessa(quando=None):
    if quando is None:
        return E("Atravessa proteções, escudos e bônus de defesa.", 10, {"ignora_protecao": True})
    se, frase = CONDICAO[quando]
    return E(f"{cap(frase)}, atravessa proteções, escudos e bônus de defesa.", 10, {"ignora_protecao_se": se})


def quebra(p):
    return E(f"Quebra proteções, escudos e bônus de defesa antes de bater: +{p}% de dano se havia algum.", 10, {"quebra": True, "quebra_dano": p})


def repete(p, teto):
    return E(f"+{p}% de dano a cada uso seguido (até +{teto}%).", 10, {"uso_seguido": {"pct": p, "teto": teto}})


def gasta_tudo():
    return E("Gasta todo o fôlego (mínimo 50). O poder é 50 mais o fôlego gasto.", 0, {"gasta_tudo": True})


def nao_repete():
    return E("Não pode ser usado duas vezes seguidas.", -10, {"nao_repete": True})


def bate_e_volta():
    return E("Depois de bater, volta e um aliado da reserva entra no lugar.", 0, {"bate_e_volta": True})


def eco(p):
    return E(f"No fim da próxima rodada, o eco repete {p}% do dano.", 20, {"eco": p / 100})


def invoca(clima):
    _, cid, o, _ = CLIMA[clima]
    return E(f"Invoca {o} por {RODADAS_DO_CAMPO} rodadas.", 20, {"invoca": {"campo": cid}})


def marca_especial(frase, preco):
    """Efeito que mora em Especiais.java, ligado ao golpe pelo id (Brasa Regeneradora, Eco Submerso, Selo...)."""
    return E(frase, preco)


# ---------------------------------------------------------------- efeitos (valem em ataque e em suporte)


def _mod(alvo, **k):
    return [{"tipo": "mod", "alvo": alvo, **k}]


def ataques(pct, n=1, cat=None, preco=None):
    """Os próximos N ataques do usuário causam +pct%."""
    e = _mod("usuario", dano=pct, ataques=n, **({"dano_categoria": cat} if cat else {}))
    return E(pl(n, f"O próximo ataque{CAT[cat]} causa +{pct}% de dano.", f"Os # próximos ataques{CATS[cat]} causam +{pct}% de dano."),
             preco if preco is not None else (20 if pct * n >= 50 else 10), efeitos=e)


def enfraquece(pct, n=1, preco=None):
    """Os próximos N ataques do adversário causam −pct%."""
    return E(pl(n, f"O próximo ataque do adversário causa {pct}% menos dano.", f"Os # próximos ataques do adversário causam {pct}% menos dano."),
             preco if preco is not None else 10 * n, efeitos=_mod("alvo", dano=-pct, ataques=n))


def protege(pct, n=1, cat=None, preco=None):
    """Os próximos N golpes recebidos pelo usuário causam −pct% (n=0: até sair de campo)."""
    k = {"recebido": -pct, **({"recebido_categoria": cat} if cat else {})}
    if n == 0:
        return E(f"Recebe {pct}% menos dano{CAT[cat]} até sair de campo.", 20, efeitos=_mod("usuario", **k))
    return E(pl(n, f"O próximo golpe{CAT[cat]} recebido causa {pct}% menos dano.", f"Os # próximos golpes{CATS[cat]} recebidos causam {pct}% menos dano."),
             preco if preco is not None else (10 if pct * n <= 25 else 20), efeitos=_mod("usuario", **k, recebidos=n))


def expoe(pct, n=1, cat=None, preco=None):
    """Os próximos N golpes que o adversário levar causam +pct%."""
    k = {"recebido": pct, **({"recebido_categoria": cat} if cat else {})}
    return E(pl(n, f"O próximo golpe{CAT[cat]} no adversário causa +{pct}% de dano.", f"Os # próximos golpes{CATS[cat]} no adversário causam +{pct}% de dano."),
             preco if preco is not None else 10 * n, efeitos=_mod("alvo", **k, recebidos=n))


def se_expoe(pct, n=1, preco=-20):
    return E(pl(n, f"O próximo golpe recebido causa +{pct}% de dano.", f"Os # próximos golpes recebidos causam +{pct}% de dano."), preco,
             efeitos=_mod("usuario", recebido=pct, recebidos=n))


def agilidade(pct, n, preco=10):
    return E(f"+{pct}% de Agilidade {rod(n)}.", preco, efeitos=_mod("usuario", atributos={"VELOCIDADE": pct}, rodadas=n))


def perde_agilidade(pct, n, preco=10):
    return E(f"Perde {pct}% de Agilidade {rod(n)}.", preco, efeitos=_mod("usuario", atributos={"VELOCIDADE": -pct}, rodadas=n))


def atrasa(pct, n, preco=10):
    return E(f"O adversário perde {pct}% de Agilidade {rod(n)}.", preco, efeitos=_mod("alvo", atributos={"VELOCIDADE": -pct}, rodadas=n))


def esquiva(pct, n, preco=10):
    return E(f"+{pct}% de esquiva {rod(n)}.", preco, efeitos=_mod("usuario", esquiva=pct, rodadas=n))


def folego(n, preco=None):
    return E(f"Recupera {n} de fôlego.", 10 if preco is None else preco, efeitos=[{"tipo": "energia", "alvo": "usuario", "quanto": n}])


def tira_folego(n):
    return E(f"O adversário perde {n} de fôlego.", n // 10 * 10, efeitos=[{"tipo": "energia", "alvo": "alvo", "quanto": -n}])


def rouba_folego(n):
    return E(f"Rouba {n} de fôlego do adversário.", 20, efeitos=[{"tipo": "energia", "alvo": "alvo", "quanto": -n},
                                                              {"tipo": "energia", "alvo": "usuario", "quanto": n}])


def torcida(n):
    return E(f"+{n} na sua Torcida.", 10, efeitos=[{"tipo": "torcida", "quanto": n}])


def prende(n):
    return E(f"O adversário fica Preso {rod(n)}: não troca nem esquiva.", 20, efeitos=[{"tipo": "prender", "rodadas": n}])


def cura(pct, quem="usuario"):
    frase = {"usuario": f"Recupera {pct}% do Vigor.", "aliado": f"Quem tem menos Vigor no bando recupera {pct}%.",
             "bando": f"Cura {pct}% do Vigor do bando inteiro."}[quem]
    return E(frase, 30, efeitos=[{"tipo": "cura", "alvo": quem, "fracao": pct / 100}])


def cura_no(pct, clima, pct_sob):
    _, cid, _, no = CLIMA[clima]
    return E(f"Recupera {pct}% do Vigor ({pct_sob}% {no}).", 0,
             efeitos=[{"tipo": "cura", "alvo": "usuario", "fracao": pct / 100, "sob": [cid], "fracao_sob": pct_sob / 100}])


def escudo(pct, rodadas=0, preco=20):
    return E(f"Ganha um escudo de {pct}% do Vigor {rod(rodadas) if rodadas else 'até ele quebrar'}.", preco,
             efeitos=[{"tipo": "escudo", "fracao": pct / 100, "rodadas": rodadas}])


def limpa():
    return E("Tira o estado negativo do usuário.", 10, efeitos=[{"tipo": "limpa_estado", "estado": "*"}])


def so_na(clima, efeito):
    """O efeito só vale nesse clima."""
    t, cid, _, no = CLIMA[clima]
    f = efeito["frase"]
    return E(f"{cap(no)}, {f[0].lower() + f[1:]}", 10, efeitos=[{**x, "se": {t: cid}} for x in efeito["efeitos"]])


def ou(quando, normal, especial, sufixo):
    """Um efeito, ou outro se a condição valer: "perde 10 de fôlego (30 se estiver com Chamusca)"."""
    se, _ = CONDICAO[quando]
    f = normal["frase"][:-1] + f" ({sufixo})."
    return E(f, normal["preco"], efeitos=[{**x, "se": {"nao": se}} for x in normal["efeitos"]] + [{**x, "se": se} for x in especial["efeitos"]])


def custo_dele(n, qtd=1):
    return E(pl(qtd, f"O próximo ataque do adversário gasta {n} de fôlego a mais.", f"Os # próximos ataques do adversário gastam {n} de fôlego a mais."), 10,
             efeitos=_mod("alvo", custo=n, ataques=qtd))


def suporte_barato(n):
    return E(f"O próximo golpe de suporte gasta {n} de fôlego a menos.", 10, efeitos=_mod("usuario", custo_suporte=-n, suportes=1))


def devolve(pct, gatilho="qualquer", menos=0):
    g = {"qualquer": "", "fisico": " físico", "magico": " mágico"}[gatilho]
    p = {"tipo": "protecao", "gatilho": gatilho, "devolve": pct / 100}
    if menos:
        p.update({"fisico": menos} if gatilho != "magico" else {}, **({"magico": menos} if gatilho != "fisico" else {}))
    volta = {100: "o dano volta inteiro", 50: "metade do dano volta", 25: "25% do dano volta"}[pct]
    return E(f"No próximo golpe{g} recebido, {f'{menos}% menos dano e ' if menos else ''}{volta} para quem bateu.", 10, efeitos=[p])


def castiga(gatilho, menos, qual):
    """O próximo golpe da categoria causa menos dano e deixa um estado em quem bateu."""
    banco, nome = ESTADO[qual]
    g = CAT[gatilho]
    k = {"fisico": menos} if gatilho == "fisico" else {"magico": menos}
    return E(f"O próximo golpe{g} recebido causa {menos}% menos dano e deixa {nome} em quem bateu.", 0,
             efeitos=[{"tipo": "protecao", "gatilho": gatilho, **k, "estado_atacante": banco}])


# ---------------------------------------------------------------- só dos suportes


def clima(qual):
    _, cid, o, _ = CLIMA[qual]
    return E(f"Invoca {o} por {RODADAS_DO_CAMPO} rodadas.", 0, efeitos=[{"tipo": "campo", "campo": cid}])


def estado(qual, quem="alvo"):
    banco, nome = ESTADO[qual]
    a = "a" if nome in ("Chamusca", "Tontura") else "o"
    return E(f"{nome} garantid{a} no adversário." if quem == "alvo" else f"O usuário fica com {nome}.", 0,
             efeitos=[{"tipo": "estado", "estado": banco, **({} if quem == "alvo" else {"alvo": quem})}])


def renova(pct, n, clima_=None):
    k = {"cura_rodada": pct / 100, "rodadas": n}
    if clima_:
        k["so_sob"] = CLIMA[clima_][1]
    return E(f"Recupera {pct}% do Vigor no fim de cada rodada de {CLIMA[clima_][2][2:]}." if clima_ else f"Recupera {pct}% do Vigor no fim das {n} próximas rodadas.", 0,
             efeitos=_mod("usuario", **k))


def suga(pct, n):
    return E(f"O adversário perde {pct}% do Vigor por rodada e o usuário recupera o mesmo, por {n} rodadas.", 0,
             efeitos=_mod("alvo", dreno_rodada=pct / 100, rodadas=n))


def queima(pct, n):
    return E(f"O adversário perde {pct}% do Vigor por rodada, por {n} rodadas.", 20, efeitos=_mod("alvo", dreno_rodada=pct / 100, sem_dono=True, rodadas=n))


def espinhos(pct, n):
    return E(f"{cap(rod(n))}, cada golpe que acertar o usuário tira {pct}% do Vigor de quem bateu.", 0, efeitos=_mod("usuario", espinhos=pct / 100, rodadas=n))


def cura_ao_apanhar(pct, n):
    return E(f"Nos {n} próximos golpes recebidos, recupera {pct}% do Vigor depois de cada um.", 0,
             efeitos=_mod("usuario", cura_ao_apanhar=pct / 100, recebidos=n))


def limite(pct, n):
    return E(f"Nenhum dos {n} próximos golpes recebidos tira mais que {pct}% do Vigor.", 0, efeitos=_mod("usuario", teto_dano=pct / 100, recebidos=n))


def nao_cai():
    return E("O próximo golpe que fosse derrubar o usuário o deixa com 1 de Vigor.", 0,
             efeitos=[{"tipo": "protecao", "gatilho": "qualquer", "hp_minimo": 1, "so_se_derrubar": True}])


def imune(n, qual="*"):
    nome = "estados negativos" if qual == "*" else ESTADO[qual][1]
    return E(f"Imune a {nome} {rod(n)}.", 0, efeitos=_mod("usuario", imune_estado=qual if qual == "*" else ESTADO[qual][0], rodadas=n))


def espelho():
    return E("O próximo estado negativo não pega e volta para o adversário.", 0, efeitos=_mod("usuario", bloqueia_estado="*", devolve_estado=True, rodadas=0))


def sem_redutor():
    return E("Ignora redutores até sair de campo.", 0, efeitos=_mod("usuario", imune_reducao=True))


def bote(pct=0):
    """O próximo ataque age primeiro (e bate mais)."""
    return E("O próximo ataque age primeiro" + (f" e causa +{pct}% de dano." if pct else "."), 10,
             efeitos=_mod("usuario", age_primeiro=True, ataques=1, **({"dano": pct} if pct else {})))


def age_depois():
    return E("Na próxima rodada, o adversário age por último.", 20, efeitos=_mod("alvo", age_depois=True, rodadas=1))


def dois_acertos(n):
    return E(pl(n, "O próximo ataque acerta mais 1 vez, com metade do dano.", "Os # próximos ataques acertam mais 1 vez, com metade do dano."), 0,
             efeitos=_mod("usuario", duplica=True, ataques=n))


def paga_vigor(pct, n):
    return E(f"Cada um custa {pct}% do Vigor.", 0, efeitos=_mod("usuario", recuo_hp=pct / 100, ataques=n))


def folego_rodada(n, rodadas):
    return E(f"+{n} de fôlego no começo das próximas {rodadas} rodadas.", 0, efeitos=_mod("usuario", folego_rodada=n, rodadas=rodadas))


def sem_ar(n):
    return E(f"{cap(rod(n))}, o adversário começa a rodada sem recuperar fôlego.", 0, efeitos=_mod("alvo", sem_folego=True, rodadas=n))


def sem_cura(n):
    return E(f"O adversário não recupera Vigor {rod(n)}.", 0, efeitos=_mod("alvo", sem_cura=True, rodadas=n))


def silencia(n):
    return E(f"O último golpe do adversário fica travado {rod(n)}.", 0, efeitos=_mod("alvo", trava_golpe=True, rodadas=n))


def provoca(n):
    return E(f"O adversário só pode atacar ou se concentrar {rod(n)}.", 0, efeitos=_mod("alvo", so_ataca=True, rodadas=n))


def faz_errar(pct, n):
    return E(f"{cap(rod(n))}, os ataques do adversário têm {pct}% de chance de errar.", 0, efeitos=_mod("alvo", precisao=-pct, rodadas=n))


def adaptar():
    return E("Ele se adapta uma vez ao elemento do adversário, sem precisar apanhar.", 0, efeitos=[{"tipo": "adaptar"}])


def melhor_elemento():
    return E("Bate com o elemento que mais machuca o adversário, entre Terra e os elementos a que ele já se adaptou.", 10, {"melhor_elemento": True})


def acorda_asa():
    return E("Acorda a asa caída na hora, mesmo sem estar ferido.", 0, efeitos=[{"tipo": "acorda_asa"}])


def quedas(*poderes):
    """Um golpe só, dividido em pancadas de força diferente: a soma delas é o poder do cartão."""
    lista = ", ".join(map(str, poderes[:-1])) + f" e {poderes[-1]}"
    return E(f"Acerta {len(poderes)} vezes, cada queda mais forte: {lista} de poder.", 0, {"quedas": list(poderes)})


def ilusao():
    return E("Cria uma ilusão: o próximo golpe recebido acerta nela.", 0, efeitos=[{"tipo": "ilusao"}])


def ao_esquivar(n):
    return E(f"Cada esquiva devolve {n} de fôlego.", 0, efeitos=[{"_junta": {"ao_esquivar": {"energia": n}}}])


def troca(frase=None, **k):
    return E("Troca por um aliado da reserva" + (f", {frase}." if frase else "."), 0, efeitos=[{"tipo": "troca", **k}])


def armadilha(frase, cargas=2, **k):
    """Armadilha no lado do adversário: pega quem atacar ou entrar."""
    return E(f"Armadilha ({cargas} cargas): o adversário que atacar ou entrar {frase}.", 0, efeitos=[{"tipo": "armadilha", "cargas": cargas, **k}])


def proximo_aliado(frase, cargas=1, **k):
    quem = "O próximo aliado a entrar" if cargas == 1 else f"Os {cargas} próximos aliados a entrar"
    return E(f"{quem} {frase}.", 0, efeitos=[{"tipo": "armadilha", "lado": "proprio", "cargas": cargas, **k}])


def bruto(frase, *efeitos, preco=0):
    return E(frase, preco, efeitos=list(efeitos))


def mod(alvo, **k):
    return _mod(alvo, **k)[0]


# ---------------------------------------------------------------- os golpes
G = {}


def A(gid, folego_, *partes, extra=0):
    """Ataque. ``extra``: folga de poder dos golpes exclusivos (assinaturas)."""
    G[gid] = {"tipo": "A", "energia": folego_, "partes": partes, "extra": extra}


def S(gid, folego_, *partes, exige=None, prioridade=False, curto=None):
    """Suporte. ``curto``: a mesma frase escrita à mão, para caber nas 4 linhas do quadro da Rinha (com os mesmos números)."""
    G[gid] = {"tipo": "S", "energia": folego_, "partes": partes, "exige": exige, "prioridade": prioridade, "curto": curto}


exec((Path(__file__).resolve().parent / "revisao_golpes.py").read_text(encoding="utf-8"))


# ---------------------------------------------------------------- montagem


def poder(g):
    if any(p["regra"].get("gasta_tudo") for p in g["partes"]):
        return 100  # 50 + o mínimo de 50
    total = g["energia"] + 50 - sum(p["preco"] for p in g["partes"]) + g["extra"]
    n = next((p["regra"]["acertos"] for p in g["partes"] if "acertos" in p["regra"]), 1)
    if any("sequencia" in p["regra"] for p in g["partes"]):
        return total // 2
    for p in g["partes"]:
        assert sum(p["regra"].get("quedas", [total])) == total, g
    return total // n


def frase(g):
    f = []
    ex = g.get("exige")
    if ex:
        f.append({"estado": "Só funciona se o adversário tiver um estado negativo.", "bonus": "Só funciona se o adversário tiver um bônus."}.get(ex)
                 or f"Só funciona {CLIMA[ex][3]}.")
    if g.get("prioridade"):
        f.append("Age primeiro.")
    f += [p["frase"] for p in g["partes"] if p["frase"]]
    if not f:
        return "Golpe simples, sem efeito." + (" Não gasta fôlego." if g["energia"] == 0 else "")
    f = " ".join(f)
    if g.get("curto"):
        numeros = [sorted(re.findall(r"\d+%?", t)) for t in (f, g["curto"])]
        assert numeros[0] == numeros[1], f"a frase curta mudou os números: {f} / {g['curto']}"
        return g["curto"]
    return f


def regras(g, nome):
    """O que vai para ataques.json ou suportes.json."""
    if g["tipo"] == "A":
        r = {"nome": nome, "texto": frase(g)}
        dano = []
        for p in g["partes"]:
            for k, v in p["regra"].items():
                if k == "dano_extra":
                    dano += v
                else:
                    r[k] = v
            if p["efeitos"]:
                r.setdefault("apos_acao" if p["fim"] else "apos_dano", []).extend(json.loads(json.dumps(p["efeitos"])))
        if dano:
            r["dano_extra"] = dano
        for lista in ("apos_dano", "apos_acao"):
            if lista in r:
                partes_dos_mods(r[lista])
        return r if len(r) > 2 else None
    ef = []
    for p in g["partes"]:
        for e in json.loads(json.dumps(p["efeitos"])):
            if "_junta" in e:
                ef[-1].update(e["_junta"])
            else:
                ef.append(e)
    partes_dos_mods(ef)
    ex = g["exige"]
    exige = {} if not ex else {"estado": {"estado_alvo": True}, "bonus": {"bonus_alvo": True}}.get(ex) or {CLIMA[ex][0]: CLIMA[ex][1]}
    r = {"nome": nome, "texto": frase(g), "exige": exige, "efeitos": ef}
    if g["prioridade"]:
        r["prioridade"] = True
    if any(p["regra"].get("nao_repete") for p in g["partes"]):
        r["nao_repete"] = True
    return r


def partes_dos_mods(efeitos):
    """Dois modificadores do mesmo golpe no mesmo galeto não podem se apagar: cada um ganha a sua parte."""
    visto = {}
    for e in efeitos:
        if e.get("tipo") == "mod" and not e.get("se"):
            n = visto.get(e["alvo"], 0)
            if n:
                e["parte"] = n + 1
            visto[e["alvo"]] = n + 1


def aplicar():
    def ler(nome):
        return json.loads((DADOS / nome).read_text(encoding="utf-8"))

    def gravar(nome, dados, fim=""):
        (DADOS / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=1) + fim, encoding="utf-8")

    grade, golpes, sup, atq = ler("aprendizado.json"), ler("golpes.json"), ler("suportes.json"), ler("ataques.json")
    nomes, faltam = {}, set()

    def revisar(it):
        gid = it["id"]
        g = G.get(gid)
        if g is None:
            faltam.add(gid)
            return
        nomes[gid] = it["nome"] = NOMES.get(gid, it["nome"])
        if "banco" not in it:
            it["banco"] = {k: it.get(k) for k in ("poder", "energia", "descricao", "estado", "chance_estado")}
        est = next((p["estado"] for p in g["partes"] if p["estado"]), None)
        it["energia"] = g["energia"]
        it["poder"] = poder(g) if g["tipo"] == "A" else None
        it["descricao"] = it["efeito"] = frase(g)
        it["estado"], it["chance_estado"] = est if est else (None, None)
        it["efeito_nucleo"] = {}
        if g["tipo"] == "S":
            it["categoria"] = "suporte"
        it["balanceado"] = "revisao_22_12"

    for lista in grade["especies"].values():
        for it in lista:
            revisar(it)
    usados = set(nomes)
    for it in golpes["golpes"]:
        if it["id"] in G:
            revisar(it)
    if faltam:
        raise SystemExit("golpes da grade sem revisão: " + ", ".join(sorted(faltam)))
    if set(G) - usados:
        raise SystemExit("golpes revisados que ninguém aprende: " + ", ".join(sorted(set(G) - usados)))
    sup["golpes"] = {gid: regras(g, nomes[gid]) for gid, g in sorted(G.items()) if g["tipo"] == "S" and gid != "concentracao"}
    atq["golpes"] = {gid: r for gid, g in sorted(G.items()) if g["tipo"] == "A" and (r := regras(g, nomes[gid]))}
    aviso = "Revisão do combate de 22/12/2026: gerado por ferramentas/revisao_combate.py (golpes em revisao_golpes.py). Não editar à mão."
    sup["_origem"] = atq["_origem"] = aviso
    golpes["estados"] = ESTADOS
    especies = ler("especies.json")
    lista = especies["especies"] if isinstance(especies.get("especies"), list) else list(especies["especies"].values())
    for e in lista:
        dividida = next((p for p, quem in QUEM_DIVIDE.items() if e["numero"] in quem), None)
        if dividida or e["numero"] in PASSIVAS:                          # quem espera a ficha do dono fica com a passiva em branco
            e.pop("passiva_id", None)
            if dividida:
                e["passiva_id"] = dividida
            e["passiva"], e["passiva_descricao"] = DIVIDIDAS[dividida] if dividida else PASSIVAS[e["numero"]]
        if e["id"] in ATRIBUTOS:
            e["atributos_nivel_50"] = dict(zip(("ataque_fisico", "ataque_magico", "defesa_fisica", "defesa_magica", "hp", "velocidade"), ATRIBUTOS[e["id"]]))
        assert sum(e["atributos_nivel_50"].values()) == SOMA[e["raridade"]], f"{e['id']}: a soma dos atributos não é a da raridade"
        e.pop("habito", None)
        if e["numero"] in HABITOS:
            habito, passos = HABITOS[e["numero"]]
            aprende = {i["id"] for i in grade["especies"][str(e["numero"])] if i["metodo"] == "nivel"}
            fora = {g for p in passos for g in p.get("golpes", [])} - aprende
            if fora:
                raise SystemExit(f"hábito do #{e['numero']:03d} cita golpes que ele não aprende por nível: {sorted(fora)}")
            e["habito"] = {"texto": habito, "regras": passos}
    campos = ler("campos.json")
    for cid, muda in CAMPOS.items():
        campos["campos"][cid].update(muda)
        campos["campos"][cid]["rodadas"] = RODADAS_DO_CAMPO
    gravar("aprendizado.json", grade, "\n")
    gravar("golpes.json", golpes)
    gravar("suportes.json", sup)
    gravar("ataques.json", atq)
    galetario.numerar(especies["especies"])
    gravar("especies.json", especies)
    gravar("campos.json", campos)
    print(f"{len(G)} golpes, {len(PASSIVAS) + len(DIVIDIDAS)} passivas e {len(CAMPOS)} campos revisados.")


def tabela():
    grade = json.loads((DADOS / "aprendizado.json").read_text(encoding="utf-8"))
    vistos = {}
    for lista in grade["especies"].values():
        for it in lista:
            vistos.setdefault(it["id"], it)
    por = {}
    for gid, it in vistos.items():
        por.setdefault((it["elemento"] or "Sem elemento", G[gid]["tipo"]), []).append((it, gid))
    for (el, tipo), l in sorted(por.items()):
        print(f"\n### {el} · {'ataques' if tipo == 'A' else 'suportes'} ({len(l)})\n")
        print("| Golpe | Fôlego | Poder | O que faz |\n|---|---|---|---|" if tipo == "A" else "| Golpe | Fôlego | O que faz |\n|---|---|---|")
        for it, gid in sorted(l, key=lambda x: (x[0]["categoria"], G[x[1]]["energia"], x[0]["nome"])):
            g = G[gid]
            p = f" {poder(g)} {'físico' if it['categoria'] == 'fisico' else 'mágico'} |" if tipo == "A" else ""
            print(f"| {NOMES.get(gid, it['nome'])} | {g['energia']} |{p} {frase(g)} |")


def guia():
    """Troca no COMBATE.md o que fica entre as marcas: as listas de passivas, de hábitos e de golpes."""
    import contextlib
    import io
    arq = Path(__file__).resolve().parents[1] / "COMBATE.md"
    texto = arq.read_text(encoding="utf-8")
    especies = json.loads((DADOS / "especies.json").read_text(encoding="utf-8"))["especies"]
    lista = especies if isinstance(especies, list) else list(especies.values())
    passivas = ["| Espécie | Passiva | O que faz |", "|---|---|---|"] + [
        f"| {e['galetario']:03d} {e['nome']} | {e['passiva']} | {e['passiva_descricao']} |" for e in sorted(lista, key=lambda e: e["galetario"])]
    habitos = ["| Espécie | Jeito de brigar |", "|---|---|"] + [
        f"| {e['galetario']:03d} {e['nome']} | {e['habito']['texto'] if 'habito' in e else 'à espera da ficha do dono'} |"
        for e in sorted(lista, key=lambda e: e["galetario"])]
    saida = io.StringIO()
    with contextlib.redirect_stdout(saida):
        tabela()
    for marca, novo in (("PASSIVAS", "\n".join(passivas)), ("HABITOS", "\n".join(habitos)), ("GOLPES", saida.getvalue().strip())):
        ini, fim = f"<!-- {marca}: gerado -->", f"<!-- fim {marca} -->"
        texto = texto[:texto.index(ini) + len(ini)] + "\n" + novo + "\n" + texto[texto.index(fim):]
    arq.write_text(texto, encoding="utf-8")


if __name__ == "__main__":
    tabela() if "--tabela" in sys.argv else guia() if "--guia" in sys.argv else aplicar()
