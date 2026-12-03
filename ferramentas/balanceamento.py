"""Grande balanceamento dos golpes (29/11/2026, pedido do dono com "total liberdade").

O banco de design continua sendo a base (nada aqui é gravado nele). Esta tabela é aplicada por cima do banco pelos
exportadores, golpe a golpe:
  - exportar_dados_jogo.py e exportar_aprendizado.py trocam poder, fôlego, estado, chance, categoria e descrição e
    guardam o valor antigo em "banco" (para o relatório antes → depois);
  - exportar_suportes.py gera suportes.json (efeitos dos suportes) e ataques.json (regras dos ataques) a partir daqui.

Por que mudar (o "meta" medido em 29/11):
  - uma luta dura ~3 ações de cada lado; 1 ação gasta num suporte só vale se render mais que um ataque. Os suportes
    do banco davam +12% a +28% num atributo por 1–2 ações, e o dano cresce menos que o atributo
    (ataque/(ataque + 1,5·defesa)): +28% de Ataque ≈ +15% de dano. Ninguém tinha motivo para usar;
  - golpes baratos (25–30 de fôlego) rendiam menos poder por fôlego que os médios: nunca valia a pena;
  - 9 golpes básicos faziam a mesma coisa (+10 de poder com uma condição), 7 proteções, 11 redutores de 12–25%,
    18 bônus em si mesmo;
  - mecânicas que existiam sem nenhum golpe: Mira anatômica (pressão, ruptura, precisão, Guarda), Choque (o banco
    diz "a definir quando existir golpe que aplique paralisia"), golpe em sequência, ordem de ação, troca com bônus.

03/12: a Mira anatômica saiu do jogo (medida: não decidia lutas curtas) e entrou a Torcida do Terreiro; os golpes
que usavam pressão, precisão de região ou Guarda foram redesenhados (motivo "a Mira saiu do jogo").

Curva de poder (golpe sem efeito): 0→40, 25→75, 30→80, 35→90, 40→95, 45→100, 50→110, 55→115, 60→120, 70→130,
75→135, 90→155, 100→170. Efeitos custam poder (Chamusca 30% ≈ 18; prioridade ≈ 20; dreno 50% ≈ 25%...).
Suportes de bônus usam "% de dano" (linear e fácil de ler) no lugar de "% de Ataque".
"""

ATR = {"ATF": "ATAQUE_FISICO", "ATM": "ATAQUE_MAGICO", "DFF": "DEFESA_FISICA", "DFM": "DEFESA_MAGICA", "VEL": "VELOCIDADE"}

CURVA = {0: 40, 20: 70, 25: 75, 30: 80, 35: 90, 40: 95, 45: 100, 50: 110, 55: 115, 60: 120, 65: 125, 70: 130,
         75: 135, 80: 140, 90: 155, 100: 170}


# ---------------------------------------------------------------------------------------------- blocos de efeito
def mod(alvo, acoes=0, **kw):
    """Bônus/redutor por N ações do afetado (0 = até sair de campo). ATF/ATM/DFF/DFM/VEL em % de atributo; os outros
    campos vão direto: dano (% do dano causado), recebido (% do dano recebido; negativo = menos), precisao, esquiva,
    sem_guarda, imune_estado, imune_reducao, cura_rodada/dreno_rodada (com rodadas), carga (+% no próximo golpe),
    foco_precisao, foco_pressao, recuo_hp..."""
    e = {"tipo": "mod", "alvo": alvo, "acoes": acoes}
    atributos = {ATR[k]: kw.pop(k) for k in list(kw) if k in ATR}
    if atributos:
        e["atributos"] = atributos
    e.update(kw)
    return e


def campo(cid, rodadas=None):
    e = {"tipo": "campo", "campo": cid}
    if rodadas:
        e["rodadas"] = rodadas
    return e


def cura(alvo, fracao, **kw):
    return dict({"tipo": "cura", "alvo": alvo, "fracao": fracao}, **kw)


def protecao(gatilho, fisico=0, magico=0, consumo="acao", **kw):
    return dict({"tipo": "protecao", "gatilho": gatilho, "fisico": fisico, "magico": magico, "consumo": consumo}, **kw)


def energia(alvo, quanto, **se):
    e = {"tipo": "energia", "alvo": alvo, "quanto": quanto}
    if se:
        e["se"] = se
    return e


def se(efeito, **cond):
    return dict(efeito, se=cond)


def estado(nome, chance=1.0):
    return {"tipo": "estado", "estado": nome, "chance": chance}


def pressao(regiao, quanto):
    """Pressão extra na Mira: regiao = "mira" (a mirada), "todas" ou uma região (CABECA, ASAS, TRONCO, PERNAS)."""
    return {"tipo": "pressao", "regiao": regiao, "quanto": quanto}


def torcida(quanto, de="proprio"):
    """Mexe na Torcida (03/12): + enche a do usuário; com de="alvo", − esvazia a do adversário."""
    return {"tipo": "torcida", "quanto": quanto, "de": de}


def prender(acoes):
    return {"tipo": "prender", "acoes": acoes}


def armadilha(**kw):
    """Armadilha no lado do adversário (lado="proprio": no seu, a favor). todas_entradas: pega também quem entra
    depois de um nocaute (não só quem troca por vontade própria)."""
    return dict({"tipo": "armadilha", "todas_entradas": True}, **kw)


