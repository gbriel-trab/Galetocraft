package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import br.galetocraft.captura.CafeCoado;
import br.galetocraft.captura.Cisma;
import br.galetocraft.captura.PenaEspecial;
import br.galetocraft.captura.VassouraBlock;
import br.galetocraft.client.captura.MatoNaTela;
import br.galetocraft.client.mundo.PenaDouradaParticle;
import br.galetocraft.client.mundo.PenasDouradas;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModItens;
import br.galetocraft.spawn.AcessoVisitas;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.teste.mixin.GuiAcesso;
import br.galetocraft.teste.mixin.ParticleEngineAcesso;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O que se usa no mato: a Quirera que faz perder a cisma, o Café Coado, a Vassoura Atrás da Porta, o Apito de Taquara e a Pena
 * Mestra que cada Mestre deixa. GALETO_MATO=quirera,cafe... roda só algumas partes.
 */
public final class CoisasDoMatoCena implements CenaNoJogo {
	private static final String SO = System.getenv().getOrDefault("GALETO_MATO", "");
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		parte("quirera", this::quirera);
		parte("cafe", this::cafe);
		parte("vassoura", this::vassoura);
		parte("apito", this::apito);
		parte("mestra", this::mestra);
		palco.limpar();
	}

	private void parte(String nome, Runnable cenas) {
		if (!SO.isEmpty() && !List.of(SO.split(",")).contains(nome))
			return;
		palco.limpar();
		Olhar.deDentro(palco);
		cenas.run();
	}

	private void naMao(Item item, int quantos) {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, quantos));
		});
		palco.esperar(2);
	}

	private int quantos() {
		return palco.noServidor(p -> p.getMainHandItem().getCount());
	}

	private void olhar(double x, double z, float giro, float inclina) {
		palco.fazerNoServidor(p -> p.connection.teleport(x, -60, z, giro, inclina));
		palco.esperar(3);
	}

	private void botaoDireito() {
		palco.contexto.getInput().pressKey(o -> o.keyUse);
		palco.esperar(3);
	}

	private void conferirAviso(String chave, Object... args) {
		palco.conferirIgual(Textos.t(chave, args).getString(), palco.noCliente(mc -> {
			final Component c = ((GuiAcesso) mc.gui).galetocraft$aviso();
			return c == null ? "" : c.getString();
		}), "a frase na tela");
	}

	private int graos() {
		return palco.noCliente(mc -> MatoNaTela.graos());
	}

	// ---------------------------------------------------------------- quirera

	private void quirera() {
		palco.bando("cocorak:10");
		naMao(ModItens.QUIRERA, 3);
		olhar(0.5, 0.5, 0, 45);
		botaoDireito();
		conferirAviso("quirera.ninguem");
		palco.conferirIgual(3, quantos(), "sem ninguém por perto ela não se gasta");

		// cismado com o jogador, a uns 12 blocos
		final UUID g = RinhaNoPalco.indomado(palco, "taturico:5", 0.5, 4.5);
		RinhaNoPalco.mirar(palco, g, 4);
		naMao(PenaEspecial.PRIMEIRA.item(), 1);
		palco.conferir(PenaNoPalco.usar(palco, g, false), "a Pena de Primeira erra");
		palco.conferir(palco.noServidor(p -> Cisma.cismado(RinhaNoPalco.achar(p, g), p)), "e ele cisma");
		palco.esperarAte(200, () -> palco.noServidor(p -> !RinhaNoPalco.achar(p, g).isAssustado() && RinhaNoPalco.achar(p, g).onGround()));
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, g).snapTo(0.5, -60, 13.5, 0, 0));
		naMao(ModItens.QUIRERA, 3);
		olhar(0.5, 0.5, 0, 38);
		botaoDireito();
		conferirAviso("quirera.vem", "Taturico");
		palco.conferirIgual(2, quantos(), "um punhado por vez");
		palco.conferir(palco.esperarAte(20, () -> graos() > 20), "os grãos aparecem no chão");
		final int todos = graos();
		palco.foto("1_quirera_jogada");
		palco.conferir(palco.esperarAte(500, () -> graos() < todos), "ele vem e começa a comer");
		palco.esperar(50);
		palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, g).distanceTo(p) < 5), "bem ali na frente");
		palco.foto("1_quirera_comendo");
		palco.fazerNoServidor(p -> p.connection.teleport(RinhaNoPalco.achar(p, g).getX() - 2.2, -60, RinhaNoPalco.achar(p, g).getZ() - 1.4, -58, 28));
		palco.esperar(20);
		palco.foto("1_quirera_de_perto");
		palco.conferir(palco.noServidor(p -> Cisma.cismado(RinhaNoPalco.achar(p, g), p)), "enquanto come, ainda está cismado");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> !Cisma.cismado(RinhaNoPalco.achar(p, g), p))), "comeu: a cisma passou");
		palco.esperar(2);
		conferirAviso("quirera.comeu", "Taturico", 3);
		palco.foto("1_quirera_contente");
		palco.conferirIgual(0, palco.noServidor(p -> Cisma.gastas(RinhaNoPalco.achar(p, g), p)), "as três tentativas voltaram");
		palco.conferirIgual(0, graos(), "e não sobrou grão");

		// uma vez por dia: não come de novo, e quem vem é o outro, que está mais longe
		botaoDireito();
		conferirAviso("quirera.ja_comeram");
		palco.conferirIgual(2, quantos(), "e ela não se gasta");
		olhar(0.5, 0.5, 0, 38);
		final UUID outro = RinhaNoPalco.indomado(palco, "carangoco:5", 6.5, 9.5);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, outro).setDormindo(true));
		botaoDireito();
		conferirAviso("quirera.vem", "Carangocó");
		palco.conferirIgual(1, quantos(), "mais um punhado");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> RinhaNoPalco.achar(p, outro).distanceTo(p) < 5.5)), "o outro acorda e vem");
	}

	// ---------------------------------------------------------------- café

	private void cafe() {
		naMao(ModItens.CAFE_COADO, 2);
		palco.contexto.getInput().holdKeyFor(o -> o.keyUse, 40);
		palco.esperar(3);
		palco.conferir(palco.noServidor(p -> p.hasEffect(CafeCoado.EFEITO)), "tomou o café");
		palco.conferirIgual(1, quantos(), "um copo por vez");
		final int falta = palco.noServidor(p -> p.getEffect(CafeCoado.EFEITO).getDuration());
		palco.conferir(falta > 11900 && falta <= 12000, "dura 10 minutos: " + falta);
		palco.conferirIgual(2, palco.noServidor(CafeCoado::vezes), "Encantados em dobro");
		palco.foto("2_cafe");
		Ponteiro.emIngles(palco, x -> palco.foto("2_cafe_en"));
		palco.fazerNoCliente(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		palco.esperar(3);
		palco.foto("2_cafe_na_mochila");
		palco.fazerNoCliente(mc -> mc.setScreen(null));

		// no deserto, onde o Cocórak mora: de 1 em 30 para 1 em 15, contado em todos os pontos do sorteio
		Relogio.bioma(palco, "desert", 40);
		final double sem = palco.noServidor(p -> AcessoVisitas.fatia((ServerLevel) p.level(), p.blockPosition(), "cocorak", 1));
		final double com = palco.noServidor(p -> AcessoVisitas.fatia((ServerLevel) p.level(), p.blockPosition(), "cocorak", 2));
		palco.conferir(sem > 0 && Math.abs(com / sem - 2) < 0.05, "no lugar dele, o Encantado vem em dobro: " + sem + " e " + com);
		Relogio.bioma(palco, "plains", 40);
		palco.fazerNoServidor(ServerPlayer::removeAllEffects);
	}

	// ---------------------------------------------------------------- vassoura

	private void vassoura() {
		final BlockPos onde = new BlockPos(0, -59, 5);
		palco.comando("fill -3 -60 6 3 -57 6 oak_planks");
		palco.comando("setblock 2 -60 5 oak_door[half=lower,facing=south]");
		palco.comando("setblock 2 -59 5 oak_door[half=upper,facing=south]");
		naMao(VassouraBlock.BLOCO.asItem(), 2);
		olhar(0.5, 2.5, 0, 0);
		botaoDireito();
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).is(VassouraBlock.BLOCO)), "pendurou na parede");
		conferirAviso("vassoura.posta", 32);
		palco.conferirIgual(Direction.NORTH, palco.noServidor(p -> p.level().getBlockState(onde).getValue(VassouraBlock.FACING)), "de frente para quem a pôs");
		palco.foto("3_vassoura");
		olhar(-0.9, 3.4, -38, 8);
		palco.foto("3_vassoura_de_perto");
		palco.conferir(palco.noServidor(p -> VassouraBlock.espanta((ServerLevel) p.level(), onde.offset(31, 0, 0))), "a 31 blocos ela espanta");
		palco.conferir(palco.noServidor(p -> !VassouraBlock.espanta((ServerLevel) p.level(), onde.offset(33, 0, 0))), "a 33 não");

		// as visitas chegam a 24 ou mais do jogador: com ela, nunca a menos de 32 dela; sem ela, algumas sim
		olhar(0.5, 0.5, 0, 0);
		palco.acordar(48);
		palco.conferirIgual(0L, perto(onde), "com a vassoura, nenhuma visita chega a 32 blocos");
		naoDespedeATroco(true);
		palco.comando("setblock 0 -59 6 air");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> p.level().getBlockState(onde).isAir()), "sem a parede ela cai");
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(onde).inflate(4)).stream()
				.anyMatch(i -> i.getItem().is(VassouraBlock.BLOCO.asItem()))), "e volta a ser item");
		palco.conferir(perto(onde) > 0, "sem ela, elas chegam");
		naoDespedeATroco(false);
		palco.comando("fill -3 -60 5 3 -57 6 air");
	}

	/** Com as visitas cheias, a mais antiga só dá a vaga a um encontro raro se ele tem onde aparecer: perto da vassoura não tem. */
	private void naoDespedeATroco(boolean vassoura) {
		palco.comando("gamerule galetocraft:visitas_por_jogador 1");
		final UUID visita = RinhaNoPalco.indomado(palco, "vagalo:5", 0.5, 40.5);
		palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, visita).addTag(Visitas.MARCA));
		// as outras vagas, com quem chegou depois dela
		palco.esperar(3);
		for (int i = 1; i < Visitas.POR_PONTO; i++) {
			final UUID outra = RinhaNoPalco.indomado(palco, "vagalo:5", 0.5 + 6 * i, 40.5);
			palco.fazerNoServidor(p -> RinhaNoPalco.achar(p, outra).addTag(Visitas.MARCA));
		}
		// sem vassoura, alguns pontos do sorteio de lugar não servem: tenta de novo, como o jogo faria no minuto seguinte
		final boolean veio = palco.noServidor(p -> {
			for (int i = 0; i < 20; i++)
				if (AcessoVisitas.sorteado(p, "renacoco") != null)
					return true;
			return false;
		});
		final boolean ficou = palco.noServidor(p -> RinhaNoPalco.achar(p, visita).papel() == Papel.MATO);
		palco.conferirIgual(!vassoura, veio, "um encontro raro " + (vassoura ? "não chega perto da vassoura" : "chega sem ela"));
		palco.conferirIgual(vassoura, ficou, vassoura ? "e a visita não perde a vaga à toa" : "e a visita mais antiga dá a vaga a ele");
		palco.comando("gamerule galetocraft:visitas_por_jogador 10");
		Relogio.semGaletos(palco);
		// quem chega raro canta, e as penas douradas do canto levam um instante para sair: a próxima parte só começa com o ar limpo
		if (veio) {
			palco.conferir(palco.esperarAte(60, () -> douradas() > 0), "o canto dele solta penas douradas");
			palco.conferir(palco.esperarAte(PenasDouradas.DURACAO + 80, () -> douradas() == 0), "e elas param");
		}
	}

	/** De 40 visitas a quem está aqui, quantas chegaram a menos de 32 blocos deste lugar. */
	private long perto(BlockPos onde) {
		Relogio.comandos(palco, "gamerule galetocraft:visitas_por_jogador 10", "gamerule spawn_mobs true");
		final long perto = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			int agora = m.getServer().getTickCount();
			// alguém de mentira no mesmo lugar: o relógio adiantado fica com ele, não com o jogador de verdade
			final String nome = "Vizinho" + agora;
			final FakePlayer f = FakePlayer.get(m, new GameProfile(UUID.nameUUIDFromBytes(nome.getBytes()), nome));
			f.snapTo(p.getX(), p.getY(), p.getZ(), 0, 0);
			m.addNewPlayer(f);
			final List<BlockPos> vieram = new ArrayList<>();
			for (int i = 0; vieram.size() < 40 && i < 400; i++) {
				AcessoVisitas.olhar(f, agora += 1300);
				for (GaloEntity g : Visitas.doJogador(f)) {
					vieram.add(g.blockPosition());
					g.discard();
				}
			}
			m.removePlayerImmediately(f, Entity.RemovalReason.DISCARDED);
			palco.conferir(vieram.size() >= 40, "vieram 40 visitas, ou a turma da última também: " + vieram.size());
			return vieram.stream().filter(b -> b.closerThan(onde, 32)).count();
		});
		palco.comando("gamerule spawn_mobs false");
		Relogio.semGaletos(palco);
		return perto;
	}

	// ---------------------------------------------------------------- apito

	private void apito() {
		naMao(ModItens.APITO_DE_TAQUARA, 1);
		botaoDireito();
		conferirAviso("apito.ninguem");
		palco.conferirIgual(0, douradas(), "ninguém: nenhuma pena dourada");
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> !p.getCooldowns().isOnCooldown(p.getMainHandItem()))), "e logo se pode apitar de novo");
		palco.acordar(48);
		final UUID longe = RinhaNoPalco.indomado(palco, "vagalo:5", 0.5, 44.5);
		olhar(0.5, 0.5, 0, 0);
		botaoDireito();
		conferirAviso("apito.respondeu");
		palco.conferir(palco.esperarAte(40, () -> douradas() > 3), "penas douradas saem voando");
		palco.foto("4_apito");
		palco.esperar(30);
		palco.conferir(palco.noServidor(p -> p.getCooldowns().isOnCooldown(p.getMainHandItem())), "e ele descansa");
		palco.conferir(palco.noServidor(p -> p.getCooldowns().getCooldownPercent(p.getMainHandItem(), 0) > 0.9f), "um minuto inteiro");
		palco.conferirIgual(1, quantos(), "o Apito não se gasta");
		palco.conferir(palco.noServidor(p -> RinhaNoPalco.achar(p, longe) != null), "o galeto continua lá");

		// de novo, para ver de fora quem apita
		palco.fazerNoServidor(p -> p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(p.getMainHandItem())));
		palco.esperar(4);
		Olhar.deFora(palco, 140, 0, 3.4f);
		palco.contexto.getInput().holdKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(20, () -> palco.noServidor(p -> p.isUsingItem())), "ele leva o Apito à boca");
		palco.esperar(8);
		palco.foto("4_apito_de_fora");
		Olhar.deDentro(palco);
		palco.esperar(2);
		palco.foto("4_apito_na_boca");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUse);
		palco.conferir(palco.esperarAte(PenasDouradas.DURACAO + 80, () -> douradas() == 0), "e daqui a pouco as penas param");
	}

	private int douradas() {
		return palco.noCliente(mc -> (int) ((ParticleEngineAcesso) mc.particleEngine).galetocraft$noAr().values().stream().flatMap(g -> g.getAll().stream())
				.filter(PenaDouradaParticle.class::isInstance).count());
	}

	// ---------------------------------------------------------------- Pena Mestra

	private void mestra() {
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			p.setAttached(Plumas.TIPO, List.of("braseiro", "mare"));
			Plumas.vencer(p, "verdejar");
		});
		palco.conferirIgual(3, palco.noServidor(CoisasDoMatoCena::mestras), "uma por Mestre vencido, contando os de antes");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "verdejar"));
		palco.conferirIgual(3, palco.noServidor(CoisasDoMatoCena::mestras), "vencer o mesmo Mestre outra vez não dá outra");
		palco.fazerNoServidor(p -> Plumas.vencer(p, "cascalho"));
		palco.conferirIgual(4, palco.noServidor(CoisasDoMatoCena::mestras), "um Mestre novo dá mais uma");

		// no criativo, a mochila cheia "aceita" o que não cabe e some com ele
		palco.comando("gamemode creative @p");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			Plumas.vencer(p, "ventania");
		});
		palco.conferirIgual(1, palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4), i -> i.getItem().is(PenaEspecial.MESTRA.item())).size()),
				"no criativo, com a mochila cheia, ela cai aos pés dele");
		palco.comando("gamemode survival @p");
	}

	private static int mestras(ServerPlayer p) {
		return p.getInventory().countItem(PenaEspecial.MESTRA.item());
	}
}
