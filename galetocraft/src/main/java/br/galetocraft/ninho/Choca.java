package br.galetocraft.ninho;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroRegras;
import br.galetocraft.casa.PoleiroVida;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.galo.Individuo;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * O que se vê em volta do ninho: a mãe deitada ao lado do ovo, quando não está em outro lugar, e o nascimento, com o padrinho
 * cantando ao lado. São cópias ({@link Papel#MORADOR}): o galeto de verdade continua no Bando ou no Plantel.
 */
public final class Choca {
	/** A que distância de alguém a mãe aparece, e a que distância some. */
	private static final double APARECE = 40, SOME = 56;
	/** O quanto podem empurrá-la sem que deixe de estar ao lado do ninho. */
	private static final double FOLGA = 0.75;
	/** A ordem em que se procura lugar em volta do ninho, em oitavos de volta a partir de quem está olhando. */
	private static final int[] LADOS = { 2, -2, 3, -3, 1, -1, 4, 0 };
	/** Nos cantos do ninho é preciso ficar um tanto mais longe. */
	private static final double CANTO = 1.25;
	/** Quanto o ovo leva se partindo, quando cada um canta e quando a cena acaba, em ticks. */
	public static final int ABRE = 40;
	private static final int CANTA = ABRE + 14, CADA_UM = 30, ACABA = ABRE + 260;

	/** A mãe de cada ovo que está no mundo agora. */
	private static final Map<UUID, GaloEntity> MAES = new HashMap<>();
	private static final List<Nascimento> NASCIMENTOS = new ArrayList<>();

	private static final class Nascimento {
		final UUID dono;
		final ServerLevel mundo;
		final BlockPos ninho;
		/** Um, ou os dois de um ovo de duas gemas; o último lugar é do padrinho, se há um. */
		final List<Guardado> quem;
		final @Nullable Guardado padrinho;
		final Component aviso;
		int tick;
		/** Quem está à vista agora. */
		final Map<UUID, GaloEntity> corpos = new HashMap<>();

		Nascimento(ServerPlayer p, BlockPos ninho, List<Guardado> filhotes, @Nullable Guardado padrinho, Component aviso) {
			this.dono = p.getUUID();
			this.mundo = p.level();
			this.ninho = ninho;
			this.quem = Stream.concat(filhotes.stream(), Stream.ofNullable(padrinho)).toList();
			this.padrinho = padrinho;
			this.aviso = aviso;
		}
	}

	private Choca() {}

	static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 20 == 0)
				asMaes(s);
			NASCIMENTOS.removeIf(n -> !viver(s, n));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			MAES.clear();
			NASCIMENTOS.clear();
		});
	}

	// ---------------------------------------------------------------- a mãe

	private static void asMaes(MinecraftServer s) {
		final Set<UUID> ficam = new HashSet<>();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			final List<Ovo> ovos = Ninhada.de(p);
			if (ovos.isEmpty())
				continue;
			final Set<UUID> fora = emOutroLugar(p);
			for (Ovo o : ovos) {
				final GlobalPos onde = o.onde().orElse(null);
				final ServerLevel mundo = onde == null ? null : s.getLevel(onde.dimension());
				final Guardado mae = o.mae().map(m -> EquipeTreinador.de(p).achar(m.id())).orElse(null);
				// fora: um ovo que foi e voltou pode deixá-la com dois ninhos; ela fica no primeiro
				if (mundo == null || mae == null || !mundo.hasChunkAt(onde.pos()) || !fora.add(mae.id()))
					continue;
				final GaloEntity ela = MAES.get(o.id());
				final Vec3 meio = onde.pos().getBottomCenter();
				// a que está ao lado de um ninho que já não é o dela vai embora, e daqui a pouco vem outra
				final boolean aqui = ela != null && !ela.isRemoved() && ela.level() == mundo && ela.position().closerThan(meio, longe(ela) * CANTO + FOLGA);
				if (ela != null && !aqui || mundo.players().stream().noneMatch(q -> q.position().closerThan(meio, aqui ? SOME : APARECE)))
					continue;
				if (aqui || chegar(mundo, o, mae, onde.pos()))
					ficam.add(o.id());
			}
		}
		MAES.entrySet().removeIf(e -> {
			if (ficam.contains(e.getKey()))
				return false;
			sumir(e.getValue());
			return true;
		});
		MAES.values().forEach(Choca::ajeitar);
	}

	/** Quem já está no mundo de outro jeito: com o dono, na Rinha dele, no terreiro ou numa cena de nascimento. */
	private static Set<UUID> emOutroLugar(ServerPlayer p) {
		final Set<UUID> ids = new HashSet<>(GerenciadorRinhas.levados(p));
		if (ColoEMontaria.quemEstaFora(p) != null)
			ids.add(ColoEMontaria.quemEstaFora(p));
		ids.addAll(Moradores.de(p).keySet());
		ids.addAll(naCena(p));
		return ids;
	}

	private static boolean chegar(ServerLevel mundo, Ovo ovo, Guardado mae, BlockPos ninho) {
		final Individuo ela = mae.individuo().copia();
		if (ovo.anilha().tem() && ovo.anilha().naMae()) // enquanto choca, o anel está no pé dela
			ela.trazerDoNinho(ovo.anilha().qual(), 0);
		final GaloEntity c = GaloEntity.criarCopia(mundo, mae.especie(), ela, Papel.MORADOR);
		if (c == null || !porAoLado(mundo, c, ninho, ninho.getBottomCenter()))
			return false;
		c.setCustomName(Apelidos.nome(mae));
		MAES.put(ovo.id(), c);
		return true;
	}

	/** De dia ela fica deitada olhando o ovo; de noite, dorme ali. */
	private static void ajeitar(GaloEntity c) {
		final boolean noite = PoleiroRegras.hora(c.level()) == PoleiroRegras.Hora.NOITE;
		if (noite != c.isDormindo())
			c.setDormindo(noite);
		if (!noite && !c.isDeitado())
			c.setDeitado(true);
	}

	/**
	 * Põe no mundo, parado, no primeiro lado em que ele cabe com o chão firme: os que quem está perto vê sem o
	 * ninho na frente vêm antes. False se não cabe em nenhum.
	 *
	 * @param olha para onde ele se vira
	 */
	private static boolean porAoLado(ServerLevel mundo, GaloEntity c, BlockPos ninho, Vec3 olha) {
		final Vec3 meio = ninho.getBottomCenter();
		final double longe = longe(c);
		final Player perto = mundo.getNearestPlayer(meio.x, meio.y, meio.z, SOME, false);
		final int daqui = perto == null ? 0 : Math.round(giro(meio, perto.position()) / 45);
		for (int volta : LADOS) {
			final int k = daqui + volta;
			final double lado = Math.toRadians(45 * k), canto = Math.floorMod(k, 2) == 0 ? 1 : CANTO;
			final Vec3 la = meio.add(-Math.sin(lado) * longe * canto, 0, Math.cos(lado) * longe * canto);
			final AABB caixa = c.getDimensions(c.getPose()).makeBoundingBox(la).deflate(0.02);
			final BlockPos chao = BlockPos.containing(la).below();
			if (!mundo.isLoaded(chao) || !mundo.getBlockState(chao).isFaceSturdy(mundo, chao, Direction.UP) || !mundo.noCollision(c, caixa) || mundo.containsAnyLiquid(caixa)
					|| Stream.concat(MAES.values().stream(), nascidos()).anyMatch(o -> o != c && o.level() == mundo && o.getBoundingBox().intersects(caixa)))
				continue;
			final float giro = giro(la, olha);
			c.snapTo(la.x, la.y, la.z, giro, 0);
			c.setYHeadRot(giro);
			c.setYBodyRot(giro);
			c.guiar(true);
			c.setInvulnerable(true);
			if (!mundo.addFreshEntity(c))
				return false;
			PoleiroVida.sopro(mundo, c);
			return true;
		}
		return false;
	}

	/** A distância do meio do ninho até o meio de quem está encostado nele. */
	private static double longe(GaloEntity c) {
		return 0.55 + c.getBbWidth() / 2;
	}

	/** Para que lado se vira quem está aqui para olhar ali. */
	private static float giro(Vec3 daqui, Vec3 ali) {
		return (float) Math.toDegrees(Math.atan2(daqui.x - ali.x, ali.z - daqui.z));
	}

	/** A mãe deste ovo, se está ao lado do ninho agora. */
	static @Nullable GaloEntity mae(UUID ovo) {
		return MAES.get(ovo);
	}

	private static Stream<GaloEntity> nascidos() {
		return NASCIMENTOS.stream().flatMap(n -> n.quem.stream().map(g -> n.corpos.get(g.id()))).filter(Objects::nonNull);
	}

	private static void sumir(@Nullable GaloEntity c) {
		if (c == null || c.isRemoved())
			return;
		PoleiroVida.sopro((ServerLevel) c.level(), c);
		c.discard();
	}

	// ---------------------------------------------------------------- o nascimento

	/** Este ovo está se partindo agora? */
	static boolean abrindo(NinhoMemoria ninho) {
		return NASCIMENTOS.stream().anyMatch(n -> n.tick < ABRE && n.mundo == ninho.getLevel() && n.ninho.equals(ninho.getBlockPos()));
	}

	/** Quem está à vista numa cena de nascimento desta pessoa. */
	public static Set<UUID> naCena(ServerPlayer p) {
		final Set<UUID> ids = new HashSet<>();
		for (Nascimento n : NASCIMENTOS)
			if (n.dono.equals(p.getUUID()))
				n.quem.forEach(g -> ids.add(g.id()));
		return ids;
	}

	/** O ovo começa a se partir. Quem nasce já é da pessoa; aqui é só o que se vê. */
	static void nascer(ServerPlayer p, NinhoMemoria ninho, List<Guardado> filhotes, @Nullable Guardado padrinho, Component aviso) {
		ninho.mostrar(new NinhoMemoria.Visto(filhotes.getFirst().especie(), ninho.ovo().pronto(), Ninhada.agora(p.level())));
		NASCIMENTOS.add(new Nascimento(p, ninho.getBlockPos(), filhotes, padrinho, aviso));
	}

	private static boolean viver(MinecraftServer s, Nascimento n) {
		final ServerPlayer p = s.getPlayerList().getPlayer(n.dono);
		final int t = n.tick++;
		final Vec3 meio = n.ninho.getBottomCenter().add(0, 0.55, 0);
		if (t < ABRE) {
			if (t % 10 == 0)
				n.mundo.playSound(null, n.ninho, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.8f, 0.9f + 0.1f * t / 10);
			return true;
		}
		if (t == ABRE) {
			if (n.mundo.getBlockEntity(n.ninho) instanceof NinhoMemoria ninho)
				ninho.mostrar(NinhoMemoria.Visto.NENHUM);
			n.mundo.playSound(null, n.ninho, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1, 0.9f);
			n.mundo.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.EGG)), meio.x, meio.y, meio.z, 24, 0.15, 0.15, 0.15, 0.12);
			aparecer(p, n);
			if (p != null)
				GerenciadorRinhas.dizer(p, n.aviso.copy().withStyle(ChatFormatting.GOLD));
		}
		// saiu do jogo, foi lutar ou levou um dos filhotes consigo: não se fica em dois lugares
		final UUID comEla = p == null ? null : ColoEMontaria.quemEstaFora(p);
		if (p == null || GerenciadorRinhas.emRinha(p) || t >= ACABA || n.quem.stream().anyMatch(g -> g != n.padrinho && g.id().equals(comEla))) {
			n.corpos.values().forEach(Choca::sumir);
			return false;
		}
		if (n.padrinho != null && n.padrinho.id().equals(comEla))
			sumir(n.corpos.remove(comEla));
		// cantam um de cada vez: quem nasceu, o irmão e, por fim, o padrinho
		for (int i = 0; i < n.quem.size(); i++) {
			final GaloEntity c = n.corpos.get(n.quem.get(i).id());
			if (t == CANTA + i * CADA_UM && c != null)
				c.cantar();
		}
		return true;
	}

	/** Os filhotes e o padrinho, em volta do ninho, virados para a pessoa. Se quem está com ela é o padrinho, ele já está ali. */
	private static void aparecer(@Nullable ServerPlayer p, Nascimento n) {
		final Vec3 olha = p == null || p.level() != n.mundo ? n.ninho.getBottomCenter() : p.position();
		for (Guardado g : n.quem) {
			if (g == n.padrinho && (p == null || g.id().equals(ColoEMontaria.quemEstaFora(p))))
				continue;
			final GaloEntity c = GaloEntity.criarCopia(n.mundo, g.especie(), g.individuo(), Papel.MORADOR);
			if (c == null)
				continue;
			c.setCustomName(Apelidos.nome(g));
			if (porAoLado(n.mundo, c, n.ninho, olha))
				n.corpos.put(g.id(), c);
		}
	}

	/** Tocou num deles: o recém-nascido (e quem mais é da pessoa) abre a ficha; dos outros, só o nome. */
	public static void clicar(ServerPlayer p, GaloEntity c) {
		for (Nascimento n : NASCIMENTOS) {
			for (Guardado g : n.quem)
				if (n.corpos.get(g.id()) == c && n.dono.equals(p.getUUID()) && EquipeTreinador.de(p).achar(g.id()) != null)
					ServerPlayNetworking.send(p, new Moradores.Ficha(g.id()));
		}
		MAES.forEach((ovo, mae) -> {
			if (mae == c)
				p.displayClientMessage(Textos.t("ninho.chocando", mae.getCustomName() == null ? Component.literal(DadosGaletocraft.get().especie(mae.especie()).nome()) : mae.getCustomName()),
						true);
		});
	}

	// ---------------------------------------------------------------- para as cenas de teste

	/** A mãe que está ao lado deste ovo (null = ela não está à vista). */
	public static @Nullable GaloEntity testeMae(UUID ovo) {
		return MAES.get(ovo);
	}

	/** Quem nasceu e o padrinho, à vista agora. */
	public static List<GaloEntity> testeNascidos() {
		return nascidos().toList();
	}

	/** Há ovo se partindo ou festa de nascimento agora? */
	public static boolean testeFesta() {
		return !NASCIMENTOS.isEmpty();
	}
}