# ---------------------------------------------------------------------------------------------- golpes
def A(poder, en, desc, estado=None, chance=None, cat=None, nome=None, motivo="", nucleo=None, **regras):
    """Golpe de ataque. regras vão para ataques.json (poder_se, apos_dano, apos_acao, estado_regras, dano_extra,
    prioridade, acertos, acertos_se, sequencia, sem_esquiva, ignora_protecao, recuo, dreno, vigor_perdido, invoca,
    usa_defesa, quebra, ignora_bonus_defesa). As regras de Mira (pressao_extra, precisao_total, ignora_guarda,
    bonus_regiao) saíram em 03/12 com a Mira."""
    return {"tipo": "ataque", "poder": poder, "energia": en, "descricao": desc, "estado": estado,
            "chance_estado": chance, "categoria": cat, "nome": nome, "motivo": motivo, "nucleo": nucleo or {},
            "regras": regras}


def S(en, desc, efeitos, exige=None, prioridade=False, cat=None, nome=None, motivo="", estado=None, chance=None):
    """Golpe sem dano (suporte, cura, contra-ataque): efeitos vão para suportes.json."""
    return {"tipo": "suporte", "poder": None, "energia": en, "descricao": desc, "estado": estado, "chance_estado": chance,
            "categoria": cat, "nome": nome, "motivo": motivo, "efeitos": efeitos, "exige": exige or {},
            "prioridade": prioridade}


B = "básico repetido (9 básicos davam +10 de poder com condição)"
SUP = "suporte fraco demais para gastar 1 de ~3 ações da luta"
DUP = "repetia outro golpe do mesmo kit"

