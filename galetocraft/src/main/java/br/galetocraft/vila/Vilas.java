package br.galetocraft.vila;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.jogador.Recados;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.texto.Textos;
import br.galetocraft.vila.passagem.Passagem;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * As vilas do mod. Elas nascem com o terreno, só de arquivos ({@code data/galetocraft/worldgen}, feitos por
 * ferramentas/gerar_vilas.py). Aqui fica o que o jogo sabe delas: em qual se está, qual é a mais perto e quais cada jogador já viu.
 */
public final class Vilas {
	/** Todas as construções que são vilas nossas: "galetocraft:vila_fazenda", "galetocraft:cidade_fazenda"... */
	static final TagKey<Structure> ETIQUETA = TagKey.create(Registries.STRUCTURE, GaletocraftMod.id("vilas"));

	/** O meio da praça de cada vila em que o jogador já pisou. Salvo nele. */
	static final AttachmentType<List<GlobalPos>> VISTAS = AttachmentRegistry.create(GaletocraftMod.id("vilas_vistas"),
			b -> b.persistent(GlobalPos.CODEC.listOf()).initializer(List::of).copyOnDeath()
					.syncWith(GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly()));

	/** Quantas delas a lembrança guarda. A lista vai inteira para o jogo de quem as viu, e um pacote grande demais derruba o servidor. */
	static final int CABEM = 300, PRIMEIRAS = 100;

	/** Numa caverna a mais de tantos blocos do chão não se acha a vila que está lá em cima. */
	private static final int FUNDO = 20;

	/** Servidor → cliente: este jogador acaba de achar esta vila. */
	public record Achou(Component nome, String tamanho) implements CustomPacketPayload {
		public static final Type<Achou> TIPO = new Type<>(GaletocraftMod.id("achou_vila"));
		static final StreamCodec<RegistryFriendlyByteBuf, Achou> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, Achou::nome, ByteBufCodecs.STRING_UTF8, Achou::tamanho,
				Achou::new);

