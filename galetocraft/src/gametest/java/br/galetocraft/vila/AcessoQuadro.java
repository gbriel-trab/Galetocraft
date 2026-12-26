package br.galetocraft.vila;

import java.util.List;
import java.util.stream.Stream;

import br.galetocraft.vila.Anotados.Anotado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Abre às cenas o que o quadro de pedidos guarda para si. Os largos são ditos pelo meio deles. */
public final class AcessoQuadro {
	/**
	 * Uma coisa no largo, como está agora.
	 *
	 * @param noMundo o bloco dela está lá, no estado certo
	 * @param pessoa  quem pediu, se está na rua
	 */
	public record Coisinha(String id, String tipo, BlockPos onde, Direction frente, boolean deHoje, boolean feita, boolean noMundo, String quem, @Nullable PovoEntity pessoa) {
		/** Um ponto na frente dela, a tantos blocos, nesta altura do chão. */
		public Vec3 daFrente(double longe, double alto) {
			return Vec3.atBottomCenterOf(onde).add(frente.getStepX() * longe, alto, frente.getStepZ() * longe);
		}

		public boolean pessoaAoLado() {
			return pessoa != null && pessoa.position().closerThan(Vec3.atBottomCenterOf(onde), 3.2);
		}

		@Override
		public String toString() {
			return id + (deHoje ? "" : " (de outro dia)") + (feita ? " feita" : "") + (noMundo ? "" : " SEM O BLOCO") + " em " + onde.toShortString() + ", pedida por " + quem + (pessoa == null ? " (em casa)" : pessoaAoLado() ? " (ao lado)" : " (na rua)");
		}
	}

	private AcessoQuadro() {}

	private static LugarMemoria largo(ServerLevel mundo, BlockPos praca) {
		return (LugarMemoria) mundo.getBlockEntity(praca.below());
	}

	/** Onde este largo pôs o quadro dele (null = não pôs). */
	public static @Nullable BlockPos quadro(ServerLevel mundo, BlockPos praca) {
		return largo(mundo, praca).quadro();
	}

	private static @Nullable QuadroMemoria memoria(ServerLevel mundo, BlockPos praca) {
		final BlockPos q = quadro(mundo, praca);
		return q != null && mundo.getBlockEntity(q) instanceof QuadroMemoria m ? m : null;
	}

	public static List<Coisinha> coisas(ServerLevel mundo, BlockPos praca) {
		final QuadroMemoria q = memoria(mundo, praca);
		return q == null ? List.of() : q.postos().stream().map(p -> new Coisinha(p.coisa().id(), p.bilhete().pedido().tipo().id(), p.onde(), p.frente(), p.deHoje(), p.feito() > 0,
				mundo.getBlockState(p.onde()).equals(p.bloco(p.bilhete().destino().map(d -> d.praca().equals(praca)).orElse(false))), p.bilhete().quem().nome().getString(),
				QuadroMemoria.quemPediu(mundo, p.bilhete()))).toList();
	}

	/** Os papéis de hoje passam a ser estes. {@code vizinha}: o largo que recebe a encomenda. */
	public static void pedir(ServerLevel mundo, BlockPos praca, @Nullable BlockPos vizinha, int nivel, String... quais) {
		memoria(mundo, praca).testePregar(mundo, Stream.of(quais).map(q -> Coisa.valueOf(q.toUpperCase(java.util.Locale.ROOT))).toList(), nivel, vizinha == null ? null : largo(mundo, vizinha).vila());
	}

	public static List<Pedido> todos() {
		return List.copyOf(Pedido.todos());
	}

	/** O papel de um pedido, do jeito que a tela manda: pegar ou largar. */
	public static Quadro.Mexe mexe(ServerLevel mundo, BlockPos praca, String qual, boolean pega) {
		return new Quadro.Mexe(quadro(mundo, praca), GlobalPos.of(mundo.dimension(), praca), Coisa.valueOf(qual.toUpperCase(java.util.Locale.ROOT)), pega);
	}

	/** Os pedidos que esta pessoa anotou: "forno", ou "encomenda!" se a caixa já está com ela. */
	public static List<String> anotados(Player p) {
		return Anotados.de(p).lista().stream().map(a -> a.bilhete().coisa().id() + (a.levando() ? "!" : "")).toList();
	}

	/** Já fez este hoje? */
	public static boolean fez(ServerPlayer p, BlockPos praca, String qual) {
		return Anotados.de(p).fez(GlobalPos.of(p.level().dimension(), praca), Coisa.valueOf(qual.toUpperCase(java.util.Locale.ROOT)));
	}

	/** Como se nunca tivesse pegado nada. */
	public static void zerar(ServerPlayer p) {
		p.setAttached(Anotados.TIPO, Anotados.NADA);
	}

	/** Anota este pedido como se ela o tivesse pegado num dia que já passou. */
	public static void deOntem(ServerPlayer p, BlockPos praca, String qual) {
		final ServerLevel mundo = p.level();
		final LugarMemoria largo = largo(mundo, praca);
		final Bilhete b = memoria(mundo, praca).postos().stream().map(QuadroMemoria.Posto::bilhete).filter(x -> x.coisa().id().equals(qual)).findFirst().orElseThrow();
		p.setAttached(Anotados.TIPO, Anotados.de(p).com(new Anotado(GlobalPos.of(mundo.dimension(), praca), largo.vila().nome(), quadro(mundo, praca), b, -5, false)));
	}

	/** Um largo de vila de antes desta versão: sem quadro nenhum e sem lembrança de um. */
	public static void deAntes(ServerLevel mundo, BlockPos praca) {
		final LugarMemoria largo = largo(mundo, praca);
		final BlockPos q = largo.quadro();
		if (q != null)
			QuadroBlock.seis(q, mundo.getBlockState(q).getValue(QuadroBlock.FACING)).forEach(b -> mundo.removeBlock(b, false));
		final CompoundTag t = largo.saveWithoutMetadata(mundo.registryAccess());
		t.remove("quadro");
		largo.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), t));
	}

	/** Guarda e lê de novo o quadro: ele se lembra de tudo? */
	public static boolean lembra(ServerLevel mundo, BlockPos praca) {
		final QuadroMemoria q = memoria(mundo, praca);
		final List<QuadroMemoria.Posto> antes = q.postos();
		final long dia = q.dia();
		q.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, mundo.registryAccess(), q.saveWithoutMetadata(mundo.registryAccess())));
		return dia == q.dia() && antes.equals(q.postos());
	}
}