GOLPES = {
    # ======================================================================================== sem elemento / Neutro
    "G092": A(40, 0, "Cocoricó que anima a torcida: +15 na sua Torcida ao acertar. Não gasta fôlego.",
              apos_dano=[torcida(15)], motivo=B + "; " + "a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G085": A(35, 0, "Bicada rápida: age antes do adversário. Não gasta fôlego.", prioridade=True,
              motivo="era uma bicada simples igual à Garra Afiada; ganhou prioridade"),
    "G087": A(60, 25, "Tranco rápido: age antes do adversário, mesmo sendo mais lento.", prioridade=True,
              motivo="o bônus só valia ao entrar por troca; o Cocórak, lento, ganha um golpe para finalizar"),
    "G086": A(55, 25, "Rasteira: −20% de Agilidade do adversário por 2 ações.", apos_dano=[mod("alvo", 2, VEL=-20)],
              motivo="a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G091": A(70, 30, "Desmonta a postura: os golpes do adversário causam 20% menos dano nas 2 próximas ações dele.",
              apos_dano=[mod("alvo", 2, dano=-20)], motivo="−15% de Ataque Físico rendia ~−8% de dano"),
    "G088": A(45, 35, "Gira acertando 2 vezes e varre as armadilhas do seu lado do campo.", acertos=2,
              apos_dano=[{"tipo": "limpar_armadilhas", "silencioso": True}], motivo="−10% de Defesa por 1 ação; vira o giro que limpa o campo"),
    "G093": A(85, 40, "Grito que levanta a torcida: +20 na sua Torcida ao acertar.", apos_dano=[torcida(20)],
              motivo="redutor de 8–12% repetido; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G089": A(95, 45, "Investida de peito aberto: depois do golpe, o próximo golpe recebido causa 25% menos dano.",
              apos_acao=[protecao("qualquer", 25, 25, consumo="acerto", expira_acoes=2)],
              motivo="era só dano; ganhou um escudo para diferenciar da Investida de Terreiro"),
    "G090": A(130, 55, "Investida com tudo: muito forte, mas o usuário perde 25% do dano que causar.", recuo=0.25,
              motivo="dano puro abaixo da curva; ganhou poder com recuo"),
    "G095": S(30, "Pose de vitória: +30 na sua Torcida e cura 10% do Vigor.", [torcida(30), cura("proprio", 0.10)],
              motivo="era a 7ª proteção de −20%; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G101": S(40, "Instinto de briga: +25% de dano por 3 ações e +20 na sua Torcida.",
              [mod("proprio", 3, dano=25), torcida(20)], motivo="o banco não tinha descrição vigente; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G099": S(30, "Sacode o corpo: remove todos os redutores do usuário e ganha +20% de Agilidade por 2 ações.",
              [{"tipo": "limpa_redutores"}, mod("proprio", 2, VEL=20)], motivo="+15% de Agilidade repetido; agora limpa redutores"),
    "G097": S(35, "Cuida do bando: tira o estado negativo de todos os aliados e cura 10% do Vigor de cada um.",
              [{"tipo": "cura_estado_bando", "fracao": 0.10}], motivo="3ª cura de ~18%; agora cura os estados do bando todo"),
    "guarda_do_tatu": S(30, "Age antes do adversário: o próximo golpe recebido causa 50% menos dano e 30% volta para o atacante.",
                        [protecao("qualquer", 50, 50, expira_acoes=1, devolve=0.30)], prioridade=True,
                        motivo="não tinha descrição; vira a defesa rápida (age primeiro)"),
    "elo_regenerativo": S(35, "Elo de cura: recupera 8% do Vigor no fim de cada rodada, por 5 rodadas.",
                          [mod("proprio", rodadas=5, cura_rodada=0.08)], motivo="cura de 25% repetida; agora cura aos poucos"),
    "G100": S(25, "Limpa o terreiro: remove as armadilhas do seu lado, o clima e o santuário. Se tirou algo, recupera 15 de fôlego.",
              [{"tipo": "dissipa_campo", "limpa_armadilhas": True, "energia": 15}],
              motivo="só limpava armadilhas (o indomado nunca arma); agora também desfaz clima e santuário"),

    # ======================================================================================== Fogo
    "G006": A(40, 0, "Faísca básica, sem gastar fôlego: 10% de chance de Chamusca (25% no Ensolarado).", "Queimadura", 0.10,
              estado_regras=[{"se": {"clima": "ensolarado"}, "chance": 0.25}], motivo=B),
    "G007": A(60, 25, "Cinzas nos olhos: na próxima ação, a mira do adversário erra mais (−25% de precisão).",
              apos_dano=[mod("alvo", 1, precisao=-25)], motivo="3º golpe de fogo ~70 com chance de Chamusca"),
    "cococombustao": A(70, 30, "Rajada mágica de fogo: 30% de chance de Chamusca.", "Queimadura", 0.30,
                       motivo="assinatura: vira o golpe de Chamusca do Pirococó"),
    "G008": A(50, 40, "Roda de fagulhas: acerta 2 vezes.", acertos=2,
              motivo="o texto do banco falava de um atributo que não entra no dano; vira golpe duplo"),
    "G009": A(95, 50, "Queima mais quanto mais ferido: até +60% de dano com o Vigor baixo.", vigor_perdido=60,
              motivo="o bônus (+10% DfM com pouco fôlego) quase nunca valia; combina com a Chama Reencarnada"),
    "G010": A(135, 75, "Erupção: no Ensolarado, 30% de Chamusca; sem sol, tira 15 de fôlego do adversário.", "Queimadura", 0.30,
              estado_regras=[{"se": {"sem_clima": "ensolarado"}, "chance": 0}],
              apos_dano=[energia("alvo", -15, sem_clima="ensolarado")], motivo="mesma ideia, números maiores"),
    "ave_fenix": A(180, 90, "O Pirococó se lança como uma fênix de fogo. Depois de renascer pela Chama Reencarnada, poder 240.",
                   poder_se=[{"se": {"usuario_renasceu": True}, "poder": 240}],
                   motivo="assinatura mais fraca das três; agora conversa com a passiva"),
    "G011": S(20, "Invoca o Ensolarado por 5 rodadas: Fogo +25%, Água −25%.", [campo("ensolarado", 5)],
              motivo="clima custava 30 e durava o mesmo que o integrado; o banco manda 20 para invocar"),
    "G012": S(35, "Brasa no corpo: o próximo golpe físico recebido causa 30% menos dano e deixa o atacante com Chamusca.",
              [protecao("fisico", 30, expira_acoes=3, estado_atacante="Queimadura")],
              motivo="proteção de −20% repetida; agora queima quem encosta"),
    "G013": S(35, "Cobre o adversário de cinzas: Chamusca garantida (se ele não tiver outro estado).",
              [estado("Queimadura")], motivo="redutor de 12% repetido; vira o golpe de estado garantido do Fogo"),
    "G014": S(40, "Reacende a chama: cura 35% do Vigor (50% no Ensolarado) e tira a Chamusca do usuário.",
              [cura("proprio", 0.35, sob=["ensolarado"], fracao_sob=0.50, remove_estado=True)],
              motivo="18% não pagava a ação"),
    "G131": S(30, "Cinza nos olhos: −25% de precisão do adversário por 2 ações, e a torcida dele esfria (−25).",
              [mod("alvo", 2, precisao=-25), torcida(-25, "alvo")], motivo="redutor de AtM com sol obrigatório; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G143": S(60, "Armadura de brasa: +50% de Defesa Física e Mágica até sair de campo.",
              [mod("proprio", 0, DFF=50, DFM=50)], motivo="já era forte; só o custo baixou"),
    "G117": S(45, "Exige Ensolarado: −30% de dano recebido por 4 ações e imunidade à Chamusca.",
              [mod("proprio", 4, recebido=-30, imune_estado="Queimadura")], exige={"clima": "ensolarado"},
              motivo="+30% de Defesa por 2 ações custando 75"),
    "G119": S(45, "Duas chamas: +50% de dano nas 2 próximas ações; cada golpe com dano custa 8% do Vigor.",
              [mod("proprio", 2, dano=50, recuo_hp=0.08)], motivo="+28% por 1 ação custando 85 e exigindo sol"),
    "G002": A(70, 30, "Esporada em brasa: 25% de chance de Chamusca.", "Queimadura", 0.25, motivo="números na curva"),
    "G142": A(75, 35, "Mordida que segura: o adversário não pode trocar por 2 ações.", apos_dano=[prender(2)],
              motivo="igual à Espora Incandescente"),
    "gc018o004": A(65, 35, "Clarão: age antes do adversário.", prioridade=True, motivo="3º fogo ~70 com Chamusca"),
    "G003": A(80, 35, "Galope desesperado: até +60% de dano com o Vigor baixo.", vigor_perdido=60,
              motivo="dependia de armadilha (rara); combina com a Fúria do Deserto, que gasta Vigor"),
    "gc015o004": A(75, 40, "Ataca e se cobre de cinza viva: o próximo golpe recebido causa 35% menos dano (vale mesmo se errar).",
                   apos_acao=[protecao("qualquer", 35, 35, consumo="acerto", expira_acoes=2)], motivo="mesma ideia, mais poder"),
    "G144": A(90, 45, "Arrasta pelo magma: +35% de dano contra quem está com Chamusca.",
              dano_extra=[{"se": {"alvo_estado": "Queimadura"}, "pct": 35}], nucleo={"-": ["bonus_dano_se_queimado"]},
              motivo="bônus maior"),
    "gc018o005": A(100, 50, "Fogo que floresce no veneno: +30% de dano contra adversário Envenenado.",
                   dano_extra=[{"se": {"alvo_estado": "Envenenamento"}, "pct": 30}], motivo="+12% não se notava"),
    "G004": A(95, 50, "Garra que racha a armadura: −25% de Defesa Física do adversário por 2 ações; 15% de Chamusca.",
              "Queimadura", 0.15, apos_dano=[mod("alvo", 2, DFF=-25)], motivo="3º golpe que desfazia bônus de defesa"),
    "gc015o005": A(85, 55, "Anel de fogo no céu: também invoca o Ensolarado por 4 rodadas (vale mesmo se errar).",
                   invoca={"campo": "ensolarado", "rodadas": 4}, motivo="fogo médio com Chamusca repetido"),
    "G005": A(110, 60, "Martelada que quebra defesas: antes do dano, desfaz os bônus de defesa e as proteções do adversário.",
              quebra=True, motivo="ignorar 30% dos bônus quase nunca mudava nada"),

    # ======================================================================================== Água
    "G020": A(35, 0, "Gota rápida: age antes do adversário. Não gasta fôlego.", prioridade=True, motivo=B),
    "G021": A(70, 20, "Corte de orvalho barato; na Chuva, devolve 10 de fôlego.", apos_dano=[energia("proprio", 10, clima="chuva")],
              motivo="golpe barato rendia menos que os médios"),
    "G016": A(60, 25, "Rabada pesada que usa a Defesa Física no lugar do Ataque; −15% de Agilidade do adversário por 2 ações.",
              usa_defesa=1.0, apos_dano=[mod("alvo", 2, VEL=-15)],
              motivo="o Cocórrego (Ataque 45) não tinha golpe barato que machucasse"),
    "O01403": A(70, 30, "Pinça e enfraquece: o próximo golpe do adversário causa 30% menos dano.",
                apos_dano=[{"tipo": "enfraquece", "pct": 30, "rodadas": 2}], motivo="30% de chance de −10% não se notava"),
    "G017": A(80, 35, "Pancada de corpo: usa a Defesa Física no lugar do Ataque.", usa_defesa=1.0,
              motivo="bônus só ao entrar por troca; Ataque 45 do Cocórrego; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "estalo_das_branquias": A(80, 35, "Estalo d'água: poder 110 se o usuário recuperou Vigor desde a última ação.",
                              poder_se=[{"se": {"usuario_curado": True}, "poder": 110}], motivo="mesma ideia, mais clara"),
    "G022": A(55, 35, "Coluna de espuma que afoga: 50% de chance de Afogamento.", "Afogamento", 0.50,
              motivo="golpe mágico do Cocórrego (Ataque Mágico 45): vale pelo estado"),
    "G018": A(75, 45, "Correnteza que cansa: o adversário perde 20 de fôlego (35 se estiver Afogado).",
              apos_dano=[energia("alvo", -35, alvo_estado="Afogamento"), se(energia("alvo", -20), nao={"alvo_estado": "Afogamento"})],
              motivo="dano com Ataque 45 não serve; vale pelo fôlego"),
    "punho_da_fortaleza": A(110, 50, "Golpe físico de Água que usa a Defesa Física do Cocórrego no lugar do Ataque Físico.",
                            motivo="assinatura: continua o golpe mais forte do tanque"),
    "G023": A(100, 50, "Redemoinho que prende: o adversário não pode trocar por 3 ações.", apos_dano=[prender(3)],
              motivo="4 golpes de água ~90/50 quase iguais"),
    "diluvio_branquial": A(90, 50, "Dilúvio: na Chuva, acerta 2 vezes (o 2º com metade do poder).",
                           acertos_se={"se": {"clima": "chuva"}, "acertos": 2, "fracao_segundo": 0.5},
                           motivo="não tinha efeito; agora conversa com a Chuva"),
    "gc016o005": A(90, 50, "Espiral de monção: 30% de chance de Afogamento (40% na Ventania).", "Afogamento", 0.30,
                   estado_regras=[{"se": {"clima": "ventania"}, "chance": 0.40}], motivo="chance maior"),
    "G019": A(100, 55, "Golpe de corpo (usa a Defesa Física): poder 130 contra adversário com mais fôlego que o usuário.",
              usa_defesa=1.0, poder_se=[{"se": {"alvo_mais_folego": True}, "poder": 130}],
              motivo="usava o Ataque Físico 45 do Cocórrego"),
    "G024": A(135, 70, "Onda gigante de bolhas: poder 155 na Chuva.", poder_se=[{"se": {"clima": "chuva"}, "poder": 155}],
              motivo="números na curva"),
    "prisao_abissal": A(65, 60, "Golpe mágico de Água. 70% de chance de causar Afogamento. Também invoca Chuva por 4 rodadas (golpes de Água +25%, de Fogo −25%).",
                        "Afogamento", 0.70, motivo="custo: 75 nas tabelas, 50 na regra de invocação; ficou 60"),
    "G026": S(25, "Névoa densa: o próximo golpe mágico recebido causa 50% menos dano.",
              [protecao("magico", 0, 50, expira_acoes=3)], motivo="−25% não pagava a ação"),
    "G025": S(20, "Invoca a Chuva por 5 rodadas: Água +25%, Fogo −25%.", [campo("chuva", 5)], motivo="clima: custo 20 do banco"),
    "gc016o004": S(30, "Redoma de orvalho: o usuário fica imune a estados negativos por 4 ações.",
                   [mod("proprio", 4, imune_estado=True)], motivo="repetia a Névoa Protetora"),
    "G028": S(40, "Banho que cura 40% do Vigor do aliado mais ferido (até na reserva).", [cura("aliado", 0.40)],
              motivo="20% não pagava a ação"),
    "G027": S(35, "Troca por um aliado da reserva, que entra curando 25% do Vigor.", [{"tipo": "troca", "cura_entrante": 0.25}],
              motivo="8% de cura não se notava"),
    "G104": S(40, "Véu d'água: −35% de dano mágico recebido até sair de campo.",
              [mod("proprio", 0, recebido=-35, recebido_categoria="magico")], motivo="+20% de DfM por 2 ações"),
    "G137": S(35, "Lamaçal: o adversário não pode trocar e perde 30% de Agilidade por 3 ações.",
              [prender(3), mod("alvo", 3, VEL=-30)], motivo="o banco não tinha descrição vigente (golpe sem efeito)"),
    "G122": S(40, "Maré que entorpece: Afogamento garantido (se o adversário não tiver outro estado).",
              [estado("Afogamento")], motivo="o banco não tinha descrição vigente (golpe sem efeito)"),
    "G130": S(35, "Neblina: a mira do adversário erra mais (−30% de precisão) por 3 ações.", [mod("alvo", 3, precisao=-30)],
              motivo="o banco não tinha descrição vigente (golpe sem efeito)"),
    "G112": S(60, "Coroa de aguaceiro: invoca a Chuva por 5 rodadas e cura 10% do Vigor do usuário em cada rodada de chuva.",
              [campo("chuva", 5), mod("proprio", rodadas=5, cura_rodada=0.10, so_sob="chuva")],
              motivo="o banco não tinha descrição vigente (golpe sem efeito)"),

    # ======================================================================================== Planta
    "G034": A(40, 0, "Semente que suga: recupera 50% do dano causado. Não gasta fôlego.", dreno=0.5, motivo=B),
    "G029": A(40, 0, "Chicote rápido: não pode ser esquivado. Não gasta fôlego.", sem_esquiva=True, motivo=B + "; " + "a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G035": A(55, 25, "Perfume tóxico barato: 30% de chance de Envenenamento.", "Envenenamento", 0.30, motivo="chance maior"),
    "gc018o003": A(60, 30, "Pólen em brasa: 30% de chance de Chamusca.", "Queimadura", 0.30,
                   motivo="era igual ao Perfume Ácido; vira o Planta que chamusca"),
    "gc021o003": A(60, 35, "Sussurro tóxico: se o adversário já estiver Envenenado, o veneno avança 2 estágios; senão, 30% de Envenenamento.",
                   "Envenenamento", 0.30, apos_dano=[se({"tipo": "veneno_avanca", "estagios": 2}, alvo_estado="Envenenamento")],
                   motivo="o Selo da Cabana não existe no jogo; vira o golpe que acelera o veneno"),
    "G036": A(80, 40, "Néctar que corrói: depois do dano, desfaz todos os bônus do adversário.",
              apos_dano=[{"tipo": "remove_bonus_todos"}], motivo="−12% de DfM repetido"),
    "espinho_venenoso": A(20, 25, "Espinho envenenado: 85% de chance de Envenenamento.", "Envenenamento", 0.85,
                          motivo="custava o mesmo que os Esporos Venenosos e fazia menos"),
    "G037": A(100, 45, "Poder 125 se o usuário curou um aliado da reserva na última ação; no Santuário das Raízes, devolve 10 de fôlego.",
              poder_se=[{"se": {"usuario_curou_reserva": True}, "poder": 125}],
              apos_dano=[energia("proprio", 10, santuario="santuario_raizes")], motivo="mesma ideia, números maiores"),
    "rajada_de_espinhos": A(50, 45, "Rajada de espinhos: acerta 2 vezes.", cat="magico", acertos=2,
                            motivo="golpe físico para a Esporocó (Ataque Físico 25): vira mágico duplo"),
    "gc017o005": A(95, 50, "Raiz que arrebenta: poder 125 contra adversário com Agilidade reduzida.", cat="magico",
                   poder_se=[{"se": {"alvo_reducao": ATR["VEL"]}, "poder": 125}],
                   motivo="golpe físico para a Esporocó: vira mágico"),
    "G038": A(135, 75, "Chuva de folhas afiadas: 20% de chance de Envenenamento.", "Envenenamento", 0.20, motivo="números na curva"),
    "polen_revigorante": S(45, "Pólen que revigora o bando: cura 30% do Vigor da Esporocó e 15% de cada aliado da reserva.",
                           [cura("proprio", 0.30), cura("reserva", 0.15)], cat="cura",
                           motivo="assinatura: cura de 25% virou cura do bando"),
    "jardim_da_discordia": S(65, "Espalha um jardim tóxico: 30% de chance de Envenenar o alvo e reduz os ataques dele em 20% por 3 ações (acumula até 3 vezes). Também invoca o Santuário das Raízes por 4 rodadas.",
                             [], estado="Envenenamento", chance=0.30, motivo="custo: 80 nas tabelas, 65 na regra de invocação"),
    "G042": S(30, "Casca grossa: −30% de dano recebido (físico e mágico) por 3 ações.", [mod("proprio", 3, recebido=-30)],
              motivo="proteção de um golpe só, repetida"),
    "G039": S(20, "Invoca o Santuário das Raízes por 5 rodadas: Planta +15% e galeto de Planta cura 4% por rodada.",
              [campo("santuario_raizes", 5)], motivo="santuário: custo 20 do banco"),
    "gc017o004": S(35, "Planta brotos no seu lado: os 2 próximos aliados que entrarem em campo curam 20% do Vigor.",
                   [armadilha(lado="proprio", cura=0.20, cargas=2)], motivo="5ª armadilha de Agilidade/ataque"),
    "G040": S(40, "Armadilha tóxica: quem entrar no lado do adversário fica Envenenado.",
              [armadilha(estado="Envenenamento")], motivo="armadilha de −12% repetida"),
    "G041": S(40, "Fotossíntese: cura 35% do Vigor (50% no Ensolarado ou no Santuário das Raízes).",
              [cura("proprio", 0.35, sob=["ensolarado", "santuario_raizes"], fracao_sob=0.50)], motivo="20% não pagava a ação"),
    "G133": S(35, "Pólen que desafina: −30% de Defesa Mágica do adversário por 3 ações.", [mod("alvo", 3, DFM=-30)],
              motivo="−18% de DfM por 2 ações; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G121": S(35, "Resina grudenta: −35% de Agilidade do adversário por 3 ações.", [mod("alvo", 3, VEL=-35)],
              motivo="4º redutor de Ataque Físico"),
    "armadilha_de_cipos": S(35, "Cipós no chão: quem entrar no lado do adversário perde 30% de Agilidade por 3 ações.",
                            [armadilha(mod=mod("alvo", 3, VEL=-30))], motivo="pega também quem entra depois de nocaute"),
    "G138": S(40, "Raízes sugadoras: o adversário perde 8% do Vigor por rodada e o usuário recupera o mesmo, por 4 rodadas.",
              [mod("alvo", rodadas=4, dreno_rodada=0.08)], motivo="−22% de Agilidade com santuário obrigatório"),
    "G109": S(50, "Seiva endurecida: +30% de Defesa Física e Mágica e imunidade a redutores até sair de campo.",
              [mod("proprio", 0, DFF=30, DFM=30, imune_reducao=True)], motivo="+18% por 2 ações"),
    "G113": S(40, "Exige Santuário das Raízes: +40% de dano por 3 ações.", [mod("proprio", 3, dano=40)],
              exige={"santuario": "santuario_raizes"}, motivo="+22% de AtM por 2 ações custando 70"),

    # ======================================================================================== Terra
    "G043": A(40, 0, "Chute que joga cascalho: −15% de Agilidade do adversário por 1 ação. Não gasta fôlego.",
              apos_dano=[mod("alvo", 1, VEL=-15)], motivo="dependia de peso (não existe na Rinha); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "O01303": A(35, 25, "Lascas de quartzo: acerta 2 vezes.", cat="fisico", acertos=2,
                motivo="golpe mágico para o Cocórak (Ataque Mágico 25): vira físico duplo"),
    "G044": A(70, 30, "Marreta que atola: −25% de Agilidade do adversário por 2 ações.", apos_dano=[mod("alvo", 2, VEL=-25)],
              motivo="mesma ideia, mais forte: o Cocórak lento passa a agir antes"),
    "gc017o003": A(70, 30, "Pedrada na cabeça: 30% de chance de Tontura.", "Tontura", 0.30,
                   motivo="redutor de Agilidade repetia a Marreta de Barro"),
    "G045": A(85, 35, "Cabeçada com a torcida: +30% de dano se a sua Torcida estiver em 50 ou mais.",
              dano_extra=[{"se": {"torcida_minima": 50}, "pct": 30}], motivo="dependia de bônus de defesa do alvo (raro); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "impacto_blindado": A(85, 35, "Golpe físico de Terra que usa 80% da Defesa Física no lugar do Ataque Físico.",
                          motivo="poder abaixo da curva"),
    "gc020o003": A(70, 40, "Revide de pedra: poder 105 se o usuário levou um golpe desde a última ação.",
                   poder_se=[{"se": {"usuario_atingido": True}, "poder": 105}],
                   motivo="a Marca de Sutura não existe no jogo; vira o golpe de revide"),
    "prisao_das_areias": A(80, 40, "Golpe físico de Terra que prende o alvo nas areias: ele não pode trocar por vontade própria nas 2 próximas ações. Contra alvo preso, o Sepultamento do Deserto fica mais forte.",
                           motivo="assinatura: mais barata para abrir o Sepultamento"),
    "G046": A(95, 50, "Tremor no chão: 25% de chance de Tontura.", "Tontura", 0.25, motivo="a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G047": A(115, 55, "Lança perfurante: atravessa as proteções e ignora metade dos bônus de defesa do adversário.",
              ignora_protecao=True, ignora_bonus_defesa=0.5, motivo="ignorar 20% dos bônus quase nunca mudava nada; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "O01305": A(90, 55, "Chuva de cristais: também invoca a Tempestade de Areia por 4 rodadas (vale mesmo se errar).",
                invoca={"campo": "tempestade_areia", "rodadas": 4},
                motivo="golpe mágico para o Cocórak: vale pela tempestade"),
    "O01405": A(40, 50, "Pinçadas em sequência: até 5 acertos (100%, 70%, 50%, 30%, 15% de chance); para na primeira falha.",
                cat="fisico", sequencia=[1.0, 0.7, 0.5, 0.3, 0.15], motivo="não tinha poder no banco; o golpe em sequência agora existe"),
    "punho_das_dunas": A(110, 55, "Golpe físico de Terra: 30% de chance de Tontura.", "Tontura", 0.30,
                         motivo="assinatura: o golpe de Tontura do Cocórak"),
    "sepultamento_do_deserto": A(180, 90, "Golpe físico de Terra, o mais forte do Cocórak: poder 220 contra alvo preso pela Prisão das Areias. Também invoca Tempestade de Areia por 4 rodadas (golpes de Terra +25%, de Ar −25%).",
                                 nucleo={"poder_contra_alvo_preso": 220},
                                 motivo="custo: 100 nas tabelas, 80 na regra de invocação; ficou 90. Com a Fúria do Deserto (+30%) o poder 200 derrubava de um golpe só"),
    "G053": S(20, "Invoca a Tempestade de Areia por 5 rodadas: Terra +25%, Ar −25%; galetos de Terra com +10% de Defesa Física.",
              [campo("tempestade_areia", 5)], motivo="clima: custo 20 do banco"),
    "G054": S(30, "Muralha: o próximo golpe físico recebido causa 50% menos dano (65% na Tempestade de Areia).",
              [protecao("fisico", 50, expira_acoes=3, sob_campo={"campo": "tempestade_areia", "fisico": 65})],
              motivo="−30% não pagava a ação"),
    "G056": S(35, "Troca por um aliado da reserva e passa para ele os bônus do usuário.", [{"tipo": "troca", "passa_bonus": True}],
              motivo="3ª troca com bônus pequeno; vira o revezamento de bônus"),
    "O01404": S(35, "Couraça de lodo: +40% de Defesa Física e +20% de Defesa Mágica por 4 ações.",
                [mod("proprio", 4, DFF=40, DFM=20)], motivo="números baixos"),
    "G102": S(40, "Couraça do subsolo: +40% de Defesa Física até sair de campo (e mais força nos golpes que usam a Defesa).",
              [mod("proprio", 0, DFF=40)], motivo="+22% por 2 ações; agora monta o Cocórrego"),
    "G055": S(40, "Pedregulhos no lado do adversário: quem entrar perde 12% do Vigor.", [armadilha(dano=0.12)],
              motivo="pega também quem entra depois de nocaute"),
    "gc021o004": S(40, "Cerca o adversário: ele não pode trocar por 3 rodadas.", [{"tipo": "confinamento", "turnos": 3}],
                   motivo="custo e duração"),
    "G126": S(35, "Areia nas juntas: −25% de Agilidade e −20% de Defesa Física do adversário por 3 ações (−35% e −30% na Tempestade de Areia).",
              [dict(mod("alvo", 3, VEL=-25, DFF=-20), se_campo="tempestade_areia", entao=mod("alvo", 3, VEL=-35, DFF=-30))],
              motivo="−22% por 1 ação com tempestade obrigatória"),
    "G116": S(40, "Carrega a bigorna: o próximo golpe físico causa +70% de dano; até lá, −20% nas Defesas.",
              [mod("proprio", 2, DFF=-20, DFM=-20, carga=70, carga_categoria="fisico")], motivo="+35% de Ataque ≈ +15% de dano"),
    "G128": S(45, "Exige adversário com estado negativo: −35% de Defesa Física e Mágica dele por 2 ações.",
              [mod("alvo", 2, DFF=-35, DFM=-35)], exige={"estado_alvo": True}, motivo="4º redutor de 25%; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G124": S(35, "Quebra o ímpeto: o adversário perde 35 de fôlego (50 se estiver com estado negativo).",
              [{"tipo": "energia", "alvo": "alvo", "quanto": -35, "com_estado": -50}],
              motivo="5º redutor de Ataque Físico"),
    "G111": S(45, "Exige Tempestade de Areia: +30% de dano e +30% de Defesa Física e Mágica por 3 ações.",
              [mod("proprio", 3, dano=30, DFF=30, DFM=30)], exige={"clima": "tempestade_areia"}, motivo="números baixos"),

    # ======================================================================================== Ar
    "G062": A(40, 0, "Projétil de vento básico: poder 55 na Ventania. Não gasta fôlego.",
              poder_se=[{"se": {"clima": "ventania"}, "poder": 55}], motivo="mantido (o básico do clima)"),
    "G057": A(20, 0, "Duas asadas rápidas: acerta sempre 2 vezes. Não gasta fôlego.", acertos=2, motivo=B),
    "G063": A(70, 25, "Assobio que atrapalha: o adversário perde 10 de fôlego.", apos_dano=[energia("alvo", -10)],
              motivo="redutor de 8% repetido"),
    "G058": A(65, 25, "Corte certeiro: não pode ser esquivado.", sem_esquiva=True, motivo="redutor de 10% por 1 ação; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "rasante_ressonante": A(60, 30, "O som marca o alvo: o próximo golpe do usuário causa +30% de dano.",
                            apos_dano=[mod("proprio", 1, dano=30)], motivo="a marca de alvo vira bônus no próximo golpe"),
    "gc016o003": A(75, 30, "Corte de vento: poder 95 na Ventania.", cat="fisico", poder_se=[{"se": {"clima": "ventania"}, "poder": 95}],
                   motivo="golpe mágico para o Cocórion (Ataque Mágico 30): vira físico"),
    "G064": A(75, 35, "Pressão no fôlego: poder 105 se o adversário tiver menos fôlego que o usuário.",
              poder_se=[{"se": {"alvo_menos_folego": True}, "poder": 105}], motivo="dependia de ter esquivado no turno anterior; a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "G059": A(80, 35, "Bicada em turbilhão que empolga: +15 na sua Torcida ao acertar.", apos_dano=[torcida(15)],
              motivo="dependia do adversário ter usado suporte (o indomado quase nunca usa); a Mira saiu do jogo (03/12): golpe redesenhado para a Torcida"),
    "colapso_sonoro": A(65, 35, "Estrondo: 40% de chance de Tontura.", "Tontura", 0.40,
                        motivo="golpe mágico para o Cocórion: vale pelo estado"),
    "laminas_de_vento": A(80, 45, "Golpe físico de Ar com 50% de chance própria de acertar duas vezes, além da chance normal pela Agilidade.",
                          nucleo={"chance_intrinseca": 0.5}, motivo="assinatura abaixo da curva"),
    "G060": A(100, 50, "Ataca do alto e sobe de novo: +25 de esquiva até a próxima ação.",
              apos_dano=[mod("proprio", 1, esquiva=25)], motivo="2º golpe de Tontura do kit"),
    "danca_dos_vendavais": A(110, 60, "Dança de ataque: depois do golpe, +25% de Agilidade e +15% de dano por 2 ações.",
                             apos_dano=[mod("proprio", 2, VEL=25, dano=15)], motivo="assinatura sem efeito nenhum"),
    "G061": A(120, 65, "Mergulho de caça: poder 160 contra adversário com menos da metade do Vigor.",
              poder_se=[{"se": {"alvo_vigor_menor": 0.5}, "poder": 160}],
              motivo="mesma condição do Julgamento dos Céus; vira o golpe de finalizar"),
    "G067": S(20, "Invoca a Ventania por 5 rodadas: Ar +25%, Planta −25%; galetos de Ar com +10% de Defesa Mágica.",
              [campo("ventania", 5)], motivo="clima: custo 20 do banco"),
    "G068": S(30, "+20 de esquiva por 2 ações; ao se esquivar, recupera 15 de fôlego.",
              [mod("proprio", 2, esquiva=20, ao_esquivar={"energia": 15})], motivo="+8 de esquiva quase não se notava"),
    "G069": S(30, "Age antes do adversário: troca por um aliado da reserva, que entra com +25% de Agilidade por 2 ações.",
              [{"tipo": "troca", "mod_entrante": mod("proprio", 2, VEL=25)}], prioridade=True,
              motivo="troca lenta e com bônus pequeno"),
    "ruido_branco": S(30, "Chiado: o próximo ataque do adversário causa 50% menos dano.",
                      [{"tipo": "enfraquece", "pct": 50, "rodadas": 2}], motivo="−15% não pagava a ação"),
    "G105": S(35, "+40% de Agilidade até sair de campo.", [mod("proprio", 0, VEL=40)], motivo="+22% por 2 ações"),
    "G070": S(40, "Redemoinho no lado do adversário: quem entrar perde 30 de fôlego.", [armadilha(energia=-30)],
              motivo="armadilha de −12% repetida"),
    "G129": S(40, "Barulho ensurdecedor: 70% de chance de Tontura.", [estado("Tontura", 0.70)], motivo="redutor de 18% repetido"),
    "G108": S(45, "Postura de caça: +40% de dano e +20% de Agilidade por 3 ações.", [mod("proprio", 3, dano=40, VEL=20)],
              motivo="+18% de Ataque por 2 ações"),
    "G123": S(35, "Rugido que intimida: os golpes do adversário causam 30% menos dano por 3 ações.", [mod("alvo", 3, dano=-30)],
              motivo="só funcionava se o alvo tivesse usado golpe físico"),
    "G114": S(40, "Exige Ventania: +30% de dano e +30% de Agilidade por 3 ações.", [mod("proprio", 3, dano=30, VEL=30)],
              exige={"clima": "ventania"}, motivo="números baixos"),
    "G118": S(45, "Exige Ventania: +40% de Agilidade, +20 de esquiva e +20% de dano por 3 ações.",
              [mod("proprio", 3, VEL=40, esquiva=20, dano=20)], exige={"clima": "ventania"}, motivo="números baixos"),

    # ======================================================================================== Elétrico (o Choque entra no jogo)
    "G076": A(40, 0, "Faísca básica: 10% de chance de Choque. Não gasta fôlego.", "Paralisia", 0.10,
              motivo=B + "; nenhum golpe aplicava Choque"),
    "G071": A(40, 0, "Bicada elétrica básica: 10% de chance de Choque. Não gasta fôlego.", "Paralisia", 0.10, motivo=B),
    "G077": A(70, 30, "Pulso elétrico: 25% de chance de Choque.", "Paralisia", 0.25, motivo="Elétrico dava Tontura; agora dá Choque"),
    "G072": A(70, 30, "Espora de cobre: 25% de chance de Choque.", "Paralisia", 0.25, motivo="Elétrico dava Tontura; agora dá Choque"),
    "G073": A(85, 35, "Investida que gera energia: o usuário recupera 15 de fôlego ao acertar.", apos_dano=[energia("proprio", 15)],
              motivo="dependia do alvo estar sem fôlego"),
    "G074": A(95, 50, "Cascata elétrica: 30% de chance de Choque.", "Paralisia", 0.30, motivo="redutor de Defesa repetido"),
    "G075": A(125, 70, "Martelo do trovão: 20% de chance de Choque.", "Paralisia", 0.20, motivo="dano puro sem nada"),
    "G103": S(35, "Carrega energia: o próximo golpe mágico causa +60% de dano.",
              [mod("proprio", 2, carga=60, carga_categoria="magico")], motivo="+25% de AtM ≈ +12% de dano"),
}

# Mantidos como estão no banco (já cumprem o papel): Concentração, Crina Poderosa, Garra Afiada, Penas de Brasa,
# Esporos Venenosos, Julgamento dos Céus e o Revide das Marés (decisão do dono em 29/11).
MANTIDOS = ["concentracao", "crina_poderosa", "garra_afiada", "penas_de_brasa", "esporos_venenosos",
            "julgamento_dos_ceus", "revide_das_mares"]

CAMPOS_BANCO = ("poder", "energia", "descricao", "estado", "chance_estado", "categoria", "nome")


def aplicar(g):
    """Aplica o balanceamento num golpe exportado (dict com id, nome, poder, energia, descricao...). Guarda os valores
    do banco em g["banco"] (só os que mudaram). Idempotente: aplicar duas vezes dá o mesmo resultado."""
    b = GOLPES.get(g.get("id"))
    if b is None:
        return g
    antes = dict(g.get("banco") or {})
    novo = {"poder": b["poder"], "energia": b["energia"], "descricao": b["descricao"], "estado": b["estado"],
            "chance_estado": b["chance_estado"]}
    if b["categoria"]:
        novo["categoria"] = b["categoria"]
    if b["nome"]:
        novo["nome"] = b["nome"]
    for k, v in novo.items():
        if g.get(k) != v and k not in antes:
            antes[k] = g.get(k)
        g[k] = v
    nucleo = b.get("nucleo") or {}
    if nucleo:
        n = dict(g.get("efeito_nucleo") or {})
        for k in nucleo.get("-", []):
            n.pop(k, None)
        n.update({k: v for k, v in nucleo.items() if k != "-"})
        g["efeito_nucleo"] = n
    if antes:
        g["banco"] = antes
    g["balanceado"] = True
    return g