		@Override
		public Type<Achou> type() {
			return TIPO;
		}
	}

	private Vilas() {}

	public static void registrar() {
		PovoEntity.registrar();
		Estrada.registrar();
		Passagem.registrar();
		LugarBlock.registrar();
		PlacaBlock.registrar();
		BarroPintado.registrar();
		QuadroBlock.registrar();
		CoisaBlock.registrar();
		Quadro.registrar();
		PayloadTypeRegistry.playS2C().register(Achou.TIPO, Achou.CODEC);
		Povo.registrar();
		Compadre.registrar();
		Aprendizes.registrar();
		Coro.registrar();
		Calcamento.registrar();
		ChaoDoLugar.registrar();
		BuscaDeVilas.registrar();
		Lugares.fonte(Vilas::lugares);
		ServerTickEvents.END_WORLD_TICK.register(mundo -> {
			for (ServerPlayer p : mundo.players())
				if ((mundo.getGameTime() + p.getId()) % 20 == 0 && !p.isSpectator())
					descobrir(mundo, p);
		});
	}

	/** Os blocos que só as vilas têm. */
	public static Block[] blocos() {
		return new Block[] { BancaBlock.BANCA, CapachoBlock.CAPACHO, LadrilhoBlock.LADRILHO, PlacaBlock.PLACA, QuadroBlock.QUADRO, CoisaBlock.COISA };
	}

	// ---------------------------------------------------------------- onde

	/** A vila que nasceria (ou nasceu) com o meio da praça aqui. */
	static Vila vila(ServerLevel mundo, Holder<Structure> qual, BlockPos praca) {
		final String[] nome = tamanhoEEstilo(qual);
		return new Vila(praca.immutable(), nome[1], nome[0], DadosDaVila.nome(nome[1], nome[0], praca, mundo.getSeed()));
	}

	/** O nome da construção já diz: "galetocraft:cidade_fazenda". */
	static String[] tamanhoEEstilo(Holder<Structure> qual) {
		return qual.unwrapKey().orElseThrow().identifier().getPath().split("_", 2);
	}

	/** A vila em que este lugar está (o terreno dela inteiro, em qualquer altura), ou null. O lugar tem de estar carregado. */
	public static @Nullable Vila daqui(ServerLevel mundo, BlockPos onde) {
		final StructureStart s = comeco(mundo, onde);
		if (s == null)
			return null;
		final BoundingBox praca = s.getPieces().getFirst().getBoundingBox();
		return vila(mundo, mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(s.getStructure()),
				new BlockPos((praca.minX() + praca.maxX()) / 2, praca.minY() + 1, (praca.minZ() + praca.maxZ()) / 2));
	}

	/** Alguma vila passa por este pedaço do mundo, já carregado? */
	public static boolean passaPor(ServerLevel mundo, ChunkPos pedaco) {
		final Registry<Structure> registro = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return !mundo.structureManager().startsForStructure(pedaco, e -> registro.wrapAsHolder(e).is(ETIQUETA)).isEmpty();
	}

	/** O chão que a vila desta praça ocupa, peça por peça (casas, ruas, a praça); vazio se ela não está carregada. */
	public static List<BoundingBox> pecas(ServerLevel mundo, BlockPos praca) {
		final StructureStart s = mundo.hasChunkAt(praca) ? comeco(mundo, praca) : null;
		return s == null ? List.of() : s.getPieces().stream().map(StructurePiece::getBoundingBox).toList();
	}

	/** O começo da vila deste lugar: é ele que lembra as peças, na ordem em que o mundo as pôs. */
	static @Nullable StructureStart comeco(ServerLevel mundo, BlockPos onde) {
		final Registry<Structure> registro = mundo.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (StructureStart s : mundo.structureManager().startsForStructure(new ChunkPos(onde), e -> registro.wrapAsHolder(e).is(ETIQUETA))) {
			final BoundingBox tudo = s.getBoundingBox();
			if (onde.getX() >= tudo.minX() && onde.getX() <= tudo.maxX() && onde.getZ() >= tudo.minZ() && onde.getZ() <= tudo.maxZ())
				return s;
		}
		return null;
	}

	/** Uma casa, a praça ou um pedaço de rua de vila nossa: o caminho da planta dela ("vila/praia/casa/2/barco_0d") e onde está. */
	public record Peca(String caminho, BoundingBox caixa) {}

	/** A peça de vila em que este bloco está, ou null. O lugar tem de estar carregado. */
	public static @Nullable Peca peca(ServerLevel mundo, BlockPos onde) {
		final StructureStart s = comeco(mundo, onde);
		if (s == null)
			return null;
		for (StructurePiece p : s.getPieces())
			if (p.getBoundingBox().isInside(onde) && p instanceof PoolElementStructurePiece nossa && Nivel.ehLote(nossa))
				return new Peca(Nivel.planta(nossa), nossa.getBoundingBox());
		return null;
	}

	/**
	 * Uma porteira.
	 *
	 * @param beira o último bloco de rua, do lado de fora, na altura em que se pisa
	 * @param fora  para onde se sai da vila
	 */
	public record Entrada(BlockPos beira, Direction fora) {}

	/** Por onde se entra na vila desta praça, da porteira mais perto dela à mais longe; vazio se ela não está carregada. */
	public static List<Entrada> entradas(ServerLevel mundo, BlockPos praca) {
		final StructureStart s = mundo.hasChunkAt(praca) ? comeco(mundo, praca) : null;
		if (s == null)
			return List.of();
		final List<Entrada> l = new ArrayList<>();
		for (StructurePiece p : s.getPieces())
			if (p instanceof PoolElementStructurePiece nossa && Nivel.ehLote(nossa) && Nivel.planta(nossa).endsWith("porteira")) {
				final BoundingBox c = nossa.getBoundingBox();
				final Direction fora = nossa.getRotation().rotate(Direction.NORTH);
				final BlockPos meio = new BlockPos((c.minX() + c.maxX()) / 2, Nivel.chao(nossa) + 1, (c.minZ() + c.maxZ()) / 2);
				l.add(new Entrada(meio.relative(fora, (fora.getAxis() == Direction.Axis.X ? c.getXSpan() : c.getZSpan()) / 2), fora));
			}
		l.sort(Comparator.comparingDouble(e -> e.beira().distSqr(praca)));
		return l;
	}

	/** O sino da praça toca, se ela está carregada. */
	public static void tocarSino(ServerLevel mundo, BlockPos praca) {
		Povo.casas(mundo).filter(c -> c.ehAPraca() && c.vila() != null && c.vila().praca().equals(praca)).forEach(c -> Povo.tocarSino(mundo, c));
	}

	/** Esta pessoa ajudou esta vila: o nome dela vai para a placa da entrada. */
	public static void agradecer(ServerLevel mundo, Vila vila, String quem) {
		LivroDeVilas.de(mundo).agradecer(vila, quem);
	}

	/** A vila desta praça, com o nome dela; null se ninguém a viu ainda. */
	public static @Nullable Vila conhecida(ServerLevel mundo, BlockPos praca) {
		final LivroDeVilas.Pagina p = LivroDeVilas.de(mundo).pagina(praca);
		return p == null ? null : new Vila(p.praca(), p.estilo(), p.tamanho(), DadosDaVila.nome(p.estilo(), p.tamanho(), p.praca(), mundo.getSeed()));
	}

	/** A vila mais perto deste lugar, até {@code raio} blocos, sem gerar terreno; null se não há nenhuma. */
	public static @Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio) {
		return BuscaDeVilas.maisPerto(mundo, daqui, raio);
	}

	/** A vila mais perto deste lugar que não é nenhuma destas; null se não há. Para não fazer muita conta de uma vez, pergunte só depois de {@link #saberEmVolta}. */
	public static @Nullable Vila maisPerto(ServerLevel mundo, BlockPos daqui, int raio, Collection<BlockPos> menos) {
		return BuscaDeVilas.maisPerto(mundo, daqui, raio, menos);
	}

	/** Faz um pedaço da conta das vilas em volta deste lugar, onde talvez não haja ninguém. Devolve se já se sabe tudo. */
	public static boolean saberEmVolta(ServerLevel mundo, BlockPos daqui) {
		BuscaDeVilas.adiantar(mundo, daqui);
		return sabeEmVolta(mundo, daqui);
	}

	/** A vila mais perto desta, até {@code raio} blocos; null se não há outra, ou se ainda não se sabe. Não faz conta nenhuma. */
	static @Nullable Vila vizinha(ServerLevel mundo, Vila desta, int raio) {
		return sabeEmVolta(mundo, desta.praca()) ? BuscaDeVilas.maisPerto(mundo, desta.praca(), raio, List.of(desta.praca())) : null;
	}

	/** Dá para perguntar pela vila mais perto daqui sem fazer conta nenhuma? Quem joga parado num lugar logo tem a resposta. */
	public static boolean sabeEmVolta(ServerLevel mundo, BlockPos daqui) {
		return BuscaDeVilas.pronta(mundo, daqui);
	}

	/** Há uma banca perto demais para um Mestre acampar aqui? Só olha as carregadas. */
	public static boolean temBancaPerto(ServerLevel mundo, BlockPos onde) {
		final Vec3 aqui = Vec3.atCenterOf(onde);
		return Povo.casas(mundo).anyMatch(c -> c.oficio() != null && Vec3.atCenterOf(c.getBlockPos()).closerThan(aqui, DadosDaVila.MESTRE_LONGE));
	}

	// ---------------------------------------------------------------- quem já viu

	/** O jogador já achou alguma vila? O cliente dele também sabe. */
	public static boolean achouAlguma(Player p) {
		return !p.getAttachedOrElse(VISTAS, List.of()).isEmpty();
	}

	/** E esta, com o meio do largo aqui? O cliente dele também sabe. */
	public static boolean achou(Player p, GlobalPos praca) {
		return p.getAttachedOrElse(VISTAS, List.of()).contains(praca);
	}

	/** As vilas deste mundo em que o jogador já pisou, na ordem em que as achou. */
	public static List<Vila> conhecidas(ServerPlayer p, ServerLevel mundo) {
		final List<Vila> l = new ArrayList<>();
		for (GlobalPos g : p.getAttachedOrElse(VISTAS, List.of())) {
			final Vila v = g.dimension() == mundo.dimension() ? conhecida(mundo, g.pos()) : null;
			if (v != null)
				l.add(v);
		}
		return l;
	}

	/** A lista com mais esta vila. Cheia, esquece uma do meio: ficam as primeiras, que são as de perto de casa, e as mais novas. */
	static List<GlobalPos> comMais(List<GlobalPos> vistas, GlobalPos onde) {
		final List<GlobalPos> mais = new ArrayList<>(vistas);
		mais.add(onde);
		while (mais.size() > CABEM)
			mais.remove(PRIMEIRAS);
		return List.copyOf(mais);
	}

	private static void descobrir(ServerLevel mundo, ServerPlayer p) {
		if (p.getY() < mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - FUNDO)
			return;
		final Vila v = daqui(mundo, p.blockPosition());
		if (v == null)
			return;
		final GlobalPos onde = GlobalPos.of(mundo.dimension(), v.praca());
		LivroDeVilas.de(mundo).abrir(v);
		final List<GlobalPos> vistas = p.getAttachedOrElse(VISTAS, List.of());
		if (vistas.contains(onde))
			return;
		p.setAttached(VISTAS, comMais(vistas, onde));
		ServerPlayNetworking.send(p, new Achou(v.nome(), v.tamanho()));
		Recados.guardar(p, Recados.Assunto.VILA, Textos.t("vila.recado", v.nome()), v.praca());
	}

	/** O que o mapa mostra: as vilas que o jogador achou e as bancas de cada uma. */
	private static void lugares(ServerPlayer p, Consumer<Lugares.Lugar> saida) {
		for (ServerLevel mundo : p.level().getServer().getAllLevels())
			for (Vila v : conhecidas(p, mundo)) {
				saida.accept(new Lugares.Lugar("vila", mundo.dimension(), v.praca(), v.nome()));
				final Vizinhos gente = Vizinhos.de(v);
				LivroDeVilas.de(mundo).pagina(v.praca()).bancas().forEach((onde, oficio) -> saida.accept(new Lugares.Lugar("comerciante", mundo.dimension(), onde,
						Textos.t("vila.banca", oficio.nome(v.estilo()), LugarMemoria.vendedor(gente, oficio, onde).nome()))));
			}
	}
}
