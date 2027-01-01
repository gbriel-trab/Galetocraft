package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.cura.Saude;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.guia.Guia;
import br.galetocraft.guia.Passo;
import br.galetocraft.registro.CaixaBlock;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * As caixas em que moram os galetos que não estão no Bando: caixas numeradas de trinta lugares, e cada galeto fica no lugar em que a
 * pessoa o deixou. São cinquenta ({@value #MINIMO} × {@value #LUGARES} = 1.500 lugares), e aparecem mais se um dia elas encherem.
 *
 * <p>Só se mexe nelas pelo bloco ({@link CaixaBlock}): o servidor lembra qual a pessoa abriu e confere, a cada pedido, se ela continua
 * por perto e o bloco no lugar. O lugar de cada um mora na {@link Memoria#vaga()}; quem ainda não tem ganha o primeiro que estiver livre,
 * e a conta é a mesma nos dois lados.
 */
public final class Caixas {
	public static final int COLUNAS = 10, LINHAS = 3, LUGARES = COLUNAS * LINHAS, MINIMO = 50;
	/** Até onde um lugar escrito num mundo salvo é levado a sério. */
	private static final int TETO = LUGARES * 10_000;
	/** A que distância da Caixa ainda se mexe nela, em blocos. */
	private static final double PERTO = 8;

	/** A caixa que cada um abriu por último. */
	private static final Map<UUID, GlobalPos> ABERTA = new HashMap<>();

	private Caixas() {}

	/** Cliente → servidor: põe este galeto neste lugar. Se já mora alguém ali, os dois trocam. */
	public record Pedido(UUID quem, int lugar) implements CustomPacketPayload {
		public static final Type<Pedido> TIPO = new Type<>(GaletocraftMod.id("caixa_lugar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pedido> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Pedido::quem, ByteBufCodecs.VAR_INT, Pedido::lugar, Pedido::new);

		@Override
		public Type<Pedido> type() {
			return TIPO;
		}
	}

	/** Servidor → cliente: a pessoa tocou no bloco; a tela abre. */
	public record Abrir() implements CustomPacketPayload {
		public static final Type<Abrir> TIPO = new Type<>(GaletocraftMod.id("caixa_abrir"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.unit(new Abrir());

		@Override
		public Type<Abrir> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		CaixaBlock.registrar();
		Capas.registrar();
		PayloadTypeRegistry.playC2S().register(Pedido.TIPO, Pedido.CODEC);
		PayloadTypeRegistry.playS2C().register(Abrir.TIPO, Abrir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Pedido.TIPO, (p, ctx) -> atender(ctx.player(), p));
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> ABERTA.remove(conexao.player.getUUID()));
	}

	// ---------------------------------------------------------------- a arrumação

	/**
	 * A mesma equipe com cada guardado no seu lugar: quem tem um que é só dele fica; os outros, na ordem em que chegaram, ganham os
	 * primeiros livres. Quem anda no Bando não tem lugar. Sem nada a mudar, devolve a própria equipe.
	 */
	public static EquipeTreinador arrumar(EquipeTreinador eq) {
		final List<Guardado> r = eq.reservas();
		final int[] onde = new int[r.size()];
		final BitSet usados = new BitSet();
		for (int i = 0; i < onde.length; i++) {
			final int v = r.get(i).memoria().vaga();
			onde[i] = v >= 0 && v < TETO && !usados.get(v) ? v : -1;
			if (onde[i] >= 0)
				usados.set(v);
		}
		boolean muda = eq.equipe().stream().anyMatch(g -> g.memoria().vaga() >= 0);
		int livre = 0;
		for (int i = 0; i < onde.length; i++)
			if (onde[i] < 0) {
				onde[i] = livre = usados.nextClearBit(livre);
				usados.set(livre);
				muda = true;
			}
		if (!muda)
			return eq;
		final List<Guardado> novas = new ArrayList<>(onde.length);
		for (int i = 0; i < onde.length; i++)
			novas.add(em(r.get(i), onde[i]));
		return new EquipeTreinador(eq.equipe().stream().map(g -> em(g, -1)).toList(), List.copyOf(novas), eq.recebeuPena(), eq.escolheuInicial());
	}

	private static Guardado em(Guardado g, int lugar) {
		return g.memoria().vaga() == lugar ? g : g.comMemoria(g.memoria().comVaga(lugar));
	}

	/** Quantas caixas esta equipe tem: cinquenta, ou mais uma vazia além da última usada. */
	public static int quantas(EquipeTreinador arrumada) {
		final int ultimo = arrumada.reservas().stream().mapToInt(g -> g.memoria().vaga()).max().orElse(0);
		return Math.max(MINIMO, ultimo / LUGARES + 2);
	}

	/** Quem mora neste lugar, ou null. */
	public static @Nullable Guardado em(EquipeTreinador arrumada, int lugar) {
		for (Guardado g : arrumada.reservas())
			if (g.memoria().vaga() == lugar)
				return g;
		return null;
	}

	/** O primeiro lugar livre desta caixa em diante, ou, se dali para a frente está tudo cheio, desde a primeira. */
	public static int livre(EquipeTreinador arrumada, int caixa) {
		final BitSet usados = new BitSet();
		arrumada.reservas().forEach(g -> usados.set(g.memoria().vaga()));
		final int l = usados.nextClearBit(caixa * LUGARES);
		return l < quantas(arrumada) * LUGARES ? l : usados.nextClearBit(0);
	}

	/** Põe {@code quem} neste lugar; quem morava ali vai para onde ele estava, na Caixa ou no Bando. Null se não dá. */
	public static @Nullable EquipeTreinador por(EquipeTreinador agora, UUID quem, int lugar) {
		final EquipeTreinador eq = arrumar(agora);
		final Guardado g = eq.achar(quem);
		if (g == null || lugar < 0 || lugar >= quantas(eq) * LUGARES)
			return null;
		final Guardado mora = em(eq, lugar);
		final boolean doBando = eq.foiParaEquipe(g);
		if (g == mora || doBando && mora == null && eq.equipe().size() <= 1)
			return null;
		final List<Guardado> e = new ArrayList<>(eq.equipe()), r = new ArrayList<>(eq.reservas());
		if (doBando) {
			if (mora == null) {
				e.remove(g);
				r.add(em(g, lugar));
			} else {
				e.set(e.indexOf(g), em(mora, -1));
				r.set(r.indexOf(mora), em(g, lugar));
			}
		} else {
			if (mora != null)
				r.set(r.indexOf(mora), em(mora, g.memoria().vaga()));
			r.set(r.indexOf(g), em(g, lugar));
		}
		return new EquipeTreinador(List.copyOf(e), List.copyOf(r), eq.recebeuPena(), eq.escolheuInicial());
	}

	// ---------------------------------------------------------------- o bloco

	/** A pessoa tocou no bloco. */
	public static void abrir(ServerPlayer p, BlockPos onde) {
		ABERTA.put(p.getUUID(), GlobalPos.of(p.level().dimension(), onde.immutable()));
		Guia.marcar(p, Passo.GUARDAR);
		ServerPlayNetworking.send(p, new Abrir());
	}

	/** Continua ao lado da Caixa que abriu, com ela no lugar? Se não, avisa. */
	static boolean pertoDela(ServerPlayer p) {
		final GlobalPos g = ABERTA.get(p.getUUID());
		if (g != null && g.dimension().equals(p.level().dimension()) && p.position().closerThan(Vec3.atCenterOf(g.pos()), PERTO)
				&& p.level().getBlockState(g.pos()).getBlock() instanceof CaixaBlock)
			return true;
		p.displayClientMessage(Textos.t("caixa.longe").withStyle(ChatFormatting.GOLD), true);
		return false;
	}

	static void atender(ServerPlayer p, Pedido pedido) {
		if (GerenciadorRinhas.emRinha(p))
			return;
		final EquipeTreinador antes = EquipeTreinador.de(p), depois = por(antes, pedido.quem(), pedido.lugar());
		if (depois == null || !pertoDela(p))
			return;
		EquipeTreinador.gravar(p, depois);
		Saude.soOBando(p);
		if (antes.equipe().stream().anyMatch(g -> g.id().equals(pedido.quem())))
			Vozes.tocar(Vozes.Som.CHAMADO, p.level(), p, depois.equipe().get(0).especie(), 0.6f);
	}
}
