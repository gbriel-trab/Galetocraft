package br.galetocraft.lacos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.Apelidos;
import br.galetocraft.captura.EquiparGolpes;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Compadres de espiga (ideia 12): dois galetos do Bando dividem uma espiga de milho e cada um aprende um golpe do outro,
 * que o jogador escolhe. Cada galeto guarda só um golpe assim ({@link Individuo#golpeDeCompadre}); dividir de novo troca o
 * antigo. O servidor confere tudo com as mesmas contas que a tela mostra.
 */
public final class Compadres {
	private Compadres() {}

	/** Cliente → servidor: os dois galetos e o golpe que cada um ensina ao outro. */
	public record Dividir(UUID um, UUID outro, String ensinaUm, String ensinaOutro) implements CustomPacketPayload {
		public static final Type<Dividir> TIPO = new Type<>(GaletocraftMod.id("dividir_espiga"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Dividir> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Dividir::um,
				UUIDUtil.STREAM_CODEC, Dividir::outro, ByteBufCodecs.STRING_UTF8, Dividir::ensinaUm, ByteBufCodecs.STRING_UTF8, Dividir::ensinaOutro,
				Dividir::new);

		@Override
		public Type<Dividir> type() {
			return TIPO;
		}
	}

	public static void registrar() {
		PayloadTypeRegistry.playC2S().register(Dividir.TIPO, Dividir.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Dividir.TIPO, (p, ctx) -> dividir(ctx.player(), p));
	}

	// ---------------------------------------------------------------- quem ensina o quê

	/**
	 * Golpe que pode passar de um galeto a outro: nem a Concentração (todos têm), nem a assinatura de uma espécie, nem os
	 * fortes, que cobririam a fraqueza de quem já ganha demais (a conta está em BALANCEAMENTO.md).
	 */
	public static boolean passaAdiante(Aprendizado.Item golpe) {
		return golpe != null && !golpe.exclusivo() && !"concentracao".equals(golpe.id()) && simples(golpe);
	}

	private static boolean simples(Aprendizado.Item golpe) {
		return golpe.poder() != null && golpe.poder() > 0 ? golpe.poder() <= Numeros.COMPADRE_PODER
				: golpe.energia() == null || golpe.energia() <= Numeros.COMPADRE_FOLEGO;
	}

	/**
	 * O que {@code professor} pode ensinar a {@code aluno}: o que ele aprendeu sozinho ou com um Mestre (o que veio de outro
	 * compadre não se passa adiante) e que o aluno ainda não sabe.
	 */
	public static List<Aprendizado.Item> ensina(Guardado professor, Guardado aluno) {
		final Especie dele = DadosGaletocraft.get().especie(professor.especie()), minha = DadosGaletocraft.get().especie(aluno.especie());
		if (dele == null || minha == null || professor.id().equals(aluno.id()))
			return List.of();
		final Aprendizado ap = Aprendizado.get();
		final List<String> sabe = ap.sabe(minha.numero(), aluno.individuo()).stream().map(Aprendizado.Item::id).toList();
		return ap.sabe(dele.numero(), professor.individuo().nivel(), professor.individuo().golpesDeMestre()).stream()
				.map(i -> ap.item(i.id())).filter(i -> passaAdiante(i) && !sabe.contains(i.id())).toList();
	}

	/** A equipe depois de os dois dividirem a espiga. Null se o pedido não vale. */
	public static EquipeTreinador aplicar(EquipeTreinador eq, Dividir d) {
		final Guardado um = noBando(eq, d.um()), outro = noBando(eq, d.outro());
		if (um == null || outro == null || !pode(um, outro, d.ensinaUm()) || !pode(outro, um, d.ensinaOutro()))
			return null;
		return eq.mudar(um.id(), g -> aprendeu(um, outro, d.ensinaOutro())).mudar(outro.id(), g -> aprendeu(outro, um, d.ensinaUm()));
	}

	private static Guardado noBando(EquipeTreinador eq, UUID id) {
		return eq.equipe().stream().filter(g -> g.id().equals(id)).findFirst().orElse(null);
	}

	private static boolean pode(Guardado professor, Guardado aluno, String golpe) {
		return ensina(professor, aluno).stream().anyMatch(i -> i.id().equals(golpe));
	}

	/** O aluno com o golpe novo: na vaga do que ele esqueceu ou numa vaga livre da escolha dele. */
	private static Guardado aprendeu(Guardado aluno, Guardado professor, String golpe) {
		final Individuo ind = aluno.individuo().copia();
		final Especie esp = DadosGaletocraft.get().especie(aluno.especie());
		final List<String> leva = EquiparGolpes.escolhidos(esp, ind);
		final String antigo = ind.golpeDeCompadre();
		ind.aprenderComCompadre(golpe, assina(professor));
		final boolean esqueceu = !antigo.isEmpty() && Aprendizado.get().sabe(esp.numero(), ind).stream().noneMatch(i -> i.id().equals(antigo));
		if (esqueceu && leva.contains(antigo))
			leva.set(leva.indexOf(antigo), golpe);
		else if (!leva.isEmpty() && leva.size() < Individuo.VAGAS_GOLPES)
			leva.add(golpe);
		ind.escolherGolpes(leva);
		return aluno.comIndividuo(ind);
	}

	/** Como quem ensinou fica anotado em quem aprendeu. */
	private static String assina(Guardado professor) {
		return professor.especie() + "|" + Apelidos.sexo(professor.individuo()) + "|" + professor.memoria().apelido();
	}

	/** Um destes dois ensinou um golpe ao outro? */
	public static boolean saoCompadres(Guardado um, Guardado outro) {
		return assina(um).equals(outro.individuo().quemEnsinou()) || assina(outro).equals(um.individuo().quemEnsinou());
	}

	/** Quem ensinou o golpe de compadre, como se lê: "Taturico, o Teimoso". "" se ninguém ensinou. */
	public static String quemEnsinou(Lingua l, Individuo ind) {
		final String[] quem = ind.quemEnsinou().split("\\|", 3);
		if (quem.length < 3)
			return "";
		final Especie esp = DadosGaletocraft.get().especie(quem[0]);
		final String nome = esp == null ? quem[0] : esp.nome();
		return quem[2].isEmpty() ? nome : Textos.em(l, "apelido.completo." + quem[1], nome,
				quem[2].startsWith("#") ? Textos.em(l, "apelido." + quem[2].substring(1) + "." + quem[1]) : quem[2]);
	}

	// ---------------------------------------------------------------- servidor

	/** Divide a espiga entre os dois. Devolve false se o pedido não vale agora. */
	public static boolean dividir(ServerPlayer jogador, Dividir d) {
		if (GerenciadorRinhas.emRinha(jogador))
			return false;
		final EquipeTreinador depois = aplicar(EquipeTreinador.de(jogador), d);
		if (depois == null)
			return false;
		EquipeTreinador.gravar(jogador, depois);
		jogador.level().playSound(null, jogador.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.35f, 1.5f);
		Caderneta.marcar(jogador, Caderneta.Meta.COMPADRES);
		return true;
	}
}
