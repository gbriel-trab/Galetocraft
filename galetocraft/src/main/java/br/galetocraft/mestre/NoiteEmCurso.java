package br.galetocraft.mestre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.NomeDeGuerra;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.mundo.PenaDourada;
import br.galetocraft.registro.ModSons;
import br.galetocraft.rinha.Desafio;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;
import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Uma Noite dos sete acontecendo, do berrante ao adeus. Só existe na memória do servidor: se o jogador sai, morre ou vai
 * longe, {@link #desfazer} tira tudo do mundo e ninguém fica preso em nada.
 */
final class NoiteEmCurso {
	enum Fase {
		/** O berrante ao longe e os sete saindo do escuro com a cadeira nas costas. */
		CHEGANDO,
		/** Todos sentados: o fogo acende e o Mestre Terreiro fala. */
		RODA,
		/** Uma pena dourada pula de um para outro até parar em quem vai lutar. */
		SORTEIO,
		/** O sorteado se levanta, provoca e espera o jogador escolher o time. */
		ESPERA,
		LUTA,
		/** A cena do fim da Rinha ainda toca; depois todos voltam para a roda. */
		VOLTA,
		FESTA,
		/** Os três vencidos trazem um presente cada, e o jogador fica com um ({@link Presentes}). */
		PRESENTES,
		/** Na primeira vez, o fim da história que cada Mestre contou um pedaço ({@link Historia}), e a resposta do céu. */
		HISTORIA,
		ADEUS
	}

	private static final int TERREIRO = NoiteLugar.ORDEM.indexOf("terreiro");
	/** Quem não achou caminho até a cadeira aparece nela depois deste tanto. */
	private static final int CAMINHO_MAXIMO = 260;
	/** Até quando a festa espera o jogador responder ao nome de guerra. */
	private static final int ESPERA_O_NOME = 400;
	/** Na festa e no adeus: quando o cordel é entregue e quanto dura cada parte. */
	private static final int ENTREGA = 110, FESTA_ACABA = 300, ADEUS_ACABA = 200, FALA = 90;
	/**
	 * Nos presentes: até quando esperam a escolha, de quanto em quanto se repete o aviso e quanto tempo sem clicar separa um clique do
	 * outro (o botão segurado repete a cada 4 ticks e não pode levar um presente sem querer).
	 */
	private static final int ESPERA_A_ESCOLHA = 1800, REPETE_O_AVISO = 200, OUTRO_CLIQUE = 8;
	/** Até quando esperam a pessoa ouvir o fim da história. */
	private static final int ESPERA_QUEM_OUVE = 2400;
	/** Vermelho da crista, dourado do bico, verde e creme. */
	private static final int[] CORES = { 0xE0402A, 0xFFC23D, 0x3FA34A, 0xFFF0D8 };

	private final UUID dono;
	private final ServerPlayer jogador;
	private final ServerLevel mundo;
	private final NoiteLugar lugar;
	private final RandomSource rnd;
	private final List<MestreEntity> mestres = new ArrayList<>();
	private final List<String> sorteados;
	private final List<NoiteCordel.Luta> vencidas = new ArrayList<>();
	private final long dia;
	private NoiteRoda roda;

	private Fase fase = Fase.CHEGANDO;
	/** Ticks nesta fase. */
	private int t;
	private int luta;
	private List<EquipeTreinador.Guardado> trio = List.of();
	private EventosRinha.Resultado resultado;
	/** Quem está em campo na luta de agora, para os comentários e para o cordel saber quem fechou a conta. */
	private GerenciadorRinhas.EmCampo emCampo;
	private int ultimoComentario;
	private boolean caiuMeu, caiuDele;
	/** O cordel já foi entregue; e o presente, também. */
	private boolean premiado, presenteado;
	/** O que os três trazem, o que ele está olhando e quando foi o último clique. */
	private List<Presentes.Presente> presentes = List.of();
	private Presentes.@Nullable Presente olhado;
	private int ultimoClique;
	/** Ela ouviu a história até o fim: o céu está respondendo. */
	private @Nullable Resposta resposta;

	NoiteEmCurso(ServerPlayer jogador, NoiteLugar lugar) {
		this.dono = jogador.getUUID();
		this.jogador = jogador;
		this.mundo = jogador.level();
		this.lugar = lugar;
		this.rnd = jogador.getRandom();
		this.dia = Math.floorDiv(mundo.getDayTime(), 24000L) + 1;
		final List<String> todos = new ArrayList<>(NoiteLugar.ORDEM);
		for (int i = 0; i < NoiteRegras.get().lutas(); i++)
			Collections.swap(todos, i, i + rnd.nextInt(todos.size() - i));
		this.sorteados = List.copyOf(todos.subList(0, NoiteRegras.get().lutas()));
		final Vec3 longe = lugar.chegada(3, 36);
		mundo.playSound(null, longe.x, longe.y + 2, longe.z, ModSons.BERRANTE, SoundSource.NEUTRAL, 5f, 0.9f);
		jogador.displayClientMessage(Textos.t("noite.berrante").withStyle(ChatFormatting.GOLD), true);
		GaletocraftMod.LOGGER.info("Noite dos sete de {}: {}", jogador.getName().getString(), sorteados);
	}

	Fase fase() {
		return fase;
	}

	List<String> sorteados() {
		return sorteados;
	}

	boolean perto(ServerLevel onde, Vec3 p, double distancia) {
		return onde == mundo && lugar.meio().distanceToSqr(p) < distancia * distancia;
	}

	private void ir(Fase nova) {
		fase = nova;
		t = 0;
	}

	private MestreEntity mestre(String slug) {
		return mestres.get(NoiteLugar.ORDEM.indexOf(slug));
	}

	/** Quem luta agora. */
	private MestreEntity sorteado() {
		return mestre(sorteados.get(luta));
	}

	/** Um tick. Devolve false quando a noite acabou. */
	boolean tick() {
		final boolean aqui = jogador.isAlive() && !jogador.isRemoved() && jogador.level() == mundo
				&& perto(mundo, jogador.position(), NoiteRegras.get().longe());
		if (fase != Fase.ADEUS && (!aqui || sumiuAlguem())) {
			if (!jogador.hasDisconnected() && !(premiado && !presenteado)) // com o presente por entregar, quem avisa é ele
				jogador.displayClientMessage(venceuAsTres() && !premiado ? Textos.t("noite.cordel").withStyle(ChatFormatting.GOLD)
						: Textos.t("noite.desfeita").withStyle(ChatFormatting.GRAY), false);
			return false;
		}
		// no meio da roda ele pode aceitar outra Rinha (um indomado que passou): os sete esperam por ela e pela última Pena
		if (fase != Fase.LUTA && fase != Fase.VOLTA && fase != Fase.ADEUS && (GerenciadorRinhas.emRinha(jogador) || GerenciadorRinhas.emCena(jogador)))
			return true;
		t++;
		return switch (fase) {
			case CHEGANDO -> chegar();
			case RODA -> abrir();
			case SORTEIO -> sortear();
			case ESPERA -> esperar();
			case LUTA -> assistir();
			case VOLTA -> voltar();
			case FESTA -> festejar();
			case PRESENTES -> presentear();
			case HISTORIA -> contar();
			case ADEUS -> partir();
		};
	}

	private boolean sumiuAlguem() {
		return roda != null && roda.isRemoved() || mestres.stream().anyMatch(MestreEntity::isRemoved);
	}

	private void falar(MestreEntity quem, int ticks, String chave, Object... args) {
		roda.falar(quem, Textos.t(chave, args), ticks);
	}

	private void som(net.minecraft.sounds.SoundEvent som, Vec3 p, float volume, float tom) {
		mundo.playSound(null, p.x, p.y, p.z, som, SoundSource.NEUTRAL, volume, tom);
	}

	// ---------------------------------------------------------------- a chegada

	private boolean chegar() {
		if (t == 50)
			sairDoEscuro();
		if (t <= 50)
			return true;
		int sentados = 0;
		for (int i = 0; i < mestres.size(); i++) {
			final MestreEntity m = mestres.get(i);
			if (roda.cadeira(i)) {
				sentados++;
				continue;
			}
			final Vec3 c = lugar.cadeira(i);
			if (m.position().multiply(1, 0, 1).distanceToSqr(c.multiply(1, 0, 1)) < 1.1 || t > CAMINHO_MAXIMO)
				sentarNaRoda(i);
			else if (m.getNavigation().isDone())
				m.getNavigation().moveTo(c.x, c.y, c.z, 0.85);
		}
		if (sentados == mestres.size())
			ir(Fase.RODA);
		return true;
	}

	/** Os sete lado a lado, cada um com a sua cadeira nas costas e um lampião na mão. */
	private void sairDoEscuro() {
		roda = NoiteRoda.montar(mundo, lugar);
		// quem estava numa cadeira aqui perto já se despediu e vem agora com os outros
		for (MestreEntity m : mundo.getEntitiesOfClass(MestreEntity.class, new net.minecraft.world.phys.AABB(lugar.centro()).inflate(Cadeiras.VAI_PARA_A_RODA * 1.5),
				m -> m.cadeira() != null && m.indoEmbora())) {
			mundo.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
			m.discard();
		}
		for (int i = 0; i < NoiteLugar.ORDEM.size(); i++) {
			Vec3 de = null;
			for (double longe = 15; longe >= 7 && de == null; longe -= 2) {
				final Vec3 p = lugar.chegada(i, longe);
				final int y = NoiteLugar.chao(mundo, p.x, p.z);
				if (Math.abs(y - lugar.centro().getY()) <= 3 && mundo.getFluidState(net.minecraft.core.BlockPos.containing(p.x, y - 1, p.z)).isEmpty())
					de = new Vec3(p.x, y, p.z);
			}
			final MestreEntity m = Mestres.convidar(mundo, NoiteLugar.ORDEM.get(i), de == null ? lugar.cadeira(i) : de, lugar.giro() + 180);
			carregar(m, true);
			m.aoClicar(p -> clicar(m, p));
			mundo.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, m.getX(), m.getY() + 1, m.getZ(), 6, 0.4, 0.6, 0.4, 0.005);
			mestres.add(m);
		}
	}

	/** Na estrada, a cadeira vai nas costas e o lampião na mão. */
	private static void carregar(MestreEntity m, boolean sim) {
		m.setItemSlot(EquipmentSlot.CHEST, sim ? new ItemStack(CadeiraBlock.cadeiras().get(m.slug())) : ItemStack.EMPTY);
		m.setItemSlot(EquipmentSlot.MAINHAND, sim ? new ItemStack(Items.LANTERN) : ItemStack.EMPTY);
		m.setDropChance(EquipmentSlot.CHEST, 0);
		m.setDropChance(EquipmentSlot.MAINHAND, 0);
	}

	private void sentarNaRoda(int i) {
		final MestreEntity m = mestres.get(i);
		carregar(m, false);
		roda.cadeira(i, true);
		sentar(m, lugar.cadeira(i), lugar.olhaDaCadeira(i), false);
		som(SoundEvents.CHAIN_PLACE, m.position(), 0.8f, 0.8f + i * 0.06f);
	}

	private static void sentar(MestreEntity m, Vec3 onde, float giro, boolean noAlto) {
		m.getNavigation().stop();
		m.setNoGravity(noAlto);
		m.setDeltaMovement(Vec3.ZERO);
		m.snapTo(onde.x, onde.y, onde.z, giro, 0);
		m.yHeadRot = m.yBodyRot = giro;
		m.sentar(true);
	}

	// ---------------------------------------------------------------- a roda

	private boolean abrir() {
		final MestreEntity chefe = mestres.get(TERREIRO);
		switch (t) {
			case 15 -> acender(true);
			case 40 -> chefe.chegar(null);
			case 41 -> som(ModSons.BERRANTE, chefe.position(), Mestres.VOLUME_BERRANTE, 0.92f);
			case 75 -> {
				for (MestreEntity m : mestres)
					if (m != chefe)
						m.chegar(null);
				// os outros seis respondem, cada um no seu tom
				som(ModSons.BERRANTE, mestres.get(0).position(), 4, 1.0f);
				som(ModSons.BERRANTE, mestres.get(6).position(), 4, 1.12f);
			}
			case 175 -> falar(chefe, FALA, "noite.abre", jogador.getName());
			case 175 + FALA -> falar(chefe, FALA, "noite.regra", NoiteRegras.get().lutas(), NoiteRegras.get().nivel());
			case 175 + 2 * FALA -> ir(Fase.SORTEIO);
			default -> {
			}
		}
		return true;
	}

	private void acender(boolean sim) {
		final Vec3 f = lugar.meio();
		roda.acender(sim);
		if (sim) {
			som(SoundEvents.FIRECHARGE_USE, f, 1.2f, 0.8f);
			mundo.sendParticles(ParticleTypes.FLAME, f.x, f.y + 0.5, f.z, 60, 0.35, 0.5, 0.35, 0.05);
			mundo.sendParticles(ParticleTypes.LAVA, f.x, f.y + 0.5, f.z, 14, 0.2, 0.2, 0.2, 0);
		} else {
			som(SoundEvents.FIRE_EXTINGUISH, f, 0.7f, 1.0f);
			mundo.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, f.x, f.y + 0.6, f.z, 14, 0.3, 0.4, 0.3, 0.01);
		}
	}

	/** Os pulos da pena no sorteio: cada vez mais devagar, até parar no sorteado. */
	private static final int[] PULOS = { 5, 9, 13, 17, 21, 26, 31, 37, 44, 52, 62, 74 };

	private boolean sortear() {
		final int pulo = Arrays.binarySearch(PULOS, t), fica = NoiteLugar.ORDEM.indexOf(sorteados.get(luta));
		if (pulo >= 0) {
			final int falta = PULOS.length - 1 - pulo;
			final MestreEntity m = mestres.get(Math.floorMod(fica - falta, mestres.size()));
			PenaDourada.soltar(mundo, m.position().add(0, 2.4, 0), falta == 0 ? 8 : 2);
			som(SoundEvents.NOTE_BLOCK_HAT.value(), m.position(), 1.2f, 0.9f + pulo * 0.05f);
			if (falta == 0) {
				som(SoundEvents.NOTE_BLOCK_BELL.value(), m.position(), 1.5f, 1.2f);
				levantar(m, fica);
			}
		}
		if (t == PULOS[PULOS.length - 1] + 30)
			falar(sorteado(), FALA, "noite." + sorteados.get(luta) + ".desafio");
		if (t == PULOS[PULOS.length - 1] + 30 + FALA) {
			trio = NoiteRegras.get().trio(sorteados.get(luta), rnd);
			ir(Fase.ESPERA);
			mostrarTrio();
		}
		return true;
	}

	private void levantar(MestreEntity m, int i) {
		levantar(m, lugar.diante(i));
	}

	private static void levantar(MestreEntity m, Vec3 d) {
		m.sentar(false);
		m.getNavigation().moveTo(d.x, d.y, d.z, 0.7);
	}

	private void mostrarTrio() {
		ServerPlayNetworking.send(jogador, new NoiteDosSete.Escolher(sorteado().getId(), luta, trio.stream().map(EquipeTreinador.Guardado::especie).toList()));
	}

	private boolean esperar() {
		if (t == 20)
			jogador.displayClientMessage(Textos.t("noite.clique", NoiteDosSete.nome(sorteados.get(luta))).withStyle(ChatFormatting.GOLD), true);
		if (t % 30 == 0)
			sorteado().getLookControl().setLookAt(jogador);
		if (t < NoiteRegras.get().paciencia())
			return true;
		falar(mestres.get(TERREIRO), FALA, "noite.tarde");
		ir(Fase.ADEUS);
		return true;
	}

	/** Clicar em alguém da roda: o sorteado mostra o trio de novo; os outros só proseiam. */
	private void clicar(MestreEntity m, ServerPlayer quem) {
		if (quem.getUUID().equals(dono) && fase == Fase.PRESENTES)
			olhar(m);
		else if (quem.getUUID().equals(dono) && fase == Fase.ESPERA && !GerenciadorRinhas.emRinha(quem))
			mostrarTrio();
		else if (fase == Fase.ESPERA || fase == Fase.LUTA)
			palpite(m);
	}

	// ---------------------------------------------------------------- a luta

	/** O jogador escolheu o time na tela. O que vier errado (galeto que não é dele, repetido, fora de hora) não vale. */
	void lutar(ServerPlayer p, List<UUID> time) {
		final EquipeTreinador equipe = EquipeTreinador.de(p);
		if (p != jogador || fase != Fase.ESPERA || !p.isAlive() || GerenciadorRinhas.emRinha(p) || time.isEmpty()
				|| new HashSet<>(time).size() != time.size() || time.stream().anyMatch(id -> equipe.achar(id) == null))
			return;
		final MestreEntity m = sorteado();
		final Textos.Lingua l = Textos.Lingua.de(p);
		final Aprendizado.Mestre dados = m.dados();
		final Vec3 daqui = p.position(), la = lugar.doJogador();
		p.stopRiding();
		p.teleportTo(la.x, NoiteLugar.chao(mundo, la.x, la.z), la.z);
		noPalanque(true);
		final Desafio d = new Desafio(Desafio.Tipo.NOITE, dados.nome(l), dados.curto(l), trio)
				.noNivel(NoiteRegras.get().nivel()).comandadoPor(br.galetocraft.rinha.Comandante.DA_NOITE)
				.falando(Textos.em(l, "noite.luta", luta + 1, NoiteRegras.get().lutas(), dados.nome(l), NoiteRegras.get().nivel()))
				.nofim(Textos.em(l, "noite.perdeu", dados.nome(l)), Textos.em(l, "noite.deixou"))
				.com(m).em(lugar.rumoDaLuta());
		if (!GerenciadorRinhas.iniciar(p, d, time)) {
			p.teleportTo(daqui.x, daqui.y, daqui.z);
			noPalanque(false);
			levantar(m, NoiteLugar.ORDEM.indexOf(m.slug()));
			p.displayClientMessage(Textos.t("mestres.sem_lugar").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		mestres.forEach(x -> x.treinar(p)); // acompanham a briga com os olhos
		IntStream.range(0, mestres.size()).filter(i -> mestres.get(i) != m).forEach(i -> mestres.get(i).sentar(true));
		resultado = null;
		ultimoComentario = 0;
		caiuMeu = caiuDele = false;
		ir(Fase.LUTA);
	}

	/** Todos sobem no palanque (menos quem luta) ou voltam para a roda. */
	private void noPalanque(boolean sim) {
		roda.naArena(sim);
		for (int i = 0; i < mestres.size(); i++) {
			final MestreEntity m = mestres.get(i);
			mundo.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 6, 0.3, 0.5, 0.3, 0.02);
			if (!sim)
				sentar(m, lugar.cadeira(i), lugar.olhaDaCadeira(i), false);
			else if (m == sorteado())
				m.sentar(false);
			else
				sentar(m, lugar.palanque(i).add(0, NoiteLugar.ALTO, 0), lugar.olhaDoPalanque(i), true);
		}
	}

	private boolean assistir() {
		if (resultado != null) {
			ir(Fase.VOLTA);
			return true;
		}
		final GerenciadorRinhas.EmCampo agora = GerenciadorRinhas.emCampo(jogador);
		if (agora == null)
			return true;
		emCampo = agora;
		// cada queda ganha um comentário; no resto do tempo, um palpite de vez em quando
		final boolean meu = agora.meu().isDesmaiado(), dele = agora.dele().isDesmaiado();
		if (meu && !caiuMeu)
			comentar("noite.caiu_seu." + (1 + rnd.nextInt(3)), agora.meu().especie());
		else if (dele && !caiuDele)
			comentar("noite.caiu_dele." + (1 + rnd.nextInt(3)), agora.dele().especie());
		else if (t - ultimoComentario > 260 && !meu && !dele)
			palpite(alguemDoPalanque());
		caiuMeu = meu;
		caiuDele = dele;
		return true;
	}

	/** Quem comenta a luta: qualquer um menos quem luta e o do meio, que fica atrás dos galetos. */
	private MestreEntity alguemDoPalanque() {
		MestreEntity m;
		do
			m = mestres.get(rnd.nextInt(mestres.size()));
		while (m == sorteado() || m == mestres.get(TERREIRO));
		return m;
	}

	private void comentar(String chave, String especie) {
		ultimoComentario = t;
		falar(alguemDoPalanque(), 80, chave, DadosGaletocraft.get().especie(especie).nome());
	}

	private void palpite(MestreEntity m) {
		ultimoComentario = t;
		falar(m, 100, "noite." + m.slug() + ".palpite." + (1 + rnd.nextInt(2)));
	}

	/** Uma Rinha deste jogador acabou. */
	void terminou(EventosRinha.Resultado r) {
		if (fase == Fase.LUTA && r.de(Desafio.Tipo.NOITE))
			resultado = r;
	}

	private boolean voltar() {
		if (GerenciadorRinhas.emCena(jogador))
			return true;
		final String slug = sorteados.get(luta);
		final MestreEntity m = sorteado();
		if (t < 1000) {
			// a arena se desmontou agora: todos de volta à roda
			noPalanque(false);
			if (resultado.fim() == EventosRinha.Fim.INTERROMPIDA) {
				levantar(m, NoiteLugar.ORDEM.indexOf(slug));
				ir(Fase.ESPERA);
				return true;
			}
			if (resultado.venceu())
				contarVitoria();
			falar(m, FALA, "noite." + slug + (resultado.venceu() ? ".perde" : ".ganha"));
			t = 1000;
		} else if (t >= 1000 + FALA + 15) {
			// a Torcida pode ter gritado um nome de guerra: a festa espera um pouco a resposta
			if (resultado.venceu() && luta == sorteados.size() - 1 && !NomeDeGuerra.ofertas(jogador).isEmpty() && t < 1000 + ESPERA_O_NOME)
				return true;
			if (!resultado.venceu()) {
				falar(mestres.get(TERREIRO), FALA + 20, "noite.respeito", jogador.getName());
				ir(Fase.ADEUS);
			} else {
				resultado = null;
				ir(++luta < sorteados.size() ? Fase.SORTEIO : Fase.FESTA);
			}
		}
		return true;
	}

	private void contarVitoria() {
		final String slug = sorteados.get(luta);
		vencidas.add(new NoiteCordel.Luta(slug, resultado.lutaram(), emCampo == null ? null : emCampo.guardado()));
		Plumas.vencer(jogador, slug);
	}

	/** A última luta foi vencida e ainda não entrou na conta: a cena do fim nem acabou. */
	private boolean faltaContar() {
		return resultado != null && resultado.venceu() && vencidas.size() == luta;
	}

	private boolean venceuAsTres() {
		return vencidas.size() + (faltaContar() ? 1 : 0) == sorteados.size();
	}

	// ---------------------------------------------------------------- o fim

	private boolean festejar() {
		if (t == 1) {
			for (int i = 0; i < mestres.size(); i++) {
				levantar(mestres.get(i), lugar.emPe(i));
				mestres.get(i).acenar(true);
			}
			falar(mestres.get(TERREIRO), FALA, "noite.venceu", jogador.getName());
			som(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, jogador.position(), 1, 1);
		}
		if (t % 10 == 0)
			mestres.forEach(m -> m.getLookControl().setLookAt(jogador));
		if (t % 8 == 2 && t < FESTA_ACABA - 40)
			foguete();
		if (t % 12 == 0 && t < FESTA_ACABA - 60) {
			final MestreEntity m = mestres.get(rnd.nextInt(mestres.size()));
			PenaDourada.soltar(mundo, m.position().add(0, 2.6, 0), 3);
			PenaDourada.soltar(mundo, jogador.position().add(0, 3, 0), 2);
		}
		if (t == ENTREGA) {
			for (MestreEntity m : mestres)
				m.acenar(false);
			falar(mestres.get(TERREIRO), FALA + 40, "noite.cordel");
			premiar();
			som(SoundEvents.BOOK_PAGE_TURN, jogador.position(), 1.2f, 0.9f);
			som(SoundEvents.ITEM_PICKUP, jogador.position(), 0.5f, 1.2f);
		}
		if (t >= FESTA_ACABA)
			ir(Fase.PRESENTES);
		return true;
	}

	// ---------------------------------------------------------------- os presentes

	private boolean presentear() {
		if (presenteado) {
			if (t >= FALA)
				ir(Historia.falta(jogador, Historia.FIM) ? Fase.HISTORIA : Fase.ADEUS);
			return true;
		}
		if (t == 1) {
			sortearPresentes();
			for (Presentes.Presente p : presentes) {
				final MestreEntity m = mestre(p.mestre());
				m.oferecer(p.pilha());
				levantar(m, NoiteLugar.ORDEM.indexOf(p.mestre()));
				m.setGlowingTag(true);
			}
			falar(mestres.get(TERREIRO), FALA, "noite.presentes");
		}
		if (t % 10 == 0)
			mestres.forEach(m -> m.getLookControl().setLookAt(jogador));
		if (t % REPETE_O_AVISO == 40)
			avisar();
		if (t >= ESPERA_A_ESCOLHA)
			levar(Presentes.semEscolher(presentes, olhado), "noite.presente.tarde");
		return true;
	}

	/** Na faixa de baixo: de perto, o balão de quem mostra o presente fica acima do que se vê. */
	private void avisar() {
		jogador.displayClientMessage(olhado == null ? Textos.t("noite.presente.clique").withStyle(ChatFormatting.GOLD)
				: Textos.t("noite.presente.olhando", olhado.nome().copy().withStyle(ChatFormatting.GOLD)), true);
	}

	private void sortearPresentes() {
		if (presentes.isEmpty())
			presentes = Presentes.trazer(jogador, vencidas.stream().map(NoiteCordel.Luta::mestre).toList(), rnd);
	}

	/** O primeiro clique num dos três mostra o que é; o segundo, no mesmo, leva. */
	private void olhar(MestreEntity m) {
		final Presentes.Presente p = presentes.stream().filter(x -> x.mestre().equals(m.slug())).findFirst().orElse(null);
		if (p == null || presenteado)
			return;
		final boolean outro = t - ultimoClique >= OUTRO_CLIQUE;
		ultimoClique = t;
		if (p != olhado) {
			olhado = p;
			falar(m, 200, "noite.presente.mostra", p.nome().copy().withStyle(ChatFormatting.GOLD),
					p.tipo() == Presentes.Tipo.CASA ? Textos.t("noite.presente.boneco") : Component.translatable(p.pilha().getItem().getDescriptionId() + ".dica"));
			avisar();
			som(SoundEvents.ITEM_FRAME_ROTATE_ITEM, m.position(), 1, 1.1f);
		} else if (outro)
			levar(p, "noite.presente.levou");
	}

	private void levar(Presentes.Presente p, String fala) {
		final MestreEntity m = mestre(p.mestre());
		for (Presentes.Presente x : presentes) {
			mestre(x.mestre()).oferecer(ItemStack.EMPTY);
			mestre(x.mestre()).setGlowingTag(false);
		}
		final Component nome = p.nome().copy().withStyle(ChatFormatting.GOLD);
		falar(m, FALA + 40, fala, nome);
		jogador.displayClientMessage(Textos.t(fala, nome), true); // no lugar do "clique de novo", que ainda estaria na faixa
		mundo.sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + 1.2, m.getZ(), 14, 0.5, 0.5, 0.5, 0);
		som(SoundEvents.ITEM_PICKUP, jogador.position(), 0.8f, 1.1f);
		som(SoundEvents.PLAYER_LEVELUP, jogador.position(), 0.5f, 1.4f);
		darPresente(p);
		t = 0;
	}

	// ---------------------------------------------------------------- o fim da história

	/** O Mestre Terreiro chama, a folha do fim se abre e, quando ela se fecha, o céu responde. Quem não para a ouvir a ouve na próxima Noite. */
	private boolean contar() {
		if (resposta != null) {
			if (!resposta.tick()) {
				resposta = null;
				ir(Fase.ADEUS);
			}
			return true;
		}
		if (t == 1)
			falar(mestres.get(TERREIRO), FALA, "noite.historia");
		if (t == FALA)
			Historia.mandar(jogador, Historia.FIM);
		if (t % 10 == 0)
			mestres.forEach(m -> m.getLookControl().setLookAt(jogador));
		if (t >= ESPERA_QUEM_OUVE)
			ir(Fase.ADEUS);
		return true;
	}

	/** Os sete estão contando o fim da história agora? */
	boolean contando() {
		return fase == Fase.HISTORIA && resposta == null;
	}

	void ouviu() {
		resposta = new Resposta(jogador, lugar, mestres);
	}

	@Nullable Resposta testeResposta() {
		return resposta;
	}

	void testeVencerAsTres() {
		while (vencidas.size() < sorteados.size())
			vencidas.add(new NoiteCordel.Luta(sorteados.get(vencidas.size()), EquipeTreinador.de(jogador).equipe(), null));
		luta = sorteados.size() - 1;
		ir(Fase.FESTA);
	}

	void testeAcabarAEspera() {
		t = ESPERA_A_ESCOLHA - 1;
	}

	Map<String, UUID> testePresentes() {
		return presentes.stream().collect(Collectors.toMap(Presentes.Presente::item, p -> mestre(p.mestre()).getUUID()));
	}

	private void darPresente(Presentes.Presente p) {
		presenteado = true;
		Presentes.levou(jogador, p);
		entregar(p.pilha());
	}

	/** O cordel e a meta da caderneta, uma vez só. */
	private void premiar() {
		if (premiado)
			return;
		premiado = true;
		Caderneta.marcar(jogador, Caderneta.Meta.NOITE);
		entregar(NoiteCordel.fazer(Textos.Lingua.de(jogador), jogador.getName().getString(), dia, vencidas, rnd));
	}

	/** Na mochila, ou no chão se ela está cheia (a do criativo "aceita" o que não cabe e some com ele). Quem morreu já deixou as coisas no chão: isto fica com elas. */
	private void entregar(ItemStack item) {
		if (!jogador.isAlive() || jogador.getInventory().getFreeSlot() < 0 || !jogador.getInventory().add(item))
			jogador.drop(item, false);
	}

	/** Um foguete de verdade, que sobe atrás da meia-lua e estoura bem acima de todos, na vista do jogador. */
	private void foguete() {
		final Vec3 p = lugar.doCeu(rnd.nextDouble() * 2 - 1, 11 + rnd.nextDouble() * 9);
		final int cor = CORES[rnd.nextInt(CORES.length)], outra = CORES[rnd.nextInt(CORES.length)];
		final FireworkExplosion.Shape forma = rnd.nextInt(3) == 0 ? FireworkExplosion.Shape.BURST : FireworkExplosion.Shape.LARGE_BALL;
		final ItemStack item = new ItemStack(Items.FIREWORK_ROCKET);
		item.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(forma, IntList.of(cor), IntList.of(outra), rnd.nextBoolean(), rnd.nextBoolean()))));
		mundo.addFreshEntity(new FireworkRocketEntity(mundo, p.x, NoiteLugar.chao(mundo, p.x, p.z) + 1, p.z, item));
	}

	private boolean partir() {
		if (sumiuAlguem() && t < 100)
			return false;
		if (t == 100) {
			acender(false);
			for (int i = 0; i < mestres.size(); i++) {
				roda.cadeira(i, false);
				carregar(mestres.get(i), true);
				mestres.get(i).setNoGravity(false);
				mestres.get(i).irEmbora();
			}
		}
		return t < 100 + ADEUS_ACABA;
	}

	/** Tira os sete e o cenário do mundo agora (e entrega o cordel e o presente, se faltavam). Se uma Rinha ainda corre, ela segue até o fim sem plateia. */
	void desfazer() {
		// venceu as três e saiu, morreu ou foi para casa antes da entrega: o que ele ganhou é dele
		if (faltaContar())
			contarVitoria();
		if (venceuAsTres()) {
			premiar();
			if (!presenteado) {
				sortearPresentes();
				final Presentes.Presente p = Presentes.semEscolher(presentes, olhado);
				darPresente(p);
				if (!jogador.hasDisconnected())
					jogador.displayClientMessage(Textos.t("noite.presente.foi", p.nome().copy().withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GOLD), false);
			}
		}
		if (resposta != null)
			resposta.largar();
		for (MestreEntity m : mestres)
			if (!m.isRemoved()) {
				mundo.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
				m.discard();
			}
		if (roda != null)
			roda.discard();
	}
}
