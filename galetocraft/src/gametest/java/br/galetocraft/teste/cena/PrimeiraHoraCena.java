package br.galetocraft.teste.cena;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EscolhaInicial;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.AvisoDaVila;
import br.galetocraft.client.tela.TelaCaderneta;
import br.galetocraft.client.tela.TelaConvite;
import br.galetocraft.client.tela.TelaInicial;
import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.comercio.Loja;
import br.galetocraft.comercio.Papo;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.estreia.Estreia;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Mestres;
import br.galetocraft.meta.Cartelas;
import br.galetocraft.meta.Proximo;
import br.galetocraft.spawn.Visitas;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Vila;
import br.galetocraft.vila.Vilas;
import com.google.gson.JsonObject;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * GALETO_MODULO=PrimeiraHora GALETO_MUNDO=inteiro: a primeira hora de quem nunca viu o mod, num mundo de verdade. Escolher o primeiro
 * galeto, a estreia, um galeto do mato, a primeira vila, a primeira compra, o mapa e o primeiro Mestre, a pé e com as teclas de quem
 * joga. Em cada passo confere o bilhete "Agora"; as fotos mostram o que pede atenção ao mesmo tempo.
 */
public final class PrimeiraHoraCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		if (!System.getenv().getOrDefault("GALETO_MUNDO", "").equals("inteiro"))
			throw new AssertionError("esta cena pede GALETO_MUNDO=inteiro");
		this.palco = palco;
		Cartelas.testeParar(false);
		palco.fazerNoCliente(mc -> {
			MapaCena.normal();
			mc.options.autoJump().set(true);
		});
		MapaCena.longe(palco, 7);
		try {
			nascer();
			estreia();
			mato();
			vila();
			mestre();
		} finally {
			Cartelas.testeParar(true);
			Relogio.comandos(palco, "gamerule spawn_mobs false", "gamerule advance_time false", "gamerule fall_damage true");
			palco.semNinguem();
			MapaCena.longe(palco, 5);
		}
	}

	// ---------------------------------------------------------------- os passos

	private void nascer() {
		Relogio.comandos(palco, "gamemode spectator @p", "gamerule spawn_mobs true", "gamerule advance_time true", "gamerule fall_damage false", "time set 1000", "weather clear",
				"advancement revoke @p everything");
		palco.fazerNoServidor(p -> {
			EquipeTreinador.gravar(p, EquipeTreinador.VAZIA);
			p.removeAttached(Descobertas.TIPO);
		});
		final CompletableFuture<Vec3> onde = palco.noServidor(p -> PlayerSpawnFinder.findSpawn((ServerLevel) p.level(), p.level().getServer().getRespawnData().pos()));
		palco.conferir(palco.esperarAte(2400, onde::isDone), "o jogo achou onde nascer");
		final BlockPos aqui = BlockPos.containing(onde.join());
		palco.log("nasceu em " + aqui.toShortString() + ", " + bioma(aqui));
		ir(aqui, 90);
		palco.fazerNoServidor(EscolhaInicial::oferecer);
		palco.conferir(espera(100, () -> palco.tela().equals("TelaInicial")) >= 0, "a primeira coisa é escolher o galeto");
		palco.esperar(10);
		palco.foto("01_inicial");
		palco.fazerNoCliente(mc -> {
			((TelaInicial) mc.screen).escolher("trovim");
			((TelaInicial) mc.screen).confirmar();
		});
		palco.esperar(12);
		palco.foto("02_escolheu");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(6);
		palco.foto("03_chegou");
		agora(Proximo.RINHA, "04_agora");
	}

	private void estreia() {
		// escolheu e foi socar o ar: o convite espera ele parar
		palco.contexto.getInput().holdKey((Options o) -> o.keyAttack);
		olhar(palco.noServidor(p -> p.getEyePosition().add(0, 9, 0.1)));
		palco.conferir(espera(900, () -> palco.noServidor(p -> Estreia.doJogador(p).size() == 3)) >= 0, "os três da estreia chegam");
		palco.esperar(230);
		palco.conferirIgual("nenhuma", palco.tela(), "ele está ocupado: o convite espera");
		palco.contexto.getInput().releaseKey((Options o) -> o.keyAttack);
		final int veio = espera(900, () -> palco.tela().equals("TelaConvite"));
		palco.conferir(veio >= 0, "ele para, e o convite da estreia se abre");
		palco.esperar(8);
		palco.foto("05_convite");
		Ponteiro.clicar(palco, palco.noCliente(mc -> mc.screen instanceof TelaConvite t ? t.centro(0) : new double[] { 1, 1 }));
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaRinha")), "aceitar abre a Rinha");
		lutar("06_estreia");
		depois("07_depois");
		palco.log("bando depois da estreia: " + bando());
		agora(null, "07_agora");
	}

	/** O primeiro galeto que aparece sozinho: em quanto tempo, de que nível, e se dá para ir até ele a pé. */
	private void mato() {
		final int veio = espera(1200, () -> palco.noServidor(p -> !Visitas.doJogador(p).isEmpty()));
		palco.conferir(veio >= 0, "um galeto do mato aparece, " + veio / 20 + " s depois");
		final UUID ele = palco.noServidor(p -> Visitas.doJogador(p).stream().min(Comparator.comparingDouble(g -> g.distanceToSqr(p))).map(GaloEntity::getUUID).orElse(null));
		if (ele == null)
			return;
		palco.log("do mato: " + palco.noServidor(p -> {
			final GaloEntity g = RinhaNoPalco.achar(p, ele);
			return g.especie() + " " + g.individuo().nivel() + " a " + (int) g.distanceTo(p) + " blocos";
		}));
		int levou = -1;
		for (int i = 0; i < 12 && levou < 0; i++) {
			final Vec3 la = palco.noServidor(p -> RinhaNoPalco.achar(p, ele) instanceof GaloEntity g ? g.position() : null);
			if (la == null)
				return;
			levou = andar(la, 6, 60);
		}
		olhar(palco.noServidor(p -> RinhaNoPalco.achar(p, ele) instanceof GaloEntity g ? g.getBoundingBox().getCenter() : p.position()));
		palco.esperar(8);
		palco.foto("08_no_mato");
	}

	private void vila() {
		palco.bando("cocorvolt:6", "castoroco:5", "morcegalo:3");
		final int veio = espera(900, () -> palco.noServidor(p -> daqui(p) != null));
		palco.conferir(veio >= 0, "com três no Bando vem a notícia de uma vila, " + veio / 20 + " s depois");
		palco.esperar(12);
		palco.foto("09_noticia");
		palco.contexto.getInput().pressKey(Mapa.TECLA_MAPA);
		palco.conferir(palco.esperarAte(20, () -> palco.tela().equals("TelaMapa")), "o M abre o mapa");
		palco.esperar(30);
		palco.foto("10_mapa");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		if (veio < 0)
			return;
		final Vila v = palco.noServidor(p -> Vilas.maisPerto((ServerLevel) p.level(), daqui(p), 64));
		palco.conferir(v != null, "a vila anunciada existe");
		final Vec3 deOnde = palco.noServidor(p -> p.position()), meio = Vec3.atBottomCenterOf(v.praca());
		palco.log(v.estilo() + "/" + v.tamanho() + " " + v.nome().getString() + " a " + (int) deOnde.subtract(meio).horizontalDistance() + " blocos");
		// os últimos blocos do caminho, vindo de onde ele estava
		final Vec3 rumo = deOnde.subtract(meio).multiply(1, 0, 1).normalize();
		ir(BlockPos.containing(meio.add(rumo.scale(100))), 90);
		olhar(meio);
		palco.esperar(10);
		palco.foto("11_de_longe");
		int placa = -1, andou = 0;
		for (int i = 0; i < 40 && andou >= 0; i++) {
			if (andar(meio, 9, 20) >= 0)
				break;
			andou += 20;
			if (placa < 0 && palco.noCliente(mc -> AvisoDaVila.mostrando() != null)) {
				placa = andou;
				palco.esperar(14);
				palco.foto("12_placa");
			}
		}
		palco.log("a pé: a placa com o nome aos " + placa / 20 + " s, a praça aos " + andou / 20 + " s, de 100 blocos");
		palco.conferir(placa >= 0 || espera(60, () -> palco.noCliente(mc -> AvisoDaVila.mostrando() != null)) >= 0, "ao chegar, a placa diz o nome da vila");
		palco.esperar(40);
		palco.foto("13_praca");
		compra(v);
		agora(null, "16_agora");
	}

	private void compra(Vila v) {
		final AcessoVilas.Casa banca = palco.noServidor(p -> AcessoVilas.casas((ServerLevel) p.level()).stream().filter(c -> c.oficio() != null && !c.oficio().id().equals("barbearia") && !c.oficio().id().equals("benzedeira"))
				.min(Comparator.comparingDouble(c -> c.onde().distSqr(p.blockPosition()))).orElse(null));
		palco.conferir(banca != null, "há uma loja de coisas na vila");
		if (banca == null)
			return;
		final Vec3 aqui = palco.noServidor(p -> diante((ServerLevel) p.level(), banca));
		palco.conferir(aqui != null, "dá para ficar de frente para o balcão: " + banca.oficio().id() + " em " + banca.onde().toShortString());
		if (aqui == null)
			return;
		palco.comando("tp @p " + aqui.x + " " + aqui.y + " " + aqui.z);
		palco.chegar();
		olhar(Vec3.atCenterOf(banca.onde()));
		palco.esperar(10);
		palco.foto("14_banca");
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(60, () -> palco.tela().equals("TelaLoja")), "o botão direito no balcão abre a loja: " + banca.oficio().id());
		if (!palco.tela().equals("TelaLoja"))
			return;
		palco.esperar(20);
		palco.foto("15_loja");
		final Loja loja = palco.noCliente(mc -> ((TelaLoja) mc.screen).testeLoja());
		final int papo = palco.noServidor(Papo::de);
		palco.log("Papo " + papo + "; vende " + loja.prateleira().stream().map(x -> x.oque().quantos() + " " + x.oque().id() + "=" + x.preco()).toList());
		final var barato = loja.prateleira().stream().filter(x -> x.preco() <= papo).findFirst().orElse(null);
		palco.conferir(barato != null, "com o presente de boas-vindas dá para levar alguma coisa");
		if (barato != null) {
			Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaLoja) mc.screen).testeToque("vaga:" + barato.oque().id())));
			palco.esperar(10);
			palco.foto("15_loja_comprou");
			palco.conferirIgual(papo - barato.preco(), palco.noServidor(Papo::de), "comprou " + barato.oque().id() + " por " + barato.preco());
		}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(5);
	}

	/** De onde se vê o balcão, a um braço dele: de frente, ou um passo para o lado. */
	private static Vec3 diante(ServerLevel m, AcessoVilas.Casa banca) {
		for (int longe = 2; longe <= 3; longe++)
			for (int lado : new int[] { 0, 1, -1 })
				for (int dy : new int[] { 0, -1, 1 }) {
					final BlockPos pes = banca.onde().relative(banca.frente(), longe).relative(banca.frente().getClockWise(), lado).above(dy);
					if (cabe(m, pes) && olho(m, pes, Vec3.atCenterOf(banca.onde())).getBlockPos().equals(banca.onde()))
						return Vec3.atBottomCenterOf(pes);
				}
		return null;
	}

	/** Um lugar no chão a tantos blocos dele, de onde se vê o rosto dele, sem casa, planta nem galeto na frente. */
	private static Vec3 diante(ServerLevel m, MestreEntity ele, double longe) {
		for (int i = 0; i < 32; i++)
			for (int dy : new int[] { 0, 1, -1, 2, -2 }) {
				final BlockPos pes = BlockPos.containing(ele.position().add(new Vec3(longe, dy, 0).yRot((float) (i * Math.PI / 16))));
				final Vec3 aqui = Vec3.atBottomCenterOf(pes), olho = aqui.add(0, 1.62, 0);
				if (cabe(m, pes) && olho(m, pes, ele.getEyePosition()).getType() == HitResult.Type.MISS
						&& m.getEntities(ele, new AABB(olho, ele.getEyePosition())).stream().noneMatch(e -> e.isPickable() && e.getBoundingBox().inflate(0.3).clip(olho, ele.getEyePosition()).isPresent()))
					return aqui;
			}
		return null;
	}

	/** Chão firme embaixo e lugar para uma pessoa em pé. */
	private static boolean cabe(ServerLevel m, BlockPos pes) {
		return m.getBlockState(pes.below()).isFaceSturdy(m, pes.below(), Direction.UP) && m.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pes)));
	}

	private static BlockHitResult olho(ServerLevel m, BlockPos pes, Vec3 alvo) {
		return m.clip(new ClipContext(Vec3.atBottomCenterOf(pes).add(0, 1.62, 0), alvo, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
	}

	private void mestre() {
		MestreEntity m = null;
		for (int i = 0; i < 60 && m == null; i++) {
			m = palco.noServidor(p -> { // às vezes um já chegou sozinho durante a caminhada, e aí não vem outro
				final var la = p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(200), e -> !e.convidado());
				return la.isEmpty() ? Mestres.chegarPerto(p) : la.getFirst();
			});
			palco.esperar(1);
		}
		palco.conferir(m != null, "um Mestre acha onde acampar perto da vila");
		if (m == null)
			return;
		final MestreEntity ele = m;
		palco.log("Mestre " + ele.slug() + " a " + palco.noServidor(p -> (int) ele.distanceTo(p)) + " blocos");
		palco.esperar(30);
		olhar(palco.noServidor(p -> ele.position().add(0, 4, 0)));
		palco.esperar(10);
		palco.foto("17_mestre_de_longe");
		agora(null, "18_agora");
		// chega perto e fala com ele
		for (double longe : new double[] { 7, 2 }) {
			final Vec3 aqui = palco.noServidor(p -> diante((ServerLevel) p.level(), ele, longe));
			palco.conferir(aqui != null, "dá para ficar a " + (int) longe + " blocos dele");
			if (aqui == null)
				return;
			palco.comando("tp @p " + aqui.x + " " + aqui.y + " " + aqui.z);
			palco.chegar();
			olhar(palco.noServidor(p -> ele.getEyePosition()));
			palco.esperar(10);
			palco.foto("19_mestre_a_" + (int) longe);
		}
		palco.contexto.getInput().pressMouse(1);
		palco.conferir(palco.esperarAte(40, () -> palco.tela().equals("TelaMestre")), "falar com ele abre a conversa");
		palco.esperar(20);
		palco.foto("20_conversa");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	// ---------------------------------------------------------------- atalhos

	private static BlockPos daqui(net.minecraft.server.level.ServerPlayer p) {
		return Lugares.de(p).stream().filter(l -> l.tipo().equals("vila")).map(Lugares.Lugar::onde).min(Comparator.comparingDouble(o -> o.distSqr(p.blockPosition()))).orElse(null);
	}

	private String bioma(BlockPos onde) {
		return palco.noServidor(p -> p.level().getBiome(onde).unwrapKey().map(k -> k.identifier().getPath()).orElse("?"));
	}

	private List<String> bando() {
		return palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(g -> g.especie() + " " + g.individuo().nivel()).toList());
	}

	/** Quantos tiques até valer; −1 = não valeu. */
	private int espera(int limite, BooleanSupplier vale) {
		for (int i = 0; i < limite; i++) {
			if (vale.getAsBoolean())
				return i;
			palco.esperar(1);
		}
		return -1;
	}

	/** O H, o bilhete e a foto dele. {@code qual} null = só fotografa e anota. */
	private void agora(Proximo qual, String nome) {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaCaderneta()));
		palco.esperar(20);
		final Proximo diz = palco.noCliente(mc -> mc.screen instanceof TelaCaderneta t ? t.testeAgora() : null);
		palco.log(nome + ": o bilhete diz " + diz + ", bando " + bando());
		if (qual != null)
			palco.conferirIgual(qual, diz, nome + ": o bilhete diz o próximo passo");
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.esperar(3);
	}

	/** Joga a Rinha como quem aprende: o golpe mais forte até o outro cansar, e então a Pena. */
	private void lutar(String nome) {
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t)
				t.acelerarSempre(true);
		});
		for (int rodada = 0; rodada < 40 && RinhaNoPalco.vez(palco); rodada++) {
			if (rodada == 0)
				palco.foto(nome);
			final boolean cansou = palco.noCliente(mc -> {
				if (!(mc.screen instanceof TelaRinha t))
					return false;
				final JsonObject adv = t.estado().getAsJsonObject("adv");
				return adv.get("hp").getAsInt() * 2 <= adv.get("hpMax").getAsInt();
			});
			if (cansou) {
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
				palco.esperar(6);
			} else
				RinhaNoPalco.agir(palco);
		}
		palco.conferir(!palco.tela().equals("TelaRinha"), nome + ": a Rinha acaba");
	}

	/** O que a pessoa vê nos oito segundos depois da Rinha. */
	private void depois(String nome) {
		for (int i = 0; i < 4; i++) {
			palco.esperar(i == 0 ? 15 : 45);
			palco.foto(nome + "_" + i);
		}
		palco.conferir(palco.noServidor(p -> !Estreia.pendente(p)), "a estreia acabou");
	}

	private void olhar(Vec3 alvo) {
		palco.fazerNoServidor(p -> {
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo);
			p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
		});
		palco.esperar(3);
	}

	/** Vai a pé até ali, com o W; na água ou de cara na parede, segura o pulo. Devolve quantos tiques levou (−1 = não chegou no limite). */
	private int andar(Vec3 ate, double perto, int limite) {
		palco.contexto.getInput().holdKey((Options o) -> o.keyUp);
		int t = 0;
		boolean chegou = false;
		for (; t < limite && !chegou; t += 5) {
			final boolean pula = palco.noCliente(mc -> {
				mc.player.setYRot((float) Math.toDegrees(Math.atan2(mc.player.getX() - ate.x, ate.z - mc.player.getZ())));
				mc.player.setXRot(5);
				return mc.player.isInWater() || mc.player.horizontalCollision;
			});
			if (pula)
				palco.contexto.getInput().holdKey((Options o) -> o.keyJump);
			else
				palco.contexto.getInput().releaseKey((Options o) -> o.keyJump);
			palco.esperar(5);
			chegou = palco.noCliente(mc -> Math.hypot(ate.x - mc.player.getX(), ate.z - mc.player.getZ()) <= perto);
		}
		palco.contexto.getInput().releaseKey((Options o) -> o.keyJump);
		palco.contexto.getInput().releaseKey((Options o) -> o.keyUp);
		return chegou ? t : -1;
	}

	/** Leva o jogador para lá, com o terreno já nascido em volta, e o deixa no chão. */
	private void ir(BlockPos onde, int raio) {
		palco.comando("gamemode spectator @p"); // quem espera o mundo nascer não pode estar caindo
		palco.comando("tp @p " + onde.getX() + " 180 " + onde.getZ());
		palco.fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(4)); // com o relógio devagar sobra tempo para o mundo nascer
		palco.carregar(onde.getX() - raio, onde.getZ() - raio, onde.getX() + raio, onde.getZ() + raio);
		final int y = palco.noServidor(p -> p.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, onde.getX(), onde.getZ()));
		palco.comando("tp @p " + (onde.getX() + 0.5) + " " + y + " " + (onde.getZ() + 0.5));
		palco.chegar();
		palco.fazerNoServidor(p -> p.level().getServer().tickRateManager().setTickRate(20));
		palco.comando("gamemode survival @p");
		palco.esperarAte(300, () -> palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()));
	}
}
