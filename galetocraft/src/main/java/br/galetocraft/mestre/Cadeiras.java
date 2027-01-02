package br.galetocraft.mestre;

import br.galetocraft.efeito.Miudos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Elemento;
import br.galetocraft.dados.Especie;
import br.galetocraft.desafio.Roda;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.Dia;
import br.galetocraft.ninho.Surpresas;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.Comandante;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rinha.Mote;
import br.galetocraft.texto.Textos;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Cadeira na calçada (ideia 22): vencer um Mestre dá a cadeira dele; posta ao ar livre, ao pôr do sol ele vem, senta e pede
 * revanche com um dos {@link Motes} da noite, ou sem nenhum. De manhã se despede. O Mestre é um convidado
 * ({@link Mestres#convidar}): nunca é salvo, e a cadeira o chama de volta se o lugar descarregou no meio da noite.
 */
public final class Cadeiras {
	private static final long DIA = 24000;
	/** De onde ele aparece, em blocos, e quanto espera depois de outro Mestre chegar para o mesmo dono. */
	private static final int CHEGA_DE = 9, CHEGA_DE_PERTO = 6, ENTRE_CHEGADAS = 70;
	/** A menos disto da Noite dos Mestres, ele larga a cadeira e vai para a roda. */
	static final double VAI_PARA_A_RODA = 64;

	/** A visita de uma noite: em que cadeira ele sentou. Uma por noite para cada Mestre. */
	record Visita(long noite, BlockPos onde) {
		static final Codec<Visita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("noite").forGetter(Visita::noite),
				BlockPos.CODEC.fieldOf("onde").forGetter(Visita::onde)).apply(i, Visita::new));
	}

	/** As visitas de cada Mestre a este dono, e a última noite em que o jogador venceu cada um (a XP vale uma vez por noite). */
	private static final AttachmentType<Map<String, Visita>> VISITAS = AttachmentRegistry.create(GaletocraftMod.id("cadeira_visitas"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Visita.CODEC)).initializer(Map::of).copyOnDeath());
	private static final AttachmentType<Map<String, Long>> REVANCHES = AttachmentRegistry.create(GaletocraftMod.id("cadeira_revanches"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).initializer(Map::of).copyOnDeath());

	/** Quando chegou o último Mestre de cada dono, para não virem todos no mesmo segundo. */
	private static final Map<UUID, Long> CHEGOU = new HashMap<>();
	/** A pluma desta vitória é de uma revanche: a cadeira dele já está ali, não precisa de outra. */
	private static boolean naRevanche;

	private Cadeiras() {}

	/**
	 * Servidor → cliente: abrir a conversa da cadeira.
	 *
	 * @param motes    os dois motes da noite ({@link Mote#id})
	 * @param elemento o elemento da noite, para o mote do elemento
	 * @param jaValeu  a XP desta noite já foi ganha
	 * @param ovo      ele ainda tem um ovo para quem o vencer num mote, com todos de pé
	 */
	public record Abrir(int entidade, String slug, long noite, List<String> motes, String elemento, boolean jaValeu, boolean ovo) implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("cadeira_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Abrir::entidade,
				ByteBufCodecs.STRING_UTF8, Abrir::slug, ByteBufCodecs.VAR_LONG, Abrir::noite, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(4)), Abrir::motes,
				ByteBufCodecs.STRING_UTF8, Abrir::elemento, ByteBufCodecs.BOOL, Abrir::jaValeu, ByteBufCodecs.BOOL, Abrir::ovo, Abrir::new);

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	/** Cliente → servidor: a revanche, com o mote escolhido (o id, ou "" para nenhum) e os galetos na ordem em que entram. */
	public record Lutar(int entidade, long noite, String mote, List<UUID> galetos) implements CustomPacketPayload {
		public static final Type<Lutar> TIPO = new Type<>(GaletocraftMod.id("cadeira_lutar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lutar> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Lutar::entidade,
				ByteBufCodecs.VAR_LONG, Lutar::noite, ByteBufCodecs.STRING_UTF8, Lutar::mote, UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(8)), Lutar::galetos,
				Lutar::new);

		@Override
		public Type<Lutar> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		CadeiraBlock.registrar();
		BonecoBlock.registrar();
		GaletocraftMod.LOGGER.debug("Assento da cadeira: {}", AssentoEntity.TIPO);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		PayloadTypeRegistry.playC2S().register(Lutar.TIPO, Lutar.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Lutar.TIPO, (l, ctx) -> lutar(ctx.player(), l));
		EventosRinha.VENCEU_MESTRE.register((jogador, slug, primeira) -> {
			if (!naRevanche)
				ganhar(jogador, slug);
		});
		Lugares.fonte(Cadeiras::noMapa);
		// o assento não é salvo: quem sai do mundo sentado volta em pé
		ServerPlayerEvents.LEAVE.register(p -> {
			if (p.getVehicle() instanceof AssentoEntity)
				p.stopRiding();
			CHEGOU.remove(p.getUUID());
		});
	}

	/** A cadeira em que um Mestre está esta noite, no mapa do dono dela. */
	private static void noMapa(ServerPlayer p, Consumer<Lugar> saida) {
		final ServerLevel mundo = (ServerLevel) p.level();
		if (noite(mundo))
			p.getAttachedOrElse(VISITAS, Map.of()).forEach((slug, v) -> {
				if (v.noite() == qualNoite(mundo) && (!mundo.isLoaded(v.onde()) || mestreEm(mundo, v.onde()) != null))
					saida.accept(new Lugar("cadeira", mundo.dimension(), v.onde(), Textos.t("mapa.lugar.cadeira", Mestres.nome(slug))));
			});
	}

	// ---------------------------------------------------------------- a hora

	/** É hora de cadeira na calçada, do pôr do sol ao amanhecer? */
	public static boolean noite(Level mundo) {
		final long hora = Math.floorMod(mundo.getDayTime(), DIA);
		return mundo.dimensionType().hasSkyLight() && !mundo.dimensionType().hasFixedTime() && hora >= Mote.numeros().chegaAs() && hora < Mote.numeros().vaiEmboraAs();
	}

	static long qualNoite(Level mundo) {
		return Math.floorDiv(mundo.getDayTime(), DIA);
	}

	/** Os dois motes que este Mestre oferece agora. */
	static List<Mote> motes(ServerLevel mundo, String slug) {
		return Motes.daNoite(mundo.getSeed(), slug, qualNoite(mundo));
	}

	static Elemento elemento(ServerLevel mundo, Aprendizado.Mestre m) {
		return Motes.elemento(mundo.getSeed(), m, qualNoite(mundo));
	}

	// ---------------------------------------------------------------- o prêmio

	/** Venceu o Mestre: leva a cadeira dele, se ainda não tem uma com ele. */
	static void ganhar(ServerPlayer jogador, String slug) {
		final CadeiraBlock c = CadeiraBlock.cadeiras().get(slug);
		if (c == null || jogador.getInventory().contains(i -> i.is(c.asItem())))
			return;
		final ItemStack item = new ItemStack(c);
		final Component nome = item.getHoverName();
		jogador.getInventory().placeItemBackInInventory(item);
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
		GerenciadorRinhas.dizer(jogador, Textos.t("cadeira.ganhou", nome).withStyle(ChatFormatting.GOLD));
		GerenciadorRinhas.dizer(jogador, Textos.t("cadeira.ganhou.como").withStyle(ChatFormatting.GRAY));
	}

	/** Acabou de pôr a cadeira: se ninguém vai sentar nela, o jogador já fica sabendo por quê. */
	static void colocou(ServerPlayer p, BlockPos onde, String slug) {
		final String aviso = !Plumas.venceu(p, slug) ? "cadeira.sem_pluma" : !aoArLivre(p.level(), onde) ? "cadeira.coberta" : "cadeira.no_lugar";
		p.displayClientMessage(Textos.t(aviso, Mestres.nome(slug)).withStyle(ChatFormatting.GRAY), true);
	}

	/** Nada em cima da cadeira. Folha não conta: a sombra de uma árvore é o melhor lugar da calçada. */
	private static boolean aoArLivre(Level mundo, BlockPos cadeira) {
		return mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cadeira.getX(), cadeira.getZ()) <= cadeira.getY() + 1;
	}

	// ---------------------------------------------------------------- sentar

	/** Clique na cadeira: se o Mestre está nela, é com ele; senão, o jogador senta. */
	static void usar(ServerLevel mundo, BlockPos onde, BlockState estado, ServerPlayer p) {
		if (p.isPassenger() || p.isSpectator() || GerenciadorRinhas.emRinha(p))
			return;
		final MestreEntity m = mestreEm(mundo, onde);
		if (m != null) {
			if (m.sentado())
				m.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
			else
				p.displayClientMessage(Textos.t("cadeira.e_dele", Mestres.nome(m.slug())).withStyle(ChatFormatting.GRAY), true);
		} else if (!AssentoEntity.sentar(mundo, onde, estado, p))
			p.displayClientMessage(Textos.t("cadeira.ocupada").withStyle(ChatFormatting.GRAY), true);
	}

	/** O Mestre que veio por esta cadeira, sentado nela ou a caminho. */
	private static MestreEntity mestreEm(ServerLevel mundo, BlockPos onde) {
		return mundo.getBlockEntity(onde) instanceof CadeiraMemoria c && c.visita != null && !c.visita.isRemoved() && !c.visita.indoEmbora() ? c.visita : null;
	}

	// ---------------------------------------------------------------- a chegada

	/** Uma vez por segundo, em cada cadeira carregada: é hora de o Mestre dela chegar? */
	static void vigiar(ServerLevel mundo, CadeiraMemoria c) {
		if (c.visita != null && !c.visita.isRemoved())
			return;
		c.visita = null;
		if (c.dono() == null || !noite(mundo)) {
			c.avisou = c.naRoda = false;
			return;
		}
		final BlockPos onde = c.getBlockPos();
		if (NoiteDosMestres.perto(mundo, Vec3.atCenterOf(onde), VAI_PARA_A_RODA))
			return;
		final double raio = Mote.numeros().donoAMenosDe();
		final String slug = ((CadeiraBlock) c.getBlockState().getBlock()).mestre;
		if (!(mundo.getPlayerByUUID(c.dono()) instanceof ServerPlayer dono) || !dono.isAlive() || dono.isSpectator() || GerenciadorRinhas.emRinha(dono)
				|| dono.distanceToSqr(Vec3.atCenterOf(onde)) > raio * raio || !Plumas.venceu(dono, slug) || !aoArLivre(mundo, onde))
			return;
		final long noite = qualNoite(mundo);
		final Visita v = dono.getAttachedOrElse(VISITAS, Map.of()).get(slug);
		final boolean jaVeio = v != null && v.noite() == noite, aqui = jaVeio && v.onde().equals(onde);
		// já está em outra cadeira dele esta noite
		if (jaVeio && !aqui && (!mundo.isLoaded(v.onde()) || mundo.getBlockState(v.onde()).is(c.getBlockState().getBlock())))
			return;
		// ele mesmo ainda está por aqui: de saída de uma cadeira que saiu do lugar, ou conversando no acampamento
		if (!mundo.getEntitiesOfClass(MestreEntity.class, new AABB(onde).inflate(64), m -> m.slug().equals(slug) && (m.convidado() || m.ocupado())).isEmpty())
			return;
		if (AssentoEntity.em(mundo, onde) instanceof ServerPlayer sentado) {
			if (!c.avisou)
				sentado.displayClientMessage(Textos.t("cadeira.levante", Mestres.nome(slug)).withStyle(ChatFormatting.GOLD), true);
			c.avisou = true;
			return;
		}
		final boolean estava = aqui && !c.naRoda;
		if (!estava && mundo.getGameTime() - CHEGOU.getOrDefault(dono.getUUID(), -1000L) < ENTRE_CHEGADAS)
			return;
		c.visita = estava ? sentarDeNovo(mundo, c, slug) : chegar(mundo, c, slug, dono);
		if (c.visita == null)
			return;
		c.naRoda = false;
		CHEGOU.put(dono.getUUID(), mundo.getGameTime());
		final Map<String, Visita> visitas = new HashMap<>(dono.getAttachedOrElse(VISITAS, Map.of()));
		visitas.put(slug, new Visita(noite, onde.immutable()));
		dono.setAttached(VISITAS, Map.copyOf(visitas));
	}

	/** O lugar descarregou no meio da visita: ele já está sentado quando a cadeira volta. */
	private static MestreEntity sentarDeNovo(ServerLevel mundo, CadeiraMemoria c, String slug) {
		final Vec3 a = aosPes(c);
		final MestreEntity m = Mestres.convidar(mundo, slug, a, frente(c).toYRot());
		if (m != null)
			m.visitar(c.getBlockPos(), Cadeiras::conversar);
		return m;
	}

	/** Aparece na fumaça, uns passos à frente da cadeira, toca o berrante baixinho e vem andando. Sem caminho, aparece já nela. */
	private static MestreEntity chegar(ServerLevel mundo, CadeiraMemoria c, String slug, ServerPlayer dono) {
		final Vec3 cadeira = aosPes(c);
		final MestreEntity m = Mestres.convidar(mundo, slug, cadeira, frente(c).toYRot());
		if (m == null)
			return null;
		final Vec3 de = deOnde(mundo, m, c);
		if (de != null) {
			final Vec3 d = cadeira.subtract(de);
			m.snapTo(de.x, de.y, de.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
			m.yHeadRot = m.yBodyRot = m.getYRot();
		}
		m.visitar(c.getBlockPos(), Cadeiras::conversar);
		m.tocarBaixinho();
		mundo.sendParticles(Miudos.FUMACA, m.getX(), m.getY() + 0.4, m.getZ(), 26, 0.45, 0.5, 0.45, 0.012);
		mundo.sendParticles(Miudos.NUVEM, m.getX(), m.getY() + 1, m.getZ(), 14, 0.35, 0.7, 0.35, 0.02);
		mundo.playSound(null, m.getX(), m.getEyeY(), m.getZ(), ModSons.BERRANTE, SoundSource.NEUTRAL, Mote.numeros().volumeDoBerrante(),
				0.98f + mundo.getRandom().nextFloat() * 0.06f);
		Recados.avisar(dono, Recados.Assunto.CADEIRA, Textos.t("cadeira.chegou", Mestres.nome(slug)), ChatFormatting.GOLD, true, c.getBlockPos());
		return m;
	}

	static Direction frente(CadeiraMemoria c) {
		return c.getBlockState().getValue(CadeiraBlock.FACING);
	}

	/** Onde ficam os pés de quem está sentado: no chão, debaixo do assento. */
	static Vec3 aosPes(CadeiraMemoria c) {
		return CadeiraBlock.assento(c.getBlockPos(), c.getBlockState()).multiply(1, 0, 1).add(0, c.getBlockPos().getY(), 0);
	}

	/** Um ponto do chão à frente da cadeira de onde ele consegue vir andando (null = nenhum). */
	private static Vec3 deOnde(ServerLevel mundo, MestreEntity m, CadeiraMemoria c) {
		final BlockPos onde = c.getBlockPos(), chegada = onde.relative(frente(c));
		final RandomSource rnd = mundo.getRandom();
		final double meio = Math.toRadians(frente(c).toYRot());
		for (int i = 0; i < 14; i++) {
			final double a = meio + (rnd.nextDouble() - 0.5) * Math.toRadians(70 + i * 12);
			final int d = i < 8 ? CHEGA_DE : CHEGA_DE_PERTO;
			final int x = Mth.floor(onde.getX() + 0.5 - Math.sin(a) * d), z = Mth.floor(onde.getZ() + 0.5 + Math.cos(a) * d);
			final BlockPos p = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (!mundo.isLoaded(p) || Math.abs(p.getY() - onde.getY()) > 3 || !Acampamento.livre(mundo, p))
				continue;
			m.snapTo(x + 0.5, p.getY(), z + 0.5, 0, 0);
			m.setOnGround(true);
			final var caminho = m.getNavigation().createPath(chegada, 1);
			if (caminho != null && caminho.canReach())
				return m.position();
		}
		final Vec3 a = aosPes(c);
		m.snapTo(a.x, a.y, a.z, frente(c).toYRot(), 0);
		return null;
	}

	// ---------------------------------------------------------------- a conversa e a revanche

	/** Alguém clicou no Mestre sentado. */
	static void conversar(ServerPlayer p, MestreEntity m) {
		if (GerenciadorRinhas.emRinha(p) || !p.isAlive() || p.isSpectator())
			return;
		if (!Plumas.venceu(p, m.slug())) {
			p.displayClientMessage(Textos.t("cadeira.nao_venceu", Mestres.nome(m.slug())).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Aprendizado.Mestre dados = m.dados();
		if (dados == null || !(m.level() instanceof ServerLevel mundo))
			return;
		m.conversar(p, true);
		ServerPlayNetworking.send(p, new Abrir(m.getId(), m.slug(), qualNoite(mundo), motes(mundo, m.slug()).stream().map(Mote::id).toList(),
				elemento(mundo, dados).name(), jaValeu(p, m.slug()), Surpresas.temOvo(p, m.slug())));
	}

	/** Já venceu este Mestre na cadeira esta noite? Pela conta de {@link Dia}: com o relógio parado, a revanche ficaria gasta para sempre. */
	static boolean jaValeu(ServerPlayer p, String slug) {
		final Long quando = p.getAttachedOrElse(REVANCHES, Map.of()).get(slug);
		return quando != null && quando == Dia.hoje(p.level());
	}

	/** O pedido de revanche. O cliente pode mentir: tudo é conferido de novo aqui. */
	private static void lutar(ServerPlayer p, Lutar l) {
		if (!(p.level() instanceof ServerLevel mundo) || !(mundo.getEntity(l.entidade()) instanceof MestreEntity m) || m.cadeira() == null || m.indoEmbora()
				|| GerenciadorRinhas.emRinha(p) || !p.isAlive() || p.isSpectator() || !Plumas.venceu(p, m.slug())
				|| p.distanceToSqr(m) > MestreEntity.ALCANCE_DA_CONVERSA * MestreEntity.ALCANCE_DA_CONVERSA)
			return;
		if (m.treinandoComOutro(p)) { // os dois estavam com a conversa aberta e o outro clicou antes
			p.displayClientMessage(Textos.t("mestres.ocupado", Mestres.nome(m.slug())).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (!noite(mundo) || l.noite() != qualNoite(mundo)) {
			p.displayClientMessage(Textos.t("cadeira.amanheceu").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		final Aprendizado.Mestre dados = m.dados();
		final Mote mote = motes(mundo, m.slug()).stream().filter(x -> x.id().equals(l.mote())).findFirst().orElse(null);
		final Elemento elemento = elemento(mundo, dados);
		if (mote == null && !l.mote().isEmpty() || !podem(p, l.galetos(), mote, elemento))
			return;
		final Vec3 lugar = Roda.lugar(p, p.position().add(rua(mundo, m)), true);
		if (lugar == null) {
			p.displayClientMessage(Textos.t("cadeira.sem_espaco").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		// nos motes de quem pode entrar, talvez o jogador só tenha um que sirva: o Mestre manda o mesmo tanto
		final int quantos = mote != null && mote.deEntrada() ? l.galetos().size() : Mote.quantos(mote);
		final List<Especie> time = Motes.time(dados, mote, elemento, quantos, Mestres.especiesDoTime(dados), Mestres.especiesNoJogo(), p.getRandom());
		final Textos.Lingua lingua = Textos.Lingua.de(p);
		final String nome = dados.nome(lingua), slug = m.slug();
		final long hoje = Dia.hoje(mundo); // se amanhece no meio da Rinha, a revanche da noite que vem não se gasta
		final Desafio d = new Desafio(Desafio.Tipo.REVANCHE, nome, dados.curto(lingua), Mestres.galetos(time, EquipeTreinador.de(p).maiorNivel(), p.getRandom()))
				.comMote(mote, mote == Mote.ELEMENTO ? elemento : null)
				.falando(mote == null ? new String[] { Textos.em(lingua, "cadeira.rinha.sem_mote", nome) }
						: new String[] { mote.verso(lingua, 1) + " " + mote.verso(lingua, 2), mote.regra(lingua, elemento) })
				.nofim(Textos.em(lingua, "cadeira.rinha.perdeu", nome), Textos.em(lingua, "cadeira.rinha.deixou", nome))
				.com(m).em(lugar).comandadoPor(Comandante.comPlumas(Plumas.quantas(p)))
				.aoTerminar(r -> acabou(r, m, slug, hoje, mote != null));
		if (jaValeu(p, slug))
			d.semXp().semTempera();
		if (GerenciadorRinhas.iniciar(p, d, l.galetos()))
			m.treinar(p);
		else
			p.displayClientMessage(Textos.t("cadeira.sem_espaco").withStyle(ChatFormatting.GRAY), true);
	}

	/** Estes galetos são do Bando, cabem no mote e não se repetem? */
	private static boolean podem(ServerPlayer p, List<UUID> galetos, Mote mote, Elemento elemento) {
		if (galetos.isEmpty() || galetos.size() > Mote.quantos(mote) || new HashSet<>(galetos).size() != galetos.size())
			return false;
		final List<EquipeTreinador.Guardado> bando = EquipeTreinador.de(p).equipe();
		for (UUID id : galetos) {
			final EquipeTreinador.Guardado g = bando.stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
			final Especie e = g == null ? null : DadosGaletocraft.get().especie(g.especie());
			if (e == null || mote != null && mote.barra(e, elemento))
				return false;
		}
		return true;
	}

	/** Para onde a cadeira olha: ela costuma ficar de costas para a casa, e a roda se abre na rua. */
	private static Vec3 rua(ServerLevel mundo, MestreEntity m) {
		final BlockState cadeira = mundo.getBlockState(m.cadeira());
		final Direction rumo = cadeira.getBlock() instanceof CadeiraBlock ? cadeira.getValue(CadeiraBlock.FACING) : Direction.SOUTH;
		return new Vec3(rumo.getStepX(), 0, rumo.getStepZ());
	}

	/** Chamado com o jogador já solto; o Mestre volta sozinho para a cadeira quando a arena sai da frente. */
	private static void acabou(EventosRinha.Resultado r, MestreEntity m, String slug, long dia, boolean comMote) {
		final ServerPlayer p = r.jogador();
		if (r.venceu()) {
			final Map<String, Long> l = new HashMap<>(p.getAttachedOrElse(REVANCHES, Map.of()));
			l.put(slug, dia);
			p.setAttached(REVANCHES, Map.copyOf(l));
			Caderneta.marcar(p, Caderneta.Meta.CADEIRA);
			naRevanche = true;
			try {
				Plumas.vencer(p, slug);
			} finally {
				naRevanche = false;
			}
			if (comMote && r.sobra().vigor().values().stream().allMatch(v -> v > 0))
				Surpresas.doMestre(p, slug, Mestres.nome(slug), Mestres.especiesDoTime(m.dados()), r.nivelAdv(), m.isRemoved() ? p.position() : m.position());
		}
		if (!m.isRemoved() && (r.venceu() || r.fim() == EventosRinha.Fim.DERROTA))
			m.dizer(r.venceu() ? Prosa.PERDEU : Prosa.GANHOU);
	}

	// ---------------------------------------------------------------- testes

	/** Só para o teste automático: esquece as visitas e as revanches desta noite. */
	public static void testeOutraNoite(ServerPlayer p) {
		p.removeAttached(VISITAS);
		p.removeAttached(REVANCHES);
		CHEGOU.remove(p.getUUID());
	}

	/** Só para o teste automático: os motes de agora deste Mestre. */
	public static List<Mote> testeMotes(ServerPlayer p, String slug) {
		return new ArrayList<>(motes(p.level(), slug));
	}

	/** Só para o teste automático: a revanche sem mote contra este Mestre, com estes galetos. */
	public static void testeLutar(ServerPlayer p, MestreEntity m, List<UUID> galetos) {
		lutar(p, new Lutar(m.getId(), qualNoite(p.level()), "", galetos));
	}

	/** Só para o teste automático: já ganhou a XP deste Mestre esta noite? */
	public static boolean testeJaValeu(ServerPlayer p, String slug) {
		return jaValeu(p, slug);
	}
}
