package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.chefe.ChefesNoMundo;
import br.galetocraft.chefe.Ruinas;
import br.galetocraft.chefe.Ruinas.Vista;
import br.galetocraft.chefe.RuinasRegras;
import br.galetocraft.chefe.RuinasRegras.Ruina;
import br.galetocraft.client.GaletocraftClient;
import br.galetocraft.client.tela.TelaNome;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.client.tela.TelaRuina;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.jogador.Recados;
import br.galetocraft.registro.EnfeitesDoDia;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Trofeus;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.texto.Textos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

/**
 * Ô de casa!, no jogo de verdade: o terreiro do lado de fora, a visita inteira com a mão e o teclado (escolher quem atende, cinco lutas numa Rinha só, o
 * Vigor que não volta, as duas comidas, o dono e o prêmio), parar no meio, perder, virar o dia, e os quatro enfeites vivendo. Com
 * GALETO_MUNDO=inteiro, as quatro construções do Minecraft. GALETO_RUINA=terreiro,visita,... roda só algumas partes.
 */
public final class RuinaCena implements CenaNoJogo {
	private static final List<String> SO = Arrays.asList(System.getenv().getOrDefault("GALETO_RUINA", "").split(","));
	private static final RuinasRegras N = RuinasRegras.N;
	/** A ruína de mentira: uma caixa ao sul, com a porta virada para o norte. */
	private static final BoundingBox CAIXA = new BoundingBox(-7, -60, 34, 8, -50, 49);
	private static final BlockPos PORTA = new BlockPos(0, -60, 23);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("gamerule minecraft:advance_time false");
		if (palco.noServidor(p -> p.level().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().size() > 1))
			noMundo();
		else {
			parte("terreiro", this::terreiro);
			parte("visita", this::visita);
			parte("parar", this::parar);
			parte("dia", this::dia);
			parte("premio", this::premio);
			parte("enfeites", this::enfeites);
			palco.comando("fill -7 -60 34 8 -50 49 air");
			palco.fazerNoServidor(p -> {
				Ruinas.testeEsquecer(p);
				Trofeus.testePor(p, List.of());
			});
		}
		palco.comando("gamerule minecraft:advance_time true");
		palco.comando("time set noon");
		palco.comando("weather clear");
		palco.limpar();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.limpar();
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45", "axococo:20", "vagalo:20");
		palco.fazerNoServidor(p -> {
			Ruinas.testeEsquecer(p);
			Trofeus.testePor(p, List.of());
			Recados.testeEsquecer(p);
		});
		palco.comando("fill -7 -60 34 8 -50 49 sandstone hollow");
		palco.comando("tp @p 0.5 -60 -45.5 0 0");
		palco.chegar();
		acao.run();
	}

	// ---------------------------------------------------------------- ajudas

	private String naBarra() {
		return palco.noCliente(mc -> ((GuiAcesso) mc.gui).galetocraft$aviso() == null ? "" : ((GuiAcesso) mc.gui).galetocraft$aviso().getString());
	}

	private void calar() {
		palco.fazerNoCliente(mc -> mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false));
	}

	private Vista ver() {
		return palco.noServidor(p -> Ruinas.testeVer((ServerLevel) p.level()).stream().findFirst().orElse(null));
	}

	private List<GaloEntity> corpos() {
		final Vista v = ver();
		return v == null ? List.of() : v.corpos();
	}

	private <T> T dosCorpos(Function<List<GaloEntity>, T> f) {
		final List<GaloEntity> l = corpos();
		return palco.noServidor(p -> f.apply(l));
	}

	private List<String> especies() {
		return dosCorpos(l -> l.stream().map(GaloEntity::especie).toList());
	}

	private int quantos(String item) {
		return palco.noServidor(p -> p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("galetocraft", item))));
	}

	/** Põe a ruína e espera o terreiro dela, com os corpos. */
	private Vista por(String ruina) {
		palco.fazerNoServidor(p -> Ruinas.testePor((ServerLevel) p.level(), ruina, CAIXA, PORTA));
		palco.comando("tp @p 0.5 -60 2.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> ver() != null && ver().terreiro().isPresent() && corpos().size() == 1 + N.passeiam()), "há um terreiro com o dono e três moradores");
		palco.esperar(10);
		return ver();
	}

	/** Bate na porta: toca num deles com a mão ou, com {@code tecla}, lança um galeto. */
	private TelaRuina bater(int qual, boolean tecla) {
		return bater(qual, tecla, tecla ? 4 : 2.6);
	}

	private TelaRuina bater(int qual, boolean tecla, double deLonge) {
		for (int vez = 0; vez < 3; vez++) { // a tábua do nome pode subir bem na hora do toque: ela sai da frente, e a pessoa toca de novo
			semNome();
			RinhaNoPalco.mirar(palco, corpos().get(qual).getUUID(), deLonge);
			if (tecla)
				palco.contexto.getInput().pressKey(GaletocraftClient.TECLA_LANCAR);
			else
				palco.contexto.getInput().pressMouse(1);
			palco.esperarAte(60, () -> List.of("TelaRuina", "TelaNome").contains(palco.tela()));
			if (!palco.tela().equals("TelaNome"))
				break;
		}
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRuina")), "a porta se abre (na tela: " + palco.tela() + ")");
		return tela();
	}

	/** Uma vitória de antes pode ter rendido um nome de guerra, e a tábua dele sobe quando a pessoa sossega: ela sai da frente. */
	private void semNome() {
		palco.fazerNoCliente(mc -> {
			TelaNome.ouvir(null);
			if (mc.screen instanceof TelaNome n)
				n.onClose();
		});
		palco.esperar(2);
	}

	private TelaRuina tela() {
		palco.esperarAte(20, () -> palco.noCliente(mc -> mc.screen instanceof TelaRuina t && t.testeToque("lutar") != null));
		return palco.noCliente(mc -> mc.screen instanceof TelaRuina t ? t : null);
	}

	private <T> T daTela(Function<TelaRuina, T> f) {
		final TelaRuina t = tela();
		return palco.noCliente(mc -> f.apply(t));
	}

	private void clicar(TelaRuina t, String onde) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> t.testeToque(onde)));
		palco.esperar(2);
	}

	/** Aperta o "Ô de casa!" e espera a vez da pessoa na Rinha. */
	private boolean lutar(TelaRuina t) {
		clicar(t, "lutar");
		final boolean abriu = palco.esperarAte(140, () -> palco.tela().equals("TelaRinha"));
		palco.conferir(abriu, "e começa a Rinha");
		if (!abriu)
			return false;
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha r)
				r.fecharBoasVindas();
		});
		return LutaDeTeste.suaVez(palco);
	}

	private void acabar(boolean vencer) {
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, vencer);
	}

	private boolean semCena() {
		return !palco.tela().equals("TelaRinha") && !palco.noServidor(GerenciadorRinhas::emCena) && !palco.noServidor(GerenciadorRinhas::emRinha);
	}

	/** Derruba só quem está em campo do outro lado. Devolve se entrou mais um (false = a Rinha acabou). */
	private boolean vencerEste() {
		final UUID este = palco.noServidor(p -> AcessoRinha.emCampo(p)[1].getUUID());
		for (int rodada = 0; rodada < 40; rodada++) {
			palco.fazerNoServidor(p -> {
				AcessoRinha.vigorDele(p, 1);
				AcessoRinha.socorrerUltimo(p);
			});
			LutaDeTeste.jogar(palco, true);
			palco.esperar(2);
			if (!LutaDeTeste.suaVez(palco))
				return false;
			if (!palco.noServidor(p -> AcessoRinha.emCampo(p)[1].getUUID()).equals(este))
				return true;
		}
		palco.conferir(false, "quarenta rodadas e ele não caiu");
		return false;
	}

	/** O Vigor de cada um dos três que foram, agora. */
	private List<Integer> vigores() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().limit(3).map(g -> AcessoRinha.vigorDoMeu(p, g.id())).toList());
	}

	private JsonObject estado() {
		return palco.noCliente(mc -> mc.screen instanceof TelaRinha t ? t.estado() : new JsonObject());
	}

	private JsonObject comida(String id) {
		for (var j : estado().getAsJsonArray("itens"))
			if (id.equals(j.getAsJsonObject().get("id").getAsString()))
				return j.getAsJsonObject();
		return new JsonObject();
	}

	private void comer(String id) {
		final JsonArray itens = estado().getAsJsonArray("itens");
		for (int i = 0; i < itens.size(); i++)
			if (id.equals(itens.get(i).getAsJsonObject().get("id").getAsString())) {
				final int qual = i;
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("item", qual));
				palco.esperar(3);
				LutaDeTeste.suaVez(palco);
				return;
			}
	}

	// ---------------------------------------------------------------- o terreiro

	private void terreiro() {
		palco.fazerNoServidor(p -> Ruinas.testePor((ServerLevel) p.level(), "templo", CAIXA, PORTA));
		palco.esperar(60);
		palco.conferirIgual(true, ver().terreiro().isEmpty() && corpos().isEmpty(), "de longe não há ninguém ali");
		palco.conferir(!MapaCena.noMapa(palco, "ruina"), "nem marca no mapa");
		palco.comando("tp @p 0.5 -60 -30.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> ver().terreiro().isPresent()), "de perto, ela escolhe um terreiro");
		final Vista v = ver();
		if (v.terreiro().isEmpty())
			return;
		palco.log(String.format(Locale.ROOT, "terreiro em %s, a %.1f da parede", v.terreiro().get().toShortString(), v.daParede()));
		palco.conferir(v.daParede() >= N.daParede() && v.terreiro().get().getZ() < 34, "do lado de fora, diante da porta");
		palco.conferir(palco.esperarAte(60, () -> MapaCena.noMapa(palco, "ruina")), "e entra no mapa");
		final String recado = Textos.s("ruina.conheceu", Textos.s("ruina.nome.templo"));
		palco.conferir(palco.esperarAte(40, () -> palco.noCliente(mc -> !Recados.de(mc.player).isEmpty() && Recados.de(mc.player).getFirst().texto().getString().equals(recado))), "com um recado");
		palco.conferir(palco.esperarAte(200, () -> corpos().size() == 4), "são quatro corpos");
		final List<String> quem = especies();
		palco.conferirIgual("cocorak", quem.getFirst(), "o primeiro é o dono");
		palco.conferirIgual(palco.noServidor(p -> N.moradores(p.level().getSeed(), v.chave(), br.galetocraft.mundo.Dia.hoje((ServerLevel) p.level())).subList(0, 3)), quem.subList(1, 4), "e os outros são os moradores de hoje");
		palco.conferirIgual(List.of("Dono da ruína", "Morador da ruína"), dosCorpos(l -> List.of(ChefesNoMundo.nome(l.get(0)).getString(), ChefesNoMundo.nome(l.get(1)).getString())), "a mira diz quem é quem");
		palco.conferir(dosCorpos(l -> l.stream().allMatch(g -> v.terreiro().get().closerThan(g.blockPosition(), 9))), "todos no terreiro");
		calar();
		final Vec3 meio = Vec3.atBottomCenterOf(v.terreiro().get());
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f -60 %.1f 0 0", meio.x, meio.z - 9));
		palco.conferir(palco.esperarAte(80, () -> naBarra().equals(Textos.s("ruina.chame"))), "quem chega lê como se bate à porta: " + naBarra());
		palco.esperar(10);
		palco.foto("terreiro");
		Vitrines.olhar(palco, meio.add(0, 1.2, 0), 9, 0, 3.4);
		palco.esperar(20);
		palco.foto("terreiro_de_perto");
		// longe outra vez: os corpos somem, a marca fica
		palco.comando("tp @p 0.5 -60 -150.5 0 0");
		palco.chegar();
		palco.conferir(palco.esperarAte(200, () -> corpos().isEmpty()), "sem ninguém por perto, eles se recolhem");
		palco.conferir(MapaCena.noMapa(palco, "ruina"), "e a marca no mapa fica");
	}

	// ---------------------------------------------------------------- a visita inteira

	private void visita() {
		final Vista v = por("templo");
		final Ruina r = N.ruinas().get("templo");
		palco.fazerNoServidor(p -> {
			for (var item : List.of(ModItens.BROA_DE_FUBA, ModItens.CALDO_DE_CANA, ModItens.CHA_DE_BOLDO))
				p.getInventory().add(new ItemStack(item, 3));
		});
		final TelaRuina t = bater(1, false);
		if (t == null)
			return;
		palco.esperar(10);
		palco.foto("porta");
		palco.conferirIgual(List.of(0, 0, 3), daTela(x -> List.of(x.testePasso(), x.testeVendo(), x.testeVao().size())), "primeira luta, com os três primeiros do Bando");
		// troca o terceiro pelo quarto com o mouse
		clicar(t, "galeto2");
		clicar(t, "galeto3");
		final List<UUID> vao = daTela(x -> x.testeVao());
		palco.conferirIgual(palco.noServidor(p -> List.of(0, 1, 3).stream().map(i -> EquipeTreinador.de(p).equipe().get(i).id()).toList()), vao, "a pessoa escolhe quem vai");
		clicar(t, "galeto3");
		clicar(t, "galeto2");
		// quem atende em cada uma: o segundo, o primeiro, o segundo e o primeiro; e volta atrás na terceira
		final List<String> moram = palco.noServidor(p -> N.moradores(p.level().getSeed(), v.chave(), br.galetocraft.mundo.Dia.hoje((ServerLevel) p.level())));
		for (int i = 0; i < 4; i++) {
			clicar(t, "mora" + (1 - i % 2));
			palco.conferirIgual(i + 1, daTela(TelaRuina::testeVendo), "escolhido um, a porta mostra a luta seguinte");
			if (i == 1)
				palco.foto("porta_no_meio");
		}
		palco.foto("porta_do_dono");
		clicar(t, "passo2");
		palco.conferirIgual(2, daTela(TelaRuina::testeVendo), "a medalha volta à luta dela");
		clicar(t, "mora0");
		final List<String> vem = daTela(TelaRuina::testeVem);
		palco.conferirIgual(List.of(moram.get(1), moram.get(2), moram.get(4), moram.get(6), "cocorak"), vem, "a fila que a pessoa montou");
		palco.foto("porta_escolhida");
		final Vec3 terreiro = Vec3.atBottomCenterOf(v.terreiro().orElseThrow());
		if (!lutar(t))
			return;
		LutaDeTeste.acelerar(palco, true);
		palco.conferirIgual(vem, palco.noServidor(GerenciadorRinhas::testeAdversarios), "é uma Rinha só, com os cinco na ordem");
		palco.conferir(palco.noServidor(p -> List.of(AcessoRinha.emCampo(p)[0], AcessoRinha.emCampo(p)[1]).stream().allMatch(g -> g.position().distanceTo(terreiro) < 9)), "a luta é no terreiro deles");
		palco.conferir(palco.esperarAte(30, () -> corpos().isEmpty()), "durante a luta o terreiro fica vazio");
		long xp = xpDoBando();
		for (int passo = 0; passo < N.lutas(); passo++) {
			final boolean dono = N.doDono(passo);
			final int luta = passo;
			final GaloEntity adv = palco.noServidor(p -> AcessoRinha.emCampo(p)[1]);
			palco.conferirIgual(vem.get(passo) + " no " + N.nivel(r, luta, 45), adv.especie() + " no " + palco.noServidor(p -> adv.individuo().nivel()), "luta " + (passo + 1) + (dono ? ": o dono" : ""));
			if (passo > 0) {
				final long agora = xpDoBando();
				palco.conferir(agora > xp, "a luta que passou já deu XP: " + xp + " → " + agora);
				xp = agora;
				palco.conferirIgual("100 sem estado", estado().getAsJsonObject("meu").get("energia").getAsInt() + (estado().getAsJsonObject("meu").get("estado").getAsString().isEmpty() ? " sem estado" : " com estado"),
						"os seus tomaram fôlego");
			}
			if (passo == 0) {
				palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 40, 60, null));
				palco.esperar(3);
				palco.foto("luta");
				comer("broa_de_fuba");
			} else if (passo == 1) {
				// a primeira troca da luta não gasta a vez
				palco.conferir(estado().getAsJsonArray("equipe").asList().stream().allMatch(e -> e.getAsJsonObject().has("trocaLivre")), "a troca é de graça");
				final int turno = palco.noServidor(AcessoRinha::turno);
				final List<Integer> antes = vigores();
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("troca", 1));
				palco.esperar(3);
				LutaDeTeste.suaVez(palco);
				palco.conferirIgual(List.of(1, turno, antes), List.of(palco.noServidor(AcessoRinha::ativo), palco.noServidor(AcessoRinha::turno), vigores()), "entra outro, na mesma rodada, e ninguém apanha");
				palco.conferir(!comida("broa_de_fuba").get("pode").getAsBoolean(), "a Broa já comida na primeira não se repete");
				palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 50, 20, "Queimadura"));
				palco.esperar(3);
				comer("caldo_de_cana");
			} else if (passo == 2) {
				palco.foto("luta_no_meio");
				palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 50, 60, "Queimadura"));
				palco.esperar(3);
				palco.conferir(!comida("cha_de_boldo").get("pode").getAsBoolean(), "duas comidas é o que cabe na visita inteira: " + comida("cha_de_boldo").get("porque"));
			} else if (dono) {
				final int umSo = palco.noServidor(p -> adv.individuo().atributo(br.galetocraft.dados.DadosGaletocraft.get().especie("cocorak"), br.galetocraft.dados.Atributo.HP));
				palco.conferirIgual(3 * umSo, palco.noServidor(AcessoRinha::vigorInteiroDele), "o dono tem o Vigor de três");
				palco.foto("luta_do_dono");
			}
			if (vencerEste() == dono) {
				palco.conferir(false, dono ? "depois do dono veio mais alguém" : "a Rinha acabou antes do dono");
				return;
			}
		}
		palco.conferir(corpos().isEmpty(), "na cena do fim os moradores ainda não voltaram");
		palco.conferir(palco.esperarAte(900, this::semCena), "acabou a visita");
		palco.conferirIgual(List.of("templo"), palco.noServidor(Ruinas::testeVenceu), "o templo está vencido");
		palco.conferirIgual(List.of("ruina_templo"), palco.noServidor(Trofeus::de), "o desenho do estandarte é da pessoa");
		palco.conferirIgual(1, quantos("relogio_de_sol"), "e o relógio de sol está na mochila");
		palco.conferir(palco.noServidor(p -> Ruinas.testeVisita(p).isEmpty()), "a visita terminou");
		palco.esperar(30);
		palco.conferirIgual("nenhuma", palco.tela(), "e nenhuma porta se abre sozinha");
		palco.conferir(palco.noCliente(mc -> Recados.de(mc.player).stream().anyMatch(x -> x.texto().getString().contains(new ItemStack(EnfeitesDoDia.RELOGIO_DE_SOL).getHoverName().getString()))), "o recado diz o que veio");
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam ao terreiro");
		palco.conferirIgual(v.terreiro(), ver().terreiro(), "no mesmo lugar");
	}

	private long xpDoBando() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
	}

	// ---------------------------------------------------------------- parar, sair e perder

	private void parar() {
		por("navio");
		// de longe, com o galeto lançado: a pessoa é levada até a roda, no terreiro
		final Vec3 terreiro = Vec3.atBottomCenterOf(ver().terreiro().orElseThrow());
		TelaRuina t = bater(0, true, 18);
		if (t == null)
			return;
		palco.esperar(10);
		palco.conferirIgual("TelaRuina", palco.tela(), "de longe a porta se abre e fica aberta");
		if (!lutar(t))
			return;
		palco.conferir(palco.noServidor(p -> AcessoRinha.emCampo(p)[1].position().distanceTo(terreiro) < 9 && p.position().distanceTo(terreiro) < 9), "e a luta é no terreiro deles");
		LutaDeTeste.acelerar(palco, true);
		final int graos = palco.noServidor(br.galetocraft.comercio.Papo::de);
		if (!vencerEste())
			return;
		palco.fazerNoServidor(p -> AcessoRinha.deixar(p, 60, 60, null));
		palco.esperar(3);
		final List<Integer> vigor = vigores();
		// ir embora no meio: o que se venceu está vencido, e a luta seguinte espera
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(300, this::semCena), "a pessoa vai embora no meio");
		palco.conferirIgual(1, palco.noServidor(p -> Ruinas.testeVisita(p).map(Ruinas.Visita::passo).orElse(-1)), "a visita espera na segunda luta");
		palco.conferir(palco.noServidor(br.galetocraft.comercio.Papo::de) > graos, "a que ela venceu deu Grãos");
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam ao terreiro");
		t = bater(0, false);
		if (t == null)
			return;
		palco.conferirIgual(List.of(1, 1, 4), daTela(x -> List.of(x.testePasso(), x.testeVendo(), x.testeVem().size())), "e volta de onde estava");
		clicar(t, "agora_nao");
		palco.conferirIgual("nenhuma", palco.tela(), "agora não");
		t = bater(0, false);
		if (t == null || !lutar(t))
			return;
		palco.conferirIgual(4, palco.noServidor(p -> GerenciadorRinhas.testeAdversarios(p).size()), "faltam quatro");
		palco.conferirIgual(vigor, vigores(), "com o Vigor de quando saiu");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.INTERROMPIDA));
		palco.conferir(palco.esperarAte(300, this::semCena), "a luta interrompida fecha");
		palco.conferirIgual(1, palco.noServidor(p -> Ruinas.testeVisita(p).map(Ruinas.Visita::passo).orElse(-1)), "e a mesma luta espera");
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam");
		t = bater(0, false);
		if (t == null)
			return;
		Ponteiro.mover(palco, daTela(x -> x.testeToque("parar")));
		palco.esperar(4);
		palco.foto("parar");
		clicar(t, "parar");
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> Ruinas.testeVisita(p).isEmpty()), "parar por aqui encerra a visita");
		palco.conferirIgual(Textos.s("ruina.parou"), naBarra(), "com um até logo");
		t = bater(0, false);
		if (t == null)
			return;
		palco.conferirIgual(0, daTela(x -> x.testePasso()), "a próxima começa do começo");
		// tudo no teclado: a primeira parada do Tab, e o Enter no botão
		for (int i = 0; i < 24 && !daTela(x -> "lutar".equals(x.testeTeclado())); i++) {
			palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB);
			palco.esperar(1);
		}
		palco.conferirIgual("lutar", daTela(x -> x.testeTeclado()), "o Tab chega ao botão");
		palco.contexto.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER);
		palco.conferir(palco.esperarAte(140, () -> palco.tela().equals("TelaRinha")), "e o Enter bate palma");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha r)
				r.fecharBoasVindas();
		});
		LutaDeTeste.suaVez(palco);
		final long xp = xpDoBando();
		if (!vencerEste())
			return;
		palco.conferirIgual(xp, xpDoBando(), "a primeira já tinha dado XP hoje: outra vez, não dá");
		if (!vencerEste())
			return;
		final long comMais = xpDoBando();
		palco.conferir(comMais > xp, "a segunda ainda não tinha dado: dá");
		acabar(false);
		palco.conferir(palco.esperarAte(600, this::semCena), "perder também acaba");
		palco.conferirIgual(comMais, xpDoBando(), "e a XP de antes fica");
		palco.conferir(palco.noServidor(p -> Ruinas.testeVisita(p).isEmpty()), "e a visita termina ali");
		palco.conferirIgual(List.of(), palco.noServidor(Trofeus::de), "sem desenho");
		palco.esperar(40);
		palco.conferirIgual("nenhuma", palco.tela(), "sem porta se abrindo");
		// sem Bando
		palco.fazerNoServidor(p -> EquipeTreinador.gravar(p, EquipeTreinador.VAZIA));
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam de novo");
		RinhaNoPalco.mirar(palco, corpos().getFirst().getUUID(), 2.6);
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(10);
		palco.conferirIgual("nenhuma", palco.tela(), "sem galeto no Bando a porta não se abre");
		palco.conferirIgual(Textos.s("rinha.aviso.bando_vazio"), naBarra(), "e a pessoa lê por quê");
	}

	// ---------------------------------------------------------------- os dias

	/** Um dia de cada vez: o jogo conta as manhãs que viu, e não o relógio. */
	private void passarDias(int quantos) {
		for (int i = 0; i < quantos; i++) {
			palco.fazerNoServidor(p -> p.level().getServer().overworld().setDayTime(p.level().getServer().overworld().getDayTime() + 24_000L));
			palco.esperar(25);
		}
	}

	private void dia() {
		// começa no primeiro dia de um período, para ter os cinco dias inteiros pela frente
		for (int i = 0; i < 5 && palco.noServidor(p -> Math.floorMod(br.galetocraft.mundo.Dia.hoje((ServerLevel) p.level()), N.dias())) != 0; i++)
			passarDias(1);
		por("torre");
		final List<String> hoje = especies();
		TelaRuina t = bater(0, false);
		if (t == null || !lutar(t))
			return;
		LutaDeTeste.acelerar(palco, true);
		if (!vencerEste())
			return;
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.conferir(palco.esperarAte(300, this::semCena), "a pessoa vai embora");
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam");
		passarDias(1);
		t = bater(0, false);
		if (t == null)
			return;
		palco.conferirIgual(0, daTela(x -> x.testePasso()), "no dia seguinte a visita começa de novo");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferirIgual(hoje, especies(), "os moradores são os mesmos");
		passarDias(N.dias() - 1);
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4 && !especies().equals(hoje)), "cinco dias depois são outros: " + hoje + " → "
				+ especies());
		palco.conferirIgual("cocorion", especies().getFirst(), "menos o dono");
	}

	// ---------------------------------------------------------------- o prêmio das outras vezes

	/** Uma visita inteira sem olhar os detalhes. */
	private boolean vencerTudo() {
		final TelaRuina t = bater(0, false);
		if (t == null || !lutar(t))
			return false;
		acabar(true);
		palco.conferir(palco.esperarAte(900, this::semCena), "a visita acaba");
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "os moradores voltam");
		return true;
	}

	/** Os pratos dos povos na mochila, um nome para cada unidade. */
	private List<String> pratos() {
		return palco.noServidor(p -> br.galetocraft.vila.Povos.todos().stream().map(x -> x.prato().id()).distinct()
				.flatMap(id -> java.util.Collections.nCopies(p.getInventory().countItem(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("galetocraft", id))), id).stream()).toList());
	}

	/**
	 * Quanto há de cada coisa na mochila e no chão em volta (o prêmio salta do chão, e a pessoa pode ainda não ter passado por cima), menos Espigas
	 * Pequenas (qualquer Rinha vencida pode deixar uma) e Grãos (o guia de quem começa dá 50).
	 */
	private java.util.Map<String, Integer> mochila() {
		return palco.noServidor(p -> {
			final java.util.Map<String, Integer> m = new java.util.TreeMap<>();
			java.util.stream.Stream.concat(p.getInventory().getNonEquipmentItems().stream(),
					p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem))
					.filter(i -> !i.isEmpty() && !i.is(ModItens.ESPIGA_PEQUENA) && !i.is(ModItens.GRAOS))
					.forEach(i -> m.merge(BuiltInRegistries.ITEM.getKey(i.getItem()).getPath(), i.getCount(), Integer::sum));
			return m;
		});
	}

	private void premio() {
		por("mansao");
		if (!vencerTudo())
			return;
		palco.conferirIgual(1, quantos("vitral_de_cogumelos"), "o vitral da primeira vez");
		final java.util.Map<String, Integer> antes = mochila();
		final long xp = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
		TelaRuina t = bater(0, false);
		if (t == null)
			return;
		Ponteiro.mover(palco, daTela(x -> x.testeToque("lutar")));
		palco.esperar(4);
		palco.foto("sem_xp");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		if (!vencerTudo())
			return;
		palco.conferirIgual(antes, mochila(), "vencer de novo no mesmo dia não dá nada");
		palco.conferirIgual(xp, palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum()), "nem XP");
		passarDias(1);
		palco.conferir(palco.esperarAte(100, () -> corpos().size() == 4), "um dia depois eles estão lá");
		final List<String> tinha = pratos(); // a festa do Mutirão, na cena de antes, também dá um
		if (!vencerTudo())
			return;
		palco.conferirIgual(1, quantos("vitral_de_cogumelos"), "o enfeite é um só");
		final List<String> pratos = pratos();
		palco.conferirIgual(tinha.size() + 1, pratos.size(), "no dia seguinte o dono serve um prato: tinha " + tinha + ", tem " + pratos);
		palco.conferir(palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum()) > xp, "e a luta dá XP de novo");
	}

	// ---------------------------------------------------------------- os enfeites

	private String de(BlockPos onde, String propriedade) {
		return palco.noServidor(p -> {
			final var b = p.level().getBlockState(onde);
			return b.getProperties().stream().filter(x -> x.getName().equals(propriedade)).map(x -> b.getValue(x).toString()).findFirst().orElse("?");
		});
	}

	/** O que a pessoa tem na mão, dos dois lados, e para onde olha. */
	private String mira() {
		return palco.noCliente(mc -> mc.player.getMainHandItem() + " " + mc.hitResult.getType() + " " + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b ? b.getBlockPos().toShortString() : "")
				+ " " + mc.gameMode.getPlayerMode() + " " + mc.player.position() + " " + mc.player.getXRot() + " câmera " + (mc.getCameraEntity() == mc.player)) + " / " + palco.noServidor(p -> p.getMainHandItem() + " " + p.gameMode.getGameModeForPlayer() + " " + p.position());
	}

	private void enfeites() {
		palco.comando("fill -7 -60 34 8 -50 49 air");
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("weather clear 6000");
		palco.comando("time set noon");
		palco.chegar();
		final List<String> nomes = List.of("relogio_de_sol", "vitral_de_cogumelos", "sino_de_bordo", "biruta");
		// postos à mão, um por um, como a pessoa faz
		for (int i = 0; i < 4; i++) {
			palco.comando("clear @p");
			palco.comando("item replace entity @p weapon.mainhand with galetocraft:" + nomes.get(i));
			palco.comando(String.format(Locale.ROOT, "tp @p %.1f -60 3.5 0 45", 4.5 - 3 * i));
			palco.esperar(4);
			semNome();
			final String qual = nomes.get(i);
			palco.esperarAte(100, () -> palco.noCliente(mc -> BuiltInRegistries.ITEM.getKey(mc.player.getMainHandItem().getItem()).getPath().equals(qual) && mc.player.getXRot() == 45)); // com a máquina cheia, ele demora a chegar à mão
			final String antes = mira();
			palco.contexto.getInput().pressMouse(1);
			palco.esperar(6);
			palco.log("para pôr " + nomes.get(i) + ": " + antes + " → " + mira());
		}
		final List<BlockPos> onde = palco.noServidor(p -> nomes.stream().map(n -> BlockPos.betweenClosedStream(new BlockPos(-10, -60, 0), new BlockPos(10, -60, 10))
				.filter(b -> BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(b).getBlock()).getPath().equals(n)).map(BlockPos::immutable).findFirst().orElse(null)).toList());
		palco.conferir(!onde.contains(null), "os quatro se põem com a mão (na tela: " + palco.tela() + "): " + onde);
		if (onde.contains(null))
			return;
		final BlockPos relogio = onde.get(0), vitral = onde.get(1), sino = onde.get(2), biruta = onde.get(3);
		palco.comando("clear @p");
		palco.conferir(palco.esperarAte(60, () -> de(relogio, "hora").equals("7")), "ao meio-dia a sombra marca as doze: " + de(relogio, "hora"));
		palco.conferirIgual(List.of("false", "false", "0"), List.of(de(vitral, "aceso"), de(sino, "noite"), de(biruta, "vento")), "de dia o vitral está apagado, o sino quieto e a biruta murcha");
		final Vec3 meio = new Vec3(onde.stream().mapToInt(BlockPos::getX).average().orElse(0) + 0.5, -60, relogio.getZ() + 0.5);
		Vitrines.olhar(palco, meio.add(0, 0.9, 0), 6, 0, 1.6);
		palco.esperar(10);
		palco.foto("enfeites_dia");
		tocar(relogio, 0.2);
		palco.conferirIgual(Textos.s("enfeite.relogio.hora", "12:00"), naBarra(), "clicar diz a hora");
		tocar(biruta, 1.2);
		palco.conferir(naBarra().startsWith(Textos.s("enfeite.biruta.firme", 5).substring(0, 11)), "e a biruta diz o tempo: " + naBarra());
		calar();
		tocar(sino, 0.6);
		palco.conferir(palco.esperarAte(10, () -> !de(sino, "balanca").equals("0")), "o sino balança");
		palco.conferir(palco.esperarAte(120, () -> de(sino, "balanca").equals("0")), "e para");
		// a tarde e o anoitecer
		palco.comando("time set 9000");
		palco.conferir(palco.esperarAte(60, () -> de(relogio, "hora").equals("10")), "às três a sombra andou: " + de(relogio, "hora"));
		Vitrines.olhar(palco, Vec3.atBottomCenterOf(relogio).add(0, 0.8, 0), 1.6, 0, 1.3);
		palco.esperar(8);
		palco.foto("enfeites_relogio_15h");
		palco.comando("time set 12600");
		palco.esperar(45);
		palco.conferirIgual("false", de(sino, "noite"), "ainda não é noite");
		palco.comando("time set 12750");
		palco.conferir(palco.esperarAte(60, () -> !de(sino, "balanca").equals("0")), "ao anoitecer ele toca sozinho");
		palco.conferir(palco.esperarAte(60, () -> de(vitral, "aceso").equals("true")), "e o vitral acende");
		palco.conferir(palco.esperarAte(60, () -> de(relogio, "hora").equals("0")), "sem sol, o relógio não marca");
		palco.comando("time set midnight");
		palco.esperar(100);
		Vitrines.olhar(palco, meio.add(0, 0.9, 0), 6, 0, 1.6);
		palco.esperar(10);
		palco.foto("enfeites_noite");
		palco.conferir(palco.noServidor(p -> p.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, vitral.north())) >= 7, "o vitral alumia o chão em volta");
		tocar(relogio, 0.2);
		palco.conferirIgual(Textos.s("enfeite.relogio.sem_sol"), naBarra(), "de noite ele diz que não sabe");
		// a manhã e a chuva
		palco.comando("time set 23400");
		palco.conferir(palco.esperarAte(60, () -> !de(sino, "balanca").equals("0")), "ao amanhecer ele toca de novo");
		palco.comando("time set noon");
		palco.comando("weather rain 6000");
		palco.conferir(palco.esperarAte(200, () -> de(biruta, "vento").equals("1")), "na chuva a biruta se estica: " + de(biruta, "vento"));
		palco.conferir(palco.esperarAte(100, () -> de(relogio, "hora").equals("0")), "e a sombra some");
		Vitrines.olhar(palco, meio.add(0, 0.9, 0), 6, 0, 1.6);
		palco.esperar(10);
		palco.foto("enfeites_chuva");
		tocar(biruta, 1.2);
		palco.conferir(naBarra().contains("5 min") || naBarra().contains("4 min"), "diz quando passa: " + naBarra());
		palco.comando("weather thunder 6000");
		palco.conferir(palco.esperarAte(200, () -> de(biruta, "vento").equals("3")) && palco.esperarAte(30, () -> de(biruta, "vento").equals("2")), "na trovoada ela endoida, de um lado para o outro");
		Vitrines.olhar(palco, Vec3.atBottomCenterOf(biruta).add(0, 1, 0), 4, 20, 0.8);
		palco.esperar(10);
		palco.foto("enfeites_trovoada");
		palco.comando("weather clear");
		// quebrar devolve o enfeite, inteiro
		palco.comando("gamemode survival @p");
		palco.comando("kill @e[type=item]");
		for (BlockPos b : onde)
			palco.fazerNoServidor(p -> p.level().destroyBlock(b, true, p));
		palco.esperar(5);
		final List<String> caiu = palco.noServidor(p -> ((ServerLevel) p.level()).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(-20, -64, -20, 20, -50, 20))
				.stream().map(e -> BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath() + " " + e.getItem().getCount()).sorted().toList());
		palco.conferirIgual(nomes.stream().map(n -> n + " 1").sorted().toList(), caiu, "cada um cai uma vez só, e não sobra metade");
		palco.conferir(palco.noServidor(p -> onde.stream().allMatch(b -> p.level().getBlockState(b).isAir() && p.level().getBlockState(b.above()).isAir())), "e o lugar fica limpo");
		palco.conferirIgual(4, EnfeitesDoDia.todos().size(), "são quatro enfeites");
	}

	/** Clica no bloco com a mão, a dois passos dele, com os pés no chão. */
	private void tocar(BlockPos b, double alto) {
		palco.comando("gamemode survival @p");
		palco.fazerNoServidor(p -> {
			p.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() - 1.4);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atBottomCenterOf(b).add(0, alto, 0));
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.conferir(palco.esperarAte(20, () -> palco.noCliente(mc -> mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h && (h.getBlockPos().equals(b) || h.getBlockPos().equals(b.above())))),
				"a mira está nele");
		calar();
		palco.contexto.getInput().pressMouse(1);
		palco.esperar(5);
	}

	// ---------------------------------------------------------------- as construções de verdade

	private void noMundo() {
		palco.comando("gamemode creative @p");
		palco.comando("weather clear");
		palco.comando("time set noon");
		palco.bando("cocorion:45", "pirococo:45", "salambrasa:45");
		for (Ruina r : N.ruinas().values()) {
			if (!SO.get(0).isEmpty() && !SO.contains(r.id()))
				continue;
			palco.log("---- " + r.id());
			final List<BlockPos> achadas = palco.noServidor(p -> achar((ServerLevel) p.level(), r));
			palco.conferir(!achadas.isEmpty(), "o Minecraft põe " + r.id() + " neste mundo: " + achadas.size());
			int coube = 0;
			final List<String> notas = new ArrayList<>();
			for (BlockPos perto : achadas) {
				final Vista v = visitar(r, perto, coube);
				if (v != null)
					coube++;
				notas.add(perto.toShortString() + (v == null ? " sem terreiro" : String.format(Locale.ROOT, " a %.0f da parede, a %.0f da porta, %+d de altura", daParede(v), daPorta(v), degrau(v))));
			}
			palco.log(r.id() + ": coube em " + coube + " de " + achadas.size() + ": " + notas);
			palco.conferir(coube * 4 >= achadas.size() * 3, "em pelo menos três de cada quatro há terreiro: " + coube + " de " + achadas.size());
		}
	}

	/** Até quatro destas construções, procuradas a partir de vários pontos do mundo. */
	private static List<BlockPos> achar(ServerLevel m, Ruina r) {
		final Holder<Structure> ela = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(r.construcao())));
		final List<BlockPos> l = new ArrayList<>();
		for (int[] daqui : new int[][] { { 0, 0 }, { 3000, 0 }, { 0, 3000 }, { -3000, 0 }, { 0, -3000 }, { 5000, 5000 } }) {
			final Pair<BlockPos, Holder<Structure>> onde = m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(ela), new BlockPos(daqui[0], 64, daqui[1]), r.id().equals("mansao") ? 12 : 30, false);
			if (onde != null && l.size() < 4 && l.stream().noneMatch(x -> x.distSqr(onde.getFirst()) < 200 * 200))
				l.add(onde.getFirst());
		}
		return l;
	}

	private Vista visitar(Ruina r, BlockPos perto, int jaVistas) {
		palco.comando("tp @p " + perto.getX() + " 200 " + perto.getZ());
		palco.chegar();
		final long chave = net.minecraft.world.level.ChunkPos.asLong(perto);
		palco.esperarAte(200, () -> palco.noServidor(p -> Ruinas.testeVer((ServerLevel) p.level()).stream().anyMatch(v -> daqui(v, perto, r))));
		final Vista achada = palco.noServidor(p -> Ruinas.testeVer((ServerLevel) p.level()).stream().filter(v -> daqui(v, perto, r)).findFirst().orElse(null));
		palco.conferir(achada != null, "o jogo a reconhece ao chegar: " + perto.toShortString() + " (" + chave + ")");
		if (achada == null)
			return null;
		// diante da porta, para o terreno em volta chegar
		final BlockPos porta = achada.porta();
		palco.comando("tp @p " + porta.getX() + " 160 " + porta.getZ());
		palco.chegar();
		palco.esperarAte(1500, () -> terreiroDe(achada.chave()) != null);
		final Vista v = terreiroDe(achada.chave());
		if (v == null)
			return null;
		final BlockPos onde = v.terreiro().orElseThrow();
		palco.conferir(v.daParede() >= N.daParede(), String.format(Locale.ROOT, "longe da parede: %.1f", v.daParede()));
		palco.comando("tp @p " + onde.getX() + " " + (onde.getY() + 1) + " " + (onde.getZ() + 6));
		palco.chegar();
		palco.conferir(palco.esperarAte(300, () -> terreiroDe(v.chave()) != null && terreiroDe(v.chave()).corpos().size() == 4), "com os quatro corpos");
		palco.conferir(palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, onde.getX(), onde.getZ()) == onde.getY()), "a céu aberto");
		if (jaVistas < 2) {
			final Vec3 meio = Vec3.atBottomCenterOf(onde);
			// de fora para dentro: o terreiro na frente e a construção atrás
			final double lado = Math.toDegrees(Math.atan2(v.meio().getX() - onde.getX(), v.meio().getZ() - onde.getZ()));
			Vitrines.olhar(palco, meio.add(0, 2.5, 0), 13, lado, 7);
			palco.esperar(80);
			palco.foto(r.id() + "_" + (jaVistas + 1));
		}
		lutarNoMundo(r, v, jaVistas);
		return v;
	}

	/** Bate à porta de uma ruína de verdade e luta ali: a roda se abre junto do terreiro, e os dois galetos aparecem. */
	private void lutarNoMundo(Ruina r, Vista v, int jaVistas) {
		final Vec3 meio = Vec3.atBottomCenterOf(v.terreiro().orElseThrow());
		palco.esperarAte(100, () -> palco.noServidor(ServerPlayer::onGround)); // ela chegou caindo do céu
		palco.fazerNoServidor(ServerPlayer::resetFallDistance);
		palco.comando("gamemode survival @p");
		RinhaNoPalco.mirar(palco, terreiroDe(v.chave()).corpos().getFirst().getUUID(), 2.6);
		palco.contexto.getInput().pressMouse(1);
		final boolean abriu = palco.esperarAte(60, () -> palco.tela().equals("TelaRuina"));
		palco.conferir(abriu, "a porta se abre (na tela: " + palco.tela() + ")");
		if (abriu && lutar(tela())) {
			final double longe = palco.noServidor(p -> java.util.Arrays.stream(AcessoRinha.emCampo(p)).mapToDouble(g -> g.position().distanceTo(meio)).max().orElse(99));
			palco.conferir(longe < 14, String.format(Locale.ROOT, "a luta é ali mesmo: o mais longe está a %.1f do dono", longe));
			final double[] aparece = palco.noServidor(AcessoRinha::aparece);
			palco.conferir(aparece[0] > 0.5 && aparece[1] > 0.5, String.format(Locale.ROOT, "e os dois aparecem: %.1f e %.1f", aparece[0], aparece[1]));
			if (jaVistas < 2)
				palco.foto(r.id() + "_luta_" + (jaVistas + 1));
			palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
			palco.conferir(palco.esperarAte(300, this::semCena), "a pessoa vai embora");
		}
		palco.comando("gamemode creative @p");
	}

	/** A quantos blocos do que foi mesmo construído o terreiro está: conta cada peça, e não a caixa em volta de todas. Na torre de vigia, só a torre. */
	private double daParede(Vista v) {
		final BlockPos onde = v.terreiro().orElseThrow();
		return palco.noServidor(p -> pecas((ServerLevel) p.level(), v).stream().mapToDouble(c -> longe(c, onde)).min().orElse(-1));
	}

	private static List<BoundingBox> pecas(ServerLevel m, Vista v) {
		final var onde = new net.minecraft.world.level.ChunkPos(v.chave());
		final Holder<Structure> ela = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.parse(N.ruinas().get(v.ruina()).construcao())));
		final var comeco = m.getChunk(onde.x, onde.z).getStartForStructure(ela.value());
		return comeco == null ? List.of() : v.ruina().equals("torre") ? List.of(Ruinas.caixa(comeco)) // o resto são chapas quase vazias, com uma tenda ou uma gaiola
				: comeco.getPieces().stream().map(net.minecraft.world.level.levelgen.structure.StructurePiece::getBoundingBox).toList();
	}

	private static double longe(BoundingBox c, BlockPos p) {
		return Math.hypot(Math.max(0, Math.max(c.minX() - p.getX(), p.getX() - c.maxX())), Math.max(0, Math.max(c.minZ() - p.getZ(), p.getZ() - c.maxZ())));
	}

	private static double daPorta(Vista v) {
		return Math.hypot(v.porta().getX() - v.terreiro().orElseThrow().getX(), v.porta().getZ() - v.terreiro().orElseThrow().getZ());
	}

	/** Quanto o terreiro está acima (ou abaixo) do chão ao pé da peça mais perto. */
	private int degrau(Vista v) {
		final BlockPos onde = v.terreiro().orElseThrow();
		return palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final BoundingBox c = pecas(m, v).stream().min(java.util.Comparator.comparingDouble(x -> longe(x, onde))).orElseThrow();
			return onde.getY() - m.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Math.clamp(onde.getX(), c.minX() - 1, c.maxX() + 1), Math.clamp(onde.getZ(), c.minZ() - 1, c.maxZ() + 1));
		});
	}

	private static boolean daqui(Vista v, BlockPos perto, Ruina r) {
		return v.ruina().equals(r.id()) && Math.hypot(v.porta().getX() - perto.getX(), v.porta().getZ() - perto.getZ()) < 140;
	}

	/** A ruína, se já tem terreiro. */
	private Vista terreiroDe(long chave) {
		return palco.noServidor(p -> Ruinas.testeVer((ServerLevel) p.level()).stream().filter(v -> v.chave() == chave && v.terreiro().isPresent()).findFirst().orElse(null));
	}
}
