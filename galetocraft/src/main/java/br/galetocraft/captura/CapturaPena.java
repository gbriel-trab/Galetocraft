package br.galetocraft.captura;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.evento.Revoada;
import br.galetocraft.galo.Individuo;
import br.galetocraft.jogador.PenaDoJogador;
import br.galetocraft.jogador.Recados;
import br.galetocraft.registro.ModItens;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.rival.Rivais;
import br.galetocraft.terra.Terras;
import br.galetocraft.texto.Textos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Capturar com a Pena, no mato e na Rinha. A Pena de Captura e as especiais ({@link PenaEspecial}) miram e clicam igual, sem
 * arremesso, até 12 blocos e com a visão livre. Aqui se decide se dá para tentar e com que chance ({@link ContaDaPena}); a
 * espera do resultado, com o galeto preso no feixe, é de {@link Tentativas}, e a memória dos erros mora nele ({@link Cisma}).
 * <ul>
 * <li>No mato são 3 tentativas por galeto e por dia. Errou, ele corre; na terceira, cisma e não aceita mais Pena deste
 * jogador até o outro dia ou até comer Quirera.</li>
 * <li>Na Rinha são outras 3, cada uma no lugar da vez, e o cansaço dele ajuda ({@link Luta}).</li>
 * <li>Quem perde a Rinha fica tonto por uns segundos ({@link Papel#TONTO}): é a última Pena, só de quem venceu.</li>
 * <li>Certeza: o rival que perdeu a revanche ({@link Rivais#entregue}), o da estreia, a Lenda vencida e a Pena Mestra.</li>
 * </ul>
 */
public final class CapturaPena {
	/** Só nos testes: decide no lugar da sorte, sabendo a chance (null = a sorte mesmo). O que é certo continua certo. */
	public static @Nullable IntPredicate sorteDoTeste;

	private CapturaPena() {}

	static void registrar() {
		Cisma.registrar();
		Tentativas.registrar();
	}

	// ------------------------------------------------------------------ a mira

	/** O galeto na mira do jogador até o alcance da Pena, se não houver bloco sólido no caminho. */
	public static GaloEntity alvoNaMira(Player jogador) {
		return alvoNaMira(jogador, DadosGaletocraft.get().alcanceCaptura());
	}

	/** O galeto que a Pena pode tentar na mira até o alcance dado, com linha de visão livre. */
	public static GaloEntity alvoNaMira(Player jogador, double alcance) {
		return alvoNaMira(jogador, alcance, GaloEntity::capturavel);
	}

	/** O galeto que serve ({@code GaloEntity::capturavel}, {@code GaloEntity::desafiavel}...) na mira até o alcance dado. */
	public static GaloEntity alvoNaMira(Player jogador, double alcance, Predicate<GaloEntity> serve) {
		final Vec3 olho = jogador.getEyePosition();
		final Vec3 fim = olho.add(jogador.getViewVector(1f).scale(alcance));
		final AABB caixa = jogador.getBoundingBox().expandTowards(fim.subtract(olho)).inflate(1.0);
		final EntityHitResult acerto = ProjectileUtil.getEntityHitResult(jogador, olho, fim, caixa,
				e -> e instanceof GaloEntity g && serve.test(g), alcance * alcance);
		if (acerto == null || !(acerto.getEntity() instanceof GaloEntity galo))
			return null;
		return visivel(jogador, acerto.getLocation()) ? galo : null;
	}

	/** A folga da mira de quem lança, em graus: não precisa acertar em cheio, basta olhar para ele. */
	private static final double FOLGA = Math.cos(Math.toRadians(14));

	/** Como {@link #alvoNaMira(Player, double, Predicate)}, mas quem passa perto do meio da tela também serve: o mais perto dele. */
	public static GaloEntity alvoQuaseNaMira(Player jogador, double alcance, Predicate<GaloEntity> serve) {
		final GaloEntity certo = alvoNaMira(jogador, alcance, serve);
		if (certo != null)
			return certo;
		final Vec3 olho = jogador.getEyePosition(), olhar = jogador.getViewVector(1f);
		GaloEntity melhor = null;
		double quanto = FOLGA;
		for (GaloEntity g : jogador.level().getEntitiesOfClass(GaloEntity.class, jogador.getBoundingBox().expandTowards(olhar.scale(alcance)).inflate(3), serve)) {
			final Vec3 meio = g.getBoundingBox().getCenter(), ate = meio.subtract(olho);
			final double c = ate.normalize().dot(olhar);
			if (c > quanto && ate.lengthSqr() < alcance * alcance && visivel(jogador, meio)) {
				quanto = c;
				melhor = g;
			}
		}
		return melhor;
	}

	private static boolean visivel(Player jogador, Vec3 ponto) {
		final Vec3 olho = jogador.getEyePosition();
		return jogador.level().clip(new ClipContext(olho, ponto, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
				jogador)).getType() == HitResult.Type.MISS;
	}

	/** O botão direito com qualquer Pena na mão, mirando de longe. */
	static InteractionResult usar(Level mundo, Player jogador, InteractionHand mao) {
		final GaloEntity alvo = alvoNaMira(jogador);
		if (alvo == null)
			return InteractionResult.PASS;
		if (jogador instanceof ServerPlayer sp)
			tentar(sp, jogador.getItemInHand(mao), alvo);
		return InteractionResult.SUCCESS;
	}

	/** O botão direito com qualquer Pena na mão, de perto, direto no galeto. */
	static InteractionResult usarEm(ItemStack pena, Player jogador, LivingEntity alvo) {
		if (!(alvo instanceof GaloEntity galo))
			return InteractionResult.PASS;
		if (jogador instanceof ServerPlayer sp)
			tentar(sp, pena, galo);
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------ dá para tentar?

	/**
	 * Como vai a Rinha, para a conta da Pena no meio dela.
	 *
	 * @param cansaco    o que o Vigor e o estado dele somam ({@link ContaDaPena#naRinha})
	 * @param tentativas quantas esta Rinha já gastou
	 * @param certa      ele já se entregou (a estreia)
	 */
	public record Luta(int cansaco, int tentativas, boolean certa) {}

	/**
	 * O que acontece se esta Pena for usada nele agora.
	 *
	 * @param chance de 0 a 100 ({@link ContaDaPena#CERTA})
	 * @param porque por que ela nem tenta (chave do texto), ou null se tenta
	 * @param gasta  sai do inventário se capturar: a Pena de Captura nunca, a especial só se fez diferença
	 */
	record Previsao(int chance, @Nullable String porque, boolean gasta) {
		static Previsao nao(String porque) {
			return new Previsao(0, porque, false);
		}
	}

	/** @param luta null no mato */
	static Previsao prever(ServerPlayer jogador, GaloEntity alvo, @Nullable PenaEspecial pena, @Nullable Luta luta) {
		final Especie esp = alvo.dadosEspecie();
		final boolean lenda = Regras.lendario(esp.raridade()), tonto = luta == null && alvo.papel() == Papel.TONTO;
		if (Revoada.jaTemOsDela(jogador, alvo))
			return Previsao.nao("captura.revoada");
		if (luta != null && luta.tentativas() >= ContaDaPena.TENTATIVAS)
			return Previsao.nao("rinha.captura.acabaram");
		if (luta != null ? luta.certa() : tonto ? GerenciadorRinhas.ultimaPenaCerta(alvo) : Rivais.entregue(alvo, jogador))
			return new Previsao(ContaDaPena.CERTA, null, pena == PenaEspecial.CAFUNE);
		if (luta != null && lenda)
			return Previsao.nao("rinha.captura.lenda");
		if (luta == null && !tonto) {
			if (lenda)
				return Previsao.nao("captura.lenda");
			if (Cisma.cismado(alvo, jogador))
				return Previsao.nao("captura.cismado");
		}
		if (pena != null) {
			final String porque = pena.naoServe(jogador, alvo);
			if (porque != null)
				return Previsao.nao(porque);
			if (pena == PenaEspecial.MESTRA)
				return new Previsao(ContaDaPena.CERTA, null, true);
		}
		final int chance = ContaDaPena.chance(esp.raridade(), alvo.individuo().nivel(), EquipeTreinador.de(jogador).maiorNivel(), PenaDoJogador.nivel(jogador),
				Cisma.erros(alvo, jogador), (luta != null ? luta.cansaco() : tonto ? ContaDaPena.ULTIMA_PENA : 0) + (pena == null ? 0 : pena.soma()));
		if (chance >= ContaDaPena.MINIMO)
			return new Previsao(chance, null, pena != null);
		// a quem já o cansou o quanto dava, não adianta mandar cansar mais
		final boolean cansado = tonto || luta != null && luta.cansaco() >= ContaDaPena.ULTIMA_PENA;
		return Previsao.nao(cansado ? "captura.forte.cansado" : luta == null ? "captura.forte" : "rinha.captura.forte");
	}

	/** A sorte, com esta chance. */
	static boolean pegou(ServerPlayer jogador, int chance) {
		return chance >= ContaDaPena.CERTA || (sorteDoTeste != null ? sorteDoTeste.test(chance) : jogador.getRandom().nextInt(100) < chance);
	}

	// ------------------------------------------------------------------ no mato

	/** Usou uma Pena neste galeto: se dá para tentar, o feixe o prende e o resultado sai logo depois. Devolve se começou. */
	public static boolean tentar(ServerPlayer jogador, ItemStack pilha, GaloEntity alvo) {
		if (alvo.papel() == Papel.CHEFE && !alvo.emRinha())
			return nao(jogador, "captura.chefe");
		if (alvo.dadosEspecie() == null || !alvo.capturavel() || GerenciadorRinhas.emRinha(jogador) || Tentativas.ocupado(jogador, pilha))
			return false;
		if (jogador.distanceTo(alvo) > DadosGaletocraft.get().alcanceCaptura() + alvo.getBbWidth() / 2
				|| !visivel(jogador, alvo.getBoundingBox().getCenter()) && !visivel(jogador, alvo.getEyePosition())) // só a cabeça de fora também vale
			return nao(jogador, "captura.fora_de_alcance");
		if (Rivais.barrarPena(jogador, alvo))
			return false;
		if (alvo.papel() == Papel.TONTO && !GerenciadorRinhas.ultimaPenaDe(alvo, jogador))
			return nao(jogador, "captura.nao_venceu");
		if (alvo.preso())
			return nao(jogador, "captura.outra_pena");
		PenaDoJogador.recolher(jogador, pilha);
		Cisma.arejar(alvo);
		final PenaEspecial pena = PenaEspecial.de(pilha);
		final Previsao p = prever(jogador, alvo, pena, null);
		if (p.porque() != null)
			return nao(jogador, p.porque());
		Tentativas.comecar(jogador, alvo, pilha, pena, p);
		return true;
	}

	/** Tem com ele alguma Pena, de Captura ou especial? */
	public static boolean temPena(net.minecraft.world.entity.player.Player jogador) {
		return jogador.getInventory().contains(p -> p.is(ModItens.PENA_CAPTURA) || PenaEspecial.de(p) != null);
	}

	private static boolean nao(ServerPlayer jogador, String porque) {
		jogador.displayClientMessage(Textos.t(porque).withStyle(ChatFormatting.GRAY), true);
		return false;
	}

	/** O rubi parou de pulsar e ele veio: vai para o Bando ou para o Plantel. */
	static void pegar(ServerPlayer jogador, GaloEntity alvo, @Nullable PenaEspecial pena, boolean naRinha) {
		final EquipeTreinador.Guardado novo = guardar(jogador, alvo.dadosEspecie(), alvo.individuo(), pena, naRinha);
		Revoada.capturou(jogador, alvo);
		if (!naRinha)
			Terras.capturou(jogador, alvo);
		alvo.discard();
		jogador.displayClientMessage(chegou(jogador, novo).withStyle(ChatFormatting.GOLD), true);
	}

	/** Ele quis vir (a casa que anda, vencida): vai para o Bando ou para o Plantel, e nenhuma Pena se gasta. O corpo fica com quem chamou. */
	public static void quisVir(ServerPlayer jogador, GaloEntity quem) {
		jogador.displayClientMessage(chegou(jogador, guardar(jogador, quem.dadosEspecie(), quem.individuo(), false)).withStyle(ChatFormatting.GOLD), true);
	}

	/** A última Pena que era certa, na hora em que o jogador sai do mundo: ele vem sem festa, e um recado conta na volta. */
	public static void pegarAoSair(ServerPlayer jogador, GaloEntity alvo) {
		final EquipeTreinador.Guardado novo = guardar(jogador, alvo.dadosEspecie(), alvo.individuo(), true);
		Revoada.capturou(jogador, alvo);
		alvo.discard();
		Recados.guardar(jogador, Recados.Assunto.PENA, Textos.t(EquipeTreinador.de(jogador).foiParaEquipe(novo) ? "captura.ao_sair.bando" : "captura.ao_sair.plantel",
				alvo.dadosEspecie().nome()), null);
	}

	private static MutableComponent chegou(ServerPlayer jogador, EquipeTreinador.Guardado novo) {
		final EquipeTreinador eq = EquipeTreinador.de(jogador);
		final Individuo ind = novo.individuo();
		if (!novo.memoria().apelido().isEmpty()) // era o rival: chega chamado pelo nome inteiro
			return eq.foiParaEquipe(novo)
					? Textos.t("rival.capturado.bando." + Apelidos.sexo(ind), Apelidos.nome(novo), eq.equipe().size(), EquipeTreinador.VAGAS_EQUIPE)
					: Textos.t("rival.capturado.plantel." + Apelidos.sexo(ind), Apelidos.nome(novo));
		final String nome = DadosGaletocraft.get().especie(novo.especie()).nome();
		return eq.foiParaEquipe(novo) ? Textos.t("captura.bando", nome, ind.sexo().simbolo, ind.nivel(), eq.equipe().size(), EquipeTreinador.VAGAS_EQUIPE)
				: Textos.t("captura.plantel", nome, ind.sexo().simbolo, ind.nivel());
	}

	/** Ele escapou no mato: conta mais um erro e diz quantas tentativas restam, ou que ele cismou. Da última Pena, ele vai embora. */
	static void errar(ServerPlayer jogador, GaloEntity alvo, @Nullable PenaEspecial pena) {
		if (alvo.papel() == Papel.TONTO) {
			jogador.displayClientMessage(Textos.t("captura.escapou.tonto").withStyle(ChatFormatting.YELLOW), true);
			return;
		}
		Cisma.escapar(alvo, jogador, pena == PenaEspecial.PRIMEIRA ? ContaDaPena.TENTATIVAS : 1);
		final int restam = ContaDaPena.TENTATIVAS - Cisma.gastas(alvo, jogador);
		jogador.displayClientMessage((restam == 0 ? Textos.t("captura.cismou") : restam == 1 ? Textos.t("captura.escapou.uma") : Textos.t("captura.escapou", restam))
				.withStyle(restam == 0 ? ChatFormatting.RED : ChatFormatting.YELLOW), true);
	}

	// ------------------------------------------------------------------ na Rinha

	/**
	 * Uma pena que o jogador tem, para o menu ITENS da Rinha. A ação da tela é {@code captura} com este índice.
	 *
	 * @param indice 0 = a Pena de Captura; 1 + a ordem em {@link PenaEspecial} = a especial
	 * @param pode   dá para usar agora, no lugar da vez
	 * @param porque se não dá, a chave do texto que diz o motivo; se dá, ""
	 */
	public record Opcao(int indice, Item item, int quantos, boolean pode, String porque) {}

	/** Cada pena que o jogador tem com ele, na ordem do índice, e se ela serve agora neste galeto do mato. */
	public static List<Opcao> opcoesNaRinha(ServerPlayer jogador, GaloEntity dele, Luta luta) {
		final List<Opcao> l = new ArrayList<>();
		for (int i = 0; i <= PenaEspecial.values().length; i++) {
			final Item item = item(i);
			final int quantos = jogador.getInventory().countItem(item);
			if (quantos == 0)
				continue;
			final String porque = prever(jogador, dele, especial(i), luta).porque();
			l.add(new Opcao(i, item, quantos, porque == null, porque == null ? "" : porque));
		}
		return l;
	}

	private static Item item(int indice) {
		return indice == 0 ? ModItens.PENA_CAPTURA : especial(indice).item();
	}

	/** O nome da pena deste índice na língua da Rinha ("Pena do Sereno"). */
	public static String nome(Textos.Lingua lingua, int indice) {
		return lingua.textos().getOrDefault(item(indice).getDescriptionId(), "");
	}

	/** A pena especial deste índice, ou null se ele é o da Pena de Captura. */
	private static @Nullable PenaEspecial especial(int indice) {
		return indice == 0 ? null : PenaEspecial.values()[indice - 1];
	}

	/**
	 * O que deu uma tentativa no meio da Rinha.
	 *
	 * @param indice o da pena usada
	 * @param gasta  pegou, e a pena especial sai do inventário
	 * @param cismou escapou da Pena de Primeira: não há mais tentativas nesta Rinha
	 */
	public record Lance(int indice, boolean pegou, boolean gasta, boolean cismou) {}

	/** Por que a pena deste índice não pode ser usada agora na Rinha (chave do texto), ou null se pode. */
	public static @Nullable String naoPodeNaRinha(ServerPlayer jogador, GaloEntity dele, Luta luta, int indice) {
		if (indice < 0 || indice > PenaEspecial.values().length || jogador.getInventory().countItem(item(indice)) == 0)
			return indice == 0 ? "rinha.captura.sem_pena" : "rinha.captura.sem_essa";
		return prever(jogador, dele, especial(indice), luta).porque();
	}

	/**
	 * Uma tentativa no lugar da vez, já conferida por {@link #naoPodeNaRinha}. Quem mostra o suspense e tira o galeto do mundo é a
	 * Rinha; se pegou, ela chama {@link #guardarDaRinha} na hora em que ele some.
	 */
	public static Lance tentarNaRinha(ServerPlayer jogador, GaloEntity dele, Luta luta, int indice) {
		final PenaEspecial pena = especial(indice);
		final Previsao p = prever(jogador, dele, pena, luta);
		if (pegou(jogador, p.chance()))
			return new Lance(indice, true, p.gasta(), false);
		final boolean cismou = pena == PenaEspecial.PRIMEIRA;
		Cisma.escapar(dele, jogador, cismou ? ContaDaPena.TENTATIVAS : 0);
		return new Lance(indice, false, false, cismou);
	}

	/** Capturado no meio da Rinha: a pena especial se gasta, se fez diferença, e ele entra no Bando. Null se ela já não está com o jogador. */
	public static EquipeTreinador.@Nullable Guardado guardarDaRinha(ServerPlayer jogador, GaloEntity dele, Lance lance) {
		final PenaEspecial pena = especial(lance.indice());
		if (lance.gasta() && !gastar(jogador, pena, ItemStack.EMPTY))
			return null;
		Revoada.capturou(jogador, dele);
		return guardar(jogador, dele.dadosEspecie(), dele.individuo(), pena, true);
	}

	// ------------------------------------------------------------------ guardar

	/** Tira uma pena especial do jogador: a da mão que a usou, se ainda está lá. Devolve false se ele não tem mais nenhuma. */
	static boolean gastar(ServerPlayer jogador, PenaEspecial pena, ItemStack daMao) {
		if (jogador.hasInfiniteMaterials())
			return true;
		if (PenaEspecial.de(daMao) == pena && !daMao.isEmpty()) {
			daMao.shrink(1);
			return true;
		}
		return jogador.getInventory().clearOrCountMatchingItems(p -> PenaEspecial.de(p) == pena, 1, jogador.inventoryMenu.getCraftSlots()) > 0;
	}

	/** Como a Pena de Captura, sem nada de especial. */
	public static EquipeTreinador.Guardado guardar(ServerPlayer jogador, Especie esp, Individuo ind, boolean naRinha) {
		return guardar(jogador, esp, ind, null, naRinha);
	}

	/**
	 * Põe na equipe um galeto que a Pena acabou de pegar (no mundo ou no meio de uma Rinha): anota lugar e dia, revela a
	 * espécie no Galetário (é o que faz a Pena subir de nível), deixa o rival com o apelido que ele já tinha e avisa o resto do
	 * jogo ({@link EventosRinha#CAPTUROU}). Devolve como ficou.
	 */
	static EquipeTreinador.Guardado guardar(ServerPlayer jogador, Especie esp, Individuo ind, @Nullable PenaEspecial pena, boolean naRinha) {
		final boolean especieNova = Descobertas.de(jogador).conhecimento(esp.id()) != Descobertas.Conhecimento.CAPTURADA;
		if (pena == PenaEspecial.CAFUNE)
			ind.ganharTempera(esp.maiorAtributo(), ContaDaPena.CAFUNE);
		final String apelido = Rivais.levarApelido(jogador, ind, naRinha);
		final Memoria memoria = Memoria.deHoje(jogador);
		final EquipeTreinador.Guardado novo = new EquipeTreinador.Guardado(UUID.randomUUID(), esp.id(), ind,
				apelido.isEmpty() ? memoria : memoria.comApelido(apelido));
		EquipeTreinador.gravar(jogador, EquipeTreinador.de(jogador).comCapturado(novo));
		Descobertas.capturar(jogador, esp, ind);
		EventosRinha.CAPTUROU.invoker().capturou(jogador, novo, especieNova, naRinha);
		return novo;
	}
}
