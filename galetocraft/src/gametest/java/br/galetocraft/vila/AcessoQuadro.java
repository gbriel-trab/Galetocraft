package br.galetocraft.vila;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.texto.Textos;
import br.galetocraft.trabalho.companheiro.Companheiro;
import br.galetocraft.vila.Anotados.Anotado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

	/** O filhote que esta vila pede (null = nenhum). */
	public static @Nullable PedeFilhote filhote(ServerLevel mundo, BlockPos praca) {
		final QuadroMemoria q = memoria(mundo, praca);
		return q == null ? null : q.filhote(mundo);
	}

	/** Os galetos que moram no poleiro que recebe o filhote. */
	public static List<br.galetocraft.captura.EquipeTreinador.Guardado> moram(ServerLevel mundo, BlockPos praca) {
		return PedeFilhote.poleiro(mundo, memoria(mundo, praca)).orElseThrow().retratos();
	}

	/** Os corpos deles que estão no mundo. */
	public static List<GaloEntity> corpos(ServerLevel mundo, BlockPos praca) {
		return PedeFilhote.poleiro(mundo, memoria(mundo, praca)).orElseThrow().corpos();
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

	/** Quem pediu isto, se está a até vinte blocos desta pessoa, agradeceu? (null = não está por perto) */
	public static @Nullable Boolean agradeceu(ServerPlayer p, BlockPos praca, String qual) {
		final Coisinha c = coisas(p.level(), praca).stream().filter(x -> x.id().equals(qual)).findFirst().orElseThrow();
		return c.pessoa() == null || !c.pessoa().closerThan(p, 20) ? null : c.pessoa().fala().equals(Coisa.valueOf(qual.toUpperCase(java.util.Locale.ROOT)).obrigado());
	}

	/** Em que pé está o serviço do galeto desta pessoa: "forno 2 de 5, a 1,2 blocos dele". */
	public static String andamento(ServerPlayer p) {
		final GaloEntity c = ColoEMontaria.corpo(p);
		final String onde = c == null ? "sem corpo" : c.especie() + " em " + c.position() + (c.getNavigation().isDone() ? ", parado" : ", andando");
		return Companheiro.fazendo(p) instanceof FazPedido f ? f.feitos() + " de " + f.total() + " em " + f.onde.toShortString() + "; " + onde + ", a " + (c == null ? "?" : c.position().distanceTo(f.foco())) : "à toa; " + onde;
	}

	/** Já fez este hoje? */
	public static boolean fez(ServerPlayer p, BlockPos praca, String qual) {
		return Anotados.de(p).fez(GlobalPos.of(p.level().dimension(), praca), Coisa.valueOf(qual.toUpperCase(java.util.Locale.ROOT)));
	}

	/** Um quadro inteiro para abrir numa tela, sem vila nenhuma: estes papéis (o primeiro já feito por ela), e dois de outra vila que ela guardou, um deles já com a caixa. */
	public static Quadro.Mostra deMentira(ServerPlayer p, BlockPos quadro, String... quais) {
		return deMentira(p, quadro, Textos.t("velho.cochicho.quadro"), quais);
	}

	/** @param aviso o papel preso embaixo do quadro */
	public static Quadro.Mostra deMentira(ServerPlayer p, BlockPos quadro, Component aviso, String... quais) {
		final GlobalPos aqui = GlobalPos.of(p.level().dimension(), quadro.offset(3, 0, 3)), la = GlobalPos.of(p.level().dimension(), quadro.offset(900, 0, -400));
		final List<Bilhete> hoje = Stream.of(quais).map(q -> papel(q, quadro)).toList();
		final Anotados tem = new Anotados(List.of(new Anotado(la, vila("estepe.vila.0", "estepe.17"), quadro, papel("parede", quadro), 6, false),
				new Anotado(la, vila("edo.cidade.2", "edo.17"), quadro, papel("encomenda", quadro), 6, true)), 7, 1, List.of(new Anotados.Feito(aqui, hoje.getFirst().coisa())));
		p.setAttached(Anotados.TIPO, tem);
		return new Quadro.Mostra(quadro, aqui, vila("amanha.cidade.0", "amanha.15"), 7, hoje, 2, aviso, java.util.Optional.of(new PedeFilhote("axococo", br.galetocraft.dados.Atributo.HP.ordinal(), hoje.getFirst().quem(), 2, false)));
	}

	/** Um nome de vila, dos mais compridos. */
	private static Component vila(String nome, String lugar) {
		return Textos.t("vila.nome." + nome, Textos.t("vila.lugar." + lugar));
	}

	private static Bilhete papel(String qual, BlockPos perto) {
		final Coisa coisa = Coisa.valueOf(qual.toUpperCase(java.util.Locale.ROOT));
		return new Bilhete(coisa, Pedido.de(coisa).tipo() == Pedido.Tipo.TRABALHO ? 2 : 1, new Pessoa(Oficio.MORADOR, 1, "estepe/estepe_3", Component.literal("Ariuntuya")), perto, 0,
				coisa == Coisa.ENCOMENDA ? Optional.of(new Bilhete.Destino(perto.offset(1200, 0, 800), vila("amanha.cidade.0", "amanha.13"))) : Optional.empty());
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
		if (q != null && mundo.getBlockState(q).getBlock() instanceof QuadroBlock) // pode já ter sido quebrado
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
